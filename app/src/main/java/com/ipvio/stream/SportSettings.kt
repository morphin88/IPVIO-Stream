package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * T-049d: Settings > Sports Hub. Which sports and competitions you follow, goal and kick-off alerts, the tabs of the hub
 * and the tab it opens on. The leagues are those of [SportLeagues]; nothing that is switched off is queried.
 */
@Composable
internal fun SportSettingsPage(ctx: Context) {
    SportLeagues.init(ctx)
    SportAlerts.init(ctx)
    SportHubPrefs.init(ctx)
    var overlay by remember { mutableStateOf(false) }
    if (overlay) ScoreOverlayDialog { overlay = false }

    Hint("Wähle, was der Sports Hub zeigt. Ausgeschaltete Sportarten und Wettbewerbe erscheinen nicht und werden nicht abgefragt. Die Ergebnisse kommen von ESPN (inoffizielle Quelle).")
    PillButton("Sports Hub anpassen") { openSportStudio(MenuLogic.SETTINGS) }
    ToggleRow("Live-Ergebnisse", "Ergebnisse, Tabellen und Spielpläne von ESPN", General.sportLive) { General.setSportLive(ctx, it) }

    SettingsTabs(listOf("Sportarten", "Wettbewerbe", "Hinweise", "Reiter des Sports Hub"), "sportsettings") { tab ->
        when (tab) {
            0 -> {
        SectionTitle("Sportarten")
        Hint("Du schaust nur Fußball? Schalte die anderen Sportarten aus.")
        for (s in SportData.SPORTS) {
            val ls = SportData.LEAGUES.filter { it.sport == s.key }
            val on = ls.count { SportLeagues.on(it) }
            ToggleRow(s.label, on.toString() + " / " + ls.size + " " + Lang.tr("Wettbewerbe"), on > 0) { SportLeagues.setSport(ctx, s.key, it) }
        }

            }
            1 -> {
        SectionTitle("Wettbewerbe")
        Hint("Später hinzugefügte Wettbewerbe (britische Ligen und Pokale, weitere europäische und Weltwettbewerbe, WNBA, College Basketball, LPGA, DP World Tour) sind zunächst aus. Manche zeigen vielleicht keine Spiele: ihre ESPN-Adressen sind nicht geprüft.")
        Hint("Weitere Wettbewerbe kommen von TheSportsDB und der CFL und sind zunächst aus. TheSportsDB liefert keine Live-Minute und lädt bei vielen Ligen langsam.")
        for (s in SportData.SPORTS) {
            val ls = SportData.LEAGUES.filter { it.sport == s.key }
            for (l in ls) ToggleRow(l.name + "  ·  " + Lang.tr(s.label), null, SportLeagues.on(l)) { SportLeagues.toggle(ctx, l) }
        }

            }
            2 -> {
        SectionTitle("Hinweise")
        ToggleRow("Hinweise bei Spielen deiner Teams", "Hinweise bei Anstoß und Toren", SportAlerts.enabled) { SportAlerts.setEnabled(ctx, it) }
        // T-262h: switch for the reminders of games you marked (also in the quick settings panel)
        ToggleRow("Erinnerung für markierte Spiele", "Hinweis kurz vor dem Anstoß, auch wenn die Hinweise für deine Teams aus sind", SportAlerts.remindersOn) { SportAlerts.setRemindersOn(ctx, it) }
        ToggleRow("OK springt zum Spiel", "OK auf dem Hinweis bei Anstoß oder Tor öffnet einen Sender, der das Spiel zeigt", SportHubPrefs.jumpOnAlert) { SportHubPrefs.setJump(ctx, it) }
        val delays = SportAlerts.DELAYS
        SelectRow("Verzögerung", if (SportAlerts.delaySec == 0) Lang.tr("Sofort") else SportAlerts.delaySec.toString() + " s", delays.map { if (it == 0) Lang.tr("Sofort") else "$it s" }, delays.indexOf(SportAlerts.delaySec).coerceAtLeast(0)) {
            while (SportAlerts.delaySec != delays[it]) SportAlerts.cycleDelay(ctx)
        }
        PillButton("Score-Overlay") { overlay = true }
        // Muted teams and games (T-151, issue #130): a switch that is on again turns the alerts back on
        if (SportAlerts.mutedTeams.isNotEmpty() || SportAlerts.mutedGames.isNotEmpty()) {
            SectionTitle("Stummgeschaltet")
            Hint("Für diese Teams und Spiele kommen keine Hinweise. Schalte einen Eintrag ein, um die Hinweise wieder zu bekommen.")
            SportAlerts.mutedTeams.entries.toList().forEach { e ->
                ToggleRow(Lang.tr("Team") + ": " + e.value, null, false) { on -> if (on) SportAlerts.setTeamMute(ctx, e.key, e.value, false) }
            }
            SportAlerts.mutedGames.entries.toList().forEach { e ->
                ToggleRow(Lang.tr("Spiel") + ": " + e.value, null, false) { on -> if (on) SportAlerts.setGameMute(ctx, e.key, e.value, false) }
            }
        }

            }
            else -> {
        // T-262f (D5): hide the scores of finished games (new key `hideResults` in the Sports Hub settings file, off by default)
        ToggleRow("Ergebnisse verbergen", "Zeigt – : – statt der Ergebnisse beendeter Spiele", SportHubPrefs.hideResults) { SportHubPrefs.setHideResults(ctx, it) }
        ToggleRow("Football-Spielfeld", "Zeigt bei laufenden NFL- und College-Spielen im Sports Hub, wo der Ball ist", SportHubPrefs.showField) { SportHubPrefs.setShowField(ctx, it) }
        SectionTitle("Reiter des Sports Hub")
        Hint("Blende Reiter aus, die du nicht brauchst. Mindestens ein Reiter bleibt immer.")
        val shown = SportHubPrefs.layout().tabs
        SportHubPrefs.tabOrder.forEach { t -> ToggleRow(tabName(t), null, t in shown) { SportHubPrefs.showTab(ctx, t, it) } }
        val start = SportHubPrefs.startingTab()
        SelectRow("Start-Reiter", Lang.tr(tabName(start)), shown.map { Lang.tr(tabName(it)) }, shown.indexOf(start).coerceAtLeast(0)) { SportHubPrefs.setStart(ctx, shown[it]) }
            }
        }
    }
}
