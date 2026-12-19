package com.ipvio.stream

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ───────── T-321i: Team Center pieces (hub-local; HubPanel, FilterPill, FavoriteButton and ResultRow stay for the other pages) ─────────
// Sizes: draft px / 1.333 = dp (`docs/design/sports-hub/team-center.html`).

/** Line under the team name (draft: "Bundesliga | 4th | Signal Iduna Park"): the parts with a dim bar between them. */
@Composable
internal fun TeamHeaderLine(parts: List<String>) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        parts.forEachIndexed { i, p ->
            if (i > 0) Box(Modifier.width(1.5.dp).height(14.dp).background(DS.Hairline))
            Text(raw = true, text = p, color = Tok.TextMid, fontSize = spx(15), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        }
    }
}

/** "Follow" button of the Team Center (draft: 52 px high, [DS.RadiusHub] corners, star and text; white with dark ink on focus, zoom 1.04). */
@Composable
internal fun TeamFollowButton(on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (f) focusScale(1.04f) else 1f, focusTween(), label = "teamfollow")
    val shape = RoundedCornerShape(DS.RadiusHub)
    val ink = if (f) DS.FocusInk else Tok.TextHi
    Row(
        modifier.focusZoom { sc }.height(touchHeight(39.dp)).clip(shape)
            .background(if (f) DS.FocusFill else DS.Overlay1)
            .border(1.dp, if (f) DS.FocusFill else DS.Hairline, shape)
            .onFocusChanged { f = it.isFocused }
            .trackFocus()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)
    ) {
        AppIcon(if (on) AIcon.Star else AIcon.StarOutline, if (on && !f) DS.Gold else ink, size = 16.5.dp)
        Text(if (on) "Favorit" else "Als Favorit merken", color = ink, fontSize = spx(15), fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/**
 * Tab bar of the Team Center (draft: `.st`): transparent, a 2.25 dp green underline under the chosen tab, a hairline under the whole bar,
 * white with dark ink on focus. [first] marks the tab that gets the focus when the page opens.
 */
@Composable
internal fun TeamTabs(tabs: List<String>, cur: String, first: FocusRequester?, onSel: (String) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            itemsIndexed(tabs, key = { _, t -> t }) { i, t ->
                var f by remember { mutableStateOf(false) }
                val active = cur == t
                val ink = if (f) DS.FocusInk else if (active) Tok.TextHi else Tok.TextMid
                Box(
                    // one requester only: tab 0 takes [first] through trackFocus(first) (two focusRequester modifiers on one node break requestFocus, see Nav.kt)
                    (if (i == 0 && first != null) Modifier.trackFocus(first) else Modifier.trackFocus())
                        .heightIn(min = touchHeight(39.dp)).clip(RoundedCornerShape(DS.RadiusHub))
                        .background(if (f) DS.FocusFill else Color.Transparent)
                        .onFocusChanged { f = it.isFocused }
                        .clickable { onSel(t) }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(t, color = ink, fontSize = spx(15), fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.25.dp).background(if (active && !f) AccentMark else Color.Transparent))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(DS.Hairline))
    }
}

/** Calm box of the facts row (draft: `.box`): faint fill, hairline, [DS.RadiusHub] corners, 16.5 / 13.5 dp padding, 9 dp between the lines. */
@Composable
internal fun TeamBox(modifier: Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(DS.RadiusHub)
    Column(
        modifier.clip(shape).background(DS.Overlay1).border(1.dp, DS.Hairline, shape).heightIn(min = 112.5.dp).padding(horizontal = 16.5.dp, vertical = 13.5.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) { content() }
}

/** Small label of a box (draft: `.lab`, 15 sp semibold, muted). */
@Composable
internal fun TeamBoxLabel(text: String, raw: Boolean = false, color: Color = Tok.TextLow) {
    Text(text, color = color, fontSize = spx(15), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, raw = raw)
}

/** Big number of a box (draft: `.big`, Outfit 44 px = 33 sp). */
@Composable
internal fun TeamBig(text: String, color: Color = Tok.TextHi) {
    Text(raw = true, text = text, color = color, fontSize = spx(33), fontWeight = FontWeight.ExtraBold, maxLines = 1)
}

/** Result badge W / D / L (draft: `.fm`, 40 px = 30 dp, [DS.RadiusHub] corners; green, faint white, red). [letter] is 'W', 'D' or 'L'. */
@Composable
internal fun FormBadge(letter: Char, size: Dp = 30.dp) {
    val (bg, ink, key) = when (letter) {
        'W' -> Triple(DS.Success, DS.FocusInk, "S")
        'L' -> Triple(DS.Error, DS.FocusInk, "N")
        else -> Triple(DS.Overlay3, Tok.TextHi, "U")
    }
    Box(Modifier.size(size).clip(RoundedCornerShape(DS.RadiusHub)).background(bg), contentAlignment = Alignment.Center) {
        Text(Lang.tr(key).take(1).uppercase(), color = ink, fontSize = spx(14), fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false, raw = true)
    }
}

/** Row of the facts boxes: [Position] [Record] [Last 5 games] [Next game] with the draft's widths 0.8 / 1 / 1.25 / 1.45 and 10.5 dp between. */
@Composable
internal fun TeamFacts(
    rank: String, points: String, record: List<Int>, recordLabel: String, form: List<Char>, next: SportData.Game?, teamId: String,
    onNext: () -> Unit
) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.5.dp)) {
        TeamBox(Modifier.weight(0.8f).fillMaxHeight()) {
            TeamBoxLabel("Position")
            TeamBig(if (rank.isBlank()) "–" else "$rank.")
            if (points.isNotBlank()) TeamBoxLabel(points + " " + Lang.tr("Pkt"), raw = true, color = Tok.TextMid)
        }
        TeamBox(Modifier.weight(1f).fillMaxHeight()) {
            TeamBoxLabel(recordLabel, raw = true)
            Row(Modifier.padding(top = 4.5.dp), horizontalArrangement = Arrangement.spacedBy(16.5.dp)) {
                if (record.isEmpty()) TeamBig("–")
                record.forEachIndexed { i, n ->
                    TeamBig(n.toString(), if (i == 0) DS.Success else if (i == record.lastIndex && record.size > 1) DS.Error else Tok.TextHi)
                }
            }
        }
        TeamBox(Modifier.weight(1.25f).fillMaxHeight()) {
            TeamBoxLabel("Letzte 5 Spiele")
            if (form.isEmpty()) TeamBoxLabel("Keine Ergebnisse")
            else {
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp)) { form.forEach { FormBadge(it) } }
                TeamBoxLabel("neuestes rechts")
            }
        }
        // "Next game" is a link: OK opens the game (draft: the box is an <a>)
        val shape = RoundedCornerShape(DS.RadiusHub)
        var f by remember { mutableStateOf(false) }
        val sc by animateFloatAsState(if (f && next != null) focusScale(1.03f) else 1f, focusTween(), label = "teamnext")
        val ink = if (f) DS.FocusInk else Tok.TextHi
        Column(
            Modifier.weight(1.45f).fillMaxHeight().focusZoom { sc }.clip(shape)
                .background(if (f) DS.FocusFill else DS.Overlay1).border(1.dp, if (f) DS.FocusFill else DS.Hairline, shape)
                .then(if (next != null) Modifier.onFocusChanged { f = it.isFocused }.trackFocus().clickable(onClick = onNext) else Modifier)
                .heightIn(min = 112.5.dp).padding(horizontal = 16.5.dp, vertical = 13.5.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            TeamBoxLabel("Nächstes Spiel", color = if (f) DS.FocusInk.copy(alpha = 0.7f) else Tok.TextLow)
            if (next == null) TeamBoxLabel("Kein Spiel geplant", color = Tok.TextMid)
            else {
                val opp = if (next.home.id == teamId) next.away else next.home
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    LiveCrest(opp.logo, opp.abbr, 33.dp, f)
                    Text(raw = true, text = (if (next.home.id == teamId) "vs " else "@ ") + opp.name, color = ink, fontSize = spx(16.5f), fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Text(raw = true, text = dayLabel(next.start) + " · " + hhmm(next.start), color = if (f) DS.FocusInk.copy(alpha = 0.7f) else Tok.TextMid, fontSize = spx(15), fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

/** Row of "Latest results" (draft: `.row`, 45 dp, columns date | teams | score | badge): white with dark ink on focus. */
@Composable
internal fun TeamResultRow(g: SportData.Game, teamId: String, onClick: () -> Unit) {
    val r = SportFilterLogic.teamResult(teamId, g.home.id, g.away.id, g.home.score, g.away.score)
    val hide = SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state)
    HubRowFrame(45.dp, onClick) { f ->
        val ink = if (f) DS.FocusInk else Tok.TextHi
        Text(raw = true, text = dayLabel(g.start), color = if (f) DS.FocusInk.copy(alpha = 0.7f) else Tok.TextLow, fontSize = spx(15), fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.width(112.5.dp))
        Text(raw = true, text = g.home.name + " – " + g.away.name, color = ink, fontSize = spx(15.75f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(raw = true, text = scoreLine(g).takeIf { it != "vs" }.orEmpty(), color = ink, fontSize = spx(18), fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.width(112.5.dp))
        Box(Modifier.width(97.5.dp), contentAlignment = Alignment.CenterEnd) { if (r != null && !hide) FormBadge(r) }
    }
}
