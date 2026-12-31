package com.ipvio.stream

import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Spacer
import kotlin.math.roundToInt
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.layout.onPlaced
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.Indication
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The player button of the live and the film bar (T-420, T-450): a round black key with a fine edge, the name below while it
 * has the focus (on touch always). [main] is the accent key, [on] marks a thing that is switched on.
 * H11 (T-500): only the key with the cursor is filled (T-653: no ring around it); on a remote the [main] key steps back to a
 * dark key with accent icon and edge while the cursor is anywhere else, the timeline too ([KeyGroupLogic.playerStepsBack]).
 * T-471: a [compact] key (film bar) is drawn smaller; its content is scaled with it and on touch the target stays at least
 * 48 real dp.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PDiscButton(
    modifier: Modifier = Modifier,
    size: Dp = PT.BtnSize,
    enabled: Boolean = true,
    label: String = "",
    caption: String? = null,
    main: Boolean = false,
    on: Boolean = false,
    compact: Boolean = false,
    onLabel: (String) -> Unit = {},
    onClick: () -> Unit,
    content: @Composable (Color) -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val hot = f || pressed
    val sc by animateFloatAsState(if (f) focusScale(1.06f) else 1f, focusTween(), label = "pbtn")
    val touch = isTouch()
    // A compact key (T-471) shows less than 48 real dp on touch, only its target keeps that size
    val h = if (compact) { if (touch) maxOf(size, touchMin() * (size.value / PT.BtnSize.value)) else size }
        else if (touch && main) touchMin() + 12.dp else touchHeight(size)   // T-224h (V17): at least 48 real dp on touch
    val hit = if (compact) maxOf(h, touchMin()) else h
    val radius = h / 2
    val shape = RoundedCornerShape(radius)
    val back = KeyGroupLogic.playerStepsBack(main, hot && enabled, touch, keyStepsBack(hot && enabled, main))
    val c = if (main) keyButtonColors(hot && enabled, true, back) else discColors(hot && enabled, on)
    val spoken = Lang.tr(label)
    Box {
        FocusInkScope(hot && enabled) {
            val base = modifier
                .focusProperties { canFocus = enabled }
                // T-231 (focus audit B5): zoom drawn inside the focus node, so the focus search sees the real size (see FocusZoom.kt)
                .focusZoom { sc }
            val look = Modifier
                // T-653: the filled key alone shows the cursor; the ring stays only with "Outline only", where it is the whole focus look
                .keyRing(f && FocusLogic.ring(Look.focusStyle), radius)
                .size(h)
                .keyClip(shape) { f }
                .background(if (enabled) c.bg else Bg.copy(alpha = 0.6f))
                .border(DS.Line, if (main && !back) Color.Transparent else c.line, shape)
            fun Modifier.press(indication: Indication?) = this
                .onFocusChanged { f = it.isFocused; if (it.isFocused) onLabel("") }   // the line of the bar is free for the name of this key
                .semantics { contentDescription = spoken }
                .clickable(press, indication, enabled = enabled, role = Role.Button, onClick = onClick)
            val ink = if (!enabled) Tok.TextLow.copy(alpha = 0.6f) else if (on && !hot) Accent2 else c.text
            val inside: @Composable () -> Unit = {
                if (compact) Box(Modifier.scale(PlayerBarLogic.contentScale(h.value, (if (main) PT.BtnPrimary else PT.BtnSize).value))) { content(ink) }
                else content(ink)
            }
            // The target is larger than the drawn key only for compact keys on touch: then the press shows in the key colour alone
            if (hit > h) Box(base.size(hit).press(null), contentAlignment = Alignment.Center) { Box(look, contentAlignment = Alignment.Center) { inside() } }
            else Box(base.then(look).press(LocalIndication.current), contentAlignment = Alignment.Center) { inside() }
        }
        if (touch) { if (caption != null) KeyCaption(caption, hit) }
        else if (f && label.isNotEmpty()) KeyName(label, hit)
    }
}

/** T-716: the icon of a button of the Live TV player ([PlayerButtonsLogic]), the same in the player and where the buttons are arranged. [on] = recording, favorite. */
@Composable
internal fun PlayerButtonIcon(id: String, ink: Color, on: Boolean = false) = when (id) {
    PlayerButtonsLogic.BACKLIVE -> PlayerIcon(PIcon.Play, ink)
    PlayerButtonsLogic.REC -> Box(Modifier.size(20.dp).clip(CircleShape).background(if (on) DS.Error else ink))
    PlayerButtonsLogic.FROMSTART -> AppIcon(AIcon.Catchup, ink, size = 26.dp)
    PlayerButtonsLogic.ARCHIVE -> AppIcon(AIcon.History, ink, size = 26.dp)
    PlayerButtonsLogic.FAV -> PlayerIcon(if (on) PIcon.StarOn else PIcon.StarOff, ink)
    PlayerButtonsLogic.TRACKS -> PlayerIcon(PIcon.AudioSubs, ink)
    PlayerButtonsLogic.QUALITY -> AppIcon(AIcon.Sliders, ink, size = 26.dp)
    PlayerButtonsLogic.SCORE -> AppIcon(AIcon.Live, ink, size = 26.dp)
    PlayerButtonsLogic.ASPECT -> PlayerIcon(PIcon.Aspect, ink)
    PlayerButtonsLogic.SECOND -> AppIcon(AIcon.Layers, ink, size = 26.dp)
    else -> PlayerIcon(PIcon.External, ink)
}

/**
 * T-716: the row of buttons of the Live TV player, on the chosen side (T-714). Buttons wider than the screen scroll.
 * Full width and the free line below are part of the scrolled row: the names of the keys are not cut off (the inner margin at
 * both ends is room for the focus frame and, on touch, for a name wider than its key).
 */
@Composable
internal fun LiveKeyRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val touch = isTouch()
    val keyPad = if (touch) PT.CaptionExtra / 2 else 6.dp
    Row(
        Modifier.fillMaxWidth().offset(x = keyPad * PlayerButtonsLogic.shift(PlayerButtonPrefs.align)).horizontalScroll(rememberScrollState()).then(modifier)
            .padding(start = keyPad, end = keyPad, bottom = if (touch) PT.CaptionLine else PT.LabelLine),
        // T-504: with "Very large" the names below the keys need more room between them
        horizontalArrangement = Arrangement.spacedBy(
            if (!touch) PT.BtnGap else if (LocalDensity.current.fontScale > 1.2f) PT.BtnGapTouch + 8.dp else PT.BtnGapTouch,
            when (PlayerButtonPrefs.align) { PlayerButtonsLogic.CENTER -> Alignment.CenterHorizontally; PlayerButtonsLogic.END -> Alignment.End; else -> Alignment.Start }
        ), verticalAlignment = Alignment.CenterVertically
    ) { content() }
}

/**
 * T-471: the keys of the film bar. [transport] stands exactly in the middle of the width, [side] at its end in the same line
 * (mirrored in right-to-left languages). Where [side] does not fit beside the middle group (narrow phones), it gets its own
 * line below, still at the end.
 */
@Composable
fun PFilmKeys(modifier: Modifier, gap: Dp, sideGap: Dp, transport: @Composable () -> Unit, side: @Composable () -> Unit) {
    Layout(
        contents = listOf<@Composable () -> Unit>(
            { Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) { transport() } },
            { Row(horizontalArrangement = Arrangement.spacedBy(sideGap), verticalAlignment = Alignment.CenterVertically) { side() } }
        ),
        modifier = modifier
    ) { (mains, sides), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val m = mains.first().measure(loose)
        val r = sides.first().measure(loose)
        val width = constraints.maxWidth
        val oneLine = PlayerBarLogic.sideFits(width, m.width, r.width, PT.FilmGroupGap.roundToPx())
        val height = if (oneLine) maxOf(m.height, r.height) else m.height + PT.FilmBtnGap.roundToPx() + r.height
        layout(width, height) {
            // Same line: both groups centred on the middle of the keys (names on touch hang below and do not shift them)
            m.placeRelative((width - m.width) / 2, if (oneLine) (height - m.height) / 2 else 0)
            r.placeRelative(width - r.width, if (oneLine) (height - r.height) / 2 else height - r.height)
        }
    }
}

/**
 * T-495 (H6): the key hints of the player, a fixed quiet plate in the bottom start corner (mirrored in right-to-left
 * languages). [stacked] (films): one line per part, never wider than the room left of the centred transport keys.
 */
@Composable
fun PKeyHints(text: String, stacked: Boolean, modifier: Modifier = Modifier) {
    if (text.isBlank()) return
    val shown = Lang.tr(text)
    Column(
        modifier.padding(bottom = PT.HintBottom)
            .layout { m, c ->
                val margin = PT.MarginX.roundToPx()
                val max = if (!stacked) c.maxWidth - 2 * margin
                    else PlayerBarLogic.hintWidth(c.maxWidth, PT.FilmTransport.roundToPx(), margin, PT.FilmBtnGap.roundToPx() * 2)
                val p = m.measure(Constraints(maxWidth = (max + margin).coerceAtLeast(0)))
                layout(p.width, p.height) { p.placeRelative(0, 0) }
            }
            .padding(start = PT.MarginX).playerSurface(DS.RadiusKey).padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        for (line in if (stacked) PlayerBarLogic.hintLines(shown) else listOf(shown))
            Text(line, color = PT.T2, fontSize = DS.TextSmall, maxLines = 2, overflow = TextOverflow.Ellipsis, raw = true)
    }
}

/** T-420: colours of a round key: black with a fine edge at rest, the chosen focus look with the cursor. */
private fun discColors(focused: Boolean, on: Boolean): ButtonColors = ButtonColors(
    focusFill(focused, DS.KeyBlack),
    if (focused && FocusLogic.darkInk(Look.focusStyle)) DS.FocusInk else Color.White,
    when {
        focused -> if (Look.focusStyle == FocusLogic.ACCENT) Accent2 else Color.Transparent
        on -> AccentMark
        else -> DS.KeyBlackLine
    }
)

/** Name of the focused key: hangs below it without taking room and never runs past the edge of the screen. */
@Composable
private fun BoxScope.KeyName(label: String, h: Dp) = Text(
    label, color = Tok.TextHi, fontSize = DS.TextBody, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
    modifier = Modifier.align(Alignment.TopStart).clearAndSetSemantics { }.layout { m, _ ->
        val p = m.measure(Constraints(maxWidth = 640.dp.roundToPx()))
        layout(0, 0) {
            val at = coordinates
            val rel = if (at == null) (h.roundToPx() - p.width) / 2f else {
                // Zero size: in a mirrored layout this node sits at the right end of the key
                val key = at.positionInRoot().x - if (layoutDirection == LayoutDirection.Rtl) h.toPx() else 0f
                PlayerBarLogic.labelX(key, h.roundToPx(), p.width, at.findRootCoordinates().size.width, PT.MarginX.roundToPx()) - at.positionInRoot().x
            }
            p.place(rel.roundToInt(), (h + 5.dp).roundToPx())
        }
    }
)

/** Short name below a key on touch: always there, at most two lines, centred. */
@Composable
private fun BoxScope.KeyCaption(text: String, h: Dp) {
    // T-504: with "Very large" a long word gets the width it needs, so it does not break in the middle
    val roomy = LocalDensity.current.fontScale > 1.2f
    Text(
    text, color = Tok.TextHi, fontSize = DS.TextSmall, lineHeight = 16.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
    modifier = Modifier.align(Alignment.TopStart).clearAndSetSemantics { }.layout { m, _ ->
        val usual = (h + PT.CaptionExtra).roundToPx()
        val p = m.measure(Constraints.fixedWidth(if (roomy) maxOf(usual, m.minIntrinsicWidth(Constraints.Infinity)) else usual))
        layout(0, 0) { p.placeRelative((h.roundToPx() - p.width) / 2, (h + 4.dp).roundToPx()) }
    }
    )
}

/** Small mark in the bar, e.g. "HEVC", "Staffel 2"; [filled] = the light label for the best quality. */
@Composable
fun PChip(text: String, modifier: Modifier = Modifier, filled: Boolean = false, icon: AIcon? = null, raw: Boolean = false) {
    Box(
        modifier.height(26.dp).clip(RoundedCornerShape(DS.RadiusSign)).background(if (filled) DS.SignFill else Surf2).padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        FocusInkScope(false) { IconLabel(icon, text, if (filled) DS.SignInk else Color.White, DS.TextSmall, FontWeight.Bold, iconSize = 15.dp, raw = raw) }
    }
}

/** LIVE: red at the live picture; behind it a quiet key colour with the distance. */
@Composable
fun PLiveChip(modifier: Modifier = Modifier, behindSec: Long = 0L) {
    val behind = behindSec >= 3
    FocusInkScope(false) {
        Box(
            modifier.height(26.dp).clip(RoundedCornerShape(DS.RadiusSign)).background(if (behind) Surf2 else PT.Live).padding(horizontal = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (behind) "LIVE  −" + (behindSec / 60) + ":" + (behindSec % 60).toString().padStart(2, '0') else "LIVE",
                color = Color.White, fontSize = DS.TextSmall, fontWeight = FontWeight.Bold, style = TNUM, maxLines = 1
            )
        }
    }
}

/** "REC" while this channel is recorded: a dot and the word on the solid mark. */
@Composable
fun PRecChip() = Row(
    Modifier.height(26.dp).clip(RoundedCornerShape(DS.RadiusSign)).background(Surf2).padding(horizontal = 9.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
    AppIcon(AIcon.Dot, DS.Error, size = 20.dp)
    Text("REC", raw = true, color = Color.White, fontSize = DS.TextSmall, fontWeight = FontWeight.Bold)
}

/** Skip button (intro, recap, credits → next episode): one solid key over the picture. "OK" at its end says that OK presses it. */
@Composable
fun PSkipPill(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val sc by animateFloatAsState(if (f) focusScale(1.05f) else 1f, focusTween(), label = "skip")
    val shape = RoundedCornerShape(DS.RadiusKey)
    val c = keyButtonColors(f || pressed, primary = false)
    val ok = (f || text.endsWith("(OK)")) && !isTouch()
    FocusInkScope(f || pressed) {
        Row(
            modifier
                // T-231 (focus audit B5): zoom drawn inside the focus node, so the focus search sees the real size (see FocusZoom.kt)
                .focusZoom { sc }
                .height(touchHeight(46.dp)).keyClip(shape) { f }   // T-224h (V17)
                .background(c.bg).keyEdge().focusOutline(f || pressed, shape)
                .border(DS.Line, if (f || pressed) c.line else PT.PanelBorder, shape)
                .onFocusChanged { f = it.isFocused }
                .clickable(press, LocalIndication.current, role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PlayerIcon(PIcon.NextEp, c.text, size = 18.dp)
            Text(Lang.tr(text.removeSuffix("(OK)").trimEnd()), raw = true, color = c.text, fontSize = DS.TextBody, fontWeight = FontWeight.SemiBold, style = TNUM, maxLines = 1)
            if (ok) KeySign("OK")
        }
    }
}

/**
 * Draws the timeline. All values arrive as lambdas and are read only when DRAWING –
 * so on every position tick it only has to draw, not recompose.
 */
@Composable
fun PSeekTrack(
    modifier: Modifier,
    pos: () -> Long, dur: () -> Long, buffered: () -> Long, segs: () -> List<Seg>,
    focused: Boolean
) {
    val fp by animateFloatAsState(if (focused) 1f else 0f, focusTween(), label = "seekfocus")
    Canvas(modifier) {
        val d = dur().coerceAtLeast(1L).toFloat()
        val w = size.width
        val cy = size.height / 2f
        // A7: the track is 6 dp at rest and on focus (it used to grow to 10 dp); the handle still grows
        val th = 6f.dp.toPx()
        val top = cy - th / 2f
        val rad = CornerRadius(th / 2f)
        drawRoundRect(PT.Track, Offset(0f, top), Size(w, th), rad)
        val bw = (buffered().toFloat() / d).coerceIn(0f, 1f) * w
        if (bw > 0f) drawRoundRect(PT.Buffered, Offset(0f, top), Size(bw, th), rad)
        val frac = (pos().toFloat() / d).coerceIn(0f, 1f)
        val pw = frac * w
        if (pw > 0f) drawRoundRect(Accent1, Offset(0f, top), Size(pw, th), rad)
        for (s in segs()) {
            val x1 = (s.start.toFloat() / d).coerceIn(0f, 1f) * w
            val x2 = (s.end.toFloat() / d).coerceIn(0f, 1f) * w
            if (x2 - x1 > 1f) drawRoundRect(Accent2.copy(alpha = 0.85f), Offset(x1, top), Size(x2 - x1, th), rad)
        }
        val tr = 7f.dp.toPx() + 4f.dp.toPx() * fp
        val cx = pw.coerceIn(tr, (w - tr).coerceAtLeast(tr))
        if (fp > 0.01f) drawCircle(Accent2, radius = tr, center = Offset(cx, cy), alpha = fp)
        drawCircle(Color.White, radius = tr - 3f.dp.toPx() * fp, center = Offset(cx, cy))
    }
}

/** Time bubble above the slider (follows the position). */
@Composable
private fun PTimeBubble(pos: () -> Long, dur: () -> Long) {
    Box(
        Modifier
            .layout { m, c ->
                val p = m.measure(c.copy(minWidth = 0, minHeight = 0))
                val barW = c.maxWidth
                val d = dur().coerceAtLeast(1L)
                val cx = pos().toFloat() / d * barW
                val x = (cx - p.width / 2f).toInt().coerceIn(0, (barW - p.width).coerceAtLeast(0))
                layout(p.width, p.height) { p.place(x, -(p.height + 6.dp.roundToPx())) }
            }
            .playerSurface(DS.RadiusBadge)
            .height(30.dp).padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(fmtTime(pos()), raw = true, color = Color.White, fontSize = DS.TextBody, fontWeight = FontWeight.Bold, style = TNUM, maxLines = 1)
    }
}

/** Focusable timeline: Left/Right jump, holding jumps further, Down goes to the buttons. */
@Composable
fun PSeekBar(
    modifier: Modifier,
    pos: () -> Long, dur: () -> Long, buffered: () -> Long, segs: () -> List<Seg>,
    scrubbing: () -> Boolean,
    onFocus: (Boolean) -> Unit,
    onDown: () -> Unit, onSeekKey: (Int) -> Unit, onRepeat: (Int) -> Unit,
    onTouchSeek: (x: Float, width: Int) -> Unit = { _, _ -> }
) {
    var f by remember { mutableStateOf(false) }
    val active = f || scrubbing()
    Box(
        modifier.height(touchHeight(32.dp))   // T-224h (V17)
            // Phones and tablets (#25): tapping or dragging on the timeline jumps to that position
            .pointerInput(Unit) { detectTapGestures { o -> onTouchSeek(o.x, size.width) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { ch, _ -> onTouchSeek(ch.position.x, size.width) } }
            .onFocusChanged { f = it.isFocused; onFocus(it.isFocused) }
            .onKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) false
                else when (e.key) {
                    Key.DirectionLeft -> { if (e.nativeKeyEvent.repeatCount > 0) onRepeat(-1) else onSeekKey(-1); true }
                    Key.DirectionRight -> { if (e.nativeKeyEvent.repeatCount > 0) onRepeat(1) else onSeekKey(1); true }
                    Key.DirectionDown -> { onDown(); true }
                    else -> false
                }
            }
            .focusable()
    ) {
        PSeekTrack(Modifier.fillMaxSize(), pos, dur, buffered, segs, active)
        if (active) PTimeBubble(pos, dur)
    }
}

/** Non-focusable timeline for the seeking moment when the control bar is hidden. */
@Composable
fun PMiniSeek(
    pos: () -> Long, dur: () -> Long, buffered: () -> Long, segs: () -> List<Seg>,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Box(Modifier.fillMaxWidth().height(32.dp)) {
            PSeekTrack(Modifier.fillMaxSize(), pos, dur, buffered, segs, true)
            PTimeBubble(pos, dur)
        }
        PTimeRow(pos, dur)
    }
}

/** Row under the timeline: elapsed time on the left, remaining time on the right, [end] (the clock time it ends) before it. */
@Composable
fun PTimeRow(pos: () -> Long, dur: () -> Long, end: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().height(22.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Text(fmtTime(pos()), raw = true, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, style = TNUM, maxLines = 1)
        Spacer(Modifier.weight(1f))
        end?.invoke()
        Text("−" + fmtTime((dur() - pos()).coerceAtLeast(0L)), raw = true, color = PT.T2, fontSize = 16.sp, style = TNUM, maxLines = 1)
    }
}

/** Text on the picture in the chosen style (size, opacity and background box of its own settings group). */
@Composable
private fun OverlayText(text: String, size: Int, opacity: Int, bg: Boolean, bgOpacity: Int, modifier: Modifier = Modifier) {
    val sp = when (size) { 0 -> 16f; 2 -> 30f; else -> 22f }
    Text(
        text, color = Color.White.copy(alpha = opacity / 100f), fontSize = sp.sp, fontWeight = FontWeight.SemiBold, style = TNUM, maxLines = 1,
        modifier = modifier
            .then(if (bg) Modifier.background(Color.Black.copy(alpha = bgOpacity / 100f), RoundedCornerShape(DS.RadiusKey)) else Modifier)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

/** The clock itself (size and opacity from the settings). */
@Composable
private fun ClockText(modifier: Modifier = Modifier) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); kotlinx.coroutines.delay(10_000) } }
    OverlayText(
        hhmm(now / 1000), AppSettings.clockSize, AppSettings.clockOpacity, AppSettings.clockBg, AppSettings.clockBgOpacity, modifier
    )
}

/** Corner of the picture as an alignment: 0 top right, 1 top left, 2 bottom right, 3 bottom left. */
private fun cornerAlign(corner: Int): Alignment = when (corner) { 0 -> Alignment.TopEnd; 1 -> Alignment.TopStart; 2 -> Alignment.BottomEnd; else -> Alignment.BottomStart }

/** Clock and end time on the picture (T-208). Each shows only when its own switch is on; the controls must be hidden. */
@Composable
fun BoxScope.POverlays(pos: () -> Long, dur: () -> Long, speed: () -> Float) {
    val clockOn = AppSettings.clockOn
    val endOn = AppSettings.endOverlayOn
    if (ClockLayoutLogic.stacked(clockOn, AppSettings.clockPos, endOn, AppSettings.endOverlayPos)) {
        // Same corner: one column, clock first
        Column(
            Modifier.align(cornerAlign(AppSettings.clockPos)).padding(12.dp),
            horizontalAlignment = if (ClockLayoutLogic.rightSide(AppSettings.clockPos)) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ClockText()
            EndTimeText(pos, dur, speed)
        }
        return
    }
    if (clockOn) ClockText(Modifier.align(cornerAlign(AppSettings.clockPos)).padding(12.dp))
    if (endOn) EndTimeText(pos, dur, speed, Modifier.align(cornerAlign(AppSettings.endOverlayPos)).padding(12.dp))
}

/** End time on the picture: "Endet um hh:mm" with the end-time settings. */
@Composable
private fun EndTimeText(pos: () -> Long, dur: () -> Long, speed: () -> Float, modifier: Modifier = Modifier) {
    val remain = (dur() - pos()).coerceAtLeast(0L)
    OverlayText(
        ClockLayoutLogic.endTimeText(AppSettings.endOverlayLabel, hhmm(endClockSec(System.currentTimeMillis(), remain, speed())), Lang.tr("Endet um {0}")),
        AppSettings.endOverlaySize, AppSettings.endOverlayOpacity, AppSettings.endOverlayBg, AppSettings.endOverlayBgOpacity, modifier
    )
}

/** Preview of the clock in the settings: only the clock in real size and opacity in front of a picture background (without corner pattern). */
@Composable
fun ClockSample(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(DS.RadiusKey)
    Box(
        modifier.width(220.dp).height(84.dp).clip(shape)
            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF3A5A8C), Color(0xFFB07A3C), Color(0xFF1E3A2F))))
            .border(1.dp, DS.Overlay3, shape),
        contentAlignment = Alignment.Center
    ) { ClockText() }
}

@Composable
fun PEndsAt(pos: () -> Long, dur: () -> Long, speed: () -> Float) {
    val remain = (dur() - pos()).coerceAtLeast(0L)
    Text(
        Lang.tr("Endet um {0}").replace("{0}", hhmm(endClockSec(System.currentTimeMillis(), remain, speed()))),
        color = PT.T2, fontSize = 16.sp, style = TNUM, maxLines = 1
    )
}

// ---------------------------------------------------------------------------------------------
// Menus (top right)
// ---------------------------------------------------------------------------------------------

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun BoxScope.PPanelFrame(
    width: Dp, title: String, hint: String,
    modifier: Modifier = Modifier,
    /** T-224h (V6): on touch the rows scroll when the panel is higher than the screen. Not for panels that hold a LazyColumn. */
    scroll: Boolean = false,
    /** T-576 (S7-10): the same on a TV. */
    scrollTv: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val touch = isTouch()
    // T-224h (V6): on touch the real screen height is converted to app dp (the density is scaled); TV: as before
    val maxH = PlayerTouchLogic.panelMaxDp(touch, LocalConfiguration.current.screenHeightDp, LocalUiFactor.current, 64, 240).dp
    Column(
        Modifier.align(Alignment.TopEnd).padding(top = PT.MarginY, end = PT.MarginY)
            .width(width).heightIn(max = maxH)
            .playerSurface()
            // W-006: the focus never leaves an open menu with the arrow keys (Down at the end used to close it).
            // "exit" is called only when the focus would leave the menu; only Back (or Left in a submenu) closes it.
            .focusProperties { exitTo { FocusRequester.Cancel } }
            .focusGroup()
            .then(modifier)
            .touchSwallow()   // T-224h (V5): a tap inside the panel does not close it
            .padding(20.dp)
    ) {
        Text(title, color = Tok.TextHi, fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp))
        Text(hint, color = PT.T2, fontSize = DS.TextHint, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp, top = 2.dp, bottom = 14.dp))
        if (touch && scroll) Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), content = content)
        else if (!touch && scrollTv) Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), content = content)
        else content()
    }
}

/**
 * Menu with standard keys: Left goes back to the parent menu ([leftBack]), Right stays in the menu.
 * The top-level menu closes only with Back (W-006); Left does nothing there.
 */
@Composable
fun BoxScope.PSimplePanel(
    width: Dp, title: String, hint: String, onClose: () -> Unit, leftBack: Boolean = false,
    /** T-224h (V6): true only for panels of plain rows; a panel that holds a LazyColumn must not (it scrolls itself). */
    scroll: Boolean = false,
    /** T-576 (S7-10): the rows scroll on a TV as well. For panels whose number of plain rows is not known. */
    scrollTv: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    PPanelFrame(
        width, title, hint,
        Modifier
            .onPreviewKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionLeft) { if (leftBack) onClose(); true } else false
            }
            // Swallow Right only after the rows: rows with an arrow open their submenu with it, otherwise the focus stays in the menu
            .onKeyEvent { e -> e.type == KeyEventType.KeyDown && e.key == Key.DirectionRight },
        scroll = scroll, scrollTv = scrollTv,
        content = content
    )
}

/**
 * A menu row. A plain entry of a list has no surface at rest, a setting with a value (or [chevron], [tinted]) is a solid row. Chosen = accent
 * colour, bold and a check mark; focus = deep accent fill, the text stays light. [switch] shows a switch in place of the word in [trailing].
 */
@Composable
fun PPanelRow(
    text: String, selected: Boolean, modifier: Modifier = Modifier,
    trailing: String? = null, chevron: Boolean = false, tinted: Boolean = false,
    trailingIcon: AIcon? = null, raw: Boolean = false, nameSize: TextUnit = 17.sp, switch: Boolean? = null, onClick: () -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val hot = f || pressed
    val shape = RoundedCornerShape(DS.RadiusKey)
    val solid = tinted || chevron || trailing != null
    FocusInkScope(hot) {
        Row(
            modifier.fillMaxWidth().height(touchHeight(PT.RowHeight)).clip(shape)
                .background(focusFill(hot, if (solid) Surf else Color.Transparent))
                    .focusOutline(hot, shape)
                .onFocusChanged { f = it.isFocused }
                .then(if (chevron || trailing != null) Modifier.onPreviewKeyEvent { e ->
                    if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionRight) { onClick(); true } else false
                } else Modifier)
                .semantics { if (switch != null) toggleableState = ToggleableState(switch) else if (!solid) this.selected = selected }
                .clickable(press, LocalIndication.current, role = if (switch != null) Role.Switch else Role.Button, onClick = onClick)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text, color = if (selected && !hot) Accent2 else Color.White, fontSize = nameSize,
                fontWeight = if (selected) FontWeight.Bold else if (solid) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), raw = raw
            )
            if (switch != null) QuickSwitchMark(switch, hot)
            else if (trailing != null) {
                Text(
                    trailing, color = if (hot) Color.White else if (PlayerMenuLogic.isActive(trailing)) Accent2 else PT.T2, fontSize = DS.TextBody, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 220.dp)
                )
            }
            if (trailingIcon != null) AppIcon(trailingIcon, if (hot) Color.White else PT.Gold, size = 18.dp)
            if (chevron) PlayerIcon(PIcon.Chevron, if (hot) Color.White else PT.T2, size = 18.dp)
            else if (selected) PlayerIcon(PIcon.Check, if (hot) Color.White else Accent2, size = 20.dp)
        }
    }
}

/** T-576 (S7-10): the row a scrolling panel opens with: scrolled to once it has its place (the cursor may arrive before that). */
@Composable
fun Modifier.shownAtStart(): Modifier {
    val row = remember { BringIntoViewRequester() }
    var placed by remember { mutableStateOf(false) }
    LaunchedEffect(placed) { if (placed) row.bringIntoView() }
    return bringIntoViewRequester(row).onPlaced { placed = true }
}

/** T-576 (S7-10): the rows of [PChoiceList] without a scrolling of their own, for a panel that scrolls as a whole. [first] = it opens with these rows. */
@Composable
fun PChoiceRows(options: List<String>, selected: Int, focus: FocusRequester, first: Boolean, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PT.RowGap)) {
        options.forEachIndexed { i, o ->
            val start = i == maxOf(selected, 0)
            PPanelRow(o, i == selected, if (!start) Modifier else if (first) Modifier.shownAtStart().focusRequester(focus) else Modifier.focusRequester(focus)) { onPick(i) }
        }
    }
}

/** Column heading in the menu (e.g. "Audio", "Subtitles"). */
@Composable
fun PColumnHeader(text: String) {
    Text(
        text, color = PT.T2, fontSize = DS.TextHint, fontWeight = FontWeight.Bold, maxLines = 1,
        modifier = Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp)
    )
}
