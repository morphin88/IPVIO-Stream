package com.ipvio.stream

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Key look (docs/DESIGN.md, section 3): solid keys with 9 dp corners. The focus has three looks ([FocusLogic], chosen in Appearance):
 * white with dark ink (default), the deep accent with light text, or only a white outline. Everything that draws a focused element
 * takes its fill from [focusFill], adds [focusOutline] and wraps its content in [FocusInkScope].
 */

/** The accent, dark enough for white text ([ThemeMath.focusFillRgb]). */
val DeepAccent: Color get() {
    val accent = Accent1.toArgb()
    return Color(deepAccent.get(accent) { ThemeMath.focusFillRgb(accent and 0xFFFFFF) or (0xFF shl 24) })
}

/** T-590: worked out once per accent (up to about 100 contrast steps), not for each element the cursor reaches. */
private val deepAccent = LastValueLogic<Int, Int>()

/** Fill of an element that is [focused]; [rest] otherwise (with "Only outline" also while focused). */
fun focusFill(focused: Boolean, rest: Color = Color.Transparent): Color =
    if (!focused) rest else Color(FocusLogic.fill(Look.focusStyle, DeepAccent.toArgb(), rest.toArgb()))

/** Ink of text and icons on a focused element where no [FocusInkScope] can do it (drawing code). */
fun focusInk(): Color = if (FocusLogic.darkInk(Look.focusStyle)) DS.FocusInk else Color.White

/** The white ring of "Only outline". Nothing for the other two looks. */
fun Modifier.focusOutline(focused: Boolean, shape: Shape): Modifier =
    if (focused && FocusLogic.ring(Look.focusStyle)) border(DS.FocusOutline, Color.White, shape) else this

/** True inside an element drawn on the white focus fill: text and icons turn dark ([onFocusInk]). */
val LocalFocusInk = compositionLocalOf { false }

/** [color] as it has to be drawn here: dark enough on the white focus fill, unchanged everywhere else. */
@Composable
fun onFocusInk(color: Color): Color =
    if (!LocalFocusInk.current || color == Color.Unspecified) color else remember(color) { Color(FocusLogic.onWhite(color.toArgb())) }

/** Content of an element that is [focused]. Surfaces inside it with a fill of their own (a label, a logo plate) use `FocusInkScope(false)`. */
@Composable
fun FocusInkScope(focused: Boolean, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalFocusInk provides (focused && FocusLogic.darkInk(Look.focusStyle)), content = content)

/** Colours of a focused control. */
fun focusColors(): ButtonColors = when (Look.focusStyle) {
    FocusLogic.ACCENT -> ButtonColors(DeepAccent, Color.White, Accent2)
    FocusLogic.OUTLINE -> ButtonColors(Surf2, Color.White, Color.White)
    else -> ButtonColors(Color.White, DS.FocusInk)
}

/** Darker lower edge that makes a filled surface look like a key. Put it after the background. Flat on a weak device. */
fun Modifier.keyEdge(): Modifier = if (DevicePerf.reduceVisuals || Look.style.flat) this else drawBehind {
    val h = DS.KeyEdge.toPx()
    drawRect(DS.KeyShade, Offset(0f, size.height - h), Size(size.width, h))
}

/** Clip to [shape], with a shadow only while [lifted] (never with motion off or on a weak device). */
fun Modifier.keyClip(shape: Shape, lifted: () -> Boolean): Modifier = graphicsLayer {
    shadowElevation = if (lifted() && Look.motion != 0) DS.KeyLift.toPx() else 0f
    this.shape = shape
    clip = true
}

/** A small solid key that is not a whole button component ("Show all", header tabs): opaque, so it reads on bright pictures. */
fun Modifier.solidKey(shape: Shape, focused: Boolean): Modifier = clip(shape).background(focusFill(focused, Surf2)).keyEdge().focusOutline(focused, shape)

/** Fill of a sunken field (search): darker than the page. */
val KeyWell: Color get() = lerp(Look.bg, Color.Black, 0.5f)

/** True while the cursor is on an element of the surrounding [KeyGroup]; null outside one. */
private val LocalKeyGroup = compositionLocalOf<State<Boolean>?> { null }

/**
 * T-491: buttons that stand together ([KeyGroupLogic]). Put the modifier passed to [content] on the container of the buttons. A group
 * inside a group joins the outer one, so a page can group several rows.
 */
@Composable
fun KeyGroup(content: @Composable (Modifier) -> Unit) {
    if (LocalKeyGroup.current != null) return content(Modifier)
    val cursor = remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalKeyGroup provides cursor) { content(Modifier.onFocusChanged { cursor.value = it.hasFocus }) }
}

/** This button stands in a [KeyGroup]. */
@Composable
fun keyInGroup(): Boolean = LocalKeyGroup.current != null

/** The main button gives up its filled look ([KeyGroupLogic.stepsBack]). */
@Composable
fun keyStepsBack(focused: Boolean, main: Boolean): Boolean = KeyGroupLogic.stepsBack(main, focused, LocalKeyGroup.current?.value == true)

/** White ring with a gap around the button with the cursor, thicker with "Only outline", where it is the whole focus look. */
internal fun Modifier.keyRing(show: Boolean, radius: Dp): Modifier =
    focusRing(show, radius, if (FocusLogic.ring(Look.focusStyle)) DS.FocusOutline else DS.FieldRing)

/**
 * Colours of a button in the key look. On focus the main action turns white like every button; with the other two looks it keeps the
 * accent and gets a white ring. [back] = the main button while the cursor is on another button of its group: dark surface, text and
 * fine edge in the accent.
 */
fun keyButtonColors(focused: Boolean, primary: Boolean, back: Boolean = false): ButtonColors = when {
    primary && back -> ButtonColors(Surf2, AccentMark, AccentMark)
    primary && focused && FocusLogic.darkInk(Look.focusStyle) -> ButtonColors(Color.White, DS.FocusInk)
    primary -> ButtonColors(Accent1, OnAccent, if (focused) Color.White else Color.Transparent)
    focused -> focusColors()
    else -> ButtonColors(Surf2, Color.White)
}

/** Text of a category row in the key look: no surface at rest, the chosen one in the accent colour. */
fun keyCategoryInk(focused: Boolean, selected: Boolean): Color = if (focused) Color.White else if (selected) Accent2 else Tok.TextMid

/** The other cards of the row with the cursor step back (not on a weak device). */
fun dimsRow(rowFocused: Boolean, focused: Boolean): Boolean = rowFocused && !focused && !DevicePerf.reduceVisuals

/** Fill of a tile or row that is a surface (channel tile, channel row): solid at rest, the focus look on focus. */
fun keySurface(focused: Boolean): Color = focusFill(focused, Surf)

/** Progress bar with a track; on the focus fill dark (white look) or white (accent look). */
@Composable
fun KeyProgress(frac: Float, focused: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(DS.RadiusPillPercent)
    val dark = LocalFocusInk.current || (focused && FocusLogic.darkInk(Look.focusStyle))
    val bar = if (dark) Color(FocusLogic.onWhite(Accent2.toArgb())) else if (focused && Look.focusStyle == FocusLogic.ACCENT) Color.White else Accent2
    Box(modifier.fillMaxWidth().height(DS.KeyProgress).clip(shape).background(if (dark) DS.FocusTrack else DS.KeyTrack)) {
        Box(Modifier.fillMaxWidth(frac.coerceIn(0f, 1f)).fillMaxHeight().background(bar))
    }
}

/**
 * T-399: progress of the running show as a thin line along the bottom edge of a row, over its whole width, like the bar of a
 * title card. Drawn over the content, so it costs no extra layout node; the row clips it to its round corners. With a ring
 * around the focused row the line stands inside the ring. [frac] = null draws nothing.
 */
@Composable
fun Modifier.edgeProgress(frac: Float?, focused: Boolean): Modifier {
    if (frac == null) return this
    val dark = LocalFocusInk.current || (focused && FocusLogic.darkInk(Look.focusStyle))
    val bar = if (dark) Color(FocusLogic.onWhite(Accent2.toArgb())) else if (focused && Look.focusStyle == FocusLogic.ACCENT) Color.White else Accent2
    val track = if (dark) DS.FocusTrack else DS.KeyTrack
    val ring = focused && FocusLogic.ring(Look.focusStyle)
    return drawWithContent {
        drawContent()
        val inset = if (ring) DS.FocusOutline.toPx() else 0f
        val h = DS.EdgeProgress.toPx()
        val w = size.width - 2 * inset
        val done = w * frac.coerceIn(0f, 1f)
        val y = size.height - inset - h
        drawRect(track, Offset(inset, y), Size(w, h))
        drawRect(bar, Offset(if (layoutDirection == LayoutDirection.Rtl) inset + w - done else inset, y), Size(done, h))
    }
}

/** T-396: horizontal shade that starts at the side of the text: from the left, in Arabic and Hebrew from the right. */
fun sideGradient(vararg stops: Pair<Float, Color>, rtl: Boolean = SidebarWidthLogic.isRtl(Lang.code())): Brush =
    Brush.horizontalGradient(*SidebarWidthLogic.sideStops(stops.toList(), rtl).toTypedArray())

/** Shade under a caption in a small picture: a gradient that starts at [from]; on a weak device one plain strip from [strip] down. */
fun Modifier.captionShade(from: Float, strip: Float, end: Color): Modifier =
    if (DevicePerf.reduceVisuals) drawBehind { val y = size.height * strip; drawRect(DS.Scrim, Offset(0f, y), Size(size.width, size.height - y)) }
    else background(Brush.verticalGradient(from to Color.Transparent, 1f to end))

/**
 * T-401: colour of a button by what it does (docs/DESIGN.md 3, "Button colours"). [MAIN] = the one main action (Play,
 * Resume) in the accent; [TITLE] = everything about the title itself (My list, Favorite, Trailer, Watched) in black with
 * a fine edge; [ACTION] = every other button in the theme's key colour (blue in the standard design).
 */
enum class KeyRole { MAIN, ACTION, TITLE }

/** Surface of a button of [role] at rest; [KeyRole.MAIN] keeps the accent also in focus. */
fun keyRest(role: KeyRole): Color = when (role) {
    KeyRole.MAIN -> Accent1
    KeyRole.ACTION -> Surf2
    KeyRole.TITLE -> DS.KeyBlack
}

/**
 * Button of the detail pages in the key look. [KeyRole.MAIN] shows icon and text. The others show the icon only; [label] appears
 * below while the button has the focus. The line for it is always reserved, so nothing moves. [showText] keeps the text visible
 * (for example a download percentage). Without a cursor (phone, tablet) every button keeps its text ([DetailTouchLogic.iconOnly]). [on] = a switch is on: icon and edge in the accent colour.
 */
@Composable
fun KeyButton(
    text: String, icon: AIcon, role: KeyRole, modifier: Modifier, h: Int, on: Boolean, label: String, showText: Boolean, raw: Boolean = false, onClick: () -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val pulse = rememberPulse()
    val s by animateFloatAsState(if (f) focusScale(1.06f) else 1f, focusTween(), label = "key")
    val main = role == KeyRole.MAIN
    val shape = RoundedCornerShape(DS.RadiusKey)
    val touch = isTouch()
    val wide = main || showText || !DetailTouchLogic.iconOnly(touch)
    val height = touchHeight(dpx(h))
    val white = f && FocusLogic.darkInk(Look.focusStyle)
    val inGroup = keyInGroup()
    val back = keyStepsBack(f, main)
    val ink = if (white) DS.FocusInk else if (back) AccentMark else if (main) OnAccent else Color.White
    val rest = if (back) Surf2 else keyRest(role)
    val fill = if (main && !back) (if (white) Color.White else rest) else focusFill(f, rest)
    val restLine = if (on) AccentMark else if (role == KeyRole.TITLE) DS.KeyBlackLine else null
    val spoken = Lang.tr(label)
    val rowEnd = LocalKeyRowEnd.current
    var leftPx by remember { mutableStateOf(0f) }
    Box(Modifier.padding(bottom = if (touch) 0.dp else dpx(KEY_LABEL_LINE)).onGloballyPositioned { leftPx = it.positionInWindow().x }) {
        Row(
            modifier.focusZoom { s * pulse.scale }.keyRing(KeyGroupLogic.ring(f, main, inGroup), DS.RadiusKey).height(height)
                .then(if (wide) Modifier else Modifier.width(dpx(h * 1.25f)))
                .keyClip(shape) { f }
                .background(fill)
                .keyEdge()
                .then(if (back) Modifier.border(DS.Line, AccentMark, shape) else if (main) Modifier else if (f) (if (Look.focusStyle == FocusLogic.ACCENT) Modifier.border(DS.Line, Accent2, shape) else Modifier.focusOutline(KeyGroupLogic.outline(true, false, inGroup), shape)) else if (restLine != null) Modifier.border(DS.Line, restLine, shape) else Modifier)
                .onFocusChanged { f = it.isFocused }
                .trackFocus()
                .semantics { if (!wide) contentDescription = spoken }
                .clickable(onClick = { pulse.pulse(); onClick() })
                .padding(horizontal = if (wide) maxOf(dpx(h * 0.42f), touchDp(14)) else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dpx(h * 0.22f), Alignment.CenterHorizontally)
        ) {
            AppIcon(icon, if (on && !f) Accent2 else ink, size = touchIcon(dpx(h * 0.44f)))
            if (wide) Text(text, raw = raw, color = ink, fontSize = if (touch) maxOf(typeSize(h * 0.36f), 13f / LocalUiFactor.current).sp else spx(h * 0.36f), fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        // Zero size for the layout: a long label may run past the button, the row does not move. In a [KeyRow] a label that would
        // run past the end of the row is set back, so it is not cut off
        if (f && !wide) Box(
            Modifier.layout { m, _ ->
                val p = m.measure(Constraints())
                layout(0, 0) {
                    val rtl = layoutDirection == LayoutDirection.Rtl
                    val x = if (rtl) -p.width else KeyRowLogic.labelShift(leftPx, p.width, rowEnd?.value)
                    p.place(x, dpx(h + 7).roundToPx())
                }
            }.clip(RoundedCornerShape(DS.RadiusBadge)).background(KeyWell).padding(horizontal = dpx(8), vertical = dpx(2))
        ) { Text(label, color = Tok.TextHi, fontSize = spx(16), fontWeight = FontWeight.SemiBold, maxLines = 1) }
    }
}

/** Right edge (pixels in the window) of the [KeyRow] a key stands in; null outside one. */
private val LocalKeyRowEnd = compositionLocalOf<State<Float>?> { null }

/**
 * T-402: buttons in one line that never wraps. When they do not fit (large text, phone) the line scrolls sideways; the focused
 * button is brought into view. The line is as wide as the space it gets.
 */
@Composable
fun KeyRow(modifier: Modifier, gap: Dp, content: @Composable () -> Unit) {
    val end = remember { mutableStateOf(Float.MAX_VALUE) }
    // T-651: the line follows the cursor at once; with the app's soft scrolling it trailed behind on Right and Left
    CompositionLocalProvider(LocalKeyRowEnd provides end, androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides InstantSpec) {
        KeyGroup { group ->
            Row(
                modifier.then(group).fillMaxWidth().onGloballyPositioned { end.value = it.positionInWindow().x + it.size.width }
                    .horizontalScroll(rememberScrollState())
                    // room for the zoom and the focus ring, which the scroll area would otherwise cut off
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.Top
            ) { content() }
        }
    }
}

/** Design pixels under a key that are reserved for its label. */
private const val KEY_LABEL_LINE = 30

/** A faint surface (label, pill, bar track) inside an element: on the white focus fill a dark tint, a white one would vanish there. */
@Composable
fun focusTint(rest: Color): Color = if (LocalFocusInk.current) DS.FocusTrack else rest

/**
 * The field of a channel logo. Most logos are drawn for dark ground: on the white focus fill the field turns dark and its content stays light.
 * T-682: a [colored] field (card style "Colored") keeps its colour with the cursor on it, it is dark ground itself.
 */
@Composable
fun LogoPlate(modifier: Modifier, rest: Color = Color.Transparent, colored: Brush? = null, content: @Composable BoxScope.() -> Unit) =
    Box(
        if (colored != null) modifier.background(colored) else modifier.background(if (LocalFocusInk.current) Surf2 else rest),
        contentAlignment = Alignment.Center
    ) {
        FocusInkScope(false) { content() }
    }
