package com.ipvio.stream

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

/**
 * T-262h, T-321h, T-387: quick settings of the Sports Hub in the shared panel ([QuickPanel]), opened by the button at the end of the tab bar.
 * The settings behind the rows are the existing ones (alerts, delay, score overlay, start tab, "Hide results") plus the reminder switch
 * (`remindersOn`, [SportAlerts.setRemindersOn]). Row order, titles and description keys: [SportQuickLogic]. While it is open the score overlay
 * shows an example. [onAll] opens Settings > Sports Hub.
 */
@Composable
internal fun SportQuickSettings(onClose: () -> Unit, onAll: () -> Unit) {
    val ctx = LocalContext.current
    SportAlerts.init(ctx)
    SportHubPrefs.init(ctx)
    DisposableEffect(Unit) { SportAlerts.preview = true; onDispose { SportAlerts.preview = false } }
    val entries = SportQuickLogic.ROWS.mapNotNull { row ->
        val title = SportQuickLogic.title(row)
        val desc = SportQuickLogic.description(row)
        when (row) {
            SportQuickLogic.Row.ALERTS -> QuickEntry.Switch(title, SportAlerts.enabled, desc) { SportAlerts.setEnabled(ctx, it) }
            SportQuickLogic.Row.DELAY -> {
                val delays = SportAlerts.DELAYS
                QuickEntry.Choice(title, delays.map { if (it == 0) Lang.tr("Sofort") else "$it s" }, QuickPanelLogic.index(delays.toList(), SportAlerts.delaySec), desc) {
                    while (SportAlerts.delaySec != delays[it]) SportAlerts.cycleDelay(ctx)
                }
            }
            SportQuickLogic.Row.REMINDER -> QuickEntry.Switch(title, SportAlerts.remindersOn, desc) { SportAlerts.setRemindersOn(ctx, it) }
            SportQuickLogic.Row.OVERLAY -> QuickEntry.Choice(
                title, listOf(Lang.tr("Aus")) + SportAlerts.POS_NAMES.map { Lang.tr(it) },
                SportQuickLogic.overlayIndex(SportAlerts.miniOn, SportAlerts.miniPos), desc, active = SportAlerts.miniOn
            ) { i ->
                val (on, pos) = SportQuickLogic.overlayPick(i)
                if (pos != null) SportAlerts.setMini(ctx, on = on, pos = pos) else SportAlerts.setMini(ctx, on = on)
            }
            SportQuickLogic.Row.HIDE_RESULTS -> QuickEntry.Switch(title, SportHubPrefs.hideResults, desc) { SportHubPrefs.setHideResults(ctx, it) }
            SportQuickLogic.Row.START_TAB -> {
                val tabs = SportHubPrefs.layout().tabs
                QuickEntry.Choice(title, tabs.map { Lang.tr(tabName(it)) }, QuickPanelLogic.index(tabs, SportHubPrefs.startingTab()), desc) { SportHubPrefs.setStart(ctx, tabs[it]) }
            }
            SportQuickLogic.Row.ALL_SETTINGS -> null   // the link row of the panel
        }
    }
    QuickPanel("Sports Hub", entries, SportQuickLogic.title(SportQuickLogic.Row.ALL_SETTINGS), onClose, onAll)
}
