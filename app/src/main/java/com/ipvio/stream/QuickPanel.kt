package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Name of the button and heading of the panel on every page (German key). */
internal const val QUICK_TITLE = "Schnelleinstellungen"

/** One row of the [QuickPanel]. [title] and [desc] are German keys; values and options are already in the user's language. */
internal sealed class QuickEntry(val title: String, val desc: String?) {
    class Switch(title: String, val on: Boolean, desc: String? = null, val set: (Boolean) -> Unit) : QuickEntry(title, desc)
    /** [active] = false shows the value muted (the setting is off). */
    class Choice(title: String, val options: List<String>, val selected: Int, desc: String? = null, val active: Boolean = true, val pick: (Int) -> Unit) : QuickEntry(title, desc)
    /** A value with a list of its own, for example the playlists with their check marks. [popup] gets the close action. */
    class Menu(title: String, val value: String, val popup: @Composable (() -> Unit) -> Unit) : QuickEntry(title, null)
}

/**
 * T-387: the quick settings button of a page and its panel. The button is the last element of the header, looks the same on every page and shows
 * its name below while it has the focus; on touch the name stands next to the icon ([text] = false where there is no room).
 * [panel] is the open panel: `close` gives the focus back to the button, `leave` does not (another page opens).
 */
@Composable
internal fun QuickSettings(
    modifier: Modifier = Modifier, text: Boolean = true, onOpen: (Boolean) -> Unit = {}, grouped: Boolean = false,
    panel: @Composable (close: () -> Unit, leave: () -> Unit) -> Unit
) {
    val req = remember { FocusRequester() }
    var open by remember { mutableStateOf(false) }
    var closed by remember { mutableIntStateOf(0) }
    val touch = isTouch()
    LaunchedEffect(closed) { if (closed > 0 && !touch) focusSoon(600) { runCatching { req.requestFocus() }.getOrDefault(false) } }
    QuickButton(modifier, req, showText = touch && text, grouped) { open = true; onOpen(true) }
    if (open) panel({ open = false; onOpen(false); closed++ }, { open = false; onOpen(false) })
}

@Composable
private fun QuickButton(modifier: Modifier, req: FocusRequester, showText: Boolean, grouped: Boolean, onClick: () -> Unit) =
    HeaderKey(QUICK_TITLE, AIcon.Sliders, showText, modifier, req, grouped, onClick)

/**
 * Icon key at the end of a header: the name hangs below while it has the focus, on touch it stands next to the icon ([showText]). [name] is a German key.
 * [grouped] = it sits in the round pill of the other header icons, is round itself and has no surface of its own at rest.
 */
@Composable
internal fun HeaderKey(name: String, icon: AIcon, showText: Boolean, modifier: Modifier = Modifier, req: FocusRequester? = null, grouped: Boolean = false, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val hot = f || pressed
    val colors = keyButtonColors(hot, primary = false)
    val shape = RoundedCornerShape(if (grouped) androidx.compose.foundation.shape.CornerSize(DS.RadiusPillPercent) else androidx.compose.foundation.shape.CornerSize(DS.RadiusKey))   // T-501: round in the header pill
    val h = touchHeight(dpx(48))
    val spoken = Lang.tr(name)
    Box(modifier) {
        FocusInkScope(f) {
            Row(
                Modifier.heightIn(min = h).widthIn(min = h).keyClip(shape) { f && !grouped }.background(if (grouped && !hot) Color.Transparent else colors.bg)
                    .then(if (grouped) Modifier else Modifier.keyEdge().border(DS.Line, colors.line, shape)).focusOutline(hot, shape)
                    .onFocusChanged { f = it.isFocused }.then(if (req != null) Modifier.trackFocus(req) else Modifier.trackFocus())
                    .semantics { if (!showText) contentDescription = spoken }
                    .clickable(press, androidx.compose.foundation.LocalIndication.current, role = Role.Button, onClick = onClick)
                    .heightIn(min = h).padding(horizontal = if (showText) dpx(16) else 0.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(9), Alignment.CenterHorizontally)
            ) {
                AppIcon(icon, colors.text, size = touchIcon(dpx(22)))
                if (showText) Text(name, color = colors.text, fontSize = spx(16), fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
        // Zero size for the layout: the name hangs below the button and runs to the left, away from the screen edge
        if (f && !showText) Box(
            Modifier.align(Alignment.TopEnd).layout { m, _ ->
                val p = m.measure(Constraints())
                layout(0, 0) { p.place(if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) 0 else -p.width, h.roundToPx() + dpx(6).roundToPx()) }   // placeRelative does not mirror in a zero size
            }.clip(RoundedCornerShape(DS.RadiusBadge)).background(KeyWell).padding(horizontal = dpx(8), vertical = dpx(2))
        ) { Text(name, color = Tok.TextHi, fontSize = spx(16), fontWeight = FontWeight.SemiBold, maxLines = 1) }
    }
}

/**
 * T-387: the quick settings panel of every page (before: one copy for the Sports Hub, one for the Categories). A solid panel on the right edge; the page
 * behind it is only slightly dimmed, so a change is seen at once. The focus starts on the first row, Back closes; on touch also the close button
 * and a tap next to the panel. No blur, no motion. [page] names the page (German key), [link] is the last row and opens the settings page,
 * [foot] is an optional line below the rows (already in the user's language).
 */
@Composable
internal fun QuickPanel(page: String, entries: List<QuickEntry>, link: String, onClose: () -> Unit, onAll: () -> Unit, foot: String? = null) {
    val touch = isTouch()
    AppDialog(onClose, dim = QuickPanelLogic.DIM) {
        val first = remember { FocusRequester() }
        LaunchedEffect(Unit) { if (!touch) focusSoon(FocusSwapLogic.waitMs(600)) { runCatching { first.requestFocus() }.getOrDefault(false) } }
        BoxWithConstraints(Modifier.fillMaxSize().touchScrim(onClose), contentAlignment = Alignment.CenterEnd) {
            val compact = QuickPanelLogic.compact(touch, maxHeight.value)
            Row(Modifier.fillMaxHeight().width(360.dp).touchCard().background(KeyWell)) {
                Box(Modifier.fillMaxHeight().width(DS.Line).background(DS.GlassLine))
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = if (compact) 6.dp else 22.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
                ) {
                    Row(Modifier.fillMaxWidth().padding(bottom = if (compact) 0.dp else 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(QUICK_TITLE, color = Tok.TextHi, fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(page, color = Tok.TextMid, fontSize = DS.TextHint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (touch) QuickClose(onClose)
                    }
                    entries.forEachIndexed { i, e ->
                        key(e.title) { QuickEntryRow(e, compact, if (i == 0) Modifier.focusRequester(first) else Modifier) }
                    }
                    QuickRow(Modifier.padding(top = if (compact) 0.dp else 6.dp), quiet = true, onClick = onAll) { f ->
                        Text(link, color = if (f) Color.White else Accent2, fontSize = DS.TextBody, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        AppIcon(AIcon.Right, if (f) Color.White else Accent2, size = 16.dp)
                    }
                    if (foot != null) Text(foot, color = Tok.TextMid, fontSize = DS.TextSmall, raw = true, modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp))
                }
            }
        }
    }
}

@Composable
internal fun QuickClose(onClose: () -> Unit) {
    val spoken = Lang.tr("Schließen")
    Box(
        Modifier.size(touchHeight(44.dp)).clip(RoundedCornerShape(DS.RadiusKey))
            .semantics { contentDescription = spoken }.clickable(role = Role.Button, onClick = onClose),
        contentAlignment = Alignment.Center
    ) { AppIcon(AIcon.Close, Tok.TextHi, size = 20.dp) }
}

@Composable
private fun QuickEntryRow(e: QuickEntry, compact: Boolean, modifier: Modifier) {
    val desc = e.desc.takeIf { !compact }
    when (e) {
        is QuickEntry.Switch -> QuickRow(modifier.semantics { toggleableState = ToggleableState(e.on) }, role = Role.Switch, onClick = { e.set(!e.on) }) { f ->
            QuickTexts(e.title, desc, f)
            QuickSwitchMark(e.on, f)
        }
        is QuickEntry.Choice -> {
            var open by remember { mutableStateOf(false) }
            Box {
                QuickRow(modifier, onClick = { open = true }) { f ->
                    QuickTexts(e.title, desc, f)
                    QuickValue(e.options.getOrElse(e.selected) { "" }, f, e.active)
                }
                if (open) OptionPopup(e.options, e.selected, { open = false }) { e.pick(it); open = false }
            }
        }
        is QuickEntry.Menu -> {
            var open by remember { mutableStateOf(false) }
            Box {
                QuickRow(modifier, onClick = { open = true }) { f ->
                    QuickTexts(e.title, desc, f)
                    QuickValue(e.value, f, true)
                }
                if (open) e.popup { open = false }
            }
        }
    }
}

/** Row of the panel: solid, focus (or a finger) fills it with the deep accent colour, text stays light. [quiet] = no surface at rest (the link row), [fill] = a surface of its own (a row that is picked up). */
@Composable
internal fun QuickRow(modifier: Modifier, minHeight: Dp = 50.dp, role: Role = Role.Button, quiet: Boolean = false, fill: Color? = null, onClick: () -> Unit, content: @Composable RowScope.(Boolean) -> Unit) {
    var f by remember { mutableStateOf(false) }
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val hot = f || pressed
    val shape = RoundedCornerShape(DS.RadiusKey)
    FocusInkScope(hot && fill == null) {
        Row(
            modifier.fillMaxWidth().keyClip(shape) { f }
                .background(fill ?: if (quiet && !hot) Color.Transparent else keySurface(hot))
                .focusOutline(hot, shape)
                .onFocusChanged { f = it.isFocused }
                .clickable(press, androidx.compose.foundation.LocalIndication.current, role = role, onClick = onClick)
                .heightIn(min = touchHeight(minHeight))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) { content(hot) }
    }
}

@Composable
private fun RowScope.QuickTexts(title: String, desc: String?, f: Boolean) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(title, color = Tok.TextHi, fontSize = DS.TextBody, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (desc != null) Text(desc, color = if (f) Color.White else Tok.TextMid, fontSize = DS.TextSmall, lineHeight = 17.sp)
    }
}

/** Current value at the end of the row with the sign that a list opens. */
@Composable
private fun QuickValue(value: String, f: Boolean, active: Boolean) {
    val ink = if (f) Color.White else if (active) Accent2 else Tok.TextMid
    Text(value, raw = true, color = ink, fontSize = DS.TextBody, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 130.dp))
    AppIcon(AIcon.Caret, ink, size = 14.dp)
}

/** On = accent track with the knob at the end; on the focus fill the track turns white, so on and off stay apart there too. */
@Composable
internal fun QuickSwitchMark(on: Boolean, f: Boolean) {
    val shape = RoundedCornerShape(DS.RadiusPillPercent)
    Box(
        Modifier.size(width = 38.dp, height = 22.dp).clip(shape).background(if (f && FocusLogic.darkInk(Look.focusStyle)) (if (on) DS.FocusInk else DS.FocusTrack) else if (!on) DS.KeyTrack else if (f && Look.focusStyle == FocusLogic.ACCENT) Color.White else AccentMark),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart
    ) { Box(Modifier.padding(3.dp).size(16.dp).clip(shape).background(if (f && FocusLogic.darkInk(Look.focusStyle)) (if (on) Color.White else DS.FocusInk) else if (!on) Color.White else if (f && Look.focusStyle == FocusLogic.ACCENT) DeepAccent else KeyWell)) }
}
