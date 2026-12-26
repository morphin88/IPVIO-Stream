package com.ipvio.stream

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * T-318e: the picture of the Hero at the top of Home as one baked, opaque bitmap ([BillboardBake.bakeHero]) with its gradients, drawn in
 * one step (before: background, picture, three gradient layers and, during a slide change, two pictures). Fills the Hero's box; the Hero
 * leaves out its own `background(Bg)` while this is used. While no baked picture exists (the first one is being made, or the slide has no
 * picture) the background and the two gradients are drawn live in the same step. A slide change fades between two baked pictures for
 * [fadeMs] (0 = a cut). The parallax pushes the picture down by [HomeFrameLogic.parallaxPx]; the strip it frees is filled with the background.
 * The old drawing stays behind the measurement bit NO_HERO_BAKE.
 */
@Composable
internal fun HeroBakedPicture(item: Item, fadeMs: Int, scrollY: () -> Int, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val bg = Bg
    val bgArgb = bg.toArgb()
    var win by remember { mutableStateOf(IntSize.Zero) }
    val deck = remember { BakedDeck() }
    val shades = remember(bgArgb, Lang.code()) { HeroShades(bg) }
    val url = rememberMeta(item)?.backdrop
    // T-320a (test builds): the bit HERO_LOW_RES bakes at half the width and height; the key holds the size, so the two never mix
    val div = if (DevicePerf.reduceVisuals || BbSwitch.off(BillboardPerfLogic.HERO_LOW_RES)) 2 else 1   // redesign: also on a weak device (a quarter of the memory)
    LaunchedEffect(url, win, bgArgb, fadeMs, div) {
        if (win.width <= 0 || win.height <= 0) return@LaunchedEffect
        if (url == null) { deck.show(null, 0); return@LaunchedEffect }
        val bw = win.width / div
        val bh = win.height / div
        val key = HomeFrameLogic.heroKey(url, bw, bh, bgArgb)
        val img = BillboardBake.peekHero(key) ?: BillboardBake.bakeHero(ctx, url, key, bw, bh, bg)
        deck.show(img, if (img == null) 0 else fadeMs)
    }
    Box(modifier.fillMaxSize().onSizeChanged { win = it }.drawBehind {
        val pic = deck.cur
        if (BbSwitch.off(BillboardPerfLogic.NO_HERO_PIC)) { drawRect(bg); return@drawBehind }
        if (pic == null) {
            drawRect(bg)
            shades.draw(this)
            return@drawBehind
        }
        val dy = HomeFrameLogic.parallaxPx(scrollY(), Look.motion == 0 || BbSwitch.off(BillboardPerfLogic.NO_PARALLAX))
        val strip = HomeFrameLogic.stripPx(dy, size.height)
        if (strip > 0f) drawRect(bg, size = Size(size.width, strip))
        translate(top = dy) {
            val prev = deck.prev
            if (prev != null) drawHero(prev, 1f)
            drawHero(pic, if (prev != null) deck.t.value else 1f)
        }
    })
}

private fun DrawScope.drawHero(img: ImageBitmap, alpha: Float) {
    drawImage(
        img, IntOffset.Zero, IntSize(img.width, img.height), IntOffset.Zero, IntSize(size.width.roundToInt(), size.height.roundToInt()),
        alpha = alpha, filterQuality = FilterQuality.Low
    )
}
