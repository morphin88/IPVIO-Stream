package com.ipvio.stream

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val palette = listOf(
    0xFF7C5CFF, 0xFF00B8AE, 0xFFE0566B, 0xFFE59A2F, 0xFF3F8EE8, 0xFFA855F7
).map { Color(it) }

fun colorFor(item: Item): Color = palette[(item.title.hashCode() and 0x7fffffff) % palette.size]

fun kindLabel(k: Kind) = when (k) { Kind.LIVE -> "LIVE"; Kind.MOVIE -> "FILM"; Kind.SERIES -> "SERIE" }

fun qualityOf(item: Item): String? = QualityStore.get(item.id) ?: item.quality

class MetaState(val meta: Meta?, val done: Boolean)

/**
 * T-096: the same stroke as `border(width, color, RoundedCornerShape(radius))`, but the color is read while drawing. The
 * animated focus color of a card then only redraws the card; before, every frame of the focus animation (about 10 to 15)
 * recomposed the whole card with its badges and texts, on the card that loses and the card that gets the focus.
 */
fun Modifier.drawnBorder(width: Dp, radius: Dp, color: () -> Color): Modifier = drawWithContent {
    drawContent()
    val c = color()
    if (c.alpha <= 0f) return@drawWithContent
    val w = width.toPx()
    drawRoundRect(
        c, topLeft = Offset(w / 2f, w / 2f), size = Size(size.width - w, size.height - w),
        cornerRadius = CornerRadius((radius.toPx() - w / 2f).coerceAtLeast(0f)), style = Stroke(w)
    )
}

@Composable
fun rememberMetaState(item: Item): MetaState {
    val ctx = LocalContext.current
    var m by remember(item.id) { mutableStateOf(MetaRepo.cached(item)) }
    var done by remember(item.id) {
        mutableStateOf(m != null || !MetaRepo.enabled() || item.kind == Kind.LIVE || MetaRepo.missed(item))
    }
    LaunchedEffect(item.id) {
        if (m == null && !done) {
            // Short pause: cards that only fly past while scrolling start no TMDB search (the effect is cancelled)
            kotlinx.coroutines.delay(250)
            m = MetaRepo.basic(ctx, item); done = true
        }
        // The slim cache lacks the description: reload the full entry from the device, but only for cards that stay
        // on screen. Before, every card read its file and recomposed while a grid was scrolled.
        else m?.let { cur ->
            if (cur.overview == null && cur.tmdbId > 0) {
                kotlinx.coroutines.delay(700)
                MetaRepo.basic(ctx, item)?.let { m = it }
            }
        }
    }
    return MetaState(m, done)
}

@Composable
fun rememberMeta(item: Item): Meta? = rememberMetaState(item).meta

/**
 * Pill button. [light] = the main button of its place. [danger] = true marks a data-removing action: red outline and red text,
 * also with the white focus; it is never drawn as the main button.
 */
@Composable
fun PillButton(text: String, modifier: Modifier = Modifier, light: Boolean = false, icon: AIcon? = null, trailing: AIcon? = null, raw: Boolean = false, danger: Boolean = false, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val pulse = rememberPulse()
    val s by animateFloatAsState(if (f) focusScale(1.07f) else 1f, focusTween(), label = "pill")
    val shape = RoundedCornerShape(DS.RadiusKey)
    // T-491: a button that removes something is never the filled main one
    val main = light && !danger
    val inGroup = keyInGroup()
    val c = keyButtonColors(f, main, keyStepsBack(f, main))
    val lineColor = if (danger) DS.Danger else c.line
    val textColor = if (KeyGroupLogic.redInk(danger, f, FocusLogic.darkInk(Look.focusStyle))) DS.Danger else c.text
    FocusInkScope(f) {
        Box(
            modifier.focusZoom { s * pulse.scale }
                .keyRing(KeyGroupLogic.ring(f, main, inGroup), DS.RadiusKey)
                .clip(shape)
                .background(c.bg)
                .keyEdge()
                .border(DS.Line, lineColor, shape).focusOutline(KeyGroupLogic.outline(f, main, inGroup), shape)
                .onFocusChanged { f = it.isFocused }
                .clickable(onClick = { pulse.pulse(); onClick() })
                .touchTarget()   // T-224a: 48 real dp on touch, unchanged on TV
                .padding(horizontal = 24.dp, vertical = settingsMetrics().buttonPadV.dp),
            contentAlignment = Alignment.Center
        ) {
            IconLabel(icon, text, textColor, settingsMetrics().buttonText.sp, FontWeight.SemiBold, iconSize = 18.dp, trailing = trailing, raw = raw)
        }
    }
}

/** [danger] = a button that removes something: red edge and text, as on [PillButton]. */
@Composable
fun SmallPill(text: String, modifier: Modifier = Modifier, icon: AIcon? = null, trailing: AIcon? = null, compact: Boolean = false, danger: Boolean = false, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val pulse = rememberPulse()
    val s by animateFloatAsState(if (f) focusScale(1.07f) else 1f, focusTween(), label = "small")
    val shape = RoundedCornerShape(DS.RadiusKey)   // B-132: small buttons are rectangles, pills stay on PillButton
    val inGroup = keyInGroup()
    val c = keyButtonColors(f, primary = false)
    // Decision (B-131): the default is a touch target of 48 dp with 15 sp text. compact = true keeps the old
    // 14 sp / about 34 dp look; the player guide and multi view use it so the protected player is not changed.
    // T-224a: on touch at least 48 real dp, compact or not (touchHeight is the TV value on TV)
    FocusInkScope(f) {
        Box(
            modifier.focusZoom { s * pulse.scale }
                .keyRing(KeyGroupLogic.ring(f, false, inGroup), DS.RadiusKey)
                .clip(shape)
                .defaultMinSize(minHeight = touchHeight(if (compact) 0.dp else settingsMetrics().smallButtonHeight.dp))
                .background(c.bg)
                .keyEdge()
                .border(DS.Line, if (danger) DS.Danger else c.line, shape).focusOutline(KeyGroupLogic.outline(f, false, inGroup), shape)
                .onFocusChanged { f = it.isFocused }
                .clickable(onClick = { pulse.pulse(); onClick() })
                .padding(horizontal = 16.dp, vertical = if (compact) 7.dp else settingsMetrics().smallButtonPadV.dp),
            contentAlignment = Alignment.Center
        ) { IconLabel(icon, text, if (KeyGroupLogic.redInk(danger, f, FocusLogic.darkInk(Look.focusStyle))) DS.Danger else c.text, if (compact) DS.TextSmall else DS.TextHint, FontWeight.SemiBold, iconSize = 15.dp, trailing = trailing) }
    }
}

/**
 * Small mark (LIVE, 4K, rating, list). T-113 (docs/DESIGN.md 4.2): outline in the text colour, radius [DS.RadiusBadge].
 * [bg] stays under the outline: on pictures callers pass [DS.Scrim] so the mark stays readable; the default is no fill.
 */
@Composable
fun Badge(text: String, bg: Color = Color.Transparent, fg: Color = Color.White, icon: AIcon? = null, iconTint: Color = fg) {
    // Key look: a mark with a surface is a light label with dark ink; LIVE is red, a warning keeps its colour
    if (bg != Color.Transparent) {
        KeySign(text, icon, if (fg == DS.LiveRed) DS.SignLive else if (fg == DS.Warning) DS.Warning else DS.SignFill, if (fg == DS.LiveRed) Color.White else DS.SignInk)
        return
    }
    val shape = RoundedCornerShape(DS.RadiusBadge)
    val line = fg.copy(alpha = 0.6f)
    if (icon == null) Text(
        text, color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
        modifier = Modifier.clip(shape).background(bg).border(DS.Line, line, shape).padding(horizontal = 10.dp, vertical = 5.dp)
    ) else Row(
        Modifier.clip(shape).background(bg).border(DS.Line, line, shape).padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(icon, iconTint, size = 14.dp)
        if (text.isNotEmpty()) Text(text, color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Label on a picture in the key look (docs/redesign, 24.3). */
@Composable
fun KeySign(text: String, icon: AIcon? = null, fill: Color = DS.SignFill, ink: Color = DS.SignInk, small: Boolean = false) = Row(
    Modifier.clip(RoundedCornerShape(DS.RadiusSign)).background(fill).padding(horizontal = if (small) 5.dp else 8.dp, vertical = if (small) 1.dp else 3.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically
) {
    FocusInkScope(false) {   // own fill: its ink stays
        if (icon != null) AppIcon(icon, ink, size = 13.dp)
        if (text.isNotEmpty()) Text(text, color = ink, fontSize = if (small) DS.TextCaption else DS.TextSmall, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** Rating as a badge: star symbol + number. */
@Composable
fun RatingBadge(r: Double, bg: Color = DS.Scrim) = Badge(remember(r) { String.format("%.1f", r) }, bg, DS.Gold, AIcon.Star)

@Composable
fun QualityBadge(q: String) {
    // T-113: outline like every badge; 4K keeps its gold, now as text and line instead of a gold surface
    Badge(q, DS.Scrim, if (q == "4K") DS.Gold else Color.White)
}

/** Heading above a row. T-113 (docs/DESIGN.md 2.2): larger, without the accent bar on the left (before: 22 sp with bar). */
@Composable
fun SectionHeader(title: String) {
    Row(Modifier.padding(start = DS.PageX, top = 22.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
}

/** Subtitle of a series card, e.g. "5 Staffeln · 62 Folgen" (German key text). */
fun seriesInfo(item: Item): String {
    // Series with a placeholder: seasons and episodes are not known yet (loaded on opening)
    if (!episodesKnown(item)) return ""
    val sc = seasonCount(item)
    val ec = item.episodes.size
    val a = if (sc == 1) "1 Staffel" else "$sc Staffeln"
    return a + " · " + (if (ec == 1) "1 Folge" else "$ec Folgen")
}

/** For cards the smaller TMDB image size is enough (w342 instead of w500): less data, faster, less memory. T-070: w185 with "Weak device". */
fun cardPoster(url: String): String = DevicePerfLogic.cardPoster(url, DevicePerf.profile.smallImages)

@Composable
fun PosterCard(
    item: Item, onClick: () -> Unit, modifier: Modifier = Modifier,
    progress: Float? = null, subtitle: String? = null,
    fixedPosterHeight: Dp? = null, onFocus: () -> Unit = {}, titleLines: Int = 1,
    kindBadge: Boolean = true,
    /** T-405: the kind mark as a small label, readable on a narrow card in every language. */
    smallKind: Boolean = false
) {
    val st = rememberMetaState(item)
    val m = st.meta
    var f by remember { mutableStateOf(false) }
    val s by animateFloatAsState(if (f) focusScale(1.08f) else 1f, focusTween(), label = "poster")
    // T-113: white frame instead of the highlight colour (docs/DESIGN.md section 3)
    val border = animateColorAsState(if (f) DS.FocusFill else Color.Transparent, focusTween(), label = "pborder")   // T-096: read in the draw phase
    val shape = RoundedCornerShape(DS.RadiusCard)
    val live = item.kind == Kind.LIVE
    val img: String? = when {
        live -> Xmltv.logoFor(item)
        m?.poster != null -> cardPoster(m.poster)
        st.done -> item.logo
        else -> null
    }
    val posterMod = if (fixedPosterHeight != null) Modifier.fillMaxWidth().height(fixedPosterHeight)
    else Modifier.fillMaxWidth().aspectRatio(2f / 3f)
    // T-318e: gradient and placeholder only until the poster has loaded (they were drawn under every loaded poster)
    var loaded by remember(img) { mutableStateOf(false) }
    val lean = !BbSwitch.off(BillboardPerfLogic.NO_LEAN_CARDS)
    val underlay = HomeFrameLogic.underlayVisible(live, loaded, lean)
    Column(
        modifier.focusZoom { s }
            .onFocusChanged { f = it.isFocused; if (it.isFocused) onFocus() }
            .clickable(onClick = onClick)
            // The space below the subtitle belongs to the card: when scrolling to the focused card, the
            // enlarged card (focus) also stays fully in view instead of being cut off at the bottom
            .padding(bottom = 14.dp)
    ) {
        Box(
            posterMod.focusGlow(f, shape).clip(shape)
                .then(if (underlay) Modifier.background(Brush.linearGradient(listOf(colorFor(item).copy(alpha = .75f), Surf2))) else Modifier)
                .drawnBorder(DS.PictureFocusBorder, DS.RadiusCard) { border.value },
            contentAlignment = Alignment.Center
        ) {
            // Round 17: placeholder (gradient, initials, icon, title) below the image, stays visible if it is missing or does not load
            // (T-318e: it goes once the poster has loaded)
            if (underlay && ((!live && (st.done || img != null)) || (live && img == null && st.done))) ArtPlaceholder(item, Modifier.fillMaxSize())
            if (img != null) ArtImage(
                img, item.title,
                if (live) Modifier.fillMaxSize().padding(20.dp) else Modifier.fillMaxSize(),
                contentScale = if (live) ContentScale.Fit else ContentScale.Crop,
                onLoaded = if (!live && lean) { { loaded = true } } else null
            )
            Box(Modifier.align(Alignment.TopStart).padding(8.dp)) {
                // Broken (on playback "no longer available" or failed several times): warning icon instead of artwork
                // kindBadge = false inside a list whose heading already names the kind (search results)
                if (item.kind != Kind.SERIES && DeadLinks.isDead(item.url)) Badge("Gestört", DS.Scrim, DS.Warning, AIcon.Warning) else if (kindBadge) { if (smallKind) KeySign(kindLabel(item.kind), small = true) else Badge(kindLabel(item.kind), DS.Scrim) }
            }
            qualityOf(item)?.let { Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) { QualityBadge(it) } }
            m?.rating?.let {
                Box(Modifier.align(Alignment.BottomEnd).padding(8.dp)) {
                    RatingBadge(it)
                }
            }
            if (Library.isWatch(item.id)) Box(Modifier.align(Alignment.BottomStart).padding(8.dp)) { Badge("Liste", DS.Scrim, Accent2, AIcon.Check) }
            // T-113: hairline at the bottom edge, no track (before: 5 dp bar on a white track)
            if (progress != null) {
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(progress.coerceIn(0f, 1f)).height(DS.ProgressHeight).background(Accent2))
            }
        }
        Text(raw = true, text = item.shownTitle, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = titleLines,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
        val sub = subtitle ?: when (item.kind) {
            Kind.SERIES -> seriesInfo(item)
            Kind.MOVIE -> m?.year ?: item.year?.toString() ?: "Film"
            Kind.LIVE -> item.group
        }
        Text(sub, color = Muted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun LiveCard(
    item: Item, onClick: () -> Unit, modifier: Modifier = Modifier, onLong: (() -> Unit)? = null, nowTitle: String? = null, progress: Float? = null,
    /** T-682: card style "Colored": a colour per channel behind the logo. */
    colored: Boolean = false
) {
    val ctx = LocalContext.current
    var f by remember { mutableStateOf(false) }
    val s by animateFloatAsState(if (f) focusScale(1.08f) else 1f, focusTween(), label = "live")
    val shape = RoundedCornerShape(DS.RadiusKey)
    FocusInkScope(f) {
        Column(
            modifier.focusZoom { s }
                .keyClip(shape) { f }.background(keySurface(f)).focusOutline(f, shape)
                .onFocusChanged { f = it.isFocused }
                // Long OK: toggles the favorite, unless the row gives its own action (e.g. remove from "Recently watched")
                .favKeys { if (onLong != null) onLong() else Library.toggleFav(ctx, item.id) }
                // T-224a: a long press on touch does the same as the long OK
                .tapOrHold(onLong = { if (onLong != null) onLong() else Library.toggleFav(ctx, item.id) }, onClick = onClick)
        ) {
            // T-682: the look before the redesign, a still gradient in the channel's colour
            val tint = if (colored) Brush.linearGradient(listOf(colorFor(item).copy(alpha = .8f), Surf2)) else null
            LogoPlate(Modifier.fillMaxWidth().height(110.dp), DS.Overlay1, tint) {
                if (item.logo != null) ArtImage(item.logo, item.title, Modifier.fillMaxSize().padding(20.dp), contentScale = ContentScale.Fit)
                else Text(raw = true, text = item.shownTitle.take(2).uppercase(), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                // T-113: outline badge like every mark (before: red surface)
                Box(Modifier.align(Alignment.TopStart).padding(10.dp)) { Badge("LIVE", DS.Scrim, DS.LiveRed) }
                if (Library.isFav(item.id)) AppIcon(AIcon.Star, DS.Gold, Modifier.align(Alignment.TopEnd).padding(10.dp), 20.dp)
                else qualityOf(item)?.let { Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) { QualityBadge(it) } }
                if (DeadLinks.isDead(item.url)) AppIcon(AIcon.Warning, DS.Warning, Modifier.align(Alignment.BottomEnd).padding(8.dp), 20.dp)
            }
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(raw = true, text = item.shownTitle, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                // Search (T-051b): the running show and a progress bar; otherwise the channel group
                if (nowTitle != null) Text(raw = true, text = nowTitle, color = if (f) Color.White else Muted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                else Text(raw = true, text = item.group, color = if (f) Color.White else Muted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                // T-113: hairline without track
                if (progress != null) KeyProgress(progress, f, Modifier.padding(top = 6.dp))
            }
        }
    }
}
