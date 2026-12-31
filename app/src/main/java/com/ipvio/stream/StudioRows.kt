package com.ipvio.stream

import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** T-388: rows of the Appearance studio ([AppearanceStudio]). Title above, value below, so long values and languages fit the slim rail. */

internal const val STUDIO_KEYS_VALUE = "Links und Rechts ändern den Wert, OK öffnet die Liste."

@Composable
private fun RowScope.RailTexts(title: String, value: String?, hot: Boolean, active: Boolean = true) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(title, color = Tok.TextHi, fontSize = DS.TextBody, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (value != null) Text(value, raw = true, color = if (hot) Color.White else if (active) Accent2 else Tok.TextMid, fontSize = DS.TextHint, lineHeight = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * A value from a list. Left and Right change it at once, OK or a tap opens the list. [options] are German keys unless [raw].
 * [undo] = false: no stored setting. [active] = false: has no effect now. [trial] (T-430): the marked value of the open list is
 * shown in the preview without being stored.
 */
@Composable
internal fun StudioChoice(
    title: String, options: List<String>, selected: Int, spot: StudioLogic.Spot, lines: List<String>, active: Boolean = true, raw: Boolean = false, undo: Boolean = true,
    trial: ((StudioValues, Int) -> StudioValues)? = null, onPick: (Int) -> Unit
) {
    val st = LocalStudio.current
    val info = StudioInfo(title, spot, STUDIO_KEYS_VALUE) { lines }
    val shown = if (raw) options else options.map { Lang.tr(it) }
    var open by remember { mutableStateOf(false) }
    // While the list is open a trial changes [selected]; the list keeps the value it was opened with
    var opened by remember { mutableIntStateOf(0) }
    var marked by remember { mutableIntStateOf(0) }
    val current = if (open) opened else selected
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // The value is taken here: the cursor can pass the first row for a moment while the list opens
    val mark = marked
    if (trial != null) LaunchedEffect(open, mark) { if (open && mark != opened) StudioTrial.hold { trial(it, mark) } }
    fun pick(i: Int) { StudioTrial.end(); st.show(info); if (i != current) { if (undo) st.change(title) { onPick(i) } else onPick(i) } }
    Box {
        QuickRow(
            Modifier.studioRow(title, info).onPreviewKeyEvent { e ->
                val d = when (e.key) { Key.DirectionLeft -> -1; Key.DirectionRight -> 1; else -> return@onPreviewKeyEvent false }
                if (e.type == KeyEventType.KeyDown) pick(StudioLogic.step(current, options.size, if (rtl) -d else d))
                true
            }, minHeight = 54.dp, onClick = { st.show(info); opened = selected; marked = selected; open = true }
        ) { hot ->
            RailTexts(title, shown.getOrElse(current) { "" }, hot, active)
            if (hot && !st.touch) {
                AppIcon(AIcon.Left, if (current > 0) Color.White else Color.White.copy(alpha = 0.35f), size = 16.dp)
                AppIcon(AIcon.Right, if (current < options.lastIndex) Color.White else Color.White.copy(alpha = 0.35f), size = 16.dp)
            } else AppIcon(AIcon.Caret, if (hot) Color.White else Tok.TextMid, size = 14.dp)
        }
        if (open) OptionPopup(shown, opened, { open = false }, onMark = { marked = it }) { pick(it); open = false }
    }
}

/** A choice inside the rail that is no setting (which colour is edited). */
@Composable
internal fun StudioSlot(title: String, options: List<String>, selected: Int, lines: List<String>, onPick: (Int) -> Unit) =
    StudioChoice(title, options, selected, StudioLogic.TOP, lines, undo = false, onPick = onPick)

@Composable
internal fun StudioSwitch(title: String, on: Boolean, spot: StudioLogic.Spot, lines: List<String>, set: (Boolean) -> Unit) {
    val st = LocalStudio.current
    val info = StudioInfo(title, spot) { lines }
    QuickRow(Modifier.studioRow(title, info).semantics { toggleableState = ToggleableState(on) }, minHeight = 54.dp, role = Role.Switch, onClick = { st.show(info); st.change(title) { set(!on) } }) { hot ->
        RailTexts(title, null, hot)
        QuickSwitchMark(on, hot)
    }
}

/** Opens a list one level below. [dots] shows the current colours. */
@Composable
internal fun StudioLink(sub: StudioSub, value: String?, dots: List<Color>, spot: StudioLogic.Spot, line: String, landOn: String) {
    val st = LocalStudio.current
    val info = StudioInfo(sub.title, spot) { listOf(line) }
    QuickRow(Modifier.studioRow(sub.title, info), minHeight = 54.dp, onClick = { st.show(info); st.open(sub, landOn) }) { hot ->
        RailTexts(sub.title, value, hot)
        Dots(dots)
        AppIcon(AIcon.Right, if (hot) Color.White else Tok.TextMid, size = 16.dp)
    }
}

/** A row that does something else than change a value (for example the edge calibration). */
@Composable
internal fun StudioCommand(title: String, spot: StudioLogic.Spot, lines: List<String>, onClick: () -> Unit) {
    val st = LocalStudio.current
    val info = StudioInfo(title, spot) { lines }
    QuickRow(Modifier.studioRow(title, info), minHeight = 54.dp, onClick = { st.show(info); onClick() }) { hot ->
        RailTexts(title, null, hot)
        AppIcon(AIcon.Right, if (hot) Color.White else Tok.TextMid, size = 16.dp)
    }
}

@Composable
private fun Dots(dots: List<Color>) {
    if (dots.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        dots.forEach { Box(Modifier.size(18.dp).clip(CircleShape).background(it).border(DS.Line, DS.GlassLine, CircleShape)) }
    }
}

/**
 * One choice of a list with colours. While it has the focus the whole app is drawn in [trial] (after a short rest, nothing is
 * stored; not on a weak device, there only OK changes the colours). OK stores it and the list stays open.
 * [picture] (T-740) = a small picture in front of the name.
 */
@Composable
internal fun StudioPick(name: String, chosen: Boolean, dots: List<Color>, trial: LookPalette?, lines: List<String> = emptyList(), style: ((StudioValues) -> StudioValues)? = null, picture: Int? = null, onPick: () -> Unit) {
    val st = LocalStudio.current
    var f by remember { mutableStateOf(false) }
    val info = StudioInfo(name, StudioLogic.TOP) { lines + (if (Look.trial != null || StudioTrial.active) listOf("Nur Vorschau – OK übernimmt das Design.") else emptyList()) }
    if (trial != null) TrialWhile(f && !chosen, name, trial)
    // T-430: a style changes more than colours, so it goes through the value trial
    if (style != null) LaunchedEffect(f && !chosen, name) { if (f && !chosen) StudioTrial.hold(style) }
    QuickRow(
        Modifier.studioRow(name, info).onFocusChanged { f = it.isFocused }.semantics { toggleableState = ToggleableState(chosen) },
        role = Role.RadioButton, onClick = { st.show(info); if (!chosen) st.change("pick:$name", onPick) }
    ) { hot ->
        if (picture != null) Image(painterResource(picture), null, Modifier.size(48.dp).clip(RoundedCornerShape(DS.RadiusKey)))
        Dots(dots)
        RailTexts(name, null, hot)
        if (chosen) AppIcon(AIcon.Check, if (hot) Color.White else Accent2, size = 18.dp)
    }
}

/** Draws the app in [trial] while [on] stays true for a moment. */
@Composable
internal fun TrialWhile(on: Boolean, key: Any, trial: LookPalette) {
    LaunchedEffect(on, key) {
        if (!on || DevicePerf.reduceVisuals) return@LaunchedEffect
        delay(200)
        try { Look.trial = trial; kotlinx.coroutines.awaitCancellation() } finally { if (Look.trial === trial) Look.trial = null }
    }
}

/** Undo and Reset at the top of the rail: filled keys with icon and text. Not [on] = muted, but it keeps the focus and explains why. */
@Composable
internal fun StudioAction(label: String, icon: AIcon, on: Boolean, modifier: Modifier, info: StudioInfo, onClick: () -> Unit) {
    val st = LocalStudio.current
    var f by remember { mutableStateOf(false) }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val c = keyButtonColors(f || pressed, primary = false)
    val ink = if (on) c.text else Tok.TextMid
    val shape = RoundedCornerShape(DS.RadiusKey)
    FocusInkScope(f || pressed) {
        Row(
            modifier.studioRow(label, info).heightIn(min = touchHeight(StudioKeySize)).keyClip(shape) { f }.background(c.bg).keyEdge().border(DS.Line, c.line, shape).focusOutline(f || pressed, shape)
                .onFocusChanged { f = it.isFocused }
                .clickable(press, LocalIndication.current, role = Role.Button) { st.show(info); if (on) onClick() }
                .heightIn(min = touchHeight(StudioKeySize)).padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            AppIcon(icon, ink, size = 16.dp)
            Text(label, color = ink, fontSize = DS.TextHint, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Icon key of the rail; the name is only read out (the explanation below the preview names the action). */
@Composable
internal fun StudioKey(icon: AIcon, label: String, modifier: Modifier, ink: Color = Color.White, state: String? = null, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val hot = f || pressed
    val shape = RoundedCornerShape(DS.RadiusKey)
    val spoken = Lang.tr(label)
    val spokenState = state?.let { Lang.tr(it) }
    FocusInkScope(hot) {
        Box(
            modifier.keyClip(shape) { f }.background(keySurface(hot)).focusOutline(hot, shape).onFocusChanged { f = it.isFocused }
                .semantics { contentDescription = spoken; if (spokenState != null) stateDescription = spokenState }
                .clickable(press, LocalIndication.current, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
        ) { AppIcon(icon, if (hot) Color.White else ink, size = 20.dp) }
    }
}

/**
 * One block of the home screen or one entry of the menu. OK picks it up, Up and Down move it, OK or Back drops it; the eye next to it
 * shows or hides it. On touch two arrows take the place of the eye while the row is picked up. [note] = why it cannot be hidden.
 */
@Composable
internal fun StudioBlock(
    id: String, title: String, on: Boolean, canGrab: Boolean, canHide: Boolean, position: Int, info: StudioInfo, note: String? = null,
    onMove: (Int) -> Unit, onToggle: () -> Unit
) {
    val st = LocalStudio.current
    val grabbed = st.grabbed == id
    val follow = remember { BringIntoViewRequester() }
    // The picked-up row stays in view while it moves
    LaunchedEffect(position, grabbed) { if (grabbed) { withFrameNanos { }; follow.bringIntoView() } }
    val toggle = { st.show(info); st.change("toggle:$id") { onToggle() } }
    // All moves between picking up and dropping are one undo step
    fun move(d: Int) = st.change("move:$id:${st.grabs}") { onMove(d) }
    val ink = if (grabbed) OnAccent else if (on) Tok.TextHi else Tok.TextMid
    Row(Modifier.fillMaxWidth().bringIntoViewRequester(follow), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        QuickRow(
            Modifier.weight(1f).studioRow(id, info).onPreviewKeyEvent { e ->
                if (!grabbed) return@onPreviewKeyEvent false
                val down = e.type == KeyEventType.KeyDown
                when (e.key) {
                    Key.DirectionUp -> { if (down) move(-1); true }
                    Key.DirectionDown -> { if (down) move(1); true }
                    Key.DirectionLeft, Key.DirectionRight -> true
                    else -> false
                }
            }.onFocusChanged { if (!it.hasFocus && st.grabbed == id && !st.touch) st.grabbed = null },
            fill = if (grabbed) Accent1 else null,
            onClick = { st.show(info); if (!canGrab) toggle() else if (grabbed) st.grabbed = null else { st.grabs++; st.grabbed = id } }
        ) { hot ->
            Text(title, color = if (hot && !grabbed) Color.White else ink, fontSize = DS.TextBody, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (note != null && !grabbed) Text(note, color = if (hot) Color.White else Tok.TextMid, fontSize = DS.TextHint, maxLines = 1)
            if (grabbed && !st.touch) { AppIcon(AIcon.Up, ink, size = 16.dp); AppIcon(AIcon.Down, ink, size = 16.dp) }
        }
        if (grabbed && st.touch) {
            StudioIcon(AIcon.Up, "Hoch") { move(-1) }
            StudioIcon(AIcon.Down, "Runter") { move(1) }
        } else if (canHide) StudioKey(
            if (on) AIcon.Eye else AIcon.EyeOff, title, Modifier.studioRow("eye:$id", info).size(touchHeight(StudioKeySize)),
            ink = if (on) Accent2 else Tok.TextMid, state = if (on) "Gezeigt" else "Versteckt", onClick = toggle
        )
    }
}

/** Round colour swatch for the custom colours: focus = white ring, the app is drawn in the colour meanwhile. */
@Composable
internal fun StudioSwatch(rgb: Int, selected: Boolean, info: StudioInfo, trial: LookPalette, onClick: () -> Unit) {
    val st = LocalStudio.current
    var f by remember { mutableStateOf(false) }
    val col = Look.color(rgb)
    val ink = if (ThemeMath.luminance(rgb) > 0.45) Color.Black else Color.White
    val spoken = ThemeMath.hexOf(rgb)
    TrialWhile(f && !selected, rgb, trial)
    // C36: the swatch plus a small app preview under it: a pill in this colour with a sample word in the matching ink
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier.studioRow("swatch:$rgb", info).focusRing(f, DS.RadiusKey).size(touchHeight(StudioKeySize)).clip(RoundedCornerShape(DS.RadiusKey)).background(col)
                .border(DS.Line, DS.GlassLine, RoundedCornerShape(DS.RadiusKey)).onFocusChanged { f = it.isFocused }
                .semantics { contentDescription = spoken; toggleableState = ToggleableState(selected) }
                .clickable { st.show(info); onClick() },
            contentAlignment = Alignment.Center
        ) { if (selected) AppIcon(AIcon.Check, ink, size = 22.dp) }
        Box(
            // Typeset: the sample word is 15 sp (was 10 sp, too small for the TV); the pill is 22 dp high to hold it
            Modifier.width(StudioKeySize).height(22.dp).clip(RoundedCornerShape(DS.RadiusBadge)).background(col), contentAlignment = Alignment.Center
        ) { Text("Aa", color = ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, raw = true) }
    }
}
