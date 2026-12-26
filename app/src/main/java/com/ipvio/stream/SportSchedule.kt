package com.ipvio.stream

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/**
 * Archive shows found for finished games in this session (game key to its channels, best first), read by the schedule, the menu and the page
 * of a game. Dropped when the channel list or its archive data changes.
 */
internal object SportArchiveMemory {
    var hits by mutableStateOf<Map<String, List<SportArchiveLogic.Hit<Item>>>>(emptyMap())
        private set
    private var key = ""
    /** Days (with the games they had) whose search is finished. */
    private val done = HashSet<String>()

    fun use(k: String) { if (k != key) { key = k; hits = emptyMap(); done.clear() } }
    fun isDone(day: String) = day in done
    fun finish(day: String) { done.add(day) }
    fun add(found: Map<String, List<SportArchiveLogic.Hit<Item>>>) { if (found.isNotEmpty()) hits = hits + found.mapValues { (_, l) -> SportArchiveLogic.rank(l) { it.id } } }
}

/** The games of [games] that a show of channel [ch] covers. */
private fun matchChannel(ch: Item, shows: List<EpgEntry>, games: List<SportData.Game>, now: Long): List<Pair<String, SportArchiveLogic.Hit<Item>>> {
    val out = ArrayList<Pair<String, SportArchiveLogic.Hit<Item>>>()
    for (g in games) {
        val e = SportArchiveLogic.bestShow(shows, g.start, now, { Catchup.canPlay(ch, it, now) }, { s, d -> SportWatch.showMatches(g, s.title + " " + s.desc, d) }) ?: continue
        out.add(g.key to SportArchiveLogic.Hit(ch, e, kotlin.math.abs(e.start - g.start)))
    }
    return out
}

/** Progress of the archive search: [channels] false = no channel of the playlist has an archive. */
internal class ArchiveSearch(val running: Boolean, val channels: Boolean)

/**
 * T-262g, T-390: looks for the finished ones of [games] in the archives of the user's channels. The guide of each channel is read, four at
 * a time, at most [SportArchiveLogic.MAX_CHANNELS]; what is found appears at once in [SportArchiveMemory]. [run] false = no search; a day
 * ([offset] to today) before the longest archive of the playlist is not searched either. [pool] = the channels of [rememberArchivePool].
 */
@Composable
private fun rememberArchivePool(hub: HubCtx): List<Item>? {
    val live = hub.live
    val catchupVersion = Catchup.version
    val ready = SportWatch.sportReady
    // Channels with an archive that can show sports: the sports channels (read off the main thread), with catch-up
    val pool by produceState<List<Item>?>(null, live, catchupVersion, ready) {
        value = withContext(Dispatchers.Default) { (SportWatch.readySportChannels(live) ?: live.filter { SportLogic.isSportChannel(it) }).filter { Catchup.has(it) } }
    }
    return pool
}

@Composable
private fun rememberArchiveSearch(hub: HubCtx, pool: List<Item>?, offset: Int, games: List<SportData.Game>, run: Boolean): ArchiveSearch {
    val live = hub.live
    val catchupVersion = Catchup.version
    val ended = games.filter { SportArchiveLogic.isCandidate(it.state, statusKind(it)) }
    val day = ended.map { it.key }.sorted().joinToString("|")
    val searching by produceState(false, pool, day, offset, run) {
        val channels = pool
        if (channels != null) SportArchiveMemory.use("${System.identityHashCode(live)}|${live.size}|$catchupVersion|${channels.size}")
        if (!run || channels.isNullOrEmpty() || ended.isEmpty() || offset !in SportArchiveLogic.range(Catchup.maxDays(channels)) || SportArchiveMemory.isDone(day)) { value = false; return@produceState }
        // T-594: a search that got no guide at all (offline, guide not loaded yet) is repeated as soon as a guide is loaded.
        while (true) {
            val guide = Xmltv.channelCount
            value = true
            // Channels already known for a game (assigned by hand, named in the channel name) first, then the other sports channels
            val order = withContext(Dispatchers.IO) {   // T-337: hub.chans waits for the channel filter and index, so not on the Default pool
                val known = ended.flatMap { g -> runCatching { hub.chans(g) }.getOrDefault(emptyList()) }.filter { Catchup.has(it) }
                SportArchiveLogic.channelsToRead(known, channels, { it.id })
            }
            val hits = HashMap<String, MutableList<SportArchiveLogic.Hit<Item>>>()
            var read = false
            val now = System.currentTimeMillis() / 1000
            val gate = Semaphore(4)
            coroutineScope {
                order.map { ch ->
                    async {
                        val shows = runCatching { gate.withPermit { EpgFull.get(ch) } }.getOrDefault(emptyList())
                        if (SportScreenLogic.hasPast(shows, now)) read = true
                        val found = withContext(Dispatchers.Default) { matchChannel(ch, shows, ended, now) }
                        for ((k, h) in found) hits.getOrPut(k) { ArrayList() }.add(h)
                        if (found.isNotEmpty()) SportArchiveMemory.add(found.map { it.first }.distinct().associateWith { hits.getValue(it).toList() })
                    }
                }.awaitAll()
            }
            if (read) SportArchiveMemory.finish(day)
            value = false
            if (read) return@produceState
            snapshotFlow { Xmltv.channelCount }.first { it != 0 && it != guide }
        }
    }
    return ArchiveSearch(searching || pool == null, pool.orEmpty().isNotEmpty())
}

/** Games of a day; [done] = every league has answered. */
private class DayGames(val games: List<SportData.Game>, val done: Boolean)

/** The games of day [day] (offset to today) of all active leagues; each league adds its games as soon as it answers. */
@Composable
private fun rememberDayGames(day: Int, retry: Int): DayGames {
    val leaguesKey = SportLeagues.off.joinToString("|")
    val data by produceState(DayGames(emptyList(), false), day, leaguesKey, retry) {
        value = DayGames(emptyList(), false)
        val ymd = SportData.ymd(day, General.zone())
        val leagues = SportLeagues.enabled()
        // T-077: each league shows its games as soon as it answers (before: all leagues had to answer first, up to 12 s)
        val got = LinkedHashMap<String, List<SportData.Game>>()
        fun all() = got.values.flatten().distinctBy { it.key }
        coroutineScope {
            leagues.map { l ->
                launch {
                    val part = SportData.fetch(l, ymd, if (day == 0) 40_000 else 300_000)
                    got[l.path] = part
                    if (part.isNotEmpty()) value = DayGames(all(), false)
                }
            }.joinAll()
        }
        SportFeed.put(all())
        value = DayGames(all(), true)
        // T-390: games of another day that still run (after midnight) are loaded again; today is refreshed by the feed of the hub
        while (true) {
            val running = leagues.filter { l -> SportStateLogic.reloads(day, got[l.path].orEmpty().count { it.state == 1 }) }
            if (running.isEmpty()) break
            delay(running.minOf { SportFeed.interval(it, got[it.path].orEmpty()) })
            running.forEach { l -> val part = SportData.fetch(l, ymd, 15_000); got[l.path] = part; SportFeed.put(part) }
            value = DayGames(all(), true)
        }
    }
    return data
}

/**
 * Schedule (T-262d, T-390, T-403): day row (7 days back, 14 ahead, calendar), then the games of the day by kick-off time in two columns.
 * A finished game of a past day carries the archive mark with the channel when a channel has the show. The filter "archive only" moved to
 * the Archive tab, so it can never stay on and hide the coming games.
 */
@Composable
internal fun HubSchedule(hub: HubCtx, filter: HubFilter) {
    var day by remember { mutableIntStateOf(HubMemory.day) }
    var retry by remember { mutableIntStateOf(0) }
    val data = rememberDayGames(day, retry)
    val list = current(data.games)
    filter.Counts(SportFilterLogic.counts(list, filter.favOnly, { SportData.sportOf(it) }, { SportHubFavs.isFavGame(it) }))
    val search = rememberArchiveSearch(hub, rememberArchivePool(hub), day, list, data.done && SportStateLogic.searchesArchive(day, false))
    val hits = SportArchiveMemory.hits
    val shown = SportFilterLogic.scheduleOrder(filter.of(list), { it.start }, { popularity(it) }, { it.groupName })
    val leagues = SportLeagues.enabled()
    val service = SportStateLogic.feed(leagues.map { SportData.state(it) }, list.size)
    val per = hubColumns()
    val pad = Modifier.padding(horizontal = DS.PageX)
    Column(Modifier.fillMaxSize()) {
        HubDayBar(
            day, SportFilterLogic.scheduleChips(day), SportFilterLogic.SCHEDULE_RANGE,
            end = if (search.running && day < 0) ({ LoadingCircle(14.dp) }) else null
        ) { day = it; HubMemory.day = it }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = 4.dp)) {
            if (service == SportStateLogic.Feed.STALE) item(key = "stale") { Box(pad.padding(bottom = 4.dp)) { HubStaleNotice(leagues) { retry++ } } }
            fun state(key: String, content: @Composable () -> Unit) = item(key = key) { Box(pad) { content() } }
            when {
                leagues.isEmpty() -> state("none") { HubEmpty(AIcon.Info, "Keine Liga aktiv.", "Alle Wettbewerbe sind ausgeschaltet. Schalte in den Einstellungen die ein, die du verfolgen willst.") }
                shown.isNotEmpty() -> hubCells(shown, per, { "g" + it.key }, pad) { g, mod ->
                    val found = hits[g.key]
                    // T-594: one call for both, so the cell (and the cursor on it) stays when the archive search finds its show
                    var archive: String? = null
                    if (!found.isNullOrEmpty()) archive = found.first().channel.title
                    GameCell(g, hub, mod, archive = archive)
                }
                !data.done -> state("load") { HubLoading("Lade Spiele …") }
                service == SportStateLogic.Feed.FAILED -> state("err") {
                    HubEmpty(AIcon.Warning, "Der Ergebnisdienst antwortet gerade nicht.", "Prüfe die Internetverbindung oder versuche es später noch einmal.", "Erneut versuchen", code = SportData.lastError) { retry++; hub.stay(SportHubLogic.Tab.SCHEDULE) }
                }
                // Tennis, racing, fights, golf and cricket: the service lists only the current events, so "no games" would be wrong
                day != 0 && filter.sports.isNotEmpty() && filter.sports.none { SportData.hasDays(it) } -> state("nodays") {
                    HubEmpty(AIcon.Info, "Für diese Sportart gibt es keinen Kalender.", "Der Ergebnisdienst zeigt hier nur die laufenden Turniere und Wochenenden.", "Heute") { day = 0; HubMemory.day = 0; hub.stay(SportHubLogic.Tab.SCHEDULE) }
                }
                filter.active && list.isNotEmpty() -> state("filtered") { HubEmpty(AIcon.Info, "Keine Spiele für diese Auswahl.", "Den Filter findest du oben rechts.", "Filter zurücksetzen") { filter.reset(); hub.stay(SportHubLogic.Tab.SCHEDULE) } }
                else -> state("empty") {
                    HubEmpty(AIcon.Info, "Keine Spiele an diesem Tag", "An diesem Tag ist in deinen Ligen nichts angesetzt. Tennis, Formel 1, UFC, Golf und Cricket zeigt ESPN nur für die laufenden Turniere und Wochenenden.")
                }
            }
        }
        if (shown.isNotEmpty()) HubHint(listOf("OK: Zum Spiel", "Menü oder OK lang: Ansehen und Erinnern"))
    }
}

/**
 * Archive (T-262g, back as a tab in T-403): the sports as keys, the days back to the archive of the playlist, and the finished games of the
 * day that a channel has in its archive. OK plays the show from its start, Menu or long OK the menu of the game.
 */
@Composable
internal fun HubArchive(hub: HubCtx, filter: HubFilter) {
    val ctx = LocalContext.current
    var day by remember { mutableIntStateOf(HubMemory.archiveDay) }
    var retry by remember { mutableIntStateOf(0) }
    val pool = rememberArchivePool(hub)
    val range = SportArchiveLogic.range(pool?.let { Catchup.maxDays(it) } ?: 0)
    val shownDay = day.coerceIn(range.first, range.last)
    val data = rememberDayGames(shownDay, retry)
    val list = current(data.games)
    val search = rememberArchiveSearch(hub, pool, shownDay, list, data.done)
    val hits = SportArchiveMemory.hits
    val rows = list.filter { it.key in hits }
    filter.Counts(SportFilterLogic.counts(rows, filter.favOnly, { SportData.sportOf(it) }, { SportHubFavs.isFavGame(it) }))
    val shown = SportArchiveLogic.order(filter.of(rows), { it.start }, { popularity(it) }, { it.groupName })
    val leagues = SportLeagues.enabled()
    val service = SportStateLogic.feed(leagues.map { SportData.state(it) }, list.size)
    val per = hubColumns()
    val pad = Modifier.padding(horizontal = DS.PageX)
    val now = System.currentTimeMillis() / 1000
    Column(Modifier.fillMaxSize()) {
        HubSportChips(filter)
        LazyRow(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = DS.PageX, vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            items(range.reversed().toList(), key = { it }) { d ->
                val sec = now + d * 86_400L
                val top = when (d) { 0 -> Lang.tr("Heute"); -1 -> Lang.tr("Gestern"); else -> weekdayShort(sec) }
                HubDayChip(top, shortDateLabel(sec), d == shownDay) { day = d; HubMemory.archiveDay = d }
            }
            item(key = "hide") {
                HubChip("Ergebnisse verbergen", null, SportHubPrefs.hideResults, aicon = if (SportHubPrefs.hideResults) AIcon.Check else null, translate = true) { SportHubPrefs.setHideResults(ctx, !SportHubPrefs.hideResults) }
            }
            if (search.running && shown.isNotEmpty()) item(key = "busy") {
                Row(verticalAlignment = Alignment.CenterVertically) { LoadingCircle(14.dp); Text("Suche im Archiv …", color = Tok.TextLow, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp)) }
            }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = 4.dp)) {
            fun state(key: String, content: @Composable () -> Unit) = item(key = key) { Box(pad) { content() } }
            when {
                shown.isNotEmpty() -> hubCells(shown, per, { "a" + it.key }, pad) { g, mod ->
                    val found = hits[g.key].orEmpty()
                    HubGameCell(g, null, { hub.menu(g) }, mod, archive = found.firstOrNull()?.channel?.title) { hub.playArchive(found) }
                }
                !search.running && !search.channels -> state("nochannel") {
                    HubEmpty(AIcon.Catchup, "Kein Sender mit Archiv", "Beendete Spiele erscheinen hier, wenn ihre Sendung im TV-Programm eines Senders mit Archiv steht. Ob es ein Archiv gibt und wie weit es zurückreicht, bestimmt dein Anbieter.")
                }
                service == SportStateLogic.Feed.FAILED -> state("err") {
                    HubEmpty(AIcon.Warning, "Der Ergebnisdienst antwortet gerade nicht.", "Prüfe die Internetverbindung oder versuche es später noch einmal.", "Erneut versuchen", code = SportData.lastError) { retry++; hub.stay(SportHubLogic.Tab.ARCHIVE) }
                }
                !data.done || search.running -> state("search") { HubLoading("Suche im Archiv …") }
                filter.active && rows.isNotEmpty() -> state("filtered") { HubEmpty(AIcon.Info, "Keine Spiele für diese Auswahl.", "Ändere die Filter oder schau in den Spielplan.", "Filter zurücksetzen") { filter.reset(); hub.stay(SportHubLogic.Tab.ARCHIVE) } }
                else -> state("empty") {
                    HubEmpty(AIcon.History, "Keine Spiele im Archiv", "Beendete Spiele erscheinen hier, wenn ihre Sendung im TV-Programm eines Senders mit Archiv steht. Ob es ein Archiv gibt und wie weit es zurückreicht, bestimmt dein Anbieter.")
                }
            }
        }
        if (shown.isNotEmpty()) HubHint(listOf("OK: von Anfang abspielen", "Nur Spiele auf Sendern mit Archiv"))
    }
}
