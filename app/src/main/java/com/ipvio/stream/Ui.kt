package com.ipvio.stream

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.State
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

// Colors come from the design state (Look.kt): when the theme is switched the whole app changes immediately.
val Bg: Color get() = Look.bg
val Surf: Color get() = Look.surf
val Surf2: Color get() = Look.surf2
val Accent1: Color get() = Look.accent1
val Accent2: Color get() = Look.accent2
/**
 * T-215: colour of accent marks on the page background or a dark surface (icons, progress lines, stripes, selected borders and
 * their faint tints). Colour 1 where it reaches 3:1 against the background, otherwise colour 2. Fills behind text stay [Accent1].
 */
val AccentMark: Color get() = Look.accentMark
/** Text color on Accent1 surfaces (dark for very light colors such as IPVIO green). */
val OnAccent: Color get() = Look.onAccent
/** Metadata gray (round 17 lighter: contrast ≥ 6:1 on all surfaces, readable even on glass over images). */
val Muted = Color(0xFFA0A6B8)

/**
 * Color tokens (round 17). Neutral text levels apply in every design; surfaces derive from the chosen design (Look).
 * Contrast on IPVIO Navy #0B0F19 (WCAG): TextHi 17:1, TextMid 12:1, TextLow/Muted 7.9:1; on the lightest surface always ≥ 5.9:1.
 * Focus: buttons white with dark text, cards white frame (T-113: no shadow).
 */
object Tok {
    val TextHi = Color(0xFFF4F6FB)
    val TextMid = Color(0xFFD3D7E2)
    val TextLow = Color(0xFFA0A6B8)
    /** Card/row at rest, marked row */
    val Card: Color get() = lerp(Look.surf, Color.White, 0.03f)
    val CardFocus: Color get() = lerp(Look.surf2, Color.White, 0.08f)
    /** Glass over images (bars, pills), strong for cards with a lot of text */
    val Glass: Color get() = Look.bg.copy(alpha = 0.8f)
    val GlassStrong: Color get() = Look.bg.copy(alpha = 0.94f)
    val Line = Color(0x26FFFFFF)
    /** Shadow for raised (selected) cards */
    val Lift = Color(0xE6000000)
}

/**
 * Design system: central measures and colors. New UIs use only these values. The rules are in docs/DESIGN.md.
 *
 * Focus (remote control), the same everywhere (T-113):
 *  - Buttons, pills, tabs, popup rows: white surface, dark text ([ButtonColors]).
 *  - Cards and posters: white frame [PictureFocusBorder], no shadow ([focusGlow] draws nothing any more).
 *  - Input fields: white ring with a small gap around the field.
 *  - Scale at most [ThemeMath.FOCUS_SCALE_MAX], [ThemeMath.FOCUS_MS] ms, no overshoot.
 *  - List and settings rows: still a lighter surface ([RowFocus]); moved to white in a later step.
 */
object DS {
    // Spacing (dp)
    val SpaceXs = 4.dp
    /** Side margin of the content (TV-safe area). */
    val PageX = 48.dp
    /** Top/bottom margin: at least 27 dp (Android TV guideline against overscan). */
    val PageY = 28.dp
    /** Width of the sidebar (always with texts as in the design: 230 of 1658 design pixels). */
    /** Space of the collapsed sidebar (round 14: icons only, expands over the content when entered). */
    val SidebarW: Dp get() = if (SidebarPrefs.labels) SidebarOpenW else SidebarCollapsedW
    /** Collapsed sidebar (icons only). */
    val SidebarCollapsedW: Dp get() = dpx(92)
    /** Width of the expanded sidebar: fits the longest entry (issue #283, see [SidebarPrefs.openW]). */
    val SidebarOpenW: Dp get() = SidebarPrefs.openW

    // Corners
    val RadiusXs = 8.dp
    val RadiusS = 12.dp
    val RadiusM = 16.dp
    val RadiusL = 20.dp
    val RadiusXl = 24.dp
    /** T-113 radius scale (docs/DESIGN.md 2.3): posters, live tiles, popups, notices. */
    val RadiusCard = 6.dp
    /** T-321b: corner of the Sports Hub tab bar, sport chips and bar buttons (draft: 6 px on a 1280 px screen = 4.5 dp). Hub only. */
    val RadiusHub = 4.5.dp
    /** T-113: input fields, sidebar items. */
    val RadiusField = 12.dp
    /** T-113: dialogs, toggle and select rows. */
    val RadiusPanel = 22.dp
    /** T-113: badges (LIVE, 4K, rating, list). */
    val RadiusBadge = 6.dp
    /** T-140: height of a list button. */
    val ButtonHeight = 52.dp
    /** T-113: buttons, tabs, filter pills (percent of the height, i.e. fully round ends). */
    const val RadiusPillPercent = 50

    // Border
    val Border = 2.dp
    val FocusBorder = 3.dp
    /** T-113: white frame of a focused picture (poster, live tile). */
    val PictureFocusBorder = 4.dp
    /** T-113: hairline around glass buttons and badges at rest. */
    val Line = 1.dp
    /** T-113: white ring of a focused input field and the gap between field and ring. */
    val FieldRing = 2.dp
    val FieldRingGap = 3.dp
    /** T-113: progress hairline at the bottom edge of a picture (no track). */
    val ProgressHeight = 3.dp

    // Font sizes
    val TextCaption = 12.sp
    val TextSmall = 14.sp
    val TextBody = 16.sp
    val TextLead = 18.sp
    /** T-140: small text (meta, hints) at the DESIGN.md size 15 sp, and the section heading size 26 sp. */
    val TextHint = 15.sp
    val TextSection = 26.sp

    /** T-147 step 1: colours of one Home quick tile (gradient top and bottom, icon). Values as before. */
    class TileTone(val top: Color, val bottom: Color, val icon: Color)
    /** Home quick tile "Live TV". */
    val TileLive = TileTone(Color(0xFF6B3A0E), Color(0xFF2B1708), Color(0xFFF59E0B))
    /** Home quick tile "Filme". */
    val TileMovies = TileTone(Color(0xFF1E3A8A), Color(0xFF0F1B45), Color(0xFF60A5FA))
    /** Home quick tile "Serien". */
    val TileSeries = TileTone(Color(0xFF4C1D95), Color(0xFF22104A), Color(0xFFC084FC))
    /** Home quick tile "Favoriten". */
    val TileFavorites = TileTone(Color(0xFF7F1D1D), Color(0xFF3A0B0B), Color(0xFFFB7185))
    /** Home quick tile "Meine Liste" (English label in the UI: My list). */
    val TileMyList = TileTone(Color(0xFF134E4A), Color(0xFF082725), Color(0xFF2DD4BF))
    /**
     * T-212c: neutral quick tile of the styles Minimal and Modern dark: theme surface to background, icon and line in the colour
     * theme's highlight (colour 2, readable on every background, see T-215). Built from existing tokens, no new colour value.
     */
    val TileNeutral: TileTone get() = TileTone(Tok.Card, Look.bg, Look.accent2)
    /** T-212c: the tone a quick tile uses under the active style: its own hue, or [TileNeutral]. */
    fun tileTone(hue: TileTone): TileTone = if (Look.style.neutralTiles) TileNeutral else hue

    /**
     * T-140: smallest touch target on tablet and phone (48 dp). Not applied on TV, the focus ring marks the target there.
     * T-224a: this is 48 *app* dp, about 35 real dp on a phone; for real 48 dp use [touchMin] / [touchHeight] / [touchTarget].
     */
    val TouchMin = SizeClassLogic.TOUCH_MIN_DP.dp

    // Layers above the background (white with opacity)
    val Overlay1 = Color(0x14FFFFFF)
    val Overlay2 = Color(0x22FFFFFF)
    val Overlay3 = Color(0x33FFFFFF)
    val Overlay4 = Color(0x40FFFFFF)
    val Hairline = Color(0x1AFFFFFF)
    val Scrim = Color(0xAA000000)

    // Text and signal colors
    val TextSoft = Color(0xFFD7DAE5)
    val Danger = Color(0xFFFF6B6B)
    val Gold = Color(0xFFFFD166)
    /** T-125 (DESIGN.md 2.1): status colour error. Text, icons and outlines that report a failure. */
    val Error = Color(0xFFFF4D4F)
    /** T-125 (DESIGN.md 2.1): status colour warning. Warnings and hints; stars, 4K and ratings stay [Gold]. */
    val Warning = Color(0xFFFFB020)
    /** T-118: success colour (DESIGN.md 2.1), e.g. a chosen episode. */
    val Success = Color(0xFF22C55E)
    /** T-118: faint success surface (chosen row). */
    val SuccessSoft = Color(0x1F22C55E)
    /** Signal colour of the LIVE badge. */
    val LiveRed = Color(0xFFFF3B5C)
    /** Line around glass buttons at rest (white 25 %). */
    val GlassLine = Color(0x40FFFFFF)
    /** T-115: brand colour of the Rotten Tomatoes score icon. */
    val TomatoRed = Color(0xFFFA320A)
    /** T-115: faint warning surface (hidden block in the home edit mode). */
    val GoldSoft = Color(0x22FFD166)

    // Focus for buttons
    val FocusFill = Color.White
    val FocusInk = Color(0xFF0B0F19)
}

/** Surface of a row with focus (derived from the theme, fits every background). */
val RowFocus: Color get() = lerp(Look.surf, Color.White, 0.08f)

/** Colors of a button: focused white with dark ink, otherwise glass with a hairline ([line]). */
class ButtonColors(val bg: Color, val text: Color, val line: Color = Color.Transparent)

/**
 * T-113 (docs/DESIGN.md 4.1): primary and secondary buttons look the same at rest (glass plus a 1 dp line); only the
 * white focus marks the selection. Before: the primary button was tinted with the accent. [primary] stays for callers.
 */
@Suppress("UNUSED_PARAMETER")
fun buttonColors(focused: Boolean, primary: Boolean): ButtonColors =
    if (focused) ButtonColors(DS.FocusFill, DS.FocusInk, DS.FocusFill) else ButtonColors(DS.Overlay3, Color.White, DS.GlassLine)

/**
 * T-140: the device class this screen is drawn for (TV, tablet, phone), see [SizeClassLogic]. Read from the device and the
 * smallest screen width, which does not change when the device is rotated. Screens adopt it one by one (T-224a: [isTouch],
 * [touchMin], [tapOrHold]).
 */
@Composable
fun currentSizeClass(): SizeClass {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val sw = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp
    return remember(sw) { SizeClassLogic.of(MobilePrefs.isMobile(ctx), sw) }
}

/**
 * T-224a: the factor `App()` scales the density with ([ThemeMath.uiFactor]; phone in landscape 0.72). Provided by `App()`;
 * 1 outside it. Read it through [touchMin], not directly.
 */
val LocalUiFactor = androidx.compose.runtime.staticCompositionLocalOf { 1f }

/** T-224a: true on tablet and phone (taps are the main input), false on TV. */
@Composable
fun isTouch(): Boolean = SizeClassLogic.isTouch(currentSizeClass())

/**
 * T-224a: smallest touch target that is 48 *real* dp on screen, in the app dp the UI is laid out in
 * ([SizeClassLogic.touchMinAppDp]). 0.dp on TV, so a TV layout never changes.
 */
@Composable
fun touchMin(): Dp = SizeClassLogic.touchMinAppDp(currentSizeClass(), LocalUiFactor.current).dp

/** T-224a: [h] on TV; on touch at least [touchMin]. For controls with a fixed height (`Modifier.height(touchHeight(dpx(42)))`). */
@Composable
fun touchHeight(h: Dp): Dp = maxOf(h, touchMin())

/**
 * T-224a: on touch the element is at least [touchMin] wide and high (`defaultMinSize`); on TV the modifier is unchanged.
 * For controls whose size comes from padding and text. Put it before the padding so the minimum covers the whole control.
 */
@Composable
fun Modifier.touchTarget(): Modifier {
    val t = touchMin()
    return if (t == 0.dp) this else this.defaultMinSize(minWidth = t, minHeight = t)
}

/** T-113: the animation of every focus change (scale, colour): [ThemeMath.FOCUS_MS] ms, ease out, no overshoot. */
fun <T> focusTween(): androidx.compose.animation.core.TweenSpec<T> =
    tween(ThemeMath.FOCUS_MS, easing = androidx.compose.animation.core.LinearOutSlowInEasing)

/**
 * Former shadow around focused cards. T-113 (docs/DESIGN.md section 3): no shadow and no glow on focus any more, the
 * white frame alone marks the card. Kept as a no-op so the callers stay unchanged.
 */
@Suppress("UNUSED_PARAMETER")
fun Modifier.focusGlow(focused: Boolean, shape: androidx.compose.ui.graphics.Shape): Modifier = this

@Composable
fun FocusButton(text: String, modifier: Modifier = Modifier, primary: Boolean = false, compact: Boolean = false, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val s by animateFloatAsState(if (f) focusScale(1.07f) else 1f, focusTween(), label = "btn")
    val shape = RoundedCornerShape(DS.RadiusPillPercent)
    val c = buttonColors(f, primary)
    Box(
        modifier
            .focusZoom { s }
            .clip(shape)
            .background(c.bg)
            .border(DS.Line, c.line, shape)
            .onFocusChanged { f = it.isFocused }
            .clickable(onClick = onClick)
            .touchTarget()   // T-224a
            .padding(horizontal = if (compact) 20.dp else 28.dp, vertical = if (compact) 9.dp else 14.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = c.text, fontSize = if (compact) 16.sp else DS.TextLead, fontWeight = FontWeight.SemiBold) }
}

/**
 * T-140: list button, the maintainer's pick "D" from the button drafts: a dark row (the same white overlay as a field), the
 * label on the left, a chevron on the right, the same height everywhere. [primary] marks the main action of a screen with the
 * accent colour at rest (text in [OnAccent]). Focus is white with dark ink for every button, primary or not, so there is one
 * focus language (critique F1, F2). Buttons are pills (maintainer decision, 7 Dec 2026). [chevron] = false puts the label on
 * the left without an arrow (for switches and small actions); [center] centres the label (buttons that stand side by side).
 */
@Composable
fun ListButton(
    text: String, modifier: Modifier = Modifier, primary: Boolean = false, chevron: Boolean = true,
    center: Boolean = false, onClick: () -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (f) focusScale(1.04f) else 1f, focusTween(), label = "listBtn")
    val shape = RoundedCornerShape(DS.RadiusPillPercent)
    val fill = if (f) DS.FocusFill else if (primary) Accent1 else DS.Overlay1
    val ink = if (f) DS.FocusInk else if (primary) OnAccent else Color.White
    androidx.compose.foundation.layout.Row(
        modifier.focusZoom { sc }
            .clip(shape).background(fill)
            .onFocusChanged { f = it.isFocused }
            .clickable(onClick = onClick)
            .heightIn(min = touchHeight(DS.ButtonHeight))   // T-224a: 48 real dp on touch
            .padding(horizontal = if (center) 12.dp else 22.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (center) androidx.compose.foundation.layout.Arrangement.Center else androidx.compose.foundation.layout.Arrangement.SpaceBetween
    ) {
        Text(text, color = ink, fontSize = DS.TextLead, fontWeight = FontWeight.SemiBold,
            modifier = if (center) Modifier else Modifier.weight(1f))
        if (chevron && !center) AppIcon(AIcon.Right, ink, size = 18.dp)
    }
}

/**
 * Text field for remote-control use: focus only highlights the field, OK (or a tap) starts editing and opens the
 * keyboard. While editing, Up/Down leave the field; Done closes the keyboard and returns to the highlighted state.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun Field(
    value: String, onChange: (String) -> Unit, hint: String,
    modifier: Modifier = Modifier, inner: Modifier = Modifier, password: Boolean = false,
    /** Digits only (number keyboard), e.g. "go to episode". */
    number: Boolean = false,
    /** "Done" on the on-screen keyboard. */
    onDone: (() -> Unit)? = null,
    /** Start in edit mode right away (keyboard opens without pressing OK first). */
    autoOpen: Boolean = false,
    /** Height of the field (default 62 dp; the search screen uses a smaller one, #101). */
    height: Dp = 62.dp,
    /** T-140: small control at the right end inside the field (e.g. the eye of a password); it has its own focus. */
    trailing: (@Composable () -> Unit)? = null,
    /** T-321f: small icon at the start inside the field (Sports Hub Teams search); the text moves right by [LEADING_SPACE]. */
    leading: (@Composable () -> Unit)? = null,
    /** T-321f: text and hint size (default 20 sp as before) and inner start padding (default 20 dp as before). */
    textSize: TextUnit = 20.sp,
    padStart: Dp = 20.dp
) {
    var f by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(autoOpen) }
    var hadFocus by remember { mutableStateOf(false) }
    var returnToBox by remember { mutableStateOf(false) }
    val boxReq = remember { FocusRequester() }
    val textReq = remember { FocusRequester() }
    val fm = LocalFocusManager.current
    val kb = LocalSoftwareKeyboardController.current
    LaunchedEffect(editing) {
        if (editing) {
            runCatching { textReq.requestFocus() }
            kb?.show()
        } else if (returnToBox) {
            returnToBox = false
            runCatching { boxReq.requestFocus() }
        }
    }
    // T-113 (docs/DESIGN.md 4.1): line only at rest; on focus a white ring with a small gap, drawn outside the field so
    // the layout does not move. Before: surface, 16 dp, frame in the highlight colour.
    val shape = RoundedCornerShape(DS.RadiusField)
    Box(
        modifier
            .fillMaxWidth().height(height)
            .fieldRing(f)
            .clip(shape).background(DS.Overlay1)
            .border(DS.Line, if (f) Color.White else DS.GlassLine, shape)
            .padding(start = padStart, end = 20.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        // Focus target while not editing; OK / tap starts editing
        Box(
            inner.fillMaxSize()
                .focusRequester(boxReq)
                .onFocusChanged { f = it.isFocused || it.hasFocus }
                .clickable { editing = true }
        )
        BasicTextField(
            value = value, onValueChange = onChange, singleLine = true, enabled = editing,
            textStyle = TextStyle(color = Color.White, fontSize = textSize),
            cursorBrush = SolidColor(Accent2),
            visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done)
                else KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                onDone?.invoke()
                kb?.hide()
                returnToBox = true
                editing = false
            }),
            modifier = Modifier.fillMaxWidth().padding(start = if (leading != null) LEADING_SPACE else 0.dp, end = if (trailing != null) 48.dp else 0.dp)
                .focusRequester(textReq)
                .onFocusChanged {
                    if (it.isFocused) { hadFocus = true; f = true }
                    else if (hadFocus) { hadFocus = false; if (editing) editing = false }
                }
                .onPreviewKeyEvent { e ->
                    val up = e.key == Key.DirectionUp
                    if (e.type == KeyEventType.KeyDown && (up || e.key == Key.DirectionDown)) {
                        kb?.hide()
                        fm.moveFocus(if (up) FocusDirection.Up else FocusDirection.Down)
                        true
                    } else false
                }
        )
        if (leading != null) Box(Modifier.align(Alignment.CenterStart)) { leading() }
        if (value.isEmpty()) Text(hint, color = Muted, fontSize = textSize, modifier = Modifier.padding(start = if (leading != null) LEADING_SPACE else 0.dp))
        if (trailing != null) Box(Modifier.align(Alignment.CenterEnd)) { trailing() }
    }
}

/** T-321f: space the optional leading icon of [Field] takes (18 dp icon + 12 dp gap). */
private val LEADING_SPACE = 30.dp

/** T-113: white ring with a gap around a focused input field, drawn outside the bounds (no layout change). */
private fun Modifier.fieldRing(focused: Boolean): Modifier = focusRing(focused, DS.RadiusField)

/** White ring with a small gap, drawn outside the element so the layout does not move (DESIGN.md 3). */
internal fun Modifier.focusRing(focused: Boolean, radius: Dp): Modifier = drawWithContent {
    drawContent()
    if (!focused) return@drawWithContent
    val w = DS.FieldRing.toPx()
    val out = DS.FieldRingGap.toPx() + w / 2f
    drawRoundRect(
        Color.White, topLeft = androidx.compose.ui.geometry.Offset(-out, -out),
        size = androidx.compose.ui.geometry.Size(size.width + 2 * out, size.height + 2 * out),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius.toPx() + out),
        style = Stroke(w)
    )
}

/**
 * T-310: position 0..1 of an endless loop. [LoopAnimLogic.mode] decides: nothing with "Motion: off", steps on a device with
 * little memory, the continuous infinite transition otherwise. Read the value only in a draw or layer lambda.
 */
@Composable
fun rememberLoopPhase(
    periodMs: Int, reverse: Boolean = false, stepMs: Long = LoopAnimLogic.STEP_MS, easing: androidx.compose.animation.core.Easing = LinearEasing
): State<Float> {
    val mode = LoopAnimLogic.mode(Look.motion, DevicePerf.profile.smallImages)
    androidx.compose.runtime.DisposableEffect(mode) {
        if (mode != LoopAnimLogic.Mode.OFF) LoopAnimCount.active.incrementAndGet()
        onDispose { if (mode != LoopAnimLogic.Mode.OFF) LoopAnimCount.active.decrementAndGet() }
    }
    return when (mode) {
        LoopAnimLogic.Mode.SMOOTH -> {
            val t = rememberInfiniteTransition(label = "loop")
            t.animateFloat(
                0f, 1f,
                infiniteRepeatable(tween(periodMs, easing = easing), if (reverse) androidx.compose.animation.core.RepeatMode.Reverse else androidx.compose.animation.core.RepeatMode.Restart),
                label = "loopP"
            )
        }
        LoopAnimLogic.Mode.STEPPED -> {
            val s = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
            LaunchedEffect(periodMs, reverse, stepMs) {
                val start = android.os.SystemClock.elapsedRealtime()
                while (true) {
                    s.floatValue = LoopAnimLogic.phase(android.os.SystemClock.elapsedRealtime() - start, periodMs, stepMs, reverse)
                    kotlinx.coroutines.delay(stepMs)
                }
            }
            s
        }
        LoopAnimLogic.Mode.OFF -> remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }
}

/** Plain loading circle (replaces the one from material3). Still with "Motion: off", in steps on a weak device (T-310). */
@Composable
fun Spinner(color: Color, modifier: Modifier = Modifier) {
    val p = rememberLoopPhase(1100)
    Canvas(modifier.graphicsLayer { rotationZ = p.value * 360f }) {
        val w = size.minDimension * 0.09f
        val tl = androidx.compose.ui.geometry.Offset(w / 2, w / 2)
        val sz = androidx.compose.ui.geometry.Size(size.width - w, size.height - w)
        drawArc(color.copy(alpha = 0.18f), 0f, 360f, false, tl, sz, style = Stroke(w))
        drawArc(color, -90f, 100f, false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
    }
}

/**
 * Alpha of a loading placeholder as a state (T-310). Read it in a draw lambda so the pulse does not recompose anything.
 * Share one state between placeholders that are drawn together.
 */
@Composable
fun rememberShimmerAlpha(): State<Float> {
    val mode = LoopAnimLogic.mode(Look.motion, DevicePerf.profile.smallImages)
    val p = rememberLoopPhase(900, reverse = true, easing = androidx.compose.animation.core.FastOutSlowInEasing)
    return remember(mode) { androidx.compose.runtime.derivedStateOf { LoopAnimLogic.shimmerAlpha(mode, p.value) } }
}

/**
 * T-310: alpha for one of many placeholders in a lazy list (cards of database pages not read yet). Pulses only on a strong device;
 * with "Motion: off" or on a weak device it stands still, so dozens of cards do not each run their own loop.
 */
@Composable
fun rememberItemShimmerAlpha(): State<Float> =
    if (LoopAnimLogic.mode(Look.motion, DevicePerf.profile.smallImages) == LoopAnimLogic.Mode.SMOOTH) rememberShimmerAlpha()
    else remember { androidx.compose.runtime.mutableFloatStateOf(LoopAnimLogic.shimmerAlpha(LoopAnimLogic.Mode.OFF, 0f)) }

/** Placeholder color that pulses gently (loading skeleton instead of a spinner). Calm with "Motion: off". */
@Composable
fun shimmerColor(): Color {
    val a by rememberShimmerAlpha()
    return Color.White.copy(alpha = a)
}

/** Gray placeholder in the shape of the later content. */
@Composable
fun SkeletonBox(modifier: Modifier, color: Color = shimmerColor(), shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(DS.RadiusXs)) {
    Box(modifier.clip(shape).background(color))
}

/** T-310: placeholder that reads the shared [alpha] only while drawing (no recomposition per frame, one animation for many boxes). */
@Composable
fun SkeletonBox(modifier: Modifier, alpha: State<Float>, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(DS.RadiusXs)) {
    Box(modifier.clip(shape).drawBehind { drawRect(Color.White, alpha = alpha.value) })
}

/**
 * Message under the buttons of a settings page (issue 11). The settings page only scrolls to the focused button, so a text
 * below it stayed outside the screen on TV ("nothing happens"): every new message scrolls itself into view.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StatusLine(text: String?, color: Color = Accent2, fontSize: TextUnit = 16.sp, modifier: Modifier = Modifier) {
    if (text.isNullOrBlank()) return
    val req = remember { BringIntoViewRequester() }
    LaunchedEffect(text) { runCatching { req.bringIntoView() } }
    Text(text, color = color, fontSize = fontSize, fontWeight = FontWeight.SemiBold, modifier = modifier.bringIntoViewRequester(req))
}
