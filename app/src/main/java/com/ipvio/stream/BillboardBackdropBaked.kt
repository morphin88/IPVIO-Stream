package com.ipvio.stream

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * T-294: the billboard background with a baked picture ([BillboardBake]): one opaque bitmap per title, drawn in one step. Looks like
 * [LegacyBackdrop] (same stops, same crop, same cross-fade length). Without a baked picture the pieces are drawn live in one step
 * ([BillboardShades]):
 *  - a trailer plays under the page (hole in the background, no picture) or the calm mode fades the shades out,
 *  - a live channel (the 72 % box with the still and the preview stays as before) or a title without any picture (placeholder),
 *  - the first picture is still being made (the old one stays until the new one is ready).
 *
 * T-524: while these pieces stand still they are kept in one offscreen layer (one copy per frame instead of the gradients again);
 * while the preview of a live channel runs, the gradients are drawn over its video box only.
 */
@Composable
internal fun BakedBackdrop(item: Item?, modifier: Modifier, dim: Float, trailerOn: Boolean, liveOn: Boolean, calmFade: () -> Float, cinema: Boolean, readShade0: Boolean, fade: (() -> Float)?, onScreen: Boolean = true) {
    val readShade = readShade0 && !BbSwitch.off(BillboardPerfLogic.NO_READ_SHADE)   // T-320b (test builds)
    // While a trailer plays under the page (TrailerPreview), the background leaves a hole and the picture steps aside
    val hole = trailerOn && TrailerHole.rect != null
    val holeNow = rememberUpdatedState(hole)
    val bg = Bg
    val bgArgb = bg.toArgb()
    val ctx = LocalContext.current
    var win by remember { mutableStateOf(IntSize.Zero) }
    val deck = remember { BakedDeck() }
    // T-524: number of preview videos on screen (two while the billboard fades from one channel to the next)
    var videos by remember { mutableIntStateOf(0) }
    val onVideo = remember { { on: Boolean -> videos += if (on) 1 else -1 } }
    val liveNow = rememberUpdatedState(item?.kind == Kind.LIVE)
    // T-320c (test builds, mask2): bake at half size, draw the reading shade live (not with the own layer: its picture is the baked one alone), wait for key rest
    val half = BbSwitch.on2(BillboardBakeMask.BAKE_HALF)
    val shadeLive = BbSwitch.on2(BillboardBakeMask.SHADE_LIVE) && !BbSwitch.off(BillboardPerfLogic.OWN_LAYER)
    val bakeIdle = BbSwitch.on2(BillboardBakeMask.BAKE_IDLE)
    val bakeShade = readShade && !shadeLive   // what goes into the bitmap
    val shades = remember(bgArgb, cinema, readShade, dim, Lang.code()) { BillboardShades(bg, cinema, readShade, dim) }
    val fadeMs = if (BbSwitch.off(BillboardPerfLogic.OWN_LAYER) || BbSwitch.off(BillboardPerfLogic.NO_BB_FADE)) 0 else BillboardSettleLogic.fadeMs(Look.motion, 600)
    // T-295: the cross-fade between two pictures and the fade of the whole billboard without an intermediate buffer
    // (the bit NO_CHEAP_FADE of the measurement mask brings back the layers of the old way)
    val cheap = !BbSwitch.off(BillboardPerfLogic.NO_CHEAP_FADE)
    // T-297: own layer behind the window (bit OWN_LAYER, off by default); with it a title change is a cut
    val own = BbSwitch.off(BillboardPerfLogic.OWN_LAYER)

    // The picture of the shown title: waits until the metadata is known (else the poster would be baked first, then the backdrop)
    val picItem = item?.takeIf { it.kind != Kind.LIVE }
    val ms = picItem?.let { rememberMetaState(it) }
    val url = picItem?.let { backdropUrl(it, ms?.meta, cinema) }
    val ready = ms == null || ms.done
    LaunchedEffect(item?.id, url, ready, win, cinema, bakeShade, dim, bgArgb, half, bakeIdle) {
        if (win.width <= 0 || win.height <= 0) return@LaunchedEffect
        if (picItem == null) { deck.show(null, fadeMs); return@LaunchedEffect }
        if (!ready) return@LaunchedEffect   // T-579: a running fade ends by itself
        if (url == null) { deck.show(null, fadeMs); return@LaunchedEffect }
        val key = BillboardBakeLogic.cacheKey(url, win.width, win.height, cinema, bakeShade, dim, bgArgb, half)
        val img = BillboardBake.peek(key) ?: run {
            if (bakeIdle) awaitKeyRest()   // T-320c: the old picture stays while keys are pressed
            BillboardBake.bake(ctx, url, key, win.width, win.height, cinema, bakeShade, dim, bg, half)
        }
        deck.show(img, fadeMs)
    }

    // The fade of the whole billboard: while only the opaque baked picture is drawn, alpha goes into the one draw (`ModulateAlpha`, same
    // result as a group); with a hole, live shades, a live channel or a fade between pictures the group buffer stays
    val fadeMod = if (fade == null) Modifier else Modifier.graphicsLayer {
        alpha = fade()
        compositingStrategy =
            if (BillboardBakeLogic.modulateAlpha(cheap, holeNow.value, deck.cur != null, deck.prev != null, shadeLive)) CompositingStrategy.ModulateAlpha else CompositingStrategy.Auto
    }
    // T-296: tells the root background when this picture paints the whole root opaque (the root then skips its fill, bit DRAW_HIDDEN draws it again)
    // T-470: a state, so the root fills again when the picture moves or shrinks
    var bounds by remember { mutableStateOf<Rect?>(null) }
    val rootView = androidx.compose.ui.platform.LocalView.current.rootView
    val picNow = deck.cur
    LaunchedEffect(picNow, own) { if (own) BillboardSurface.show(picNow) }
    val fadeNow = rememberUpdatedState(fade)
    val cheapNow = rememberUpdatedState(cheap)
    val onScreenNow = rememberUpdatedState(onScreen)
    DisposableEffect(deck) {
        val check: (Rect) -> Boolean = { r ->
            val b = bounds
            onScreenNow.value && b != null && BillboardBakeLogic.opaqueCover(
                fadeNow.value?.invoke() ?: 1f, holeNow.value, deck.cur != null, deck.prev != null, cheapNow.value,
                b.left, b.top, b.right, b.bottom, r.left, r.top, r.right, r.bottom
            )
        }
        BillboardCover.covers = check
        onDispose {
            if (BillboardCover.covers === check) BillboardCover.covers = null
            BbPath.drawn(BillboardPathLogic.NONE)
        }
    }
    // The fill behind the picture is only needed while there is no baked picture; with it the picture is opaque (the root background is the
    // same colour). The hole stays: without the baked picture the old fill with its hole is drawn (bit DRAW_HIDDEN: always, as before T-296)
    Box(
        modifier.then(fadeMod).then(if (BbSwitch.off(BillboardPerfLogic.DRAW_HIDDEN)) Modifier.holeBackground(bg) else Modifier)
            .onGloballyPositioned { bounds = Rect(it.positionInRoot(), androidx.compose.ui.geometry.Size(it.size.width.toFloat(), it.size.height.toFloat())) }
            .onSizeChanged { win = it }
            .graphicsLayer {
                // T-524: the still live pieces are rendered once into a layer; a trailer, a preview or a fade draw them live again
                val still = !BbSwitch.on2(BillboardBakeMask.STILL_OLD) &&
                    BillboardBakeLogic.stillLayer(holeNow.value, deck.cur != null, deck.prev != null, videos)
                compositingStrategy = if (still) CompositingStrategy.Offscreen else CompositingStrategy.Auto
            }
            .drawWithContent {
            bbTrace("bb.draw") {
                val b = bounds
                val layer = own && b != null && BillboardBakeLogic.layerShowing(
                    own, deck.cur != null && BillboardSurface.shown === deck.cur, deck.prev != null, fadeNow.value?.invoke() ?: 1f,
                    BillboardBakeLogic.coversWindow(b.left, b.top, b.right, b.bottom, rootView.width, rootView.height)
                )
                val old = BbSwitch.on2(BillboardBakeMask.STILL_OLD)   // T-524 (test builds): the live drawing as before
                val videoBox = if (!old && BillboardBakeLogic.shadeVideoBoxOnly(liveNow.value, holeNow.value, deck.cur != null, deck.prev != null, videos))
                    BillboardBakeLogic.videoBox(size.width, size.height, layoutDirection == LayoutDirection.Rtl) else null
                BbPath.drawn(when {
                    !holeNow.value && deck.cur != null && (deck.prev == null || cheap) -> BillboardPathLogic.BAKED
                    !old && BillboardBakeLogic.stillLayer(holeNow.value, deck.cur != null, deck.prev != null, videos) -> BillboardPathLogic.STILL
                    videoBox != null -> BillboardPathLogic.BOX
                    else -> BillboardPathLogic.FULL
                })
                // T-524: in the layer the background colour is under the still pieces, so the shades blend onto it as they did onto the
                // background of the page, and not first with each other into an empty buffer (rounding would differ slightly)
                if (!old && BillboardBakeLogic.stillLayer(holeNow.value, deck.cur != null, deck.prev != null, videos)) drawRect(bg)
                drawBackdrop(deck, holeNow.value, cheap, layer, shades, calmFade, shadeLive, videoBox)
            }
        }
    ) {
        // Old way (cheap fade off): two layers with alpha, the cost of the old Crossfade
        val prev = deck.prev
        if (!cheap && prev != null) {
            BakedLayer(prev) { if (holeNow.value) 0f else 1f - deck.t.value }
            deck.cur?.let { c -> BakedLayer(c) { if (holeNow.value) 0f else deck.t.value } }
        }
        // Live channel and title without a picture: as before (the shades are drawn over them by the draw step above)
        val childItem = item?.takeIf { it.kind == Kind.LIVE || (ready && url == null) }
        Crossfade(childItem, animationSpec = tween(fadeMs), label = "bbc") { c ->
            if (c != null && c.kind == Kind.LIVE) LiveBackdropBox(c, liveOn, onVideo)
            else if (c != null) ArtPlaceholder(c, Modifier.fillMaxSize(), showTitle = false)
        }
        // Home screen option: the selected title's trailer after 2 s behind the picture (not for live channels)
        if (trailerOn && !BbSwitch.off(BillboardPerfLogic.NO_TRAILER) && item != null && item.kind != Kind.LIVE) {
            val m = rememberFullMeta(item, rememberMeta(item))
            TrailerPreview(m?.trailerKey, active = true, trailerLang = m?.trailerLang,
                delayMs = BillboardLogic.trailerDelayMs(Billboard.askedId == item.id), asked = Billboard.askedId == item.id,
                // T-107: the trailer uses the whole screen, centred and not cut (largest 16:9 picture that fits)
                modifier = Modifier.align(Alignment.Center).fillMaxSize().aspectRatio(16f / 9f))
        }
    }
}

/** T-320c (bit BAKE_IDLE): waits until no key arrived for [BakeIdleLogic.REST_MS]; a new title cancels the wait (the effect restarts). */
private suspend fun awaitKeyRest() {
    var tick = Billboard.keyTick
    while (true) {
        kotlinx.coroutines.delay(BakeIdleLogic.REST_MS)
        val now = Billboard.keyTick
        if (BakeIdleLogic.rested(tick, now)) return
        tick = now
    }
}

/** The draw step of [BakedBackdrop]: the baked picture alone, or the live pieces (see there). */
private fun ContentDrawScope.drawBackdrop(deck: BakedDeck, hole: Boolean, cheap: Boolean, layer: Boolean, shades: BillboardShades, calmFade: () -> Float, shadeLive: Boolean, videoBox: BillboardBakeLogic.Box?) {
    val pic = deck.cur
    val prev = deck.prev
    val fading = prev != null
    if (!hole && pic != null && (!fading || cheap)) {
        // T-295: the old picture opaque, the new one over it with the paint alpha of the fade; no layer, one pass
        if (!layer) {   // T-297: with the own layer showing the picture, nothing is drawn here (the place stays free)
            if (prev != null) drawBaked(prev, 1f)
            drawBaked(pic, if (prev != null) deck.t.value else 1f)
        }
        // T-320c (SHADE_LIVE): the pictures carry no reading shade; one gradient over both (also over a cross-fade, the shade is linear)
        if (shadeLive) shades.drawRead(this, 1f)
        drawContent()
        return
    }
    // a baked picture fading out to a title without one: its alpha in the same pass (the old layer did the same)
    if (!hole && cheap && prev != null) {
        drawBaked(prev, 1f - deck.t.value)
        if (shadeLive) shades.drawRead(this, 1f - deck.t.value)   // T-320c: the shade the old picture would have carried (fades out with it)
    }
    drawContent()
    // live shades: not while a fade between two baked pictures runs (they carry their own shades); while a baked picture
    // fades out to a title without one, the live shades fade in
    val s = BillboardBakeLogic.liveShadeScale(hole, pic != null, fading, deck.t.value)
    if (s > 0f) shades.draw(this, (1f - calmFade()) * s, s, videoBox)
}

private fun DrawScope.drawBaked(img: ImageBitmap, alpha: Float) {
    // T-320b (test builds, NO_BB_PIC): the theme background instead of the picture
    if (BbSwitch.off(BillboardPerfLogic.NO_BB_PIC)) { drawRect(Bg, alpha = alpha); return }
    drawImage(
        img, IntOffset.Zero, IntSize(img.width, img.height), IntOffset.Zero, IntSize(size.width.roundToInt(), size.height.roundToInt()),
        alpha = alpha, filterQuality = FilterQuality.Low
    )
}

/** One baked picture with an alpha read while drawing (no recomposition per frame of the fade). */
@Composable
private fun BakedLayer(img: ImageBitmap, alpha: () -> Float) {
    Box(Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha() }.drawBehind { drawBaked(img, 1f) })
}
