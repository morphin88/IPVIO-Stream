package com.ipvio.stream

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * T-262h (step 8 of T-262), rebuilt in T-321h after the draft (`quick-settings.png`) and the real screenshot: the quick settings panel of the
 * Sports Hub, opened from the icon button at the end of the tab bar. A glass panel on the right edge (352.5 dp, draft 470 px), the hub dimmed
 * behind it, the focus starts on the first row, Back closes it. Rows are the hub-local [QuickRow] pieces (title, description line, value or switch,
 * T-350: no "NEW" badge); the settings behind them are the existing ones (alerts, delay, score overlay, start tab, "Hide results") plus the reminder switch
 * (`remindersOn`, [SportAlerts.setRemindersOn]). Row order, titles and description keys: [SportQuickLogic]. While it is open the score overlay shows an
 * example. [onAll] opens Settings > Sports Hub (closes the panel first). [ToggleRow] and [SelectRow] stay as they are for the settings pages.
 */
@Composable
internal fun SportQuickSettings(onClose: () -> Unit, onAll: () -> Unit) {
    val ctx = LocalContext.current
    SportAlerts.init(ctx)
    SportHubPrefs.init(ctx)
    DisposableEffect(Unit) { SportAlerts.preview = true; onDispose { SportAlerts.preview = false } }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        // Draft: the hub behind the panel is shaded (62 percent)
        (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.setDimAmount(0.62f)
        val first = remember { FocusRequester() }
        LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(120)) { runCatching { first.requestFocus() }.getOrDefault(false) } }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
            Row(Modifier.fillMaxHeight().width(352.5.dp).background(Tok.GlassStrong)) {
                Box(Modifier.fillMaxHeight().width(1.dp).background(DS.Hairline))
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = 21.dp, vertical = 22.5.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Schnelleinstellungen", color = Tok.TextHi, fontSize = 22.5.sp, fontWeight = FontWeight.Bold)
                    Text("Für den ganzen Sports Hub · Zurück schließt", color = Tok.TextLow, fontSize = 13.5.sp, modifier = Modifier.padding(bottom = 7.5.dp))
                    for (row in SportQuickLogic.ROWS) {
                        // The first row takes the focus (the requester sits on the focusable row itself)
                        val m = if (row == SportQuickLogic.ROWS.first()) Modifier.focusRequester(first) else Modifier
                        val title = SportQuickLogic.title(row)
                        val desc = SportQuickLogic.description(row)
                        when (row) {
                            SportQuickLogic.Row.ALERTS ->
                                QuickSwitchRow(title, desc, SportAlerts.enabled, m) { SportAlerts.setEnabled(ctx, it) }
                            SportQuickLogic.Row.DELAY -> {
                                val delays = SportAlerts.DELAYS
                                val now = if (SportAlerts.delaySec == 0) Lang.tr("Sofort") else SportAlerts.delaySec.toString() + " s"
                                QuickSelectRow(title, desc, now, delays.map { if (it == 0) Lang.tr("Sofort") else "$it s" }, delays.indexOf(SportAlerts.delaySec).coerceAtLeast(0), true, m) {
                                    while (SportAlerts.delaySec != delays[it]) SportAlerts.cycleDelay(ctx)
                                }
                            }
                            SportQuickLogic.Row.REMINDER ->
                                QuickSwitchRow(title, desc, SportAlerts.remindersOn, m) { SportAlerts.setRemindersOn(ctx, it) }
                            SportQuickLogic.Row.OVERLAY -> {
                                val opts = listOf(Lang.tr("Aus")) + SportAlerts.POS_NAMES.map { Lang.tr(it) }
                                val sel = SportQuickLogic.overlayIndex(SportAlerts.miniOn, SportAlerts.miniPos)
                                QuickSelectRow(title, desc, opts[sel], opts, sel, SportAlerts.miniOn, m) { i ->
                                    val (on, pos) = SportQuickLogic.overlayPick(i)
                                    if (pos != null) SportAlerts.setMini(ctx, on = on, pos = pos) else SportAlerts.setMini(ctx, on = on)
                                }
                            }
                            SportQuickLogic.Row.HIDE_RESULTS ->
                                QuickSwitchRow(title, desc, SportHubPrefs.hideResults, m) { SportHubPrefs.setHideResults(ctx, it) }
                            SportQuickLogic.Row.START_TAB -> {
                                val names = SPORT_AREA_NAMES
                                val vis = SportHubLogic.visible(SportHubPrefs.hidden())
                                val cur = SportHubLogic.resolve(SportHubPrefs.startTab, SportHubPrefs.hidden())
                                QuickSelectRow(title, desc, Lang.tr(names[cur]), vis.map { Lang.tr(names[it]) }, vis.indexOf(cur).coerceAtLeast(0), true, m) { SportHubPrefs.setStart(ctx, vis[it]) }
                            }
                            SportQuickLogic.Row.ALL_SETTINGS ->
                                QuickRow(m.padding(top = 4.5.dp), 39.dp, onClick = onAll) { f ->
                                    Text(title, color = if (f) DS.FocusInk else Tok.TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
                                    AppIcon(AIcon.Right, if (f) DS.FocusInk else Tok.TextMid, size = 15.dp)
                                }
                        }
                    }
                }
            }
        }
    }
}

/**
 * T-321h: row of the quick settings panel (draft: `.opt`, 49.5 dp high at least, 4.5 dp corners, card fill; white fill with dark ink and zoom 1.03
 * on focus). [modifier] carries the focus requester of the first row. [content] gets the focus state for its ink. Hub-local: no focus memory of the
 * hub is touched (the panel is a dialog).
 */
@Composable
private fun QuickRow(modifier: Modifier, minHeight: Dp, role: Role? = null, onClick: () -> Unit, content: @Composable RowScope.(Boolean) -> Unit) {
    var f by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (f) focusScale(1.03f) else 1f, focusTween(), label = "quickrow")
    val shape = RoundedCornerShape(DS.RadiusHub)
    Row(
        modifier.fillMaxWidth().focusZoom { sc }.clip(shape)
            .background(if (f) DS.FocusFill else DS.Overlay1)
            .onFocusChanged { f = it.isFocused }
            .clickable(role = role, onClick = onClick)
            .heightIn(min = touchHeight(minHeight))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.5.dp)
    ) { content(f) }
}

/** Title (up to two lines) and the description line under it. [title] and [desc] are German keys. */
@Composable
private fun RowScope.QuickTexts(title: String, desc: String?, f: Boolean) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = if (f) DS.FocusInk else Tok.TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        }
        if (desc != null) Text(desc, color = if (f) DS.FocusInk else Tok.TextLow, fontSize = 13.5.sp, lineHeight = 16.sp)
    }
}

/** Switch row (draft: `.sw`, 34.5 x 19.5 dp, accent track and dark knob at the right when on). OK flips it. */
@Composable
private fun QuickSwitchRow(title: String, desc: String?, on: Boolean, modifier: Modifier, onChange: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(DS.RadiusHub)
    QuickRow(modifier, 49.5.dp, role = Role.Switch, onClick = { onChange(!on) }) { f ->
        QuickTexts(title, desc, f)
        Box(
            Modifier.size(width = 34.5.dp, height = 19.5.dp).clip(shape)
                .background(if (on) AccentMark else if (f) DS.FocusInk.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.22f)),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(Modifier.padding(2.25.dp).size(15.dp).clip(shape).background(if (on) DS.FocusInk else if (f) Color.White else Tok.TextHi))
        }
    }
}

/** Selection row: title and description left, the current value right (accent when [active], draft: no caret), OK opens the list. [value] is already in the user's language. */
@Composable
private fun QuickSelectRow(
    title: String, desc: String?, value: String, options: List<String>, selected: Int, active: Boolean,
    modifier: Modifier, onPick: (Int) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        QuickRow(modifier, 49.5.dp, onClick = { open = true }) { f ->
            QuickTexts(title, desc, f)
            Text(value, raw = true, color = if (f) DS.FocusInk else if (active) Accent2 else Tok.TextMid, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 130.dp))
        }
        if (open) OptionPopup(options, selected, { open = false }) { onPick(it); open = false }
    }
}
