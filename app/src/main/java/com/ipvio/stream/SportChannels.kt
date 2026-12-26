package com.ipvio.stream

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** T-262f: one sports show of the TV guide with its sport (key of the filter), the name of the sport and whether it names one of the user's teams. */
internal class ChShow(val s: SportLogic.Slot, val sport: String, val cat: String, val fav: Boolean)

/** T-390: the sports of the TV guide under the filter of the hub. [all] = shows before the filter (null = still being read). */
internal class SportShows(val all: List<ChShow>?, val now: List<SportLogic.Slot>, val soon: List<SportLogic.Slot>, private val cats: Map<Int, String>, val nowSec: Long) {
    fun category(s: SportLogic.Slot): String = cats[System.identityHashCode(s)]?.takeIf { it != SportLogic.catName(SportLogic.OTHER) }.orEmpty()
}

/**
 * Sports shows that run now and later (next 48 hours) on the user's channels, from the TV guide the hub reads ([SportWatch.slots]); no results
 * service needed. A show counts as a favourite when its title or description names one of the user's teams.
 */
@Composable
internal fun rememberSportShows(filter: HubFilter): SportShows {
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); tick++ } }
    // The slots change about once a minute (the hub recomputes them); reading the version recomposes the list then
    val version = SportWatch.version
    val favKey = SportHubFavs.teams.size + SportFavs.keys.size
    val shows by produceState<List<ChShow>?>(null, version, favKey) {
        val names = SportHubFavs.teamList().flatMap { listOf(it.name, it.short) }
        val slots = SportWatch.slots
        value = withContext(Dispatchers.Default) {
            slots.map { s ->
                val cat = SportLogic.catName(SportCategoryMemo.of(s.prog.title, s.ch.title + " " + s.ch.group))
                ChShow(s, SportFilterLogic.sportKeyOfCat(cat), cat, SportFilterLogic.mentionsAny(s.prog.title + " " + s.prog.desc, names))
            }
        }
    }
    val all = shows
    val nowSec = remember(tick, all) { System.currentTimeMillis() / 1000 }
    // T-593: all shows of 48 hours are filtered and sorted in the background too; the last lists stay until the new ones are there
    val lists by produceState(SportShows(null, emptyList(), emptyList(), emptyMap(), nowSec), all, nowSec, filter.sports, filter.favOnly) {
        if (all != null) value = withContext(Dispatchers.Default) { sportShowsOf(all, nowSec, filter.sports, filter.favOnly) }
    }
    return lists
}

/** The running and the later shows of [all] at [nowSec] under the filter. Off the main thread: [all] can hold tens of thousands of shows. */
internal fun sportShowsOf(all: List<ChShow>, nowSec: Long, sports: Set<String>, favOnly: Boolean): SportShows {
    val view = SportFilterLogic.filter(all, sports, favOnly, { it.sport }, { it.fav })
    val slots = SportLogic.current(view.map { it.s }, nowSec, 48 * 3600L)
    val (now, soon) = SportLogic.display(slots, 600)
    val byShow = view.associate { (it.s.ch.id + "|" + it.s.prog.start) to it.cat }
    return SportShows(all, now, soon.distinctBy { it.ch.id + "|" + it.prog.start }, (now + soon).associate { System.identityHashCode(it) to byShow[it.ch.id + "|" + it.prog.start].orEmpty() }, nowSec)
}

/** "On TV now": tiles of the running sports shows. Also the fallback of Today while there are no games or no results. */
internal fun LazyListScope.sportNowItems(hub: HubCtx, shows: SportShows, pad: Modifier, max: Int = 10, top: Dp = 10.dp, action: String? = null, onAction: (() -> Unit)? = null) {
    item(key = "tvh") { HubHead("Sport im TV-Programm", pad, count = shows.now.size.takeIf { it > 0 }, top = top, action = action, onAction = onAction) }
    if (shows.all == null) item(key = "tvl") { Box(pad) { HubLoading("Lade …") } }
    else if (shows.now.isEmpty()) item(key = "tvn") {
        Text(if (Xmltv.channelCount == 0) "TV-Guide wird noch geladen" else "Gerade läuft keine passende Sendung.", color = Tok.TextLow, fontSize = 13.sp, modifier = pad.padding(vertical = 4.dp))
    } else item(key = "tvt") {
        Box(pad) {
            HubGrid(shows.now.take(max), 5) { s, m ->
                HubChannelTile(s.ch.title, s.prog.title, hhmm(s.prog.start) + " – " + hhmm(s.prog.end), SportFilterLogic.progress(s.prog.start, s.prog.end, shows.nowSec), m) {
                    hub.play(s.ch, shows.now.map { it.ch }.distinctBy { it.id })
                }
            }
        }
    }
}

/**
 * Channels (T-262f, T-390, T-403, T-473): the sports as keys, a search field, the games running now, what comes later (Menu key or long OK
 * sets a reminder) and the way to "All sports channels" ([AllChannelsPage]). One game stands once, however many channels carry it: with
 * several channels OK offers them. Works without the results service.
 */
@Composable
internal fun HubChannels(hub: HubCtx, filter: HubFilter) {
    val ctx = LocalContext.current
    val shows = rememberSportShows(filter)
    val built = rememberShowEntries(shows)
    val nowSec = shows.nowSec
    // Ended channels leave, the sport keys count entries, then the chosen sports apply
    val current = remember(built, nowSec) { built?.mapNotNull { it.at(nowSec) } }
    filter.Counts(remember(current, filter.favOnly) { SportFilterLogic.counts(current.orEmpty(), filter.favOnly, { it.sport }, { it.fav }) })
    val entries = remember(current, filter.sports, filter.favOnly) { current?.let { c -> SportFilterLogic.filter(c, filter.sports, filter.favOnly, { it.sport }, { it.fav }) } }
    val ready = rememberSportChannels(hub.live)
    val touch = isTouch()
    var allSoon by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf(HubMemory.channelQuery) }
    val search: (String) -> Unit = { query = it; HubMemory.channelQuery = it }
    val clear = remember { FocusRequester() }
    // Back empties the search first; the cursor goes to X, so it never drops out of the page with its row
    BackHandler(enabled = query.isNotEmpty()) { search(""); runCatching { clear.requestFocus() } }
    var choose by remember { mutableStateOf<Pair<ShowEntry, Boolean>?>(null) }   // entry and "for a reminder"
    val found = rememberSearch(query, entries, ready, filter.sports, nowSec)
    val pad = Modifier.padding(horizontal = DS.PageX)
    val zone = General.zone()
    val openAll = { hub.nav.open(HubPage.AllChannels) }
    val now = remember(entries, nowSec) { entries.orEmpty().filter { it.liveAt(nowSec) }.sortedWith(compareBy({ !it.fav }, { it.sport }, { it.title.lowercase() })) }
    val soon = remember(entries, nowSec) { entries.orEmpty().filter { !it.liveAt(nowSec) }.sortedBy { it.start } }
    val playlist = remember(now, soon) { (now + soon).map { it.shows[0].ch }.distinctBy { it.id } }
    fun open(e: ShowEntry) {
        if (e.shows.size == 1) hub.play(e.shows[0].ch, playlist) else choose = e to false
    }
    fun remind(e: ShowEntry) {
        val set = e.shows.filter { SportAlerts.hasReminder(SportReminderLogic.broadcastKey(it.ch.id, it.prog.start)) }
        if (e.shows.size > 1 && set.isEmpty()) { choose = e to true; return }
        (if (set.isEmpty()) e.shows else set).forEach { toggleShowReminder(ctx, it) }
    }

    Column(Modifier.fillMaxSize()) {
        HubSportChips(filter)
        Row(pad.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f, fill = false).widthIn(max = 420.dp)) {
                Field(
                    query, search, "Spiel, Team, Liga oder Sender suchen …", modifier = Modifier.fillMaxWidth(), height = touchHeight(32.dp), textSize = 13.sp, padStart = 10.dp,
                    leading = { AppIcon(AIcon.Search, Tok.TextLow, size = 15.dp) }, phone = PhoneKeyboardLogic.Mode.SHARED
                )
            }
            val spoken = Lang.tr("Suche löschen")
            HubKey({ search("") }, Modifier.size(touchHeight(32.dp)).semantics { contentDescription = spoken }, fill = Surf2, req = clear) {
                AppIcon(AIcon.Close, if (query.isEmpty()) hubLow() else hubHi(), size = 15.dp)
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 2.dp, bottom = 20.dp)) {
            if (query.isNotBlank()) {
                searchItems(hub, found, nowSec, zone, pad, { open(it) }, { remind(it) })
                return@LazyColumn
            }
            if (shows.all != null && shows.all.isEmpty() && ready != null && ready.isEmpty()) {
                item(key = "nothing") {
                    Box(pad) { HubEmpty(AIcon.Live, "Keine Sportsender gefunden", "Sportsender werden an Kategorie und Namen erkannt (z. B. „Sport“, „DAZN“, „Eurosport“). Sport-Sendungen erscheinen, sobald der TV-Guide geladen ist.") }
                }
                return@LazyColumn
            }
            item(key = "tvh") { HubHead("Sport im TV-Programm", pad, count = now.size.takeIf { it > 0 }, top = 2.dp, action = "Alle Sportsender", onAction = openAll) }
            if (entries == null) item(key = "tvl") { Box(pad) { HubLoading("Lade …") } }
            else if (now.isEmpty()) item(key = "tvn") {
                Text(if (Xmltv.channelCount == 0) "TV-Guide wird noch geladen" else "Gerade läuft keine passende Sendung.", color = Tok.TextLow, fontSize = 13.sp, modifier = pad.padding(vertical = 4.dp))
            } else item(key = "tvt") {
                Box(pad) {
                    HubGrid(now.take(10), 5) { e, m ->
                        val s = e.shows.firstOrNull { it.prog.start <= nowSec } ?: e.shows[0]
                        HubChannelTile(channelLabel(e), e.title, hhmm(s.prog.start) + " – " + hhmm(s.prog.end), SportFilterLogic.progress(s.prog.start, s.prog.end, nowSec), m) { open(e) }
                    }
                }
            }
            if (soon.isNotEmpty()) {
                item(key = "ut") { HubHead("Kommende Sendungen", pad, action = if (soon.size <= SOON) null else if (allSoon) "Weniger" else "Alle anzeigen") { allSoon = !allSoon } }
                val later = soon.take(if (allSoon) 60 else SOON)
                val laterKeys = LazyKeysLogic.uniqueBy(later) { "u" + it.id }   // T-263, T-490: unique LazyColumn keys
                items(later.size, key = { laterKeys[it] }) { i ->
                    val e = later[i]
                    Box(pad.padding(bottom = 4.dp)) { EntryRow(e, nowSec, zone, { remind(e) }) { open(e) } }
                }
                if (!touch) item(key = "hint") { Text("Menü: Erinnern", color = Tok.TextLow, fontSize = 12.sp, modifier = pad.padding(top = 2.dp)) }
            }
        }
    }
    choose?.let { (e, reminder) ->
        val ordered = orderedShows(e, nowSec)
        ChannelChoiceDialog(
            e.title, hhmm(e.start) + " · " + Lang.tr(if (reminder) "Für welchen Sender erinnern?" else "Sender wählen"),
            ordered.map {
                ChannelChoice(it.ch, hhmm(it.prog.start) + " · " + it.prog.title, SportAlerts.hasReminder(SportReminderLogic.broadcastKey(it.ch.id, it.prog.start)))
            }, { choose = null }
        ) { ch ->
            choose = null
            if (reminder) toggleShowReminder(ctx, ordered.first { it.ch.id == ch.id }) else hub.play(ch, ordered.map { it.ch })
        }
    }
}

private fun toggleShowReminder(ctx: android.content.Context, s: SportLogic.Slot) {
    val on = SportAlerts.toggleReminder(ctx, SportReminderLogic.broadcastKey(s.ch.id, s.prog.start), s.prog.start, s.prog.title + " · " + s.ch.title)
    AppToast.show(ctx, Lang.tr(if (on) "Erinnerung gesetzt" else "Erinnerung entfernt"))
}

/** Row of one entry: time, day or "Live", sport, title, channel or number of channels, bell. */
@Composable
private fun EntryRow(e: ShowEntry, nowSec: Long, zone: java.util.TimeZone, onMenu: () -> Unit, onClick: () -> Unit) {
    val live = e.liveAt(nowSec)
    val day = if (live) Lang.tr("Live") else if (SportLogic.startsIn(1, e.start, nowSec, zone)) null else dayNumLabel(e.start)
    HubBroadcastRow(
        hhmm(e.start), day, Lang.tr(e.cat), e.title, channelLabel(e),
        e.shows.any { SportAlerts.hasReminder(SportReminderLogic.broadcastKey(it.ch.id, it.prog.start)) },
        onMenu = if (live) null else onMenu, onClick = onClick
    )
}

/** The matching entries (running ones first) and sports channels of a search. */
private class Found(val games: List<ShowEntry>, val channels: List<Item>)

/** The result of [query], computed in the background after each change; null while it is built for the first time. */
@Composable
private fun rememberSearch(query: String, entries: List<ShowEntry>?, channels: List<Item>?, sports: Set<String>, nowSec: Long): Found? {
    val wanted = query.isNotBlank()
    // The searchable names once per channel list, not at every letter
    val names by produceState<List<Pair<Item, String>>?>(null, channels, wanted) {
        value = if (!wanted || channels == null) null
        else withContext(Dispatchers.Default) { channels.distinctBy { it.id }.map { it to SportShowGroupLogic.haystack(listOf(it.title)) } }
    }
    val found by produceState<Found?>(null, query, entries, names, sports, nowSec) {
        val all = entries
        val chs = names
        if (!wanted || all == null || chs == null) { value = null; return@produceState }
        value = withContext(Dispatchers.Default) {
            val games = all.filter { SportShowGroupLogic.matches(query, it.hay) }.sortedWith(compareBy({ !it.liveAt(nowSec) }, { it.start })).take(RESULTS)
            val bySport = if (sports.isEmpty()) emptyMap() else all.flatMap { e -> e.shows.map { it.ch.id to e.sport } }.groupBy({ it.first }, { it.second })
            val hits = chs.asSequence().filter { SportShowGroupLogic.matches(query, it.second) }.map { it.first }
                .filter { c ->
                    sports.isEmpty() || SportHubLogic.channelSports(
                        SportFilterLogic.sportKeyOfCat(SportLogic.catName(SportCategoryMemo.of("", c.title + " " + c.group))), bySport[c.id].orEmpty(), SPORT_OTHER
                    ).any { it in sports }
                }
                .take(RESULTS).toList()
            Found(games, hits)
        }
    }
    return found
}

/** Result of the search: the matching games and shows, then the sports channels whose name matches. */
private fun LazyListScope.searchItems(
    hub: HubCtx, found: Found?, nowSec: Long, zone: java.util.TimeZone, pad: Modifier, onOpen: (ShowEntry) -> Unit, onRemind: (ShowEntry) -> Unit
) {
    if (found == null) {
        item(key = "sl") { Box(pad) { HubLoading("Lade …") } }
        return
    }
    val games = found.games
    val names = found.channels
    if (games.isEmpty() && names.isEmpty()) {
        item(key = "sn") { Box(pad) { HubEmpty(AIcon.Info, "Keine Treffer", "Dazu gibt es in den nächsten 48 Stunden keine Sendung und keinen Sportsender.") } }
        return
    }
    if (games.isNotEmpty()) {
        item(key = "sgh") { HubHead("Spiele und Sendungen", pad, count = games.size, top = 4.dp) }
        val gameKeys = LazyKeysLogic.uniqueBy(games) { "g" + it.id }
        items(games.size, key = { gameKeys[it] }) { i -> val e = games[i]; Box(pad.padding(bottom = 4.dp)) { EntryRow(e, nowSec, zone, { onRemind(e) }) { onOpen(e) } } }
    }
    if (names.isNotEmpty()) {
        item(key = "sch") { HubHead("Sender", pad, count = names.size) }
        items(names.size, key = { "c" + names[it].id }) { i -> Box(pad.padding(bottom = 3.dp)) { SportChannelRow(names[i], null, nowSec) { hub.play(names[i], names) } } }
    }
}

/** At most this many entries and channels of a search. */
private const val RESULTS = 60

/** Rows of "Later" before "Show all" is pressed. */
private const val SOON = 8

/** The sports channels of [live]; null while they are filtered. */
@Composable
internal fun rememberSportChannels(live: List<Item>): List<Item>? {
    // T-278 (ANR): the sports filter (patterns over every channel) runs in the background, once per list and shared with the hub's prewarm
    val channelsFor by produceState<Pair<Any, List<Item>>?>(SportWatch.readySportChannels(live)?.let { live to it }, IdentityKey(live)) {
        value = live to withContext(Dispatchers.IO) { SportWatch.sportChannelsInBackground(live) }   // T-337: waits for the filter lock, so not on the Default pool
    }
    return ListWorkLogic.forInput(channelsFor, live) ?: SportWatch.readySportChannels(live)
}
