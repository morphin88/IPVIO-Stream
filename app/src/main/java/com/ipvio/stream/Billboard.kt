package com.ipvio.stream

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/*
 * Round 17b – "Cinematic Remake" of the home screen (design "IPVIO Cinematic Remake", picture 1):
 *  - The whole screen shows the scene image of the selected title (soft crossfade, slow zoom).
 *  - Top left are title, ratings, year, genre, length and description of this title (billboard).
 *  - The selected row stays in the lower half (PivotSpec), rows above disappear.
 *  - In the selected row the other cards step back (darkened), the selected one grows.
 */

/** Last selected movie/series (set by the cards); the home screen shows it in the background. */
object Billboard {
    var focused by mutableStateOf<Item?>(null)
    /** true while the focus is on a title card (not in the big picture, on the tiles or in the sidebar). */
    var cardFocus by mutableStateOf(false)
    /** Position of the selected card (to compute the top edge of its row, see hiding in HomeScreen). */
    var focusCo: LayoutCoordinates? = null
    /** true while the background with the info at the top is really shown (then the big picture pauses). */
    var active by mutableStateOf(false)
    /** T-107: counts key presses on the home screen; the calm trailer waits for this to stay still. */
    var keyTick by mutableStateOf(0)
    /** T-107: true while everything but the two trailer buttons is faded out. */
    var calm by mutableStateOf(false)
    /** T-107: selected button while calm ([BillboardLogic.CALM_PLAY] / [BillboardLogic.CALM_STOP]). */
    var calmSel by mutableStateOf(BillboardLogic.CALM_PLAY)
    /** T-107: the user stopped the trailer of the title in [focused]; the next title plays again. */
    var trailerStopped by mutableStateOf(false)
    /** T-643: id of the title whose trailer was asked for from the card menu; it ends when the focus moves to another title. */
    var askedId by mutableStateOf<String?>(null)
    fun mark(item: Item) {
        // T-104: live channels too (channel info and a muted preview in the big picture); not in the classic home (T-106)
        if (item.kind == Kind.LIVE && !BillboardLogic.liveInPreview(General.homeClassic)) return
        cardFocus = true
        if (focused?.id != item.id) { focused = item; trailerStopped = false; askedId = null }
    }
    /** T-643: "Trailer" in the card menu: the trailer of [item] plays in the big preview, also with the home switch off. */
    fun ask(item: Item) {
        mark(item)
        askedId = item.id; trailerStopped = false; keyTick++
    }
}

/** Like onFocusChanged for title cards: reports the focus, marks the title for the background and remembers the card's position. */
fun Modifier.billboardFocus(item: Item, onFocus: (Boolean) -> Unit): Modifier = composed {
    val holder = remember { arrayOfNulls<LayoutCoordinates>(1) }
    this.onGloballyPositioned { holder[0] = it }.onFocusChanged { s ->
        onFocus(s.isFocused)
        if (s.isFocused) { Billboard.mark(item); Billboard.focusCo = holder[0] }
    }
}

/** true while the row containing a card has the focus (the other cards are darkened). */
val LocalRowFocus = compositionLocalOf { false }

/**
 * Keeps the selected element of a list at a fixed height ([pivot] = fraction of the height where the top edge sits).
 * Very large elements (the big picture at the top) are only brought into view as far as necessary, as before.
 */
@OptIn(ExperimentalFoundationApi::class)
class PivotSpec(private val pivot: Float, private val list: () -> androidx.compose.foundation.lazy.LazyListState) : BringIntoViewSpec {
    @Suppress("OVERRIDE_DEPRECATION")
    override val scrollAnimationSpec: androidx.compose.animation.core.AnimationSpec<Float>
        get() = if (BbSwitch.off(BillboardPerfLogic.SCROLL_CUT)) androidx.compose.animation.core.snap() else tween<Float>(ThemeMath.pivotScrollMs(Look.motion), easing = FastOutSlowInEasing)
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        if (size >= containerSize * 0.45f) return SmoothSpec.calculateScrollDistance(offset, size, containerSize)
        val d = offset - containerSize * pivot
        // 17c: At the start/end of the list it cannot go further – then ask for nothing more (otherwise the list keeps trying endlessly,
        // which keeps the Fire TV busy permanently). Ignore small remainders.
        val st = list()
        if (d < 0f && !st.canScrollBackward) return 0f
        if (d > 0f && !st.canScrollForward) return 0f
        return if (kotlin.math.abs(d) < 2f) 0f else d
    }
}

/**
 * Full-screen background with the scene image of the title; without an image a gradient from the title color.
 * T-294: by default the picture, the theme background, the reading shade, the fade from the bottom and the darkening are baked into
 * one opaque bitmap per title ([BakedBackdrop]); the bit NO_BAKE of the measurement mask (T-292) brings back the old drawing way.
 */
@Composable
fun BillboardBackdrop(item: Item?, modifier: Modifier = Modifier, dim: Float = 0f, trailerOn: Boolean = false, liveOn: Boolean = false, calmFade: () -> Float = { 0f }, cinema: Boolean = false, readShade: Boolean = false, fade: (() -> Float)? = null, onScreen: Boolean = true) {
    // T-470: [onScreen] = false while the page stays composed but is not drawn; the root must not count on its picture then
    // T-295: [fade] is the fade-in and fade-out of the whole billboard (before: a graphicsLayer alpha in the caller's modifier)
    if (BbSwitch.off(BillboardPerfLogic.NO_BAKE)) LegacyBackdrop(item, if (fade == null) modifier else modifier.graphicsLayer { alpha = fade() }, dim, trailerOn, liveOn, calmFade, cinema, readShade)
    else BakedBackdrop(item, modifier, dim, trailerOn, liveOn, calmFade, cinema, readShade, fade, onScreen)
}

/**
 * Picture of a title for the full-screen background: the landscape picture (TMDB w780, or the full size in the cinema view), else the
 * poster, else the provider's cover. Same rule as before T-294 (it was written inside [LegacyBackdrop]).
 */
internal fun backdropUrl(item: Item, m: Meta?, cinema: Boolean): String? {
    // Full-screen picture: the poster fallback keeps the card size w342 also with "Weak device" (T-070)
    // T-103: without TMDB pictures the provider's cover (before: a dark placeholder, e.g. titles TMDB does not know)
    // T-107 cinema view: the full picture size, the whole screen
    return m?.backdrop?.let { b -> if (cinema) b else cardBackdrop(b) } ?: m?.poster?.let { p -> DevicePerfLogic.cardPoster(p, false) }
        ?: item.logo?.takeIf { item.kind != Kind.LIVE && it.isNotBlank() }
}

/** T-104: a live channel in the background: its logo where the video will be, the muted preview on top once it plays. */
@Composable
internal fun LiveBackdropBox(it0: Item, liveOn: Boolean, onVideo: ((Boolean) -> Unit)? = null) {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.align(Alignment.TopEnd).fillMaxWidth(BillboardBakeLogic.VIDEO_W).aspectRatio(16f / 9f).background(Bg)) {
            // T-105: the last picture seen of the channel until the preview plays; without one the logo
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val still = remember(it0.id, LiveStills.version) { LiveStills.model(ctx, it0) }
            if (BbSwitch.off(BillboardPerfLogic.NO_BB_PIC)) { /* T-320b: no still, no logo */ }
            else if (still != null) AsyncImage(still, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else it0.logo?.let { l -> AsyncImage(l, null, Modifier.align(Alignment.Center).fillMaxWidth(0.34f).aspectRatio(16f / 9f), contentScale = ContentScale.Fit) }
            if (!BbSwitch.off(BillboardPerfLogic.NO_LIVE_PREVIEW)) LivePreview(it0, liveOn, Modifier.fillMaxSize(), onVideo = onVideo)
        }
    }
}

/** The drawing way before T-294 (several layers). Kept for the measurement switch and as the reference for the baked way. */
@Composable
private fun LegacyBackdrop(item: Item?, modifier: Modifier, dim: Float, trailerOn: Boolean, liveOn: Boolean, calmFade: () -> Float, cinema: Boolean, readShade: Boolean) {
    // While a trailer plays under the page (TrailerPreview), the background leaves a hole and the picture steps aside
    val hole = trailerOn && TrailerHole.rect != null
    Box(modifier.holeBackground(Bg)) {
        // 17c: calm picture (no constant zoom), medium image size (w780) instead of full resolution – saves memory and computing time
        Crossfade(item, animationSpec = tween(if (BbSwitch.off(BillboardPerfLogic.NO_BB_FADE)) 0 else BillboardSettleLogic.fadeMs(Look.motion, 600)), label = "bb") { it0 ->
            if (it0 != null && it0.kind == Kind.LIVE) {
                LiveBackdropBox(it0, liveOn)
            } else if (it0 != null) {
                val m = rememberMeta(it0)
                val url = backdropUrl(it0, m, cinema)
                if (url != null) AsyncImage(url, null, Modifier.fillMaxSize().graphicsLayer { alpha = if (hole) 0f else 1f }, contentScale = ContentScale.Crop, alignment = if (cinema) Alignment.Center else Alignment.TopEnd)
                else ArtPlaceholder(it0, Modifier.fillMaxSize(), showTitle = false)
            }
        }
        // Home screen option: the selected title's trailer after 2 s behind the picture (not for live channels)
        if (trailerOn && !BbSwitch.off(BillboardPerfLogic.NO_TRAILER) && item != null && item.kind != Kind.LIVE) {
            val m = rememberFullMeta(item, rememberMeta(item))
            TrailerPreview(m?.trailerKey, active = true, trailerLang = m?.trailerLang,
                delayMs = BillboardLogic.trailerDelayMs(Billboard.askedId == item.id), asked = Billboard.askedId == item.id,
                // T-107: the trailer uses the whole screen, centred and not cut (largest 16:9 picture that fits)
                modifier = Modifier.align(Alignment.Center).fillMaxSize().aspectRatio(16f / 9f))
        }
        // T-220 (DESIGN.md 4.6): reading shade from the left in the theme background, behind title, meta line and description;
        // it fades out with the calm trailer like the text does
        if (readShade && !BbSwitch.off(BillboardPerfLogic.NO_READ_SHADE)) Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - calmFade() }
            .background(sideGradient(*BillboardLogic.READ_SHADE.map { (x, a) -> x to Bg.copy(alpha = a) }.toTypedArray())))
        // T-115 (DESIGN.md 4.6): the picture is free above; one fade from the bottom only, into the background (rows)
        // T-107: the calm trailer fades the gradient out too, so the video is seen as it is
        // Cinema view: the cover fills the screen; only a soft shade at the bottom (stops: BillboardLogic.verticalFade)
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - calmFade() }.background(BillboardShades.verticalBrush(Bg, cinema)))
        // Optional extra darkening (search): white text stays readable on bright scene images
        if (dim > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
    }
}

/** Info about the selected title at the top left (like the big picture, but for every selected title). */
@Composable
fun BillboardInfo(item: Item, modifier: Modifier = Modifier) {
    Crossfade(item, animationSpec = tween(if (Look.motion == 0) 0 else 450), label = "bbi", modifier = modifier) { c ->
        if (c.kind == Kind.LIVE) { LiveBillboardInfo(c); return@Crossfade }
        val m = rememberFullMeta(c, rememberMeta(c))
        Column(Modifier.widthIn(max = dpx(980)), verticalArrangement = Arrangement.spacedBy(dpx(14))) {
            // Only the picture quality: the filter above already says movie or series
            qualityOf(c)?.let { Kicker(it.uppercase()) }
            // The info block must fit into the space above the selected row: title always single-line (long titles smaller),
            // description at most two lines. Otherwise it runs into the row title.
            // T-103: smaller than before (84 / 66 / 54), like the maintainer's reference picture; same font as the rest of the app
            val classic = General.homeClassic   // T-106
            val tsz = BillboardLogic.titleSp(c.shownTitle.length, classic)
            Text(
                raw = true, text = c.shownTitle, color = Tok.TextHi, fontSize = spx(tsz), lineHeight = spx(BillboardLogic.titleLineSp(tsz, classic)),
                fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.5).sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            HeroMetaLine(c, m, dots = false)
            m?.overview?.takeIf { it.isNotBlank() }?.let {
                // T-103: three lines (the smaller title leaves room for one more)
                Text(raw = true, text = TitleText.short(it, BillboardLogic.descChars(classic)), color = Tok.TextMid, fontSize = spx(20), lineHeight = spx(29), maxLines = BillboardLogic.descLines(classic), overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * T-104: info of a live channel in the big preview: LIVE, channel name, the show running now with its time and progress,
 * the beginning of its description, and the next show. Without guide data only LIVE and the channel name.
 */
@Composable
private fun LiveBillboardInfo(c: Item) {
    val shows by cardShows(c)
    val epg = shows.list.orEmpty()
    val nowE = Epg.current(epg)
    val next = nowE?.let { n -> epg.firstOrNull { it.start >= n.end } }
    Column(Modifier.widthIn(max = dpx(980)), verticalArrangement = Arrangement.spacedBy(dpx(14))) {
        Kicker("LIVE" + (qualityOf(c)?.let { "  ·  " + it.uppercase() } ?: ""))
        val tsz = BillboardLogic.titleSp(c.shownTitle.length)
        Text(
            raw = true, text = c.shownTitle, color = Tok.TextHi, fontSize = spx(tsz), lineHeight = spx(BillboardLogic.titleLineSp(tsz)),
            fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.5).sp, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        if (nowE != null) {
            Text(raw = true, text = nowE.title, color = Tok.TextHi, fontSize = spx(24), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(14))) {
                Text(raw = true, text = hhmm(nowE.start) + " – " + hhmm(nowE.end), color = Tok.TextMid, fontSize = spx(17), maxLines = 1)
                val frac = BillboardLogic.progress(System.currentTimeMillis() / 1000, nowE.start, nowE.end)
                Box(Modifier.width(dpx(220)).height(DS.ProgressHeight)) {   // T-115: 3 dp line, no track
                    Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(AccentMark))
                }
            }
            nowE.desc.takeIf { it.isNotBlank() }?.let {
                Text(raw = true, text = TitleText.short(it, BillboardLogic.DESC_CHARS), color = Tok.TextMid, fontSize = spx(20), lineHeight = spx(29), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            next?.let { n ->
                Text(raw = true, text = Lang.tr("Danach") + ": " + hhmm(n.start) + "  " + n.title, color = Tok.TextLow, fontSize = spx(16), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * Small overline above banner and detail titles (kind, New, quality), text in colour 2.
 * T-213: no accent bar in front of it any more (DESIGN.md 4.3); the row keeps the bar's height, so the title below does not move.
 */
@Composable
fun Kicker(text: String, raw: Boolean = true) {
    Box(Modifier.heightIn(min = dpx(24)), contentAlignment = Alignment.CenterStart) {
        Text(raw = raw, text = text, color = Accent2, fontSize = spx(17), fontWeight = FontWeight.SemiBold, letterSpacing = 3.sp, maxLines = 1)
    }
}

