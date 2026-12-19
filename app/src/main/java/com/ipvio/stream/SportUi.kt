package com.ipvio.stream

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

// Shared building blocks of the Sports Hub. They only use the existing design system
// (DS, Tok, Accent1/2, Muted, PT.Live, FilterPill, HeroButton, EmptyState, Spinner, focusGlow, focusScale).

/** 0 = upcoming, 1 = live, 2 = final, 3 = postponed, 4 = cancelled. */
internal fun statusKind(g: SportData.Game): Int = when {
    g.statusName.contains("POSTPONED", true) || g.statusName.contains("DELAY", true) -> 3
    g.statusName.contains("CANCEL", true) || g.statusName.contains("ABANDON", true) || g.statusName.contains("FORFEIT", true) -> 4
    g.state == 1 -> 1
    g.state == 2 -> 2
    else -> 0
}

/** Shared status text of a game (live minute, finished, postponed, canceled or start time). */
internal fun statusText(g: SportData.Game): String = when (statusKind(g)) {
    3 -> Lang.tr("Verschoben")
    4 -> Lang.tr("Abgesagt")
    1 -> g.detail.ifBlank { g.clock }.ifBlank { "LIVE" }
    2 -> if (g.detail.isNotBlank() && SportData.kindOf(g) != SportData.KIND_TEAM) g.detail else Lang.tr("Beendet")
    else -> hhmm(g.start)
}

/** Day and time in the chosen time zone, e.g. "Sa 26.04. 15:00". */
internal fun dayTime(sec: Long): String = if (sec <= 0) "" else dayLabel(sec) + " " + hhmm(sec)

/** Team color from ESPN ("c8102e") or null. */
internal fun teamColor(hex: String?): Color? = try {
    if (hex.isNullOrBlank()) null else Color(android.graphics.Color.parseColor("#" + hex.removePrefix("#")))
} catch (_: Exception) { null }

/** Score line "2 – 1", for upcoming games "vs". */
internal fun scoreLine(g: SportData.Game): String =
    if (SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state) && !g.solo) SportFilterLogic.HIDDEN_SCORE   // T-262f (D5): "Hide results"
    else if (g.state == 0 || (g.home.score == null && g.away.score == null)) "vs" else (g.home.score ?: "–") + " – " + (g.away.score ?: "–")

// ───────── Navigation inside the hub (pages above the tabs) ─────────

sealed class HubPage {
    class Match(val g: SportData.Game) : HubPage()
    class League(val l: SportData.League) : HubPage()
    class Team(val l: SportData.League, val t: SportData.Team) : HubPage()
    class Player(val l: SportData.League, val id: String, val name: String) : HubPage()
    class Watch(val g: SportData.Game) : HubPage()
}

/**
 * Page stack of the hub. Every page is a full-screen window over the tabs; Back closes the top page and the focus
 * returns to the element that opened it (the requester remembered via [ContentMemory]).
 */
class HubNav {
    val stack = mutableStateListOf<HubPage>()
    private val back = ArrayList<FocusRequester?>()
    var restore: FocusRequester? by mutableStateOf<FocusRequester?>(null)
        private set
    var restoreTick by mutableStateOf(0)
        private set

    fun open(p: HubPage) { back.add(ContentMemory.last); stack.add(p) }

    fun pop() {
        if (stack.isEmpty()) return
        stack.removeAt(stack.size - 1)
        restore = if (back.isNotEmpty()) back.removeAt(back.size - 1) else null
        restoreTick++
    }

    fun clear() { stack.clear(); back.clear() }
}

/** Puts the focus back on the element that opened the closed page. */
@Composable
internal fun HubFocusRestore(nav: HubNav) {
    LaunchedEffect(nav.restoreTick) {
        val r = nav.restore ?: return@LaunchedEffect
        delay(120)
        runCatching { r.requestFocus() }
    }
}

/** Full-screen page of the hub: back button, title, subtitle; [first] gets the focus when the page opens. */
@Composable
internal fun HubPageFrame(
    title: String, sub: String, onBack: () -> Unit, first: FocusRequester,
    rawTitle: Boolean = true,
    /** T-321i: false = only the back button on the top row (the Team Center draws its own header below). */
    heading: Boolean = true, content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val backReq = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            delay(60)
            if (runCatching { first.requestFocus() }.isFailure) runCatching { backReq.requestFocus() }
        }
        Column(
            Modifier.fillMaxSize().background(Bg).padding(horizontal = DS.PageX, vertical = DS.PageY),
            verticalArrangement = Arrangement.spacedBy(dpx(14))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(18))) {
                FilterPill("Zurück", false, Modifier.focusRequester(backReq), aicon = AIcon.Left) { onBack() }
                if (heading) Column(Modifier.weight(1f)) {
                    Text(title, color = Tok.TextHi, fontSize = spx(26), fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, raw = rawTitle)
                    if (sub.isNotBlank()) Text(raw = true, text = sub, color = Muted, fontSize = spx(15), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            content()
        }
    }
}

// ───────── Small parts ─────────

/** Logo or flag; while it loads (or if it is missing) the abbreviation is shown. */
@Composable
internal fun TeamLogo(url: String?, fallback: String, size: Dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        if (fallback.isNotBlank()) Text(raw = true, text = fallback.take(3).uppercase(), color = Tok.TextMid, fontSize = spx(15), fontWeight = FontWeight.Bold, maxLines = 1)
        if (url != null) AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
    }
}

/** Status chip: LIVE (with clock), upcoming (time), final, postponed, cancelled – each with its own look. */
@Composable
internal fun MatchStatus(g: SportData.Game, big: Boolean = false) {
    val k = statusKind(g)
    val fs = spx(if (big) 17 else 13)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(8))) {
        when (k) {
            1 -> {
                Box(Modifier.clip(RoundedCornerShape(DS.RadiusBadge)).border(DS.Line, DS.LiveRed.copy(alpha = 0.6f), RoundedCornerShape(DS.RadiusBadge)).padding(horizontal = dpx(8), vertical = dpx(2))) {
                    Text("LIVE", color = DS.LiveRed, fontSize = fs, fontWeight = FontWeight.ExtraBold)
                }
                Text(raw = true, text = statusText(g), color = Tok.TextHi, fontSize = fs, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            3, 4 -> Box(
                Modifier.clip(RoundedCornerShape(DS.RadiusBadge)).border(DS.Line, if (k == 3) DS.Warning else DS.Error, RoundedCornerShape(DS.RadiusBadge))
                    .padding(horizontal = dpx(8), vertical = dpx(2))
            ) { Text(raw = true, text = statusText(g), color = if (k == 3) DS.Warning else DS.Error, fontSize = fs, fontWeight = FontWeight.Bold) }
            2 -> Text(raw = true, text = statusText(g), color = Muted, fontSize = fs, fontWeight = FontWeight.Bold, maxLines = 1)
            else -> Text(raw = true, text = statusText(g), color = Accent2, fontSize = fs, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
internal fun HubSectionTitle(text: String, raw: Boolean = false, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = Tok.TextHi, fontSize = spx(21), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), raw = raw)
        if (action != null && onAction != null) FilterPill(action, false, Modifier.trackFocus(), aicon = AIcon.Right) { onAction() }
    }
}

/** Calm surface for grouped content (match summary, key events, current position …). */
@Composable
internal fun HubPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(DS.RadiusCard)).background(Tok.Card).border(DS.Line, Tok.Line, RoundedCornerShape(DS.RadiusCard)).padding(dpx(16)),
        verticalArrangement = Arrangement.spacedBy(dpx(8)), content = content
    )
}

/**
 * Focusable list row. T-116: lighter surface, no accent frame any more (DESIGN.md 3). The white row with dark ink
 * (DESIGN.md 4.1) needs the colours of every row content (also in SportLeague, SportMatch, SportWatch): later step.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FRow(
    onClick: () -> Unit = {}, modifier: Modifier = Modifier, onLong: (() -> Unit)? = null, req: FocusRequester? = null,
    /** T-262f (D5): Menu key or long OK (long press on touch) runs this, e.g. "Remind me". With it the row uses [favKeys] and [tapOrHold] instead of [onLong]. */
    onMenu: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusField)
    val bgC by animateColorAsState(if (f) RowFocus else Color.Transparent, focusTween(), label = "frow")
    Row(
        modifier.fillMaxWidth().clip(shape)
            .background(bgC)
            .onFocusChanged { f = it.isFocused }
            .then(if (req != null) Modifier.trackFocus(req) else Modifier.trackFocus())
            .then(if (onMenu != null) Modifier.favKeys(onMenu).tapOrHold(onMenu, onClick) else Modifier.combinedClickable(onClick = onClick, onLongClick = onLong))
            .heightIn(min = touchMin())   // T-224k (T5): 48 real dp on touch, 0 on TV
            .padding(horizontal = dpx(12), vertical = dpx(8)),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(12)), content = content
    )
}

/** Focusable card. T-116 (DESIGN.md 3): white 4 dp frame, no shadow. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HubCardBox(modifier: Modifier = Modifier, onLong: (() -> Unit)? = null, req: FocusRequester? = null, onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    var f by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (f) focusScale(1.05f) else 1f, focusTween(), label = "hubcard")
    val fb = animateColorAsState(if (f) DS.FocusFill else Color.Transparent, focusTween(), label = "hubb")
    val shape = RoundedCornerShape(DS.RadiusCard)
    Column(
        modifier.focusZoom { sc }.focusGlow(f, shape).clip(shape)
            .background(Tok.Card)
            .border(DS.Line, Tok.Line, shape)
            .drawnBorder(DS.PictureFocusBorder, DS.RadiusCard) { fb.value }
            .onFocusChanged { f = it.isFocused }
            .then(if (req != null) Modifier.trackFocus(req) else Modifier.trackFocus())
            .combinedClickable(onClick = onClick, onLongClick = onLong)
            .padding(dpx(14)),
        verticalArrangement = Arrangement.spacedBy(dpx(8)), content = content
    )
}

/** Small round tile with logo and name (leagues, teams, sports, favorites). */
@Composable
internal fun LogoTile(name: String, logo: String?, fallback: String, modifier: Modifier = Modifier, marked: Boolean = false, raw: Boolean = true, onClick: () -> Unit) {
    HubCardBox(modifier.width(dpx(150)), onClick = onClick) {
        Box(Modifier.fillMaxWidth().height(dpx(70)), contentAlignment = Alignment.Center) {
            TeamLogo(logo, fallback, dpx(64))
            if (marked) AppIcon(AIcon.Star, DS.Gold, Modifier.align(Alignment.TopEnd), dpx(18))
        }
        Text(raw = raw, text = name, color = Tok.TextHi, fontSize = spx(15), fontWeight = FontWeight.SemiBold, maxLines = 2,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

/** One side of a game: logo and name; the loser of a finished game is dimmed. */
@Composable
internal fun TeamName(t: SportData.Team, state: Int, modifier: Modifier, end: Boolean = false, logoSize: Int = 30) {
    val spoil = SportFilterLogic.hidesScore(SportHubPrefs.hideResults, state)   // T-262f (D5): no dimmed loser, no bold winner
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(10), if (end) Alignment.End else Alignment.Start)) {
        val label = @Composable {
            Text(
                raw = true, text = t.short, color = if (state == 2 && !t.winner && t.score != null && !spoil) Muted else Tok.TextHi,
                fontSize = spx(17), fontWeight = if (t.winner && !spoil) FontWeight.ExtraBold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = if (end) TextAlign.End else TextAlign.Start
            )
        }
        if (end) { label(); TeamLogo(t.logo, t.abbr, dpx(logoSize)) } else { TeamLogo(t.logo, t.abbr, dpx(logoSize)); label() }
    }
}

/** Card for horizontal rows (Live now, Upcoming). Field events show the leaders instead of two teams. */
@Composable
internal fun MatchCard(g: SportData.Game, hasChan: Boolean, modifier: Modifier = Modifier, compact: Boolean = false, onClick: () -> Unit) {
    if (compact) { CompactMatchCard(g, hasChan, modifier, onClick); return }
    HubCardBox(modifier.width(dpx(330)), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { MatchStatus(g) }
            if (SportHubFavs.isFavGame(g)) AppIcon(AIcon.Star, DS.Gold, size = dpx(18))
        }
        Text(raw = true, text = listOf(g.groupName, g.note).filter { it.isNotBlank() }.distinct().joinToString(" · "), color = Muted, fontSize = spx(15), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (g.solo) {
            Text(raw = true, text = g.title, color = Tok.TextHi, fontSize = spx(17), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            g.field.take(3).forEach { e ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(8))) {
                    Text(raw = true, text = e.pos, color = Accent2, fontSize = spx(15), fontWeight = FontWeight.Bold, modifier = Modifier.width(dpx(28)))
                    TeamLogo(e.flag, "", dpx(20))
                    Text(raw = true, text = e.name, color = Tok.TextHi, fontSize = spx(15), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (e.value.isNotBlank()) Text(raw = true, text = e.value, color = Tok.TextHi, fontSize = spx(15), fontWeight = FontWeight.Bold)
                }
            }
            if (g.field.isEmpty()) Text("Noch keine Ergebnisse", color = Muted, fontSize = spx(15))
        } else listOf(g.home, g.away).forEach { t ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(10))) {
                TeamName(t, g.state, Modifier.weight(1f))
                Text(raw = true, text = if (SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state)) "–" else t.score ?: "", color = Tok.TextHi, fontSize = spx(if ((t.score?.length ?: 0) > 6) 13 else 20), fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
        }
        if (hasChan) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(6))) {
            AppIcon(AIcon.Play, Accent2, size = dpx(14))
            Text("Auf deinen Sendern", color = Accent2, fontSize = spx(15), maxLines = 1)
        }
    }
}

/**
 * T-262b: compact variant of [MatchCard] for the 4-per-row grids of the Overview. The caller sets the width (weight).
 * First line: competition and status; then one line per team with the score; a play mark when a channel shows the game.
 */
@Composable
private fun CompactMatchCard(g: SportData.Game, hasChan: Boolean, modifier: Modifier, onClick: () -> Unit) {
    HubCardBox(modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(6))) {
            Text(raw = true, text = g.groupName, color = Muted, fontSize = spx(13), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (SportHubFavs.isFavGame(g)) AppIcon(AIcon.Star, DS.Gold, size = dpx(14))
            if (hasChan) AppIcon(AIcon.Play, Accent2, size = dpx(14))
        }
        MatchStatus(g)
        if (g.solo) {
            Text(raw = true, text = g.title, color = Tok.TextHi, fontSize = spx(16), fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        } else listOf(g.home, g.away).forEach { t ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(8))) {
                TeamName(t, g.state, Modifier.weight(1f), logoSize = 22)
                Text(raw = true, text = if (SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state)) "–" else t.score ?: "", color = Tok.TextHi, fontSize = spx(if ((t.score?.length ?: 0) > 6) 12 else 18), fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
        }
    }
}

/**
 * Row of a scoreboard: status | home – score – away | marks. Large numbers of games stay readable because every
 * row has the same columns. Field events show title and leader.
 */
@Composable
internal fun MatchRow(g: SportData.Game, hasChan: Boolean, timeFirst: Boolean = false, onClick: () -> Unit) {
    FRow(onClick) {
        Box(Modifier.width(dpx(150))) {
            if (timeFirst && g.state == 0 && statusKind(g) == 0) Text(raw = true, text = hhmm(g.start), color = Accent2, fontSize = spx(17), fontWeight = FontWeight.Bold)
            else MatchStatus(g)
        }
        if (g.solo) {
            Column(Modifier.weight(1f)) {
                Text(raw = true, text = listOf(g.title, g.note).filter { it.isNotBlank() }.joinToString(" · "), color = Tok.TextHi, fontSize = spx(17), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val lead = g.field.firstOrNull()
                if (lead != null) Text(raw = true, text = "1. " + lead.name + (if (lead.value.isNotBlank()) "  " + lead.value else ""), color = Muted, fontSize = spx(15), maxLines = 1)
            }
        } else {
            TeamName(g.home, g.state, Modifier.weight(1f), end = true)
            Text(
                raw = true, text = scoreLine(g), color = if (g.state == 0) Muted else Tok.TextHi,
                fontSize = spx(if ((g.home.score?.length ?: 0) > 6) 14 else 20), fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.width(dpx(if ((g.home.score?.length ?: 0) > 6) 240 else 110))
            )
            TeamName(g.away, g.state, Modifier.weight(1f))
        }
        Row(Modifier.width(dpx(64)), horizontalArrangement = Arrangement.spacedBy(dpx(8), Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            if (hasChan) AppIcon(AIcon.Play, Accent2, size = dpx(18))
            if (SportHubFavs.isFavGame(g)) AppIcon(AIcon.Star, DS.Gold, size = dpx(18))
        }
    }
}

/**
 * T-262c Live row, rebuilt in T-321a after the draft (`docs/design/sports-hub/live.html`, `.row`) and the real screenshot of 17 Dec 2026:
 * card background | competition (logo, name; status that does not fit the badge under it) | home and crest | score | crest and away |
 * minute badge | channel count. Field events (no two teams) show the title instead of the match.
 *
 * Long scores (cricket, see [SportFilterLogic.longScore]) do not fit the score column: the middle shows "vs" and each team's score
 * sits on a second line under its name, so the columns stay where they are. Focus: white row, dark ink, a small zoom (as the draft).
 * Hub-local: [FRow] stays for the other lists. OK = [onClick] (play or Match Center), long OK = [onLong] (Match Center).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LiveRow(g: SportData.Game, channels: Int, onLong: () -> Unit, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (f) focusScale(1.02f) else 1f, focusTween(), label = "liverow")
    val shape = RoundedCornerShape(DS.RadiusHub)
    val ink = if (f) DS.FocusInk else Tok.TextHi
    val sub = if (f) DS.FocusInk else Tok.TextLow
    val green = if (f) DS.FocusInk else Accent2
    val status = statusText(g)
    val note = SportFilterLogic.liveNote(status)
    val long = !g.solo && SportFilterLogic.longScore(g.home.score, g.away.score)
    Row(
        Modifier.fillMaxWidth().focusZoom { sc }.clip(shape)
            .background(if (f) DS.FocusFill else DS.Overlay1)
            .onFocusChanged { f = it.isFocused }
            .trackFocus()
            .combinedClickable(onClick = onClick, onLongClick = onLong)
            .heightIn(min = touchHeight(42.dp))
            .padding(horizontal = 13.5.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.5.dp)
    ) {
        Row(Modifier.width(150.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiveCrest(SportData.leagueOf(g)?.let { SportData.leagueLogos[it.path] }, "", 22.dp, f)
            Column(Modifier.weight(1f)) {
                Text(raw = true, text = g.groupName, color = sub, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (note != null) Text(raw = true, text = note, color = sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (g.solo) {
            Text(raw = true, text = listOf(g.title, g.note).filter { it.isNotBlank() }.joinToString(" · "), color = ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        } else {
            LiveTeam(g.home, g.state, true, if (long) (g.home.score ?: "–") else null, f, Modifier.weight(1f))
            Text(
                raw = true, text = if (long) "vs" else scoreLine(g), color = if (long) sub else ink, fontSize = if (long) 15.sp else 21.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, modifier = Modifier.width(75.dp)
            )
            LiveTeam(g.away, g.state, false, if (long) (g.away.score ?: "–") else null, f, Modifier.weight(1f))
        }
        Box(Modifier.width(57.dp), contentAlignment = Alignment.Center) {
            val bs = RoundedCornerShape(DS.RadiusHub)
            Text(raw = true, text = SportFilterLogic.liveBadge(status), color = green, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                modifier = Modifier.border(1.1.dp, green, bs).padding(horizontal = 6.dp, vertical = 1.dp))
        }
        Row(Modifier.width(120.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            // T-262f (D5): a reminder set before the kick-off keeps its bell while the game runs (running games get no "Remind me")
            if (SportAlerts.hasReminder(g.key)) AppIcon(AIcon.Bell, green, size = 14.dp)
            if (SportHubFavs.isFavGame(g)) AppIcon(AIcon.Star, if (f) DS.FocusInk else DS.Gold, size = 14.dp)
            if (channels > 0) {
                AppIcon(AIcon.Play, green, size = 13.5.dp)
                Text(raw = true, text = Lang.tr(if (channels == 1) "1 Sender" else "$channels Sender"), color = green, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else if (ChannelPendingLogic.showNone(channels, LocalMatchPending.current)) Text(raw = true, text = Lang.tr("Kein Sender"), color = sub, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** T-321a: one side of a Live row: name next to the crest ([end] = name left of the crest), the team's score under the name when [score] is given. */
@Composable
private fun LiveTeam(t: SportData.Team, state: Int, end: Boolean, score: String?, focused: Boolean, modifier: Modifier) {
    val ink = if (focused) DS.FocusInk else Tok.TextHi
    val spoil = SportFilterLogic.hidesScore(SportHubPrefs.hideResults, state)
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp, if (end) Alignment.End else Alignment.Start)) {
        val label = @Composable {
            Column(horizontalAlignment = if (end) Alignment.End else Alignment.Start, modifier = Modifier.weight(1f, fill = false)) {
                Text(raw = true, text = t.short, color = ink, fontSize = 16.sp, fontWeight = if (t.winner && !spoil) FontWeight.ExtraBold else FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = if (end) TextAlign.End else TextAlign.Start)
                if (score != null) Text(raw = true, text = score, color = if (focused) DS.FocusInk else Tok.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = if (end) TextAlign.End else TextAlign.Start)
            }
        }
        if (end) { label(); LiveCrest(t.logo, t.abbr, 30.dp, focused) } else { LiveCrest(t.logo, t.abbr, 30.dp, focused); label() }
    }
}

/** T-321a: round crest of the Live row (draft: `.crest`): faint disc and hairline, the abbreviation until the logo is there; dark on the white focus row. */
@Composable
internal fun LiveCrest(url: String?, abbr: String, size: Dp, focused: Boolean) {
    val ink = if (focused) DS.FocusInk else Tok.TextHi
    // T-321d: the abbreviation is only a stand-in; behind a logo with a transparent background it showed through (real screenshot: "CHA", "PRE" behind the league logos)
    var loaded by remember(url) { mutableStateOf(false) }
    Box(
        Modifier.size(size).clip(CircleShape).background(if (focused) DS.FocusInk.copy(alpha = 0.06f) else DS.Overlay1)
            .border(1.dp, if (focused) DS.FocusInk.copy(alpha = 0.25f) else DS.Hairline, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (abbr.isNotBlank() && !loaded) Text(raw = true, text = abbr.take(3).uppercase(), color = ink, fontSize = (size.value * 0.32f).sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        if (url != null) AsyncImage(url, null, Modifier.fillMaxSize().padding(size / 8), contentScale = ContentScale.Fit, onSuccess = { loaded = true })
    }
}

// ───────── T-321d: Overview pieces (hub-local; FRow, HubCardBox, LogoTile and MatchCard stay for the other screens) ─────────

/**
 * Card of the Overview grids (draft: `.card`): faint fill, hairline, [DS.RadiusHub] corners. Focus: white frame (draft: 4 px), zoom 1.04.
 * [minHeight] in dp; the content sits in a column with 10.5 / 7.5 dp padding and 4.5 dp between the lines.
 */
@Composable
internal fun HubCardFrame(
    modifier: Modifier, minHeight: Dp, onClick: () -> Unit, padH: Dp = 10.5.dp,
    /** T-321g: [padV] / [gap] 0 and [exact] = true for a card whose parts reach the edges (channel tile); [exact] makes [minHeight] the height. */
    padV: Dp = 7.5.dp, gap: Dp = 4.5.dp, exact: Boolean = false, content: @Composable ColumnScope.() -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (f) focusScale(1.04f) else 1f, focusTween(), label = "hubframe")
    val shape = RoundedCornerShape(DS.RadiusHub)
    Column(
        modifier.focusZoom { sc }.clip(shape)
            .background(DS.Overlay1)
            .border(1.dp, DS.Hairline, shape)
            .drawnBorder(DS.PictureFocusBorder, DS.RadiusHub) { if (f) DS.FocusFill else Color.Transparent }
            .onFocusChanged { f = it.isFocused }
            .trackFocus()
            .clickable(onClick = onClick)
            .then(if (exact) Modifier.height(touchHeight(minHeight)) else Modifier.heightIn(min = touchHeight(minHeight)))
            .padding(horizontal = padH, vertical = padV),
        verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically), content = content
    )
}

/** Row of the Overview lists (draft: `.row`): card fill, white with dark ink on focus (as [LiveRow]); [content] gets the focus state for its ink. */
@Composable
internal fun HubRowFrame(
    minHeight: Dp, onClick: () -> Unit, fill: Color = DS.Overlay1,
    /** T-321g: Menu key or long OK (long press on touch) runs this, e.g. "Remind me" (same handling as [FRow] and [ScheduleRow]). */
    onMenu: (() -> Unit)? = null, content: @Composable RowScope.(Boolean) -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (f) focusScale(1.02f) else 1f, focusTween(), label = "hubrow")
    val shape = RoundedCornerShape(DS.RadiusHub)
    Row(
        Modifier.fillMaxWidth().focusZoom { sc }.clip(shape)
            .background(if (f) DS.FocusFill else fill)
            .onFocusChanged { f = it.isFocused }
            .trackFocus()
            .then(if (onMenu != null) Modifier.favKeys(onMenu).tapOrHold(onMenu, onClick) else Modifier.clickable(onClick = onClick))
            .heightIn(min = touchHeight(minHeight))
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.5.dp)
    ) { content(f) }
}

/** Cards in rows of [per]; the last row is filled with empty space so every card keeps the same width. Gap 9 dp (draft 12 px). */
@Composable
internal fun <T> HubGrid(items: List<T>, per: Int = 4, card: @Composable (T, Modifier) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        SportFilterLogic.rows(items, per).forEach { r ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                r.forEach { card(it, Modifier.weight(1f)) }
                repeat(per - r.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * "Live now" card (draft: 4 per row): competition and minute badge on top, then one line per team (crest, name, score).
 * A long cricket score is cut to the runs ([SportFilterLogic.cardScore]); the full score is on the Live tab. Field events show the title.
 */
@Composable
internal fun HubLiveCard(g: SportData.Game, modifier: Modifier, onClick: () -> Unit) {
    val hide = SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state)
    HubCardFrame(modifier, 88.dp, onClick) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(raw = true, text = g.groupName, color = Tok.TextLow, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (SportHubFavs.isFavGame(g)) AppIcon(AIcon.Star, DS.Gold, size = 12.dp)
            Text(raw = true, text = SportFilterLogic.liveBadge(statusText(g)), color = Accent2, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                modifier = Modifier.border(1.1.dp, Accent2, RoundedCornerShape(DS.RadiusHub)).padding(horizontal = 6.dp, vertical = 0.5.dp))
        }
        if (g.solo) Text(raw = true, text = g.title, color = Tok.TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        else listOf(g.home, g.away).forEach { t ->
            val score = if (hide) "–" else SportFilterLogic.cardScore(t.score)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                LiveCrest(t.logo, t.abbr, 22.5.dp, false)
                Text(raw = true, text = t.short, color = Tok.TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(raw = true, text = score, color = Tok.TextHi, fontSize = if (score.length > SportFilterLogic.LONG_SCORE) 12.sp else 16.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }
    }
}

/**
 * Card of "Today's results" (draft: 48 dp high, name left, score right). A long score (cricket) goes on a second line under the names, as on
 * the Live tab, so the names are not cut to make room. Field events show the title and the result text.
 */
@Composable
internal fun HubResultCard(g: SportData.Game, modifier: Modifier, onClick: () -> Unit) {
    val name = if (g.solo) g.title else g.home.short + " – " + g.away.short
    val long = !g.solo && SportFilterLogic.longScore(g.home.score, g.away.score) && !SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state)
    HubCardFrame(modifier, 48.dp, onClick) {
        if (g.solo || long) {
            Text(raw = true, text = name, color = Tok.TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(raw = true, text = if (g.solo) statusText(g) else scoreLine(g), color = Tok.TextLow, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
            Text(raw = true, text = name, color = Tok.TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(raw = true, text = scoreLine(g), color = Tok.TextHi, fontSize = 16.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
    }
}

/**
 * League tile (draft: 69 dp high, round mark 39 dp, name, then "2 live · 9 today"). [line] is the translated count line; its live part is red
 * when a game runs. Before: 150 dp tiles in a scrolling row that the screen edge cut, with the abbreviation behind the logo.
 */
@Composable
internal fun HubLeagueTile(l: SportData.League, line: String, live: Boolean, fav: Boolean, modifier: Modifier, onClick: () -> Unit) {
    HubCardFrame(modifier, 69.dp, onClick) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.5.dp)) {
            LiveCrest(SportData.leagueLogos[l.path], SportFilterLogic.leagueAbbr(l.name), 39.dp, false)
            Column(Modifier.weight(1f)) {
                Text(raw = true, text = l.name, color = Tok.TextHi, fontSize = 15.75.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (line.isNotBlank()) {
                    val (a, b) = if (live) SportFilterLogic.splitLeagueLine(line) else ("" to line)
                    Row { 
                        if (a.isNotEmpty()) Text(raw = true, text = a, color = DS.LiveRed, fontSize = 13.5.sp, maxLines = 1, softWrap = false)
                        Text(raw = true, text = b, color = Tok.TextLow, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (fav) AppIcon(AIcon.Star, DS.Gold, size = 13.5.dp)
        }
    }
}

// ───────── T-321f: Leagues and Teams pieces (hub-local; LogoTile, HubCardBox, FRow and standingsItems stay for the other screens) ─────────

/**
 * Tile of the Leagues and Teams grids (draft: `.tile`): round crest, name in up to two centred lines, star badge top right for a favourite.
 * Same card as the Overview ([HubCardFrame]: faint fill, hairline, [DS.RadiusHub], focus = white frame and zoom 1.04). The crest is [LiveCrest]:
 * the abbreviation shows only until the logo has loaded, so it no longer sits behind transparent logos (real screenshot: "CHA", "PRE").
 * [crest] and [minHeight] in dp (Leagues 39 / 96, Teams 43.5 / 93); the name is cut at two lines. [name] is shown as given.
 */
@Composable
internal fun HubTile(name: String, logo: String?, abbr: String, fav: Boolean, crest: Dp, minHeight: Dp, modifier: Modifier, onClick: () -> Unit) {
    HubCardFrame(modifier, minHeight, onClick, padH = 3.dp) {
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
                LiveCrest(logo, abbr, crest, false)
                Text(raw = true, text = name, color = Tok.TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            if (fav) Box(
                Modifier.align(Alignment.TopEnd).offset(x = (-3).dp, y = (-1.5).dp).size(22.5.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) { AppIcon(AIcon.Star, DS.Gold, size = 13.5.dp) }
        }
    }
}

/**
 * Standings of one group for the Leagues tab (draft: `.tr`): header row in the muted ink (# / Team / the columns of the provider), then rows of
 * 31.5 dp with a crest of 24 dp, every second row striped, the last column bold (draft: Pts). White row with dark ink on focus ([HubRowFrame]).
 * The group name is drawn as a small heading only with several groups ([groupCount], e.g. conferences, see [SportFilterLogic.showGroupName]); with one group the name is the season title and the
 * dropdown above already names the league. [onTeam] opens the Team Center. The shared [standingsItems] of the League and Team Center stay as they are.
 */
internal fun LazyListScope.hubStandingsItems(grp: SportStandings.Group, groupCount: Int, onTeam: ((SportData.Team) -> Unit)?) {
    val n = grp.cols.size
    val colW = SportFilterLogic.standingsColDp(n).dp
    val fs = SportFilterLogic.standingsFontSp(n).sp
    if (SportFilterLogic.showGroupName(groupCount, grp.name)) item(key = "n" + grp.name) {
        Text(raw = true, text = grp.name, color = Accent2, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(start = 12.dp, top = 9.dp, bottom = 3.dp))
    }
    item(key = "h" + grp.name + n) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(raw = true, text = "#", color = Tok.TextLow, fontSize = fs, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(22.5.dp + 10.5.dp))
            Text("Team", color = Tok.TextLow, fontSize = fs, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
            grp.cols.forEach { c -> Text(raw = true, text = c, color = Tok.TextLow, fontSize = fs, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, textAlign = TextAlign.End, modifier = Modifier.width(colW)) }
        }
    }
    items(grp.rows.size) { i ->
        val r = grp.rows[i]
        HubRowFrame(31.5.dp, { onTeam?.invoke(r.team) }, if (i % 2 == 1) DS.Overlay1 else Color.Transparent) { f ->
            Text(raw = true, text = r.rank, color = if (f) DS.FocusInk else Tok.TextLow, fontSize = fs, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, modifier = Modifier.width(22.5.dp))
            LiveCrest(r.team.logo, r.team.abbr, 24.dp, f)
            Text(raw = true, text = r.team.short, color = if (f) DS.FocusInk else Tok.TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (SportFavs.has(r.team)) AppIcon(AIcon.Star, if (f) DS.FocusInk else DS.Gold, size = 12.dp)
            Row {
                r.cells.forEachIndexed { k, c ->
                    Text(raw = true, text = c, color = if (f) DS.FocusInk else Tok.TextHi, fontSize = fs, fontWeight = if (k == r.cells.lastIndex) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1, softWrap = false, textAlign = TextAlign.End, modifier = Modifier.width(colW))
                }
            }
        }
    }
}

// ───────── T-321g: Favorites and Channels pieces (hub-local; FRow, HubCardBox, LogoTile stay for the other screens) ─────────

/**
 * "Add" tile at the end of the favourite teams (draft: `.add`): dashed outline, plus sign and the text under it. Focus: white fill, dark ink.
 * [height] in dp (the cards next to it are 160 dp). The text is a German key (translated).
 */
@Composable
internal fun HubAddTile(height: Dp, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusHub)
    val ink = if (f) DS.FocusInk else Tok.TextMid
    val dash = if (f) DS.FocusFill else Color.White.copy(alpha = 0.25f)
    Column(
        modifier
            .height(touchHeight(height))
            .clip(shape)
            .background(if (f) DS.FocusFill else Color.Transparent)
            .drawBehind {
                val w = 1.5.dp.toPx()
                drawRoundRect(
                    dash, topLeft = Offset(w / 2f, w / 2f), size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(DS.RadiusHub.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(w, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.5.dp.toPx())))
                )
            }
            .onFocusChanged { f = it.isFocused }
            .trackFocus()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterVertically)
    ) {
        AppIcon(AIcon.Plus, ink, size = 27.dp)
        Text("Hinzufügen", color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/**
 * Row of "Next games of your teams and leagues" (draft: day and time in bold | teams | competition | channels in light green, 42 dp, card fill).
 * White row with dark ink on focus ([HubRowFrame]). [whenText] is already in the user's language ([SportFilterLogic.favWhen]);
 * [channels] 0 leaves the last column empty (as before). OK = [onClick].
 */
@Composable
internal fun HubFavNextRow(g: SportData.Game, whenText: String, channels: Int, onClick: () -> Unit) {
    HubRowFrame(42.dp, onClick) { f ->
        Text(raw = true, text = whenText, color = if (f) DS.FocusInk else Tok.TextHi, fontSize = if (whenText.length > 11) 15.sp else 16.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.width(130.dp))
        Text(raw = true, text = if (g.solo) listOf(g.title, g.note).filter { it.isNotBlank() }.joinToString(" · ") else g.home.short + " – " + g.away.short,
            color = if (f) DS.FocusInk else Tok.TextHi, fontSize = 15.75.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(raw = true, text = g.groupName, color = if (f) DS.FocusInk else Tok.TextLow, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(142.dp))
        Box(Modifier.width(98.dp), contentAlignment = Alignment.CenterEnd) {
            if (channels > 0) Text(raw = true, text = Lang.tr(if (channels == 1) "1 Sender" else "$channels Sender"), color = if (f) DS.FocusInk else Accent2, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Tile of a running sports show (draft: `.ch`, 150 px = 112.5 dp): the channel name centred on a faint field, a hairline, then the show and its
 * start and end, and a thin accent line along the foot that shows how far the show is ([progress] 0..1). Same card as the Overview
 * ([HubCardFrame]: faint fill, hairline, white frame and zoom 1.04 on focus). [channel], [show] and [time] are shown as given.
 */
@Composable
internal fun HubChannelTile(channel: String, show: String, time: String, progress: Float, modifier: Modifier, onClick: () -> Unit) {
    HubCardFrame(modifier, 112.5.dp, onClick, padH = 0.dp, padV = 0.dp, gap = 0.dp, exact = true) {
        Box(Modifier.weight(1f).fillMaxWidth().background(Color.White.copy(alpha = 0.04f)).padding(horizontal = 7.5.dp), contentAlignment = Alignment.Center) {
            Text(raw = true, text = channel, color = Tok.TextMid, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(DS.Hairline))
        Column(Modifier.fillMaxWidth().padding(start = 10.5.dp, end = 10.5.dp, top = 6.dp, bottom = 6.dp)) {
            Text(raw = true, text = show, color = Tok.TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(raw = true, text = time, color = Tok.TextLow, fontSize = 15.sp, maxLines = 1)
        }
        Box(Modifier.fillMaxWidth().height(2.25.dp)) { Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(AccentMark)) }
    }
}

/**
 * Row of "Upcoming broadcasts" (draft: time | competition | show | channel | bell, 45 dp, card fill, 6 dp between rows).
 * [day] is a small day label under the time when the show is not today. Bell: muted, in the accent colour when a reminder is set.
 * White row with dark ink on focus. OK = [onClick] (plays the channel), Menu key or long OK = [onMenu] (reminder).
 */
@Composable
internal fun HubBroadcastRow(time: String, day: String?, category: String, title: String, channel: String, reminder: Boolean, onMenu: () -> Unit, onClick: () -> Unit) {
    HubRowFrame(45.dp, onClick, onMenu = onMenu) { f ->
        val sub = if (f) DS.FocusInk else Tok.TextLow
        Column(Modifier.width(84.dp)) {
            Text(raw = true, text = time, color = if (f) DS.FocusInk else Tok.TextHi, fontSize = if (time.length > 5) 15.sp else 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            if (day != null) Text(raw = true, text = day, color = sub, fontSize = 12.sp, maxLines = 1, softWrap = false)
        }
        Text(raw = true, text = category, color = sub, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(126.dp))
        Text(raw = true, text = title, color = if (f) DS.FocusInk else Tok.TextHi, fontSize = 15.75.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(raw = true, text = channel, color = sub, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(187.5.dp))
        AppIcon(AIcon.Bell, if (f) DS.FocusInk else if (reminder) Accent2 else Tok.TextMid, size = 18.dp)
    }
}

/** Row of "Your games today" (draft: time or minute, names, score): [onClick] is the usual OK on a game. */
@Composable
internal fun HubTodayRow(g: SportData.Game, onClick: () -> Unit) {
    HubRowFrame(43.5.dp, onClick) { f ->
        val kind = statusKind(g)
        val status = statusText(g)
        val lead = when (kind) { 1 -> SportFilterLogic.liveBadge(status); 0 -> status; else -> SportFilterLogic.scheduleLead(kind, status)?.badge ?: status }
        Text(raw = true, text = lead, color = if (f) DS.FocusInk else if (kind == 1) Accent2 else Tok.TextHi, fontSize = if (kind in 2..4) 13.5.sp else 15.75.sp,
            fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.width(52.5.dp))
        Text(raw = true, text = if (g.solo) g.title else g.home.short + " – " + g.away.short, color = if (f) DS.FocusInk else Tok.TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (g.state != 0 && !g.solo) Text(raw = true, text = scoreLine(g), color = if (f) DS.FocusInk else Tok.TextLow, fontSize = 15.sp, maxLines = 1, softWrap = false)
    }
}

/** Row of "Coming up" (draft: time | competition | teams | channels): the same columns in every row. [channels] from the background count. */
@Composable
internal fun HubUpcomingRow(g: SportData.Game, channels: Int, onClick: () -> Unit) {
    HubRowFrame(42.dp, onClick) { f ->
        val sub = if (f) DS.FocusInk else Tok.TextLow
        val green = if (f) DS.FocusInk else Accent2
        val time = hhmm(g.start)
        Text(raw = true, text = time, color = if (f) DS.FocusInk else Tok.TextHi, fontSize = if (time.length > 5) 13.5.sp else 16.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.width(66.dp))
        Text(raw = true, text = g.groupName, color = sub, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(150.dp))
        Text(raw = true, text = if (g.solo) g.title else g.home.short + " – " + g.away.short, color = if (f) DS.FocusInk else Tok.TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Row(Modifier.width(110.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            if (SportHubFavs.isFavGame(g)) AppIcon(AIcon.Star, if (f) DS.FocusInk else DS.Gold, size = 14.dp)
            if (channels > 0) {
                AppIcon(AIcon.Play, green, size = 13.5.dp)
                Text(raw = true, text = Lang.tr(if (channels == 1) "1 Sender" else "$channels Sender"), color = green, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else if (ChannelPendingLogic.showNone(channels, LocalMatchPending.current)) Text(raw = true, text = Lang.tr("Kein Sender"), color = sub, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Featured game of the Overview (draft: two sides). Left: status and competition on one line, the two names, the channel line, the buttons.
 * Right: crests with the score between (a long cricket score as "vs" with both scores under the crests). The competition title is one line
 * with an ellipsis (before: a long title ran to the panel edge). [chans] are the stored channels (never resolved while composing).
 */
@Composable
internal fun HubHero(g: SportData.Game, chans: List<Item>, onWatch: () -> Unit, onOpen: () -> Unit) {
    val shape = RoundedCornerShape(DS.RadiusHub)
    val a = teamColor(g.home.color) ?: Accent1
    val b = teamColor(g.away.color) ?: Accent2
    val kind = statusKind(g)
    val status = statusText(g)
    val long = !g.solo && SportFilterLogic.longScore(g.home.score, g.away.score) && !SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state)
    Row(
        Modifier.fillMaxWidth().height(189.dp).clip(shape).background(Tok.Card)
            .drawBehind {
                drawRect(Brush.radialGradient(listOf(a.copy(alpha = 0.28f), Color.Transparent), center = Offset(size.width * 0.72f, size.height / 2), radius = size.width * 0.30f))
                drawRect(Brush.radialGradient(listOf(b.copy(alpha = 0.18f), Color.Transparent), center = Offset(size.width * 0.92f, size.height / 2), radius = size.width * 0.28f))
            }
            .border(1.dp, DS.Hairline, shape).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.5.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                if (kind == 1) {
                    Box(Modifier.size(6.75.dp).clip(CircleShape).background(DS.LiveRed))
                    Text("LIVE", color = DS.LiveRed, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    if (status != "LIVE") Text(raw = true, text = status, color = Accent2, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                } else Text(raw = true, text = if (kind == 0) dayTime(g.start) else status, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                    color = when (kind) { 0 -> Accent2; 3 -> DS.Warning; 4 -> DS.Error; else -> Tok.TextMid })
                Box(Modifier.width(1.dp).height(14.dp).background(DS.GlassLine))
                Text(raw = true, text = listOf(g.groupName, g.note).filter { it.isNotBlank() }.distinct().joinToString(" · "), color = Tok.TextMid, fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (SportHubFavs.isFavGame(g)) AppIcon(AIcon.Star, DS.Gold, size = 15.dp)
            }
            if (g.solo) Text(raw = true, text = g.title, color = Tok.TextHi, fontSize = 21.75.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            else Column {
                Text(raw = true, text = g.home.name, color = Tok.TextHi, fontSize = 21.75.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(raw = true, text = "vs " + g.away.name, color = Tok.TextHi, fontSize = 21.75.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val line = when {
                chans.isEmpty() -> g.venue
                chans.size == 1 -> chans[0].title
                else -> chans[0].title + " · " + Lang.tr("+{0} Sender").replace("{0}", (chans.size - 1).toString())
            }
            if (line.isNotBlank()) Text(raw = true, text = line, color = Tok.TextMid, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                if (chans.isNotEmpty()) HubButton("Live ansehen", AIcon.Play, true) { onWatch() }
                else if (ChannelPendingLogic.showNone(chans.size, LocalMatchPending.current)) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppIcon(AIcon.Info, Muted, size = 15.dp)
                    Text("Kein passender Sender gefunden", color = Muted, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                HubButton("Match Center", AIcon.Info, false) { onOpen() }
            }
        }
        if (!g.solo) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                LiveCrest(g.home.logo, g.home.abbr, 54.dp, false)
                Text(
                    raw = true, text = if (long) "vs" else if (kind == 0) hhmm(g.start) else scoreLine(g), color = if (long) Tok.TextLow else Tok.TextHi,
                    fontSize = if (long) 18.sp else 30.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false
                )
                LiveCrest(g.away.logo, g.away.abbr, 54.dp, false)
            }
            if (long) listOf(g.home, g.away).forEach { t ->
                Text(raw = true, text = t.abbr.ifBlank { t.short.take(3).uppercase() } + " " + (t.score ?: "–"), color = Tok.TextMid, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
        }
    }
}

/** Header of a competition group with logo, LIVE marker and number of games. */
@Composable
internal fun CompetitionHeader(name: String, logo: String?, live: Int, total: Int) {
    Row(Modifier.fillMaxWidth().padding(top = dpx(10), start = dpx(12), end = dpx(12)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(10))) {
        if (logo != null) TeamLogo(logo, "", dpx(26))
        Text(raw = true, text = name, color = Tok.TextHi, fontSize = spx(18), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (live > 0) Text("LIVE", color = DS.LiveRed, fontSize = spx(15), fontWeight = FontWeight.ExtraBold)
        Text(if (total == 1) "1 Spiel" else "$total Spiele", color = Muted, fontSize = spx(15))
    }
}

/** Pills for the hub tabs; [first] marks the pill that gets the focus when a page opens. */
@Composable
internal fun HubTabs(tabs: List<String>, cur: String, first: FocusRequester? = null, modifier: Modifier = Modifier, onSel: (String) -> Unit) {
    LazyRow(modifier, horizontalArrangement = Arrangement.spacedBy(dpx(10)), contentPadding = PaddingValues(vertical = dpx(4))) {
        itemsIndexed(tabs, key = { _, t -> t }) { i, t ->
            FilterPill(t, cur == t, if (i == 0 && first != null) Modifier.focusRequester(first) else Modifier.trackFocus()) { onSel(t) }
        }
    }
}

/** Sport filter: "All" plus the ten sports; [counts] shows how many games each sport has (null = no counts). */
@Composable
internal fun SportFilter(
    sel: String?, counts: Map<String, Int>?,
    /** Requester for the first pill ("Alle"): target of Down from the tab bar. */
    firstReq: FocusRequester? = null,
    /** Target of Down from every pill (e.g. the competition row below), null = default search. */
    down: FocusRequester? = null,
    modifier: Modifier = Modifier,
    /** Space before the first pill (smaller when the filter sits next to the date stepper). */
    startPad: Dp = DS.PageX,
    onSel: (String?) -> Unit
) {
    val dn = if (down != null) Modifier.focusProperties { this.down = down } else Modifier
    // Cleaner (maintainer, 23 Nov 2026): with counts, only the sports that have games are shown (plus the chosen one),
    // not all ten with many empty ones
    val sports = SportData.SPORTS.filter { counts == null || (counts[it.key] ?: 0) > 0 || it.key == sel }
    LazyRow(modifier, horizontalArrangement = Arrangement.spacedBy(dpx(10)), contentPadding = PaddingValues(start = startPad, end = DS.PageX, top = dpx(4), bottom = dpx(4))) {
        item(key = "all") { FilterPill("Alle", sel == null, (if (firstReq != null) Modifier.trackFocus(firstReq) else Modifier.trackFocus()).then(dn)) { onSel(null) } }
        items(sports, key = { it.key }) { s ->
            val n = counts?.get(s.key)
            FilterPill(Lang.tr(s.label) + (if (n != null && n > 0) "  $n" else ""), sel == s.key, Modifier.trackFocus().then(dn), raw = true) { onSel(if (sel == s.key) null else s.key) }
        }
    }
}

/**
 * Sport choice as ONE button with a list (maintainer, 23 Nov 2026: the rows of filter pills looked too busy).
 * The list has "All sports" and the sports with games, each with its number of games ([counts] null = all sports, no numbers).
 */
@Composable
internal fun SportDropdown(sel: String?, counts: Map<String, Int>?, modifier: Modifier = Modifier, onSel: (String?) -> Unit) {
    val sports = SportData.SPORTS.filter { counts == null || (counts[it.key] ?: 0) > 0 || it.key == sel }
    val labels = listOf(Lang.tr("Alle Sportarten")) + sports.map { s ->
        Lang.tr(s.label) + (counts?.get(s.key)?.takeIf { it > 0 }?.let { "  ·  $it" } ?: "")
    }
    val cur = sports.indexOfFirst { it.key == sel }.let { if (it < 0) 0 else it + 1 }
    DropdownPill("Sport", labels[cur], labels, cur, active = sel != null, modifier = modifier, icon = FIcon.Genre) { i ->
        onSel(if (i == 0) null else sports[i - 1].key)
    }
}

/**
 * Compact date choice (maintainer, 23 Nov 2026: the hub was too cluttered): previous day, the chosen day as text
 * ("Today · Mon 23.11."), next day, and "Today" only when another day is shown. Replaces the bar of nine pills.
 */
@Composable
internal fun DateStepper(day: Int, range: IntRange, onDay: (Int) -> Unit) {
    val sec = System.currentTimeMillis() / 1000 + day * 86_400L
    val rel = when (day) { -1 -> Lang.tr("Gestern"); 0 -> Lang.tr("Heute"); 1 -> Lang.tr("Morgen"); else -> null }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(8))) {
        FilterPill("", false, Modifier.trackFocus(), aicon = AIcon.Left) { onDay((day - 1).coerceIn(range)) }
        Text(raw = true, text = (if (rel != null) "$rel · " else "") + dayLabel(sec), color = Color.White, fontSize = spx(17),
            fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.widthIn(min = dpx(150)), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        FilterPill("", false, Modifier.trackFocus(), aicon = AIcon.Right) { onDay((day + 1).coerceIn(range)) }
        if (day != 0) FilterPill("Heute", false, Modifier.trackFocus(), aicon = AIcon.Catchup) { onDay(0) }
    }
}

/**
 * Date bar: previous/next, seven days around the chosen one, "Today". [day] is the offset to today.
 * T-262d: with [chips] (offsets) the bar shows exactly these day chips (Yesterday, Today, Tomorrow, weekdays) and a
 * calendar button that lists the whole [range]; arrows and the extra "Today" button are then not needed.
 */
@Composable
internal fun DateSelector(day: Int, range: IntRange, chips: List<Int>? = null, onDay: (Int) -> Unit) {
    val days = chips ?: ((day - 3)..(day + 3)).map { it.coerceIn(range) }.distinct()
    // With chips the row scrolls sideways (8 chips and the calendar button may not fit a phone)
    Row((if (chips != null) Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()) else Modifier.fillMaxWidth()).padding(horizontal = DS.PageX),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(10))) {
        if (chips == null) FilterPill("", false, Modifier.trackFocus(), aicon = AIcon.Left) { onDay((day - 1).coerceIn(range)) }
        days.forEach { d ->
            val sec = System.currentTimeMillis() / 1000 + d * 86_400L
            val label = when (d) { -1 -> Lang.tr("Gestern"); 0 -> Lang.tr("Heute"); 1 -> Lang.tr("Morgen"); else -> dayLabel(sec) }
            FilterPill(label, d == day, Modifier.trackFocus(), raw = true) { onDay(d) }
        }
        if (chips == null) {
            FilterPill("", false, Modifier.trackFocus(), aicon = AIcon.Right) { onDay((day + 1).coerceIn(range)) }
            Spacer(Modifier.weight(1f))
            FilterPill("Heute", day == 0, Modifier.trackFocus(), aicon = AIcon.Catchup) { onDay(0) }
        } else {
            // Calendar button: the whole range (-7..14), the chosen day is marked
            val all = range.toList()
            val labels = all.map { d ->
                val sec = System.currentTimeMillis() / 1000 + d * 86_400L
                when (d) { -1 -> Lang.tr("Gestern") + " · "; 0 -> Lang.tr("Heute") + " · "; 1 -> Lang.tr("Morgen") + " · "; else -> "" } + dayLabel(sec)
            }
            DropdownPill("Datum", dayLabel(System.currentTimeMillis() / 1000 + day * 86_400L), labels, all.indexOf(day).coerceAtLeast(0),
                active = day !in chips, modifier = Modifier.trackFocus(), icon = FIcon.Year) { onDay(all[it]) }
        }
    }
}

/** T-262f (D5) "Remind me" on a game: sets or removes the reminder (about ten minutes before the start) and says which happened. */
internal fun toggleGameReminder(ctx: android.content.Context, g: SportData.Game) {
    val label = if (g.solo) g.title.ifBlank { g.groupName } else g.home.short + " – " + g.away.short
    val on = SportAlerts.toggleReminder(ctx, g.key, g.start, label)
    AppToast.show(ctx, Lang.tr(if (on) "Erinnerung gesetzt" else "Erinnerung entfernt"))
}

/**
 * T-262d Schedule row, rebuilt in T-321c after the draft (`schedule.html`, `.row`) the same way as [LiveRow]: a card row (faint fill,
 * [DS.RadiusHub] corners, 42 dp), white with dark ink and scale 1.02 on focus. Columns: first column (kick-off time, or one outlined badge
 * for live, final, postponed and cancelled games, see [SportFilterLogic.scheduleLead]) | competition (logo, name, a long status small under
 * it) | home and crest, score or "–", crest and away | bell, star, channel count in green ("No channel" grey). A cricket-length score
 * goes under each team name ([SportFilterLogic.longScore]), as on Live. Field events show the title instead of the match.
 * OK opens the Match Center ([onClick]); Menu or long OK runs [onMenu] ("Remind me", only for games that have not started).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ScheduleRow(g: SportData.Game, channels: Int, onMenu: (() -> Unit)? = null, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (f) focusScale(1.02f) else 1f, focusTween(), label = "schedrow")
    val shape = RoundedCornerShape(DS.RadiusHub)
    val ink = if (f) DS.FocusInk else Tok.TextHi
    val sub = if (f) DS.FocusInk else Tok.TextLow
    val green = if (f) DS.FocusInk else Accent2
    val kind = statusKind(g)
    val lead = SportFilterLogic.scheduleLead(kind, statusText(g))
    val long = !g.solo && SportFilterLogic.longScore(g.home.score, g.away.score)
    val noScore = g.state == 0 || (g.home.score == null && g.away.score == null)
    Row(
        Modifier.fillMaxWidth().focusZoom { sc }.clip(shape)
            .background(if (f) DS.FocusFill else DS.Overlay1)
            .onFocusChanged { f = it.isFocused }
            .trackFocus()
            .then(if (onMenu != null) Modifier.favKeys(onMenu).tapOrHold(onMenu, onClick) else Modifier.combinedClickable(onClick = onClick))
            .heightIn(min = touchHeight(42.dp))
            .padding(horizontal = 13.5.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.5.dp)
    ) {
        Box(Modifier.width(78.dp)) {
            if (lead == null) {
                val t = hhmm(g.start)
                // 12-hour clock ("03:30 PM") is longer than the column: smaller then
                Text(raw = true, text = t, color = ink, fontSize = if (t.length > 5) 15.sp else 19.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            } else {
                val c = when (kind) { 1 -> green; 3 -> if (f) DS.FocusInk else DS.Warning; 4 -> if (f) DS.FocusInk else DS.Error; else -> sub }
                Text(raw = true, text = lead.badge, color = c, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                    modifier = Modifier.border(1.1.dp, c, RoundedCornerShape(DS.RadiusHub)).padding(horizontal = 6.dp, vertical = 1.dp))
            }
        }
        Row(Modifier.width(150.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiveCrest(SportData.leagueOf(g)?.let { SportData.leagueLogos[it.path] }, "", 22.dp, f)
            Column(Modifier.weight(1f)) {
                Text(raw = true, text = g.groupName, color = sub, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (lead?.note != null) Text(raw = true, text = lead.note, color = sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (g.solo) {
            Text(raw = true, text = listOf(g.title, g.note).filter { it.isNotBlank() }.joinToString(" · "), color = ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        } else {
            LiveTeam(g.home, g.state, true, if (long) (g.home.score ?: "–") else null, f, Modifier.weight(1f))
            Text(
                raw = true, text = if (long) "vs" else if (noScore) "–" else scoreLine(g), color = if (long || noScore) sub else ink, fontSize = if (long || noScore) 15.sp else 21.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, modifier = Modifier.width(75.dp)
            )
            LiveTeam(g.away, g.state, false, if (long) (g.away.score ?: "–") else null, f, Modifier.weight(1f))
        }
        Row(Modifier.width(120.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            // T-262f (D5): bell marker when a reminder is set for this game
            if (SportAlerts.hasReminder(g.key)) AppIcon(AIcon.Bell, green, size = 14.dp)
            if (SportHubFavs.isFavGame(g)) AppIcon(AIcon.Star, if (f) DS.FocusInk else DS.Gold, size = 14.dp)
            if (channels > 0) {
                AppIcon(AIcon.Play, green, size = 13.5.dp)
                Text(raw = true, text = Lang.tr(if (channels == 1) "1 Sender" else "$channels Sender"), color = green, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else if (ChannelPendingLogic.showNone(channels, LocalMatchPending.current)) Text(raw = true, text = Lang.tr("Kein Sender"), color = sub, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * T-321e: one finished game of the Archive tab (draft: `archive.html` `.row`): card row like [LiveRow] and [ScheduleRow] (faint fill, white
 * with dark ink on focus), columns time / competition / teams with the score between them / channel with the outlined badge in capitals.
 * No competition crest (the draft has none), so the name keeps 150 dp (draft 120 dp: the real screenshot cut names like "Women's National C...").
 * A long score (cricket) goes under the team names as on Live, but never while "Hide results" is on ([SportFilterLogic.archiveScoreBelow]).
 * OK = [onClick] (plays the show from its start). Hub-local: [FRow] stays for the other lists.
 */
@Composable
internal fun HubArchiveRow(g: SportData.Game, hit: SportArchiveLogic.Hit<Item>, onClick: () -> Unit) {
    val hide = SportHubPrefs.hideResults
    val below = !g.solo && SportFilterLogic.archiveScoreBelow(hide, g.state, g.home.score, g.away.score)
    HubRowFrame(42.dp, onClick) { f ->
        val ink = if (f) DS.FocusInk else Tok.TextHi
        val sub = if (f) DS.FocusInk else Tok.TextLow
        val green = if (f) DS.FocusInk else Accent2
        val t = hhmm(g.start)
        Box(Modifier.width(66.dp)) {
            // 12-hour clock ("03:30 PM") is longer than the column: smaller then
            Text(raw = true, text = t, color = ink, fontSize = if (t.length > 5) 15.sp else 16.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
        Text(raw = true, text = g.groupName, color = sub, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(150.dp))
        if (g.solo) {
            Text(raw = true, text = listOf(g.title, g.note).filter { it.isNotBlank() }.joinToString(" · "), color = ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        } else {
            LiveTeam(g.home, g.state, true, if (below) (g.home.score ?: "–") else null, f, Modifier.weight(1f))
            Text(
                raw = true, text = if (below) "vs" else SportFilterLogic.archiveScore(hide, g.state, g.home.score, g.away.score), color = if (below) sub else ink,
                fontSize = if (below) 15.sp else 16.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, modifier = Modifier.width(66.dp)
            )
            LiveTeam(g.away, g.state, false, if (below) (g.away.score ?: "–") else null, f, Modifier.weight(1f))
        }
        Row(Modifier.width(195.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            Text(raw = true, text = hit.channel.title, color = sub, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            Text(raw = true, text = SportFilterLogic.archiveBadge(Lang.tr("Archiv")), color = green, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                modifier = Modifier.border(1.1.dp, green, RoundedCornerShape(DS.RadiusHub)).padding(horizontal = 6.dp, vertical = 1.dp))
        }
    }
}

@Composable
internal fun HubLoading(text: String = "Lade Daten …") {
    Box(Modifier.fillMaxWidth().padding(dpx(40)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(dpx(14))) {
            Spinner(Accent2, Modifier.size(dpx(46)))
            Text(text, color = Muted, fontSize = spx(17))
        }
    }
}

/** Empty, no-result or error state of an area (always with a way out if one exists). */
@Composable
internal fun HubEmpty(icon: AIcon, title: String, text: String, action: String? = null, code: String? = null, actionModifier: Modifier = Modifier, onAction: (() -> Unit)? = null) {
    // T-125: a failed load (warning icon) is an error state: large text on the left
    if (icon == AIcon.Warning) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        ErrorState(title, text, code = code, action = action, actionModifier = actionModifier, onAction = onAction)
    }
    else Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        EmptyState(icon, title, text, action = action, actionModifier = actionModifier, onAction = onAction)
    }
}

@Composable
internal fun FavoriteButton(on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    HeroButton(if (on) "Favorit" else "Als Favorit merken", if (on) AIcon.Star else AIcon.StarOutline, on, modifier, 46) { onClick() }
}

/** "Watch live" only if a channel of the playlist is matched; otherwise a calm hint instead of a dead button. */
@Composable
internal fun WatchLiveButton(chans: List<Item>, modifier: Modifier = Modifier, onClick: () -> Unit) {
    if (chans.isNotEmpty()) HeroButton("Live ansehen", AIcon.Play, true, modifier, 46) { onClick() }
    else if (ChannelPendingLogic.showNone(0, LocalMatchPending.current)) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(8))) {
        AppIcon(AIcon.Info, Muted, size = dpx(18))
        Text("Kein passender Sender gefunden", color = Muted, fontSize = spx(15))
    }
}

/** Simple secondary button (kept for older dialogs). */
@Composable
internal fun MBtn(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    PillButton(text, modifier, onClick = onClick)
}

// ───────── Lists for LazyColumns ─────────

/** Statistics home | name | away with a bar that shows the share of both sides. */
internal fun LazyListScope.statisticsItems(stats: List<SportMatch.Stat>) {
    items(stats.size) { i ->
        val s = stats[i]
        FRow {
            // Layout: a long team name is cut with an ellipsis instead of wrapping in the 110 dp column
            Text(raw = true, text = s.home, color = Tok.TextHi, fontSize = spx(17), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(dpx(110)))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(raw = true, text = s.label, color = Muted, fontSize = spx(15), textAlign = TextAlign.Center)
                val a = s.home.removeSuffix("%").toFloatOrNull()
                val b = s.away.removeSuffix("%").toFloatOrNull()
                if (a != null && b != null && a + b > 0f) Row(Modifier.fillMaxWidth().padding(top = dpx(4)).height(dpx(6)).clip(RoundedCornerShape(DS.RadiusPillPercent))) {
                    Box(Modifier.weight(maxOf(a, 0.01f)).fillMaxHeight().background(Accent2))
                    Box(Modifier.weight(maxOf(b, 0.01f)).fillMaxHeight().background(DS.Overlay4))
                }
            }
            Text(raw = true, text = s.away, color = Tok.TextHi, fontSize = spx(17), fontWeight = FontWeight.Bold, textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(dpx(110)))
        }
    }
}

/** Timeline of a game: minute, kind of event (goal, card, substitution) and text. */
internal fun LazyListScope.timelineItems(events: List<SportMatch.Ev>, max: Int = Int.MAX_VALUE) {
    val list = events.take(max)
    items(list.size) { i ->
        val e = list[i]
        FRow {
            Text(raw = true, text = e.time, color = Accent2, fontSize = spx(16), fontWeight = FontWeight.Bold, modifier = Modifier.width(dpx(80)))
            EventMark(e.type)
            Text(raw = true, text = e.text, color = if (e.goal) Tok.TextHi else Tok.TextMid, fontSize = spx(16),
                fontWeight = if (e.goal) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
        }
    }
}

/** Small symbol per event type, drawn with the app's icons and colors (no emoji). */
@Composable
internal fun EventMark(type: String) {
    val t = type.lowercase()
    Box(Modifier.width(dpx(26)), contentAlignment = Alignment.Center) {
        when {
            t.contains("yellow") -> Box(Modifier.size(dpx(12), dpx(16)).clip(RoundedCornerShape(DS.RadiusBadge)).background(DS.Gold))
            t.contains("red card") -> Box(Modifier.size(dpx(12), dpx(16)).clip(RoundedCornerShape(DS.RadiusBadge)).background(DS.Error))
            t.contains("goal") || t.contains("touchdown") || t.contains("penalty - scored") -> AppIcon(AIcon.Dot, Accent2, size = dpx(18))
            t.contains("substitution") -> AppIcon(AIcon.Refresh, Muted, size = dpx(16))
            else -> {}
        }
    }
}

/** Table of one group; [mark] = team ID to highlight, [onTeam] opens the Team Center. */
internal fun LazyListScope.standingsItems(grp: SportStandings.Group, mark: String?, onTeam: ((SportData.Team) -> Unit)?) {
    item(key = "h" + grp.name + grp.cols.size) {
        Row(Modifier.fillMaxWidth().padding(top = dpx(10), start = dpx(12), end = dpx(12)), verticalAlignment = Alignment.CenterVertically) {
            Text(raw = true, text = "#", color = Muted, fontSize = spx(15), fontWeight = FontWeight.Bold, modifier = Modifier.width(dpx(40)))
            Text(raw = true, text = grp.name.ifBlank { Lang.tr("Team") }, color = Accent2, fontSize = spx(15), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
            grp.cols.forEach { c -> Text(c, color = Muted, fontSize = spx(15), fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(dpx(62))) }
        }
    }
    items(grp.rows.size) { i ->
        val r = grp.rows[i]
        val me = mark != null && mark.isNotBlank() && r.team.id == mark
        // T-116 (DESIGN.md 4.6): striped rows
        FRow({ onTeam?.invoke(r.team) }, modifier = if (i % 2 == 1) Modifier.background(DS.Overlay1) else Modifier) {
            Text(raw = true, text = r.rank, color = if (me) Accent2 else Muted, fontSize = spx(15), fontWeight = FontWeight.Bold, modifier = Modifier.width(dpx(28)))
            TeamName(r.team, 0, Modifier.weight(1f), logoSize = 26)
            if (SportFavs.has(r.team)) AppIcon(AIcon.Star, DS.Gold, size = dpx(16))
            r.cells.forEach { c -> Text(raw = true, text = c, color = if (me) Accent2 else Tok.TextHi, fontSize = spx(15), fontWeight = if (me) FontWeight.Bold else FontWeight.Normal, textAlign = TextAlign.End, modifier = Modifier.width(dpx(62))) }
        }
    }
}

/** A game result or fixture as compact row (Team Center, League Center). */
@Composable
internal fun ResultRow(date: Long, home: String, homeLogo: String?, away: String, awayLogo: String?, score: String, onClick: () -> Unit = {}) {
    FRow(onClick) {
        Text(raw = true, text = dayTime(date), color = Muted, fontSize = spx(15), modifier = Modifier.width(dpx(170)), maxLines = 1)
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(8), Alignment.End)) {
            Text(raw = true, text = home, color = Tok.TextHi, fontSize = spx(16), maxLines = 1, overflow = TextOverflow.Ellipsis)
            TeamLogo(homeLogo, "", dpx(24))
        }
        Text(raw = true, text = score.ifBlank { "vs" }, color = if (score.isBlank()) Muted else Tok.TextHi, fontSize = spx(17), fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center, modifier = Modifier.width(dpx(90)))
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(8))) {
            TeamLogo(awayLogo, "", dpx(24))
            Text(raw = true, text = away, color = Tok.TextHi, fontSize = spx(16), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Big header of a game (Match Center, featured game, Watch Live): teams with logos, score, status. */
@Composable
internal fun MatchHeader(g: SportData.Game, logo: Int = 96) {
    if (g.solo) {
        Column(verticalArrangement = Arrangement.spacedBy(dpx(6))) {
            MatchStatus(g, big = true)
            // Typeset: page title 38 sp (was 34 sp)
            Text(raw = true, text = g.title, color = Tok.TextHi, fontSize = spx(38), fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(raw = true, text = listOf(g.note, g.venue).filter { it.isNotBlank() }.joinToString(" · "), color = Muted, fontSize = spx(16))
        }
        return
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(20))) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(dpx(8))) {
            TeamLogo(g.home.logo, g.home.abbr, dpx(logo))
            Text(raw = true, text = g.home.name, color = Tok.TextHi, fontSize = spx(20), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            g.home.record?.let { Text(raw = true, text = it, color = Muted, fontSize = spx(15)) }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(dpx(6))) {
            MatchStatus(g, big = true)
            val long = (g.home.score?.length ?: 0) > 6 || (g.away.score?.length ?: 0) > 6
            if (long) {
                Text(raw = true, text = g.home.score ?: "", color = Tok.TextHi, fontSize = spx(20), fontWeight = FontWeight.ExtraBold)
                Text(raw = true, text = g.away.score ?: "", color = Tok.TextHi, fontSize = spx(20), fontWeight = FontWeight.ExtraBold)
            } else Text(raw = true, text = if (g.state == 0) hhmm(g.start) else scoreLine(g), color = Tok.TextHi, fontSize = spx(54), fontWeight = FontWeight.ExtraBold)
            val info = listOf(if (g.state == 0) dayLabel(g.start) else "", g.venue).filter { it.isNotBlank() }.joinToString(" · ")
            if (info.isNotBlank()) Text(raw = true, text = info, color = Muted, fontSize = spx(15), maxLines = 1)
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(dpx(8))) {
            TeamLogo(g.away.logo, g.away.abbr, dpx(logo))
            Text(raw = true, text = g.away.name, color = Tok.TextHi, fontSize = spx(20), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            g.away.record?.let { Text(raw = true, text = it, color = Muted, fontSize = spx(15)) }
        }
    }
}

/** Soft background in the team colors behind a featured game (like the hero of the home screen uses item colors). */
internal fun featuredBrush(g: SportData.Game): Brush {
    val a = teamColor(g.home.color) ?: Accent1
    val b = teamColor(g.away.color) ?: Accent2
    return Brush.horizontalGradient(listOf(a.copy(alpha = 0.30f), Tok.Card, b.copy(alpha = 0.30f)))
}
