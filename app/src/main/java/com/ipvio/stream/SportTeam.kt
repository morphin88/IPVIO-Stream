package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Pieces of the team page: facts and rows with the result of the team.

/** Result badge W / D / L: green, grey, red with the letter, so the colour is never the only sign. [letter] is 'W', 'D' or 'L'. */
@Composable
internal fun FormBadge(letter: Char, size: Dp = 30.dp) {
    val (bg, ink, key) = when (letter) {
        'W' -> Triple(DS.Success, DS.FocusInk, "S")
        'L' -> Triple(DS.Error, DS.FocusInk, "N")
        else -> Triple(DS.Overlay4, Color.White, "U")
    }
    Box(Modifier.size(size).clip(RoundedCornerShape(DS.RadiusBadge)).background(bg), contentAlignment = Alignment.Center) {
        FocusInkScope(false) { Text(Lang.tr(key).take(1).uppercase(), color = ink, fontSize = (size.value * 0.52f).sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, raw = true) }
    }
}

/** Facts of the team page: position, record, last five games, next game (a key that opens the game). On a narrow screen in two rows. */
@Composable
internal fun TeamFacts(
    rank: String, points: String, record: List<Int>, recordLabel: String, form: List<Char>, next: SportData.Game?, teamId: String,
    onNext: () -> Unit
) {
    val label = @Composable { text: String, raw: Boolean -> Text(text, color = Tok.TextLow, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, raw = raw) }
    val position = @Composable { m: Modifier ->
        HubPanel(m) {
            label("Position", false)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HubNum(if (rank.isBlank()) "–" else "$rank.", Tok.TextHi, 23.sp, Modifier.alignByBaseline())
                if (points.isNotBlank()) HubNum(points + " " + Lang.tr("Pkt"), Tok.TextMid, 13.5.sp, Modifier.alignByBaseline(), weight = FontWeight.SemiBold)
            }
        }
    }
    val wins = @Composable { m: Modifier ->
        HubPanel(m) {
            label(recordLabel, true)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (record.isEmpty()) HubNum("–", Tok.TextHi, 23.sp)
                record.forEach { n -> HubNum(n.toString(), Tok.TextHi, 23.sp) }
            }
        }
    }
    val last = @Composable { m: Modifier ->
        HubPanel(m) {
            label("Letzte 5 Spiele", false)
            // "Hide results": the form shows results, so it stays closed too
            if (form.isEmpty() || SportHubPrefs.hideResults) label(if (form.isEmpty()) "Keine Ergebnisse" else SportFilterLogic.HIDDEN_SCORE, form.isNotEmpty())
            else {
                Row(Modifier.padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { form.forEach { FormBadge(it) } }
                label("neuestes rechts", false)
            }
        }
    }
    val coming = @Composable { m: Modifier ->
        if (next == null) HubPanel(m) { label("Nächstes Spiel", false); Text("Kein Spiel geplant", color = Tok.TextMid, fontSize = 13.5.sp) }
        else HubKey(onNext, m, alignment = Alignment.CenterStart) {
            val opp = if (next.home.id == teamId) next.away else next.home
            Column(Modifier.padding(horizontal = 16.dp, vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Nächstes Spiel", color = hubLow(), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    LiveCrest(opp.logo, opp.abbr, 32.dp)
                    Text(raw = true, text = Lang.tr(if (next.home.id == teamId) "gegen" else "bei") + " " + opp.short, color = hubHi(), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                HubNum(dayTime(next.start), hubMark(), 13.sp, weight = FontWeight.SemiBold)
            }
        }
    }
    val gap = Arrangement.spacedBy(9.dp)
    if (hubNarrow()) Column(verticalArrangement = gap) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = gap) { position(Modifier.weight(1f).fillMaxHeight()); wins(Modifier.weight(1f).fillMaxHeight()) }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = gap) { last(Modifier.weight(1f).fillMaxHeight()); coming(Modifier.weight(1f).fillMaxHeight()) }
    } else Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = gap) {
        position(Modifier.weight(0.9f).fillMaxHeight()); wins(Modifier.weight(1f).fillMaxHeight()); last(Modifier.weight(1.2f).fillMaxHeight()); coming(Modifier.weight(1.3f).fillMaxHeight())
    }
}

/** Row of the results of a team: the game row with the badge of the team at the end (none while "Hide results" is on). */
@Composable
internal fun TeamResultRow(g: SportData.Game, teamId: String, hub: HubCtx) {
    val r = SportFilterLogic.teamResult(teamId, g.home.id, g.away.id, g.home.score, g.away.score)
    val hide = SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state)
    HubGameRow(g, null, { hub.menu(g) }, day = dayLabel(g.start), badge = r.takeIf { !hide }, showBadge = true) { hub.open(g) }
}
