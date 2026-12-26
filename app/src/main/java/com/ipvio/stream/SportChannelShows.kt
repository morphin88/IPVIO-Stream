package com.ipvio.stream

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * T-473: one entry of the Channels tab: a game (or a show) with every channel that carries it. [shows] = the show of each channel,
 * in the order of the guide; [sport] = key of the sport filter; [hay] = the searchable text.
 */
internal class ShowEntry(
    val id: String, val title: String, val shows: List<SportLogic.Slot>, val start: Long, val sport: String, val cat: String,
    val fav: Boolean, val hay: String
) {
    val end: Long = shows.maxOf { it.prog.end }
    fun liveAt(nowSec: Long) = shows.any { it.prog.start <= nowSec && it.prog.end > nowSec }
    /** The entry without the channels whose show is over; null when none is left. */
    fun at(nowSec: Long): ShowEntry? {
        val left = shows.filter { it.prog.end > nowSec }
        return if (left.size == shows.size) this else if (left.isEmpty()) null else ShowEntry(id, title, left, start, sport, cat, fav, hay)
    }
}

/** Games of the results service for today and the next two days, only what is already loaded (no request from here). */
private fun knownGames(): List<SportData.Game> {
    if (!General.sportLive) return emptyList()
    val zone = General.zone()
    return SportLeagues.enabled().filter { it.kind == SportData.KIND_TEAM }
        .flatMap { l -> (0..2).flatMap { d -> SportData.peek(l, SportData.ymd(d, zone)).orEmpty() } }.distinctBy { it.key }
}

/** T-603: the searchable text of an entry, kept between two readings of the guide. */
private val entryTexts = SportTextMemo<List<String>, String>(10_000) { SportShowGroupLogic.haystack(it) }

/** Puts [all] together to entries. Off the main thread. */
internal fun showEntries(all: List<ChShow>, nowSec: Long): List<ShowEntry> {
    val list = all.filter { it.s.prog.end > nowSec && it.s.prog.start <= nowSec + 48 * 3600L }
    val games = knownGames()
    val gameByKey = games.associateBy { it.key }
    val gameKeys = games.mapNotNull { g -> SportData.gameKeys(g)?.let { SportShowGroupLogic.Game(g.key, g.start, it.homeAll, it.awayAll) } }
    val shows = list.map { c ->
        val sport = SportCategoryMemo.of(c.s.prog.title, "").takeIf { it != SportLogic.OTHER }
        SportShowGroupLogic.Show(c.s.prog.title, c.s.prog.desc, c.s.prog.start, c.s.prog.end, sport)
    }
    return SportShowGroupLogic.group(shows, gameKeys).map { g ->
        val members = g.members.map { list[it] }
        // One show per channel: the longest one (the game rather than the pre-game show)
        val perChannel = members.groupBy { it.s.ch.id }.values.map { l -> l.maxByOrNull { it.s.prog.end - it.s.prog.start }!!.s }
        val game = g.game?.let { gameByKey[it] }
        val pair = g.pair
        val title = when {
            perChannel.size == 1 -> perChannel[0].prog.title
            game != null && g.variant.isEmpty() -> gameTitle(game)
            pair != null && g.variant.isEmpty() -> pair.home + " – " + pair.away
            else -> members.minOf { it.s.prog.title.length }.let { n -> members.first { it.s.prog.title.length == n }.s.prog.title }
        }
        val sport = members.map { it.sport }.filter { it != SPORT_OTHER }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: SPORT_OTHER
        val cat = members.firstOrNull { it.sport == sport }?.cat ?: members[0].cat
        val texts = ArrayList<String>()
        texts.add(title)
        members.forEach { texts.add(it.s.prog.title); texts.add(it.s.ch.title); texts.add(it.s.ch.group) }
        texts.add(cat); texts.add(Lang.tr(cat))
        if (game != null) { texts.add(game.home.name); texts.add(game.away.name); texts.add(game.groupName) }
        val first = members.minByOrNull { it.s.prog.start * 31 + it.s.ch.id.hashCode() }!!.s
        ShowEntry(first.ch.id + "|" + first.prog.start, title, perChannel, g.start, sport, cat, members.any { it.fav }, entryTexts[texts.distinct()])
    }
}

/** The entries of the sports shows; null while they are built. Computed in the background, once per guide reading. */
@Composable
internal fun rememberShowEntries(shows: SportShows): List<ShowEntry>? {
    // A later result of the service (games loaded after the tab opened) is picked up after a while
    var later by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { delay(8_000); later++; while (true) { delay(5 * 60_000); later++ } }
    val entries by produceState<List<ShowEntry>?>(null, shows.all, later) {
        val all = shows.all
        value = if (all == null) null else withContext(Dispatchers.Default) { showEntries(all, System.currentTimeMillis() / 1000) }
    }
    return entries
}

/** The channels of [e] in the order they are offered: favorites, watched lately, better quality; for a running entry the running ones first. */
internal fun orderedShows(e: ShowEntry, nowSec: Long): List<SportLogic.Slot> {
    val ordered = SportShowGroupLogic.channelOrder(
        e.shows, { Library.isFav(it.ch.id) }, { History.ids.indexOf(it.ch.id) }, { QualityLogic.rank(qualityOf(it.ch)) })
    return if (!e.liveAt(nowSec)) ordered else ordered.sortedBy { if (it.prog.start <= nowSec) 0 else 1 }
}

/** "7 Sender" or the name of the only channel. */
internal fun channelLabel(e: ShowEntry): String =
    if (e.shows.size == 1) e.shows[0].ch.title else Lang.tr("{0} Sender").replace("{0}", e.shows.size.toString())

/** One channel of a choice: [note] = what stands below the name. */
internal class ChannelChoice(val ch: Item, val note: String, val mark: Boolean = false)

/** The channels of one game: logo, name, quality; the cursor starts on the first one. [extra] = a row above (e.g. "Zum Spiel"). */
@Composable
internal fun ChannelChoiceDialog(title: String, subtitle: String, choices: List<ChannelChoice>, onClose: () -> Unit, extra: Pair<String, () -> Unit>? = null, onPick: (Item) -> Unit) {
    val first = remember { FocusRequester() }
    AppDialog(onClose) {
        LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(600)) { runCatching { first.requestFocus() }.getOrDefault(false) } }
        WindowCard(520.dp, gap = 4.dp, padding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
            Text(raw = true, text = title, color = Tok.TextHi, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 6.dp))
            Text(raw = true, text = subtitle, color = Tok.TextLow, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 6.dp).padding(bottom = 4.dp))
            LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                itemsIndexed(choices, key = { _, c -> c.ch.id }) { i, c ->
                    FRow({ onPick(c.ch) }, req = if (i == 0) first else null, fill = Surf, minHeight = 42.dp) {
                        if (!DevicePerf.reduceVisuals) LiveCrest(Xmltv.logoFor(c.ch), c.ch.title.take(2), 30.dp, disc = false)
                        Column(Modifier.weight(1f)) {
                            Text(raw = true, text = c.ch.title, color = hubHi(), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(raw = true, text = c.note, color = hubLow(), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        qualityOf(c.ch)?.let { Text(raw = true, text = it, color = hubLow(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                        if (Library.isFav(c.ch.id)) AppIcon(AIcon.Star, hubStar(), size = 14.dp)
                        if (c.mark) AppIcon(AIcon.Bell, hubMark(), size = 15.dp)
                        if (DeadLinks.isDead(c.ch.url)) AppIcon(AIcon.Warning, if (LocalHubFocus.current) Color.White else DS.Warning, size = 15.dp)
                    }
                }
            }
            if (extra != null) FRow(extra.second, minHeight = 36.dp) {
                AppIcon(AIcon.Info, hubLow(), size = 14.dp)
                Text(extra.first, color = hubHi(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

/** Game of "Calendar": with several channels the line names their number and OK offers them; otherwise as everywhere in the hub. */
@Composable
internal fun CalendarCell(g: SportData.Game, hub: HubCtx, onPick: (SportData.Game) -> Unit) {
    val ctx = LocalContext.current
    val day = dayNumLabel(g.start)
    val knows = SportStateLogic.knowsChannel(g.state, g.start, System.currentTimeMillis() / 1000)
    val n = if (knows) SportWatch.hitsShown(g, hub.live)?.size ?: 0 else 0
    if (n < 2) GameCell(g, hub, Modifier.fillMaxWidth(), day = day)
    else HubGameCell(
        g, ChanLine(SportStateLogic.Channel.FOUND, Lang.tr("{0} Sender").replace("{0}", n.toString())), { hub.menu(g) }, Modifier.fillMaxWidth(), day, comp = true,
        onRemind = if (isTouch() && canRemind(g)) ({ toggleGameReminder(ctx, g) }) else null
    ) { onPick(g) }
}

@Composable
internal fun CalendarPick(g: SportData.Game, hub: HubCtx, onClose: () -> Unit) {
    val hits = SportWatch.hitsShown(g, hub.live).orEmpty()
    if (hits.isEmpty()) return
    // T-490: the channels chosen by hand stay first, in their order; the found ones are sorted as before
    val (own, found) = hits.partition { it.why == 0 }
    val ordered = own + SportShowGroupLogic.channelOrder(found, { Library.isFav(it.ch.id) }, { History.ids.indexOf(it.ch.id) }, { QualityLogic.rank(qualityOf(it.ch)) })
    val choices = ordered.map {
        ChannelChoice(it.ch, when (it.why) { 0 -> Lang.tr("Von dir zugeordnet"); 1 -> it.show; else -> Lang.tr("Sendername passt") })
    }
    ChannelChoiceDialog(gameTitle(g), dayTime(g.start), choices, onClose, extra = "Zum Spiel" to { onClose(); hub.open(g) }) { ch ->
        onClose(); hub.play(ch, ordered.map { it.ch })
    }
}
