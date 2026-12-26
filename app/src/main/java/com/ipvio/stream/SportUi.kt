package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

// Shared building blocks of the Sports Hub: page stack, rows, cards and states. Controls are in SportBar.kt (HubKey is the base of both).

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

/** Score line "2 : 1", for upcoming games "vs". */
internal fun scoreLine(g: SportData.Game): String =
    if (SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state) && !g.solo) SportFilterLogic.HIDDEN_SCORE   // T-262f (D5): "Hide results"
    else if (g.state == 0 || (g.home.score == null && g.away.score == null)) "vs" else (g.home.score ?: "–") + " : " + (g.away.score ?: "–")

// ───────── Navigation inside the hub (pages above the tabs) ─────────

sealed class HubPage {
    class Match(val g: SportData.Game) : HubPage()
    class League(val l: SportData.League, /** Tab to open (German name), null = overview. */ val tab: String? = null) : HubPage()
    class Team(val l: SportData.League, val t: SportData.Team) : HubPage()
    class Player(val l: SportData.League, val id: String, val name: String) : HubPage()
    class Watch(val g: SportData.Game) : HubPage()
    /** T-403: "All sports channels". */
    object AllChannels : HubPage()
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

/** T-262f (D5) "Remind me" on a game: sets or removes the reminder (about ten minutes before the start) and says which happened. */
internal fun toggleGameReminder(ctx: android.content.Context, g: SportData.Game) {
    val label = if (g.solo) g.title.ifBlank { g.groupName } else g.home.short + " – " + g.away.short
    val on = SportAlerts.toggleReminder(ctx, g.key, g.start, label)
    AppToast.show(ctx, Lang.tr(if (on) "Erinnerung gesetzt" else "Erinnerung entfernt"))
}

/** Full-screen page of the hub: back key, title, subtitle; [first] gets the focus when the page opens. [end] stands at the right of the title. */
@Composable
internal fun HubPageFrame(
    title: String, sub: String, onBack: () -> Unit, first: FocusRequester,
    rawTitle: Boolean = true,
    /** T-321i: false = only the back key on the top row (the Team Center draws its own header below). */
    heading: Boolean = true, end: (@Composable RowScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit
) {
    val pane = LocalHubPane.current
    val frame: @Composable (@Composable () -> Unit) -> Unit = { page ->
        // T-394: next to the list the page is part of the hub, not a window
        if (pane != null) { androidx.activity.compose.BackHandler { pane.close() }; page() }
        else AppDialog(onBack) { page() }
    }
    frame {
        run {
            val backReq = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                delay(60)
                if (!focusSoon(400) { runCatching { first.requestFocus() }.getOrDefault(false) }) runCatching { backReq.requestFocus() }
            }
            KeyGroup { group ->
                Column(
                    (if (pane != null) Modifier.fillMaxSize().padding(top = 6.dp, end = 20.dp, bottom = 12.dp).clip(RoundedCornerShape(DS.RadiusKey)).background(Tok.Card).padding(horizontal = 18.dp)
                    else Modifier.fillMaxSize().background(Bg).padding(horizontal = DS.PageX)).padding(top = if (isTouch()) 12.dp else DS.PageY).then(group),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (pane != null) HubIconKey(AIcon.Close, "Schließen", false, pane.close) else HubBack(backReq, onBack)
                        if (heading) Column(Modifier.weight(1f)) {
                            Text(title, color = Tok.TextHi, fontSize = 24.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, raw = rawTitle)
                            if (sub.isNotBlank()) Text(raw = true, text = sub, color = Tok.TextLow, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        end?.invoke(this)
                    }
                    content()
                }
            }
        }
    }
}

// ───────── Small parts ─────────

/** Crest, flag or logo on a faint disc; the abbreviation stands in until the picture is there (or if there is none). */
@Composable
internal fun LiveCrest(url: String?, abbr: String, size: Dp, disc: Boolean = true) {
    var loaded by remember(url) { mutableStateOf(false) }
    LogoPlate(Modifier.size(size).then(if (disc) Modifier.clip(CircleShape) else Modifier), if (disc) DS.Overlay2 else Color.Transparent) {
        if (abbr.isNotBlank() && !loaded) Text(raw = true, text = abbr.take(3).uppercase(), color = hubHi(), fontSize = (size.value * 0.34f).sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        if (url != null) AsyncImage(url, null, Modifier.fillMaxSize().padding(if (disc) size / 8 else 0.dp), contentScale = ContentScale.Fit, onSuccess = { loaded = true })
    }
}

/** Red LIVE mark with the minute ("67'"); a status that is too long for it shows "LIVE". */
@Composable
internal fun LiveMark(status: String, size: Int = 15) = Box(
    Modifier.clip(RoundedCornerShape(DS.RadiusSign)).background(DS.SignLive).padding(horizontal = 6.dp, vertical = 1.dp), contentAlignment = Alignment.Center
) { FocusInkScope(false) { HubNum(SportFilterLogic.liveBadge(status), Color.White, size.sp) } }

/** Status of a game on its page ([time] false: the day alone, the time stands large below): live mark, start time, final, postponed or cancelled, each with its own colour and always as text. */
@Composable
internal fun MatchStatus(g: SportData.Game, time: Boolean = true) {
    val k = statusKind(g)
    val status = statusText(g)
    if (k == 1) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LiveMark(status, 16)
        SportFilterLogic.liveNote(status)?.let { Text(raw = true, text = it, color = hubHi(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    } else Text(raw = true, text = if (k == 0) (if (time) dayTime(g.start) else dayLabel(g.start)) else status, color = if (LocalHubFocus.current) Color.White else when (k) { 0 -> Accent2; 3 -> DS.Warning; 4 -> DS.Error; else -> Tok.TextMid },
        fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** Heading inside a page, with an optional link at the right. */
@Composable
internal fun HubSectionTitle(text: String, raw: Boolean = false, action: String? = null, onAction: (() -> Unit)? = null) =
    HubHead(text, top = 12.dp, action = action, size = 15.5.sp, raw = raw, onAction = onAction)

/** Small heading of a group in a list (day, category, conference). [text] is shown as given. */
@Composable
internal fun HubGroupTitle(text: String) =
    Text(raw = true, text = text, color = Accent2, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 3.dp))

/** Solid surface for grouped content (game summary, key events, facts of a team). */
@Composable
internal fun HubPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(DS.RadiusKey)).background(Surf).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp), content = content
    )
}

/** Row of a page list. No surface at rest unless [fill] says so. [onClick] null = a row that is only read. */
@Composable
internal fun FRow(
    onClick: (() -> Unit)? = null, modifier: Modifier = Modifier, req: FocusRequester? = null, fill: Color = Color.Transparent, minHeight: Dp = 30.dp,
    /** T-262f (D5): Menu key or long OK (long press on touch) runs this. */
    onMenu: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) = HubKey(onClick, modifier.fillMaxWidth(), fill = fill, req = req, onMenu = onMenu, alignment = Alignment.CenterStart) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = if (onClick == null) minHeight else touchHeight(minHeight)).padding(horizontal = 9.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), content = content
    )
}

/** Card of the hub: solid surface, the focus fills it. [exact] makes [minHeight] the height (parts that reach the edges). */
@Composable
internal fun HubCardFrame(
    modifier: Modifier, minHeight: Dp, onClick: () -> Unit, padH: Dp = 9.dp, padV: Dp = 6.dp, gap: Dp = 3.dp, exact: Boolean = false,
    onMenu: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit
) = HubKey(onClick, modifier, onMenu = onMenu, alignment = Alignment.CenterStart) {
    Column(
        Modifier.fillMaxWidth().then(if (exact) Modifier.height(touchHeight(minHeight)) else Modifier.heightIn(min = touchHeight(minHeight))).padding(horizontal = padH, vertical = padV),
        verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically), content = content
    )
}

/** Cards in rows of [per]; the last row is filled with empty space so every card keeps the same width. */
@Composable
internal fun <T> HubGrid(items: List<T>, per: Int = 4, card: @Composable (T, Modifier) -> Unit) {
    val n = SportTouchLogic.columns(per, hubNarrow())
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        SportFilterLogic.rows(items, n).forEach { r ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                r.forEach { card(it, Modifier.weight(1f)) }
                repeat(n - r.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// ───────── Games ─────────

/**
 * T-404: width of the first column of a game: at least [min], else as wide as the longest status word of the language, so
 * "Postponed", "Cancelled" and "Finished" are never cut, and all rows keep the same columns.
 */
@Composable
internal fun statusColumn(min: Dp, size: TextUnit): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val words = listOf("Beendet", "Verschoben", "Abgesagt").map { Lang.tr(it) }.filter { it.length <= SportFilterLogic.LEAD_MAX } + "CANC"
    val style = TextStyle(fontSize = size, fontWeight = FontWeight.SemiBold, fontFamily = General.fontFamily())
    val widest = remember(words, style, density) { words.maxOf { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width } }
    return maxOf(min, with(density) { widest.toDp() } + 2.dp)
}

/** T-390: channel line of a game: found (the name of the first channel, "+2" for more), still searched, or none. */
internal class ChanLine(val state: SportStateLogic.Channel, val text: String)

/** The channel line as text: play mark and name while there is one, else "searching" or "no channel". */
@Composable
internal fun HubChannelLine(line: ChanLine, modifier: Modifier = Modifier, end: Boolean = false, size: TextUnit = 12.5.sp) {
    val found = line.state == SportStateLogic.Channel.FOUND
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp, if (end) Alignment.End else Alignment.Start)) {
        if (found) AppIcon(AIcon.Play, hubMark(), size = 13.dp)
        Text(
            raw = true, color = if (found) hubMark() else hubLow(), fontSize = size, fontWeight = if (found) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis,
            text = when (line.state) { SportStateLogic.Channel.FOUND -> line.text; SportStateLogic.Channel.SEARCHING -> Lang.tr("Sender wird gesucht"); else -> Lang.tr("Kein Sender") }
        )
    }
}

/** One side of a game row: name next to the crest ([end] = name left of it), [score] under the name for a score that does not fit the columns. */
@Composable
private fun HubSide(t: SportData.Team, other: SportData.Team, state: Int, end: Boolean, score: String?, modifier: Modifier) {
    val spoil = SportFilterLogic.hidesScore(SportHubPrefs.hideResults, state)   // T-262f (D5): no dimmed loser, no bold winner
    val lost = state == 2 && other.winner && !spoil && !LocalHubFocus.current   // a draw dims nobody
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp, if (end) Alignment.End else Alignment.Start)) {
        val label = @Composable {
            Column(horizontalAlignment = if (end) Alignment.End else Alignment.Start, modifier = Modifier.weight(1f, fill = false)) {
                Text(raw = true, text = t.short, color = if (lost) Tok.TextLow else hubHi(), fontSize = 13.5.sp, fontWeight = if (t.winner && !spoil) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = if (end) TextAlign.End else TextAlign.Start)
                if (score != null) HubNum(score, hubLow(), 12.5.sp)
            }
        }
        val crest: @Composable () -> Unit = { if (SportHubPrefs.rowCrests) LiveCrest(t.logo, t.abbr.ifBlank { t.short }, 20.dp) }
        if (end) { label(); crest() } else { crest(); label() }
    }
}

/** Score in two columns of the same width with the colon between them, so the scores of all rows stand under each other. Not started: a dash. */
@Composable
internal fun HubScore(g: SportData.Game, size: TextUnit = 12.5.sp, col: Dp = 30.dp) {
    val parts = SportFilterLogic.scoreParts(SportHubPrefs.hideResults, g.state, g.home.score, g.away.score)
    if (parts == null) HubNum("–", hubLow(), size, Modifier.width(col * 2 + 12.dp), align = TextAlign.Center)
    else Row(Modifier.width(col * 2 + 12.dp), verticalAlignment = Alignment.CenterVertically) {
        HubNum(parts.first, hubHi(), size, Modifier.width(col), align = TextAlign.End)
        HubNum(":", hubLow(), size, Modifier.width(12.dp), align = TextAlign.Center)
        HubNum(parts.second, hubHi(), size, Modifier.width(col), align = TextAlign.Start)
    }
}

/** Names of a game in one text ("Team A – Team B"), or the title of a field event. */
internal fun gameTitle(g: SportData.Game): String =
    if (g.solo) listOf(g.title, g.note).filter { it.isNotBlank() }.joinToString(" · ") else g.home.short + " – " + g.away.short

/**
 * T-390: the one row for a game, everywhere in the hub (before: eight rows with their own columns). Columns: time, or the live mark or the final
 * status, with [day] small under the time | competition ([comp]) | home, score, away | bell, star | channel, or the archive channel.
 * [line] null = the channel column stays empty. [badge] = 'W', 'D', 'L' of the team whose page shows the row. On a narrow screen competition and channel stand
 * on a second line. On touch a bell and a play key are visible for [onRemind] and [onPlay]; with the remote both are in the menu ([onMenu]).
 */
@Composable
internal fun HubGameRow(
    g: SportData.Game, line: ChanLine?, onMenu: (() -> Unit)?, comp: Boolean = true, day: String? = null, archive: String? = null, badge: Char? = null, showBadge: Boolean = false,
    onRemind: (() -> Unit)? = null, onPlay: (() -> Unit)? = null, onClick: () -> Unit
) {
    val narrow = hubNarrow()
    val kind = statusKind(g)
    val long = !g.solo && SportFilterLogic.longScore(g.home.score, g.away.score) && !SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state)
    val lead = SportFilterLogic.scheduleLead(kind, statusText(g))
    @Suppress("NAME_SHADOWING") val comp = comp && SportHubPrefs.rowLeague
    @Suppress("NAME_SHADOWING") val line = line.takeIf { SportHubPrefs.rowChannel }
    val under = listOfNotNull(g.groupName.takeIf { comp }, lead?.note)
    // T-394: the game shown next to the list is marked
    val shown = LocalHubPane.current?.game == g.key
    FRow(onClick, fill = if (shown) androidx.compose.ui.graphics.lerp(Surf, AccentMark, 0.22f) else Surf, minHeight = 34.dp, onMenu = onMenu) {
        Column(Modifier.width(statusColumn(62.dp, 12.5.sp))) {
            if (lead == null) {
                val t = hhmm(g.start)
                HubNum(t, hubHi(), if (t.length > 5) 11.5.sp else 12.5.sp)
            } else if (kind == 1) LiveMark(statusText(g), 12)
            else Text(raw = true, text = lead.badge, color = if (LocalHubFocus.current) Color.White else when (kind) { 3 -> DS.Warning; 4 -> DS.Error; else -> Tok.TextLow },
                fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            if (day != null) Text(raw = true, text = day, color = hubLow(), fontSize = 12.5.sp, maxLines = 1, softWrap = false)
        }
        if (comp && !narrow) Column(Modifier.width(108.dp)) {
            Text(raw = true, text = g.groupName, color = hubLow(), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (lead?.note != null) Text(raw = true, text = lead.note, color = hubLow(), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (g.solo) {
                Text(raw = true, text = gameTitle(g), color = hubHi(), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                g.field.firstOrNull()?.takeIf { g.state != 0 && !SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state) }?.let { e ->
                    Text(raw = true, text = "1. " + e.name + (if (e.value.isNotBlank()) "  " + e.value else ""), color = hubLow(), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else if (Design.narrow) listOf(g.home, g.away).forEach { t ->
                // T-394: held upright one line per team, the score at the right edge
                val points = if (SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state)) "–" else SportFilterLogic.cardScore(t.score)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    LiveCrest(t.logo, t.abbr.ifBlank { t.short }, 24.dp)
                    Text(raw = true, text = t.short, color = hubHi(), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (g.state != 0) HubNum(points, hubHi(), if (points.length > SportFilterLogic.LONG_SCORE) 12.5.sp else 15.5.sp)
                }
            } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HubSide(g.home, g.away, g.state, true, if (long) g.home.score ?: "–" else null, Modifier.weight(1f))
                HubScore(g)
                HubSide(g.away, g.home, g.state, false, if (long) g.away.score ?: "–" else null, Modifier.weight(1f))
            }
            if (narrow && (under.isNotEmpty() || line != null)) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (under.isNotEmpty()) Text(raw = true, text = under.joinToString(" · "), color = hubLow(), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (line != null) HubChannelLine(line, Modifier.weight(1f, fill = false), size = 12.5.sp)
            }
        }
        // The bell keeps showing while the game runs (running games get no "Remind me")
        val touchBell = isTouch() && onRemind != null
        // Marks and channel keep their place when they are empty, so the scores of all rows stand under each other
        Row(Modifier.width(38.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)) {
            if (!touchBell && SportAlerts.hasReminder(g.key)) AppIcon(AIcon.Bell, hubMark(), size = 16.dp)
            if (SportHubFavs.isFavGame(g)) AppIcon(AIcon.Star, hubStar(), size = 16.dp)
        }
        if (archive != null) Row(Modifier.width(if (narrow) 110.dp else CHANNEL_COL), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)) {
            AppIcon(AIcon.History, hubMark(), size = 15.dp)
            Text(raw = true, text = if (narrow) Lang.tr("Archiv") else Lang.tr("Archiv") + " · " + archive, color = hubMark(), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else if (!narrow && !showBadge) Box(Modifier.width(CHANNEL_COL), contentAlignment = Alignment.CenterEnd) { if (line != null) HubChannelLine(line, end = true) }
        if (showBadge) Box(Modifier.width(30.dp), contentAlignment = Alignment.Center) { if (badge != null) FormBadge(badge, 28.dp) }
        if (touchBell) onRemind?.let { HubIconKey(AIcon.Bell, "Erinnern", SportAlerts.hasReminder(g.key), it) }
        if (isTouch() && onPlay != null) HubIconKey(AIcon.Play, "Live ansehen", true, onPlay)
    }
}

/** Width of the channel column of a game row. */
private val CHANNEL_COL = 140.dp

/** T-403: columns of the game and channel lists: two, one where the hub is narrow (phone held upright, tablet with a page beside it). */
@Composable
internal fun hubColumns(): Int = if (hubNarrow() || Design.narrow || hubLarge()) 1 else 2

/** T-404: the size "Large": games and the featured strip stand in one column, so no name is cut. */
internal fun hubLarge(): Boolean = SportHubPrefs.density == SportHubLogic.Density.LARGE.id

/**
 * T-594: the game cells that have the cursor, cell key to row key: one per open page, because a page below another one keeps its cursor.
 * [hubCells] reads it when a list changes. No Compose state on purpose: moving the cursor must not build a list again.
 */
private object HubCellFocus {
    val held = HashMap<String, String>()
    fun changed(cell: String, row: String, focused: Boolean) { if (focused) held[cell] = row else held.remove(cell) }
}

/** T-403: [list] in rows of [per] as items of a list, so a long list stays lazy. Every cell gets an equal share of the width. */
internal fun <T> LazyListScope.hubCells(list: List<T>, per: Int, key: (T) -> String, modifier: Modifier = Modifier, cell: @Composable (T, Modifier) -> Unit) {
    val rows = SportFilterLogic.rows(list, per)
    val keys = SportListLogic.rowKeys(rows, key)   // T-490: the service can send a game twice
        .let { SportListLogic.holdRow(it, rows, HubCellFocus.held, key) }
    items(rows.size, key = { i -> keys[i] }) { i ->
        // T-594: the row with the cursor moved in the list: it stays in sight, as after a key press
        val sight = remember { BringIntoViewRequester() }
        LaunchedEffect(i) { if (rows[i].any { key(it) in HubCellFocus.held }) sight.bringIntoView() }
        Row(modifier.fillMaxWidth().bringIntoViewRequester(sight).padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            rows[i].forEach {
                val id = key(it)
                val row = keys[i]
                // T-594: the cell belongs to its game, so it moves inside the row together with the cursor
                androidx.compose.runtime.key(id) {
                    DisposableEffect(Unit) { onDispose { HubCellFocus.held.remove(id) } }
                    cell(it, Modifier.weight(1f).onFocusChanged { f -> HubCellFocus.changed(id, row, f.hasFocus) })
                }
            }
            repeat(per - rows[i].size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/**
 * T-403: the compact game cell of the overview, Live, Schedule, Favorites and Archive (before: full-width rows and tall cards). Two lines:
 * teams with the score between them; competition and channel below. Left: time, live mark or final status, with [day] under it.
 * [line] null = no channel is named. On touch a play or bell key stands at the end.
 */
@Composable
internal fun HubGameCell(
    g: SportData.Game, line: ChanLine?, onMenu: (() -> Unit)?, modifier: Modifier = Modifier, day: String? = null, archive: String? = null, comp: Boolean = true,
    onRemind: (() -> Unit)? = null, onPlay: (() -> Unit)? = null, onClick: () -> Unit
) {
    val kind = statusKind(g)
    val hide = SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state)
    val long = !g.solo && SportFilterLogic.longScore(g.home.score, g.away.score) && !hide
    val lead = SportFilterLogic.scheduleLead(kind, statusText(g))
    val shown = LocalHubPane.current?.game == g.key
    HubKey(onClick, modifier.heightIn(min = touchHeight(40.dp)), fill = if (shown) androidx.compose.ui.graphics.lerp(Surf, AccentMark, 0.22f) else Surf, onMenu = onMenu, alignment = Alignment.CenterStart) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(Modifier.width(statusColumn(54.dp, 11.5.sp))) {
                if (lead == null) {
                    val t = hhmm(g.start)
                    HubNum(t, hubHi(), if (t.length > 5) 11.5.sp else 15.sp)
                } else if (kind == 1) LiveMark(statusText(g), 12)
                else Text(raw = true, text = lead.badge, color = if (LocalHubFocus.current) Color.White else when (kind) { 3 -> DS.Warning; 4 -> DS.Error; else -> Tok.TextLow },
                    fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                if (day != null) Text(raw = true, text = day, color = hubLow(), fontSize = 11.5.sp, maxLines = 1, softWrap = false)
            }
            Column(Modifier.weight(1f)) {
                if (g.solo) Text(raw = true, text = gameTitle(g), color = hubHi(), fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    CellName(g.home, g.away, g.state, true, Modifier.weight(1f))
                    if (SportHubPrefs.rowCrests) LiveCrest(g.home.logo, g.home.abbr.ifBlank { g.home.short }, 18.dp)
                    val parts = SportFilterLogic.scoreParts(SportHubPrefs.hideResults, g.state, g.home.score, g.away.score)
                    HubNum(if (parts == null) "–" else parts.first + " : " + parts.second, if (parts == null) hubLow() else hubHi(), 14.sp, Modifier.widthIn(min = 46.dp), align = TextAlign.Center)
                    if (SportHubPrefs.rowCrests) LiveCrest(g.away.logo, g.away.abbr.ifBlank { g.away.short }, 18.dp)
                    CellName(g.away, g.home, g.state, false, Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    val info = listOfNotNull(
                        if (long) (g.home.score ?: "–") + " · " + (g.away.score ?: "–") else null, g.groupName.takeIf { comp && SportHubPrefs.rowLeague }, lead?.note,
                        if (g.solo && g.state != 0 && !hide) g.field.firstOrNull()?.let { "1. " + it.name } else null
                    ).joinToString(" · ")
                    Text(raw = true, text = info, color = hubLow(), fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (SportHubFavs.isFavGame(g)) AppIcon(AIcon.Star, hubStar(), size = 12.dp)
                    if (onRemind == null && SportAlerts.hasReminder(g.key)) AppIcon(AIcon.Bell, hubMark(), size = 12.dp)
                    if (archive != null) Row(Modifier.widthIn(max = 160.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        AppIcon(AIcon.History, hubMark(), size = 12.dp)
                        Text(raw = true, text = archive, color = hubMark(), fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else if (line != null && SportHubPrefs.rowChannel) HubChannelLine(line, Modifier.widthIn(max = 160.dp), size = 12.sp)
                }
            }
            if (isTouch()) {
                if (onPlay != null) HubIconKey(AIcon.Play, "Live ansehen", true, onPlay)
                else if (onRemind != null) HubIconKey(AIcon.Bell, "Erinnern", SportAlerts.hasReminder(g.key), onRemind)
            }
        }
    }
}

/** One team name of a game cell: the winner of a finished game is bold, the loser dimmed. */
@Composable
private fun CellName(t: SportData.Team, other: SportData.Team, state: Int, end: Boolean, modifier: Modifier) {
    val spoil = SportFilterLogic.hidesScore(SportHubPrefs.hideResults, state)
    val lost = state == 2 && other.winner && !spoil && !LocalHubFocus.current
    Text(raw = true, text = t.short, modifier = modifier, color = if (lost) Tok.TextLow else hubHi(), fontSize = 14.sp, lineHeight = 17.sp,
        fontWeight = if (t.winner && !spoil) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = if (end) TextAlign.End else TextAlign.Start)
}

/** League tile: mark, name, then the line "2 live · 9 today" (translated); its live part is marked while a game runs. */
@Composable
internal fun HubLeagueTile(l: SportData.League, line: String, live: Boolean, fav: Boolean, modifier: Modifier, onClick: () -> Unit) {
    HubCardFrame(modifier, 40.dp, onClick, padV = 4.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LiveCrest(SportData.leagueLogos[l.path], SportFilterLogic.leagueAbbr(l.name), 26.dp)
            Column(Modifier.weight(1f)) {
                Text(raw = true, text = l.name, color = hubHi(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (line.isNotBlank()) {
                    val (a, b) = if (live) SportFilterLogic.splitLeagueLine(line) else ("" to line)
                    Row {
                        if (a.isNotEmpty()) HubNum(a, hubMark(), 12.5.sp, weight = FontWeight.SemiBold)
                        Text(raw = true, text = b, color = hubLow(), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (fav) AppIcon(AIcon.Star, hubStar(), size = 15.dp)
        }
    }
}

/** Tile with a crest and a name in up to two centred lines (leagues, teams, players); a star at the top right for a favourite. */
@Composable
internal fun HubTile(name: String, logo: String?, abbr: String, fav: Boolean, crest: Dp, minHeight: Dp, modifier: Modifier, onClick: () -> Unit) {
    HubCardFrame(modifier, minHeight, onClick, padH = 5.dp, padV = 5.dp) {
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                LiveCrest(logo, abbr, crest)
                Text(raw = true, text = name, color = hubHi(), fontSize = 12.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            if (fav) AppIcon(AIcon.Star, hubStar(), Modifier.align(Alignment.TopEnd).padding(end = 4.dp), 15.dp)
        }
    }
}

/** "Add" tile at the end of a row of favourites: outline, plus sign and text. [text] is a German key. */
@Composable
internal fun HubAddTile(height: Dp, modifier: Modifier = Modifier, text: String = "Hinzufügen", onClick: () -> Unit) {
    HubKey(onClick, modifier.height(touchHeight(height)), fill = Color.Transparent, line = DS.GlassLine) {
        Column(Modifier.padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            AppIcon(AIcon.Plus, hubHi(), size = 26.dp)
            Text(text, color = hubHi(), fontSize = 12.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, textAlign = TextAlign.Center)
        }
    }
}

/**
 * Standings of one group. The numbers stand in columns with digits of equal width, the last column (points) is bold; [mark] = team id to
 * highlight, favourites have a star. The group name shows only with several groups ([groupCount], for example conferences). [onTeam] opens the team, [wide] = the table has the whole width of a page.
 */
internal fun LazyListScope.hubStandingsItems(grp: SportStandings.Group, groupCount: Int, onTeam: ((SportData.Team) -> Unit)?, mark: String? = null, wide: Boolean = false) {
    // T-490: no keys, two groups of one table can carry the same name
    if (SportFilterLogic.showGroupName(groupCount, grp.name)) item { HubGroupTitle(grp.name) }
    item { HubStandingsHead(grp, wide) }
    items(grp.rows.size) { i -> grp.rows[i].let { HubStandingsRow(it, i, grp.cols.size, !mark.isNullOrBlank() && it.team.id == mark, onTeam, wide) } }
}

/** Names of the columns. */
@Composable
internal fun HubStandingsHead(grp: SportStandings.Group, wide: Boolean = false) {
    val colW = SportFilterLogic.standingsColDp(grp.cols.size, wide && !hubNarrow()).dp
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        HubNum("#", Tok.TextLow, 12.5.sp, Modifier.width(37.dp), weight = FontWeight.SemiBold)
        Text("Team", color = Tok.TextLow, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
        grp.cols.forEach { c -> Text(c, color = Tok.TextLow, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, textAlign = TextAlign.End, modifier = Modifier.width(colW)) }
    }
}

/** One team of a table; every second row is striped, [me] = the team whose page shows the table. */
@Composable
internal fun HubStandingsRow(r: SportStandings.Row, i: Int, cols: Int, me: Boolean, onTeam: ((SportData.Team) -> Unit)?, wide: Boolean = false) {
    val colW = SportFilterLogic.standingsColDp(cols, wide && !hubNarrow()).dp
    FRow(onTeam?.let { t -> { t(r.team) } }, fill = if (me) Surf2 else if (i % 2 == 1) DS.Overlay1 else Color.Transparent, minHeight = 36.dp) {
        HubNum(r.rank, if (me) hubMark() else hubLow(), 13.sp, Modifier.width(26.dp), weight = FontWeight.SemiBold)
        LiveCrest(r.team.logo, r.team.abbr, 26.dp)
        Text(raw = true, text = r.team.short, color = if (me) hubMark() else hubHi(), fontSize = 13.sp, fontWeight = if (me) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (SportFavs.has(r.team)) AppIcon(AIcon.Star, hubStar(), size = 14.dp)
        Row {
            r.cells.forEachIndexed { k, c -> HubNum(c, hubHi(), 13.sp, Modifier.width(colW), if (k == r.cells.lastIndex) FontWeight.Bold else FontWeight.Medium, TextAlign.End) }
        }
    }
}

/** Tile of a running sports show: channel name, show, start and end, progress. [channel], [show] and [time] are shown as given. */
@Composable
internal fun HubChannelTile(channel: String, show: String, time: String, progress: Float, modifier: Modifier, onClick: () -> Unit) {
    HubCardFrame(modifier, 66.dp, onClick, padH = 8.dp, padV = 5.dp, gap = 2.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            AppIcon(AIcon.Play, hubMark(), size = 13.dp)
            Text(raw = true, text = channel, color = hubMark(), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(raw = true, text = show, color = hubHi(), fontSize = 14.sp, lineHeight = 13.5.sp, fontWeight = FontWeight.SemiBold, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HubNum(time, hubLow(), 12.5.sp, weight = FontWeight.Medium)
            KeyProgress(progress, LocalHubFocus.current, Modifier.weight(1f))
        }
    }
}

/** Row of a later sports show: time, sport, show, channel, bell. OK plays the channel, Menu key or long OK sets the reminder; on touch the bell is a key. */
@Composable
internal fun HubBroadcastRow(time: String, day: String?, category: String, title: String, channel: String, reminder: Boolean, onMenu: (() -> Unit)?, onClick: () -> Unit) {
    val narrow = hubNarrow()
    FRow(onClick, fill = Surf, minHeight = 30.dp, onMenu = onMenu) {
        Column(Modifier.width(56.dp)) {
            HubNum(time, hubHi(), if (time.length > 5) 11.5.sp else 12.5.sp)
            if (day != null) Text(raw = true, text = day, color = hubLow(), fontSize = 12.5.sp, maxLines = 1, softWrap = false)
        }
        if (!narrow) Text(raw = true, text = category, color = hubLow(), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(100.dp))
        Column(Modifier.weight(1f)) {
            Text(raw = true, text = title, color = hubHi(), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (narrow) Text(raw = true, text = channel, color = hubLow(), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (!narrow) Text(raw = true, text = channel, color = hubMark(), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End, modifier = Modifier.width(140.dp))
        if (isTouch()) { if (onMenu != null) HubIconKey(AIcon.Bell, "Erinnern", reminder, onMenu) }
        else Box(Modifier.size(18.dp)) { if (reminder) AppIcon(AIcon.Bell, hubMark(), size = 18.dp) }
    }
}

/** Row of "Today for you" beside the featured game: time or minute, names, score. */
@Composable
internal fun HubTodayRow(g: SportData.Game, onMenu: () -> Unit, onClick: () -> Unit) {
    FRow(onClick, fill = Surf, minHeight = 28.dp, onMenu = onMenu) {
        val kind = statusKind(g)
        val status = statusText(g)
        val lead = statusColumn(46.dp, 12.5.sp)
        Box(Modifier.widthIn(min = 46.dp, max = maxOf(72.dp, lead))) {
            if (kind == 1) LiveMark(status)
            else HubNum(if (kind == 0) status else SportFilterLogic.scheduleLead(kind, status)?.badge ?: status, if (kind == 0) hubHi() else hubLow(), if (kind == 0 && status.length <= 5) 13.5.sp else 12.5.sp)
        }
        Text(raw = true, text = gameTitle(g), color = hubHi(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (g.state != 0 && !g.solo && !SportFilterLogic.longScore(g.home.score, g.away.score)) HubNum(scoreLine(g), hubHi(), 13.5.sp)
    }
}

/**
 * Featured game of the overview, T-403 as a low strip: status and competition, the two teams with the score in one line, the channel; the
 * buttons stand at the right (on a narrow screen below). The main button opens the channel that shows the game. On a weak device the plain
 * surface has no team colours. [line] is the stored channel line (never resolved while composing).
 */
@Composable
internal fun HubHero(g: SportData.Game, line: ChanLine, modifier: Modifier, onMain: () -> Unit, onOpen: () -> Unit) {
    val shape = RoundedCornerShape(DS.RadiusKey)
    val a = teamColor(g.home.color) ?: Accent1
    val b = teamColor(g.away.color) ?: Accent2
    val main = SportStateLogic.main(g.state, line.state, archive = false)
    val long = !g.solo && SportFilterLogic.longScore(g.home.score, g.away.score) && !SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state)
    val slim = hubNarrow() || Design.narrow
    val buttons: @Composable () -> Unit = {
        KeyGroup { group ->
            Row(group, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                if (main != SportStateLogic.Main.NONE) HubMainButton(main, onClick = onMain)
                // On touch the whole card opens the game
                if (!isTouch()) HeroButton("Zum Spiel", AIcon.Info, main == SportStateLogic.Main.NONE, h = HUB_KEY) { onOpen() }
            }
        }
    }
    Row(
        modifier.fillMaxWidth().clip(shape).background(Surf).then(if (isTouch()) Modifier.clickable(onClick = onOpen) else Modifier)
            .then(if (DevicePerf.reduceVisuals) Modifier else Modifier.drawBehind {
                drawRect(Brush.radialGradient(listOf(a.copy(alpha = 0.24f), Color.Transparent), center = Offset(size.width * 0.18f, size.height / 2), radius = size.width * 0.24f))
                drawRect(Brush.radialGradient(listOf(b.copy(alpha = 0.18f), Color.Transparent), center = Offset(size.width * 0.50f, size.height / 2), radius = size.width * 0.22f))
            })
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MatchStatus(g)
                Text(raw = true, text = listOf(g.groupName, g.note).filter { it.isNotBlank() }.distinct().joinToString(" · "), color = Tok.TextMid, fontSize = 12.5.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (SportHubFavs.isFavGame(g)) AppIcon(AIcon.Star, DS.Gold, size = 12.dp)
            }
            if (g.solo) Text(raw = true, text = g.title, color = Tok.TextHi, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                LiveCrest(g.home.logo, g.home.abbr, 24.dp)
                Text(raw = true, text = g.home.short, color = Tok.TextHi, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                HubNum(if (long) "–" else if (g.state == 0) hhmm(g.start) else scoreLine(g), Tok.TextHi, if (hhmm(g.start).length > 5 && g.state == 0) 14.sp else 20.sp, Modifier.padding(horizontal = 3.dp))
                Text(raw = true, text = g.away.short, color = Tok.TextHi, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                LiveCrest(g.away.logo, g.away.abbr, 24.dp)
            }
            if (long) HubNum(listOf(g.home, g.away).joinToString("  ") { t -> t.abbr.ifBlank { t.short.take(3).uppercase() } + " " + (t.score ?: "–") }, Tok.TextMid, 12.sp, weight = FontWeight.SemiBold)
            if (g.state != 2) HubChannelLine(line, size = 12.5.sp)
            if (slim) buttons()
        }
        if (!slim) buttons()
    }
}

/** Height of the buttons of the hub in design pixels. */
internal const val HUB_KEY = 56

/** Main button of a game: one button that changes its text while the channel is searched, so the focus stays on it. */
@Composable
internal fun HubMainButton(main: SportStateLogic.Main, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val (text, icon) = when (main) {
        SportStateLogic.Main.WATCH -> "Live ansehen" to AIcon.Play
        SportStateLogic.Main.TUNE -> "Sender einschalten" to AIcon.Play
        SportStateLogic.Main.ARCHIVE -> "Von Anfang an ansehen" to AIcon.History
        SportStateLogic.Main.SEARCHING -> "Sender wird gesucht" to AIcon.Live
        else -> "Sender zuordnen" to AIcon.Edit
    }
    HeroButton(text, icon, true, modifier, HUB_KEY) { onClick() }
}

// ───────── States ─────────

@Composable
internal fun HubLoading(text: String = "Lade Daten …") {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LoadingCircle(18.dp)
        Text(text, color = Tok.TextMid, fontSize = 14.sp)
    }
}

/**
 * Empty or failed area: icon, what is the case, why, and the next step as a button. It stands at the top left like a heading, because most areas go on
 * below it (next games, sports on TV). [code] = short technical reason of a failure.
 */
@Composable
internal fun HubEmpty(icon: AIcon, title: String, text: String, action: String? = null, code: String? = null,
    /** T-630: focus and keys of the action button. */
    actionModifier: Modifier = Modifier, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(DS.RadiusKey)).background(Surf), contentAlignment = Alignment.Center) { AppIcon(icon, if (icon == AIcon.Warning) DS.Warning else Accent2, size = 19.dp) }
        Column(Modifier.widthIn(max = 640.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = Tok.TextHi, fontSize = 17.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
            if (text.isNotBlank()) Text(text, color = Tok.TextMid, fontSize = 13.5.sp, lineHeight = 17.sp)
            if (!code.isNullOrBlank()) Text(raw = true, text = code, color = Tok.TextLow, fontSize = 12.5.sp)
            if (action != null && onAction != null) Box(Modifier.padding(top = 6.dp)) { HeroButton(action, AIcon.Right, true, actionModifier, h = HUB_KEY) { onAction() } }
        }
    }
}

/** Notice above content that is still usable (old data, results switched off): one line of text and the way out. [text] is shown as given. */
@Composable
internal fun HubNotice(text: String, action: String, icon: AIcon = AIcon.Warning, onAction: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(DS.RadiusKey)).background(Surf).padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        AppIcon(icon, if (icon == AIcon.Warning) DS.Warning else Accent2, size = 20.dp)
        Text(raw = true, text = text, color = Tok.TextMid, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        HubChip(action, null, false, translate = true) { onAction() }
    }
}

/** "Results from 18:42": the notice while the service does not answer and old games are shown. */
@Composable
internal fun HubStaleNotice(leagues: List<SportData.League>, onRetry: () -> Unit) {
    val since = SportStateLogic.staleSince(leagues.map { SportData.state(it) })
    HubNotice(
        if (since > 0) Lang.tr("Stand {0}. Der Ergebnisdienst antwortet gerade nicht.").replace("{0}", hhmm(since / 1000)) else Lang.tr("Der Ergebnisdienst antwortet gerade nicht."),
        "Erneut versuchen", onAction = onRetry
    )
}

/** Switch of a favourite (league, player, team). */
@Composable
internal fun FavoriteButton(on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) =
    HubChip(if (on) "Favorit" else "Als Favorit merken", null, on, modifier, aicon = if (on) AIcon.Star else AIcon.StarOutline, translate = true, height = 44.dp, onClick = onClick)

// ───────── Lists for LazyColumns ─────────

/** Statistics home | name | away with a bar that shows the share of both sides. */
internal fun LazyListScope.statisticsItems(stats: List<SportMatch.Stat>) {
    items(stats.size) { i ->
        val s = stats[i]
        FRow {
            // Layout: a long team name is cut with an ellipsis instead of wrapping in the narrow column
            Text(raw = true, text = s.home, color = hubHi(), fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TNUM, modifier = Modifier.width(92.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(raw = true, text = s.label, color = hubLow(), fontSize = 12.5.sp, textAlign = TextAlign.Center)
                val a = s.home.removeSuffix("%").toFloatOrNull()
                val b = s.away.removeSuffix("%").toFloatOrNull()
                if (a != null && b != null && a + b > 0f) KeyProgress(a / (a + b), LocalHubFocus.current, Modifier.padding(top = 3.dp))
            }
            Text(raw = true, text = s.away, color = hubHi(), fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TNUM, modifier = Modifier.width(92.dp))
        }
    }
}

/** Timeline of a game: minute, kind of event (goal, card, substitution) and text. */
internal fun LazyListScope.timelineItems(events: List<SportMatch.Ev>, max: Int = Int.MAX_VALUE) {
    val list = events.take(max)
    items(list.size) { i ->
        val e = list[i]
        FRow {
            HubNum(e.time, hubMark(), 13.5.sp, Modifier.width(64.dp))
            EventMark(e.type)
            Text(raw = true, text = e.text, color = if (e.goal) hubHi() else if (LocalHubFocus.current) Color.White else Tok.TextMid, fontSize = 13.5.sp, lineHeight = 16.5.sp,
                fontWeight = if (e.goal) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
        }
    }
}

/** Small symbol per event type, drawn with the app's icons and colours (no emoji). */
@Composable
internal fun EventMark(type: String) {
    val t = type.lowercase()
    Box(Modifier.width(22.dp), contentAlignment = Alignment.Center) {
        when {
            t.contains("yellow") -> Box(Modifier.size(11.dp, 15.dp).clip(RoundedCornerShape(DS.RadiusSign)).background(DS.Gold))
            t.contains("red card") -> Box(Modifier.size(11.dp, 15.dp).clip(RoundedCornerShape(DS.RadiusSign)).background(DS.Error))
            t.contains("goal") || t.contains("touchdown") || t.contains("penalty - scored") -> AppIcon(AIcon.Dot, hubMark(), size = 16.dp)
            t.contains("substitution") -> AppIcon(AIcon.Refresh, hubLow(), size = 15.dp)
            else -> {}
        }
    }
}

/** Earlier game of two teams (head to head, form): date, names, score in the middle. Only read. */
@Composable
internal fun ResultRow(date: Long, home: String, homeLogo: String?, away: String, awayLogo: String?, score: String) {
    FRow {
        HubNum(dayLabel(date), hubLow(), 12.5.sp, Modifier.width(92.dp), weight = FontWeight.Medium)
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            Text(raw = true, text = home, color = hubHi(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            LiveCrest(homeLogo, "", 24.dp)
        }
        HubNum(score.ifBlank { "–" }, if (score.isBlank()) hubLow() else hubHi(), 14.sp, Modifier.width(86.dp), align = TextAlign.Center)
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiveCrest(awayLogo, "", 24.dp)
            Text(raw = true, text = away, color = hubHi(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Head of a game page: teams with crests, score and status. With [onHome], [onAway], [onLeague] the crests and the competition are keys that
 * open the team and the league (T-390; before: three more buttons in the action row).
 */
@Composable
internal fun MatchHeader(g: SportData.Game, crest: Dp, onHome: (() -> Unit)? = null, onAway: (() -> Unit)? = null, onLeague: (() -> Unit)? = null) {
    val league: @Composable () -> Unit = { if (onLeague != null) HubMore(SportData.leagueOf(g)?.name ?: g.groupName, onClick = onLeague) }
    if (g.solo) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                MatchStatus(g)
                Text(raw = true, text = g.title, color = Tok.TextHi, fontSize = 21.sp, lineHeight = 35.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(raw = true, text = listOf(g.note, g.venue).filter { it.isNotBlank() }.joinToString(" · "), color = Tok.TextLow, fontSize = 13.sp)
            }
            league()
        }
        return
    }
    val side = @Composable { t: SportData.Team, m: Modifier, click: (() -> Unit)? ->
        val body = @Composable {
            Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                LiveCrest(t.logo, t.abbr.ifBlank { t.short }, crest)
                Text(raw = true, text = t.name, color = hubHi(), fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                t.record?.let { HubNum(it, hubLow(), 12.5.sp, weight = FontWeight.Medium) }
            }
        }
        if (click != null) HubKey(click, m, fill = Color.Transparent) { body() } else Box(m) { body() }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        side(g.home, Modifier.weight(1f), onHome)
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            MatchStatus(g, time = false)
            if (SportFilterLogic.longScore(g.home.score, g.away.score) && !SportFilterLogic.hidesScore(SportHubPrefs.hideResults, g.state)) {
                HubNum(g.home.score ?: "–", Tok.TextHi, 16.sp)
                HubNum(g.away.score ?: "–", Tok.TextHi, 16.sp)
            } else HubNum(if (g.state == 0) hhmm(g.start) else scoreLine(g), Tok.TextHi, if (g.state == 0 && hhmm(g.start).length > 5) 24.sp else 34.sp)
            if (g.venue.isNotBlank()) Text(raw = true, text = g.venue, color = Tok.TextLow, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 260.dp))
            league()
        }
        side(g.away, Modifier.weight(1f), onAway)
    }
}
