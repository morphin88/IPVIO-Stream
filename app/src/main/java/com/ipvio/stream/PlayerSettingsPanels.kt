package com.ipvio.stream

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** T-222: player menu panel: Subtitle style (size, colour, background, edge). Moved out of [PlayerScreen]. */
@Composable
internal fun BoxScope.SubStylePanel(ctx: Context, back: String, leftBack: Boolean, panelFocus: FocusRequester, onClose: () -> Unit) {
    PSimplePanel(440.dp, "Untertitel-Stil", back, onClose, leftBack = leftBack, scroll = true) {
        Column(verticalArrangement = Arrangement.spacedBy(PT.RowGap)) {
            PPanelRow("Größe", false, Modifier.focusRequester(panelFocus), trailing = SubStyle.SIZES[AppSettings.subSize].first, chevron = true) {
                AppSettings.setSub(ctx, (AppSettings.subSize + 1) % SubStyle.SIZES.size, AppSettings.subColor, AppSettings.subBg, AppSettings.subEdge)
            }
            PPanelRow("Farbe", false, trailing = SubStyle.COLORS[AppSettings.subColor].first, chevron = true) {
                AppSettings.setSub(ctx, AppSettings.subSize, (AppSettings.subColor + 1) % SubStyle.COLORS.size, AppSettings.subBg, AppSettings.subEdge)
            }
            PPanelRow("Hintergrund", false, trailing = SubStyle.BGS[AppSettings.subBg].first, chevron = true) {
                AppSettings.setSub(ctx, AppSettings.subSize, AppSettings.subColor, (AppSettings.subBg + 1) % SubStyle.BGS.size, AppSettings.subEdge)
            }
            PPanelRow("Rand", false, trailing = SubStyle.EDGES[AppSettings.subEdge], chevron = true) {
                AppSettings.setSub(ctx, AppSettings.subSize, AppSettings.subColor, AppSettings.subBg, (AppSettings.subEdge + 1) % SubStyle.EDGES.size)
            }
            Text("OK = nächster Wert. Die Vorschau zeigt das Ergebnis.", color = Muted, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

/** T-222: player menu panel: Clock in the picture. Moved out of [PlayerScreen]. */
@Composable
internal fun BoxScope.ClockPanel(ctx: Context, back: String, leftBack: Boolean, panelFocus: FocusRequester, onClose: () -> Unit) {
    PSimplePanel(440.dp, "Uhrzeit im Bild", back, onClose, leftBack = leftBack, scroll = true) {
        val poss = listOf("Oben rechts", "Oben links", "Unten rechts", "Unten links")
        val sizes = listOf("Klein", "Mittel", "Groß")
        val ops = listOf(20, 30, 40, 50, 60, 70, 80, 90, 100)
        Column(verticalArrangement = Arrangement.spacedBy(PT.RowGap)) {
            ClockSample(Modifier.align(Alignment.CenterHorizontally))
            PPanelRow("Anzeigen", false, Modifier.focusRequester(panelFocus), trailing = if (AppSettings.clockOn) "An" else "Aus", chevron = true) {
                AppSettings.setClock(ctx, !AppSettings.clockOn, AppSettings.clockPos, AppSettings.clockOpacity, AppSettings.clockSize)
            }
            PPanelRow("Ort", false, trailing = poss[AppSettings.clockPos], chevron = true) {
                AppSettings.setClock(ctx, AppSettings.clockOn, (AppSettings.clockPos + 1) % 4, AppSettings.clockOpacity, AppSettings.clockSize)
            }
            PPanelRow("Schrift: Deckkraft", false, trailing = "${AppSettings.clockOpacity} %", chevron = true) {
                val i = ops.indexOf(AppSettings.clockOpacity).let { if (it < 0) 5 else it }
                AppSettings.setClock(ctx, AppSettings.clockOn, AppSettings.clockPos, ops[(i + 1) % ops.size], AppSettings.clockSize)
            }
            PPanelRow("Größe", false, trailing = sizes[AppSettings.clockSize], chevron = true) {
                AppSettings.setClock(ctx, AppSettings.clockOn, AppSettings.clockPos, AppSettings.clockOpacity, (AppSettings.clockSize + 1) % 3)
            }
            PPanelRow("Hintergrund", false, trailing = if (AppSettings.clockBg) "An" else "Aus", chevron = true) {
                AppSettings.setClockBg(ctx, !AppSettings.clockBg, AppSettings.clockBgOpacity)
            }
            if (AppSettings.clockBg) PPanelRow("Hintergrund: Deckkraft", false, trailing = "${AppSettings.clockBgOpacity} %", chevron = true) {
                val i = ops.indexOf(AppSettings.clockBgOpacity).let { if (it < 0) 1 else it }
                AppSettings.setClockBg(ctx, true, ops[(i + 1) % ops.size])
            }
            Text("OK = nächster Wert. Die Vorschau zeigt das Ergebnis.", color = Muted, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

/** T-222: player menu panel: End time in the picture. Moved out of [PlayerScreen]. */
@Composable
internal fun BoxScope.EndTimePanel(ctx: Context, back: String, leftBack: Boolean, panelFocus: FocusRequester, onClose: () -> Unit) {
    PSimplePanel(440.dp, "Endzeit im Bild", back, onClose, leftBack = leftBack, scroll = true) {
        val poss = listOf("Oben rechts", "Oben links", "Unten rechts", "Unten links")
        val sizes = listOf("Klein", "Mittel", "Groß")
        val ops = listOf(20, 30, 40, 50, 60, 70, 80, 90, 100)
        Column(verticalArrangement = Arrangement.spacedBy(PT.RowGap)) {
            PPanelRow("Anzeigen", false, Modifier.focusRequester(panelFocus), trailing = if (AppSettings.endOverlayOn) "An" else "Aus", chevron = true) {
                AppSettings.setEndOverlay(ctx, !AppSettings.endOverlayOn, AppSettings.endOverlayPos, AppSettings.endOverlayOpacity, AppSettings.endOverlaySize)
            }
            PPanelRow("Ort", false, trailing = poss[AppSettings.endOverlayPos], chevron = true) {
                AppSettings.setEndOverlay(ctx, AppSettings.endOverlayOn, (AppSettings.endOverlayPos + 1) % 4, AppSettings.endOverlayOpacity, AppSettings.endOverlaySize)
            }
            PPanelRow("Schrift: Deckkraft", false, trailing = "${AppSettings.endOverlayOpacity} %", chevron = true) {
                val i = ops.indexOf(AppSettings.endOverlayOpacity).let { if (it < 0) 5 else it }
                AppSettings.setEndOverlay(ctx, AppSettings.endOverlayOn, AppSettings.endOverlayPos, ops[(i + 1) % ops.size], AppSettings.endOverlaySize)
            }
            PPanelRow("Größe", false, trailing = sizes[AppSettings.endOverlaySize], chevron = true) {
                AppSettings.setEndOverlay(ctx, AppSettings.endOverlayOn, AppSettings.endOverlayPos, AppSettings.endOverlayOpacity, (AppSettings.endOverlaySize + 1) % 3)
            }
            PPanelRow("Hintergrund", false, trailing = if (AppSettings.endOverlayBg) "An" else "Aus", chevron = true) {
                AppSettings.setEndOverlayBg(ctx, !AppSettings.endOverlayBg, AppSettings.endOverlayBgOpacity)
            }
            if (AppSettings.endOverlayBg) PPanelRow("Hintergrund: Deckkraft", false, trailing = "${AppSettings.endOverlayBgOpacity} %", chevron = true) {
                val i = ops.indexOf(AppSettings.endOverlayBgOpacity).let { if (it < 0) 1 else it }
                AppSettings.setEndOverlayBg(ctx, true, ops[(i + 1) % ops.size])
            }
            Text("Gilt nur, wenn die Steuerleiste zu ist. Eigene Einstellungen, unabhängig von der Uhr.", color = Muted, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

/** T-222: player menu panel: Subtitle delay (this title only). Moved out of [PlayerScreen]. */
@Composable
internal fun BoxScope.SubDelayPanel(back: String, leftBack: Boolean, panelFocus: FocusRequester, onClose: () -> Unit) {
    PSimplePanel(440.dp, "Untertitel-Verzögerung", back, onClose, leftBack = leftBack, scroll = true) {
        SyncRows(PlayerSync.subMs, 100, 1000, panelFocus, "Später", "Früher",
            "Gilt nur für diesen Titel. Später = der Text erscheint später.") { PlayerSync.setSub(it) }
    }
}

/** T-222: player menu panel: Audio delay (all titles on this device). Moved out of [PlayerScreen]. */
@Composable
internal fun BoxScope.AvDelayPanel(ctx: Context, back: String, leftBack: Boolean, panelFocus: FocusRequester, onClose: () -> Unit) {
    PSimplePanel(440.dp, "Ton-Verzögerung", back, onClose, leftBack = leftBack, scroll = true) {
        SyncRows(PlayerSync.avMs, 50, 250, panelFocus, "Später", "Früher",
            "Später = der Ton kommt später als das Bild. Gilt für alle Titel auf diesem Gerät.") { PlayerSync.setAv(ctx, it) }
    }
}

/** T-222: player menu panel: Seek step for Left/Right, hold and the timeline. Moved out of [PlayerScreen]. */
@Composable
internal fun BoxScope.SeekStepPanel(ctx: Context, back: String, leftBack: Boolean, panelFocus: FocusRequester, onClose: () -> Unit) {
    PSimplePanel(400.dp, "Sprungweite", back, onClose, leftBack = leftBack) {
        Text("Gilt für Links/Rechts, Halten und die Zeitleiste.", color = Muted, fontSize = 14.sp, modifier = Modifier.padding(bottom = 12.dp))
        PChoiceList(STEP_OPTIONS.map { "$it s" }, STEP_OPTIONS.indexOf(AppSettings.seekStep).coerceAtLeast(0), panelFocus) { i ->
            AppSettings.setPlayer(ctx, AppSettings.skipIntro, AppSettings.showInfo, STEP_OPTIONS[i])
        }
    }
}
