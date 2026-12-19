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
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/**
 * T-262g: Archive tab of the Sports Hub. Finished games of the chosen day (today back to the archive of the playlist, at most
 * [SportArchiveLogic.MAX_DAYS]) that can be found in the TV guide of a channel with catch-up; OK plays the show from its start.
 * Rules in [SportArchiveLogic]. Nothing is stored (the chosen day is kept for the session only).
 *
 * Which providers work: Xtream (`tv_archive`) and M3U with catch-up attributes, both through [Catchup]. Stalker has no catch-up
 * data in the app, so its channels never appear here (see `docs/tasks/T-262g-archive.md`).
 */
private object SportArchiveMemory {
    var day = 0
    /** Last finished result, so that coming back from the player does not read every guide again. */
    var key = ""
    var state: ArchiveState? = null
}

private class ArchiveState(val games: List<SportData.Game>, val hits: Map<String, List<SportArchiveLogic.Hit<Item>>>, val done: Boolean, val failed: Boolean)

private fun popularityOf(g: SportData.Game): Int = SportData.POPULAR.indexOf(g.league).let { if (it < 0) 99 else it }

/** Hits of the games of [games] inside the guide [shows] of one channel. */
private fun matchChannel(ch: Item, shows: List<EpgEntry>, games: List<SportData.Game>, now: Long): List<Pair<String, SportArchiveLogic.Hit<Item>>> {
    val out = ArrayList<Pair<String, SportArchiveLogic.Hit<Item>>>()
    for (g in games) {
        val e = SportArchiveLogic.bestShow(shows, g.start, now, { Catchup.canPlay(ch, it, now) }, { s, d -> SportWatch.showMatches(g, s.title + " " + s.desc, d) }) ?: continue
        out.add(g.key to SportArchiveLogic.Hit(ch, e, kotlin.math.abs(e.start - g.start)))
    }
    return out
}

@Composable
internal fun HubArchive(
    hub: HubCtx, sport: String?, favOnly: Boolean, sportReq: FocusRequester,
    onSport: (String?) -> Unit, onFavOnly: (Boolean) -> Unit
) {
    val ctx = LocalContext.current
    SportHubPrefs.init(ctx)
    var day by remember { mutableIntStateOf(SportArchiveMemory.day) }
    var retry by remember { mutableIntStateOf(0) }
    val live = hub.live
    // Channels with an archive that can show sports: the sports channels (read off the main thread), with catch-up
    val catchupVersion = Catchup.version
    val ready = SportWatch.sportReady
    val pool by produceState<List<Item>?>(null, live, catchupVersion, ready) {
        value = withContext(Dispatchers.Default) { (SportWatch.readySportChannels(live) ?: live.filter { SportLogic.isSportChannel(it) }).filter { Catchup.has(it) } }
    }
    val range = SportArchiveLogic.range(pool?.let { Catchup.maxDays(it) } ?: 0)
    val shownDay = SportArchiveLogic.clampDay(day, range)
    val leaguesKey = SportLeagues.off.joinToString("|")

    val state by produceState<ArchiveState?>(null, pool, shownDay, leaguesKey, retry) {
        val channels = pool
        if (channels == null) { value = null; return@produceState }
        if (channels.isEmpty()) { value = ArchiveState(emptyList(), emptyMap(), true, false); return@produceState }
        val key = "${System.identityHashCode(live)}|${live.size}|$catchupVersion|${channels.size}|$shownDay|$leaguesKey"
        SportArchiveMemory.state?.let { if (SportArchiveMemory.key == key && it.done && retry == 0) { value = it; return@produceState } }
        value = null
        // 1. the finished games of the day (each league answers on its own, as on the Schedule)
        val ymd = SportData.ymd(shownDay, General.zone())
        val got = LinkedHashMap<String, List<SportData.Game>>()
        coroutineScope {
            SportLeagues.enabled().map { l -> launch { got[l.path] = SportData.fetch(l, ymd, 300_000) } }.joinAll()
        }
        val all = got.values.flatten().distinctBy { it.key }
        val games = all.filter { SportArchiveLogic.isCandidate(it.state, statusKind(it)) }
        if (games.isEmpty()) {
            val s = ArchiveState(emptyList(), emptyMap(), true, all.isEmpty() && !SportData.lastOk)
            value = s; if (!s.failed) { SportArchiveMemory.key = key; SportArchiveMemory.state = s }
            return@produceState
        }
        // 2. channels to read: the ones already known for a game (assigned by hand, named in the channel name) first, then the other sports channels
        val order = withContext(Dispatchers.IO) {   // T-337: hub.chans waits for the channel filter and index, so not on the Default pool
            val known = games.flatMap { g -> runCatching { hub.chans(g) }.getOrDefault(emptyList()) }.filter { Catchup.has(it) }
            SportArchiveLogic.channelsToRead(known, channels, { it.id })
        }
        // 3. read the guide of each channel (four at a time), match the games, show what is found as it arrives
        val hits = HashMap<String, MutableList<SportArchiveLogic.Hit<Item>>>()
        val now = System.currentTimeMillis() / 1000
        val gate = Semaphore(4)
        var left = order.size
        value = ArchiveState(games, emptyMap(), false, false)
        coroutineScope {
            order.map { ch ->
                async {
                    val shows = runCatching { gate.withPermit { EpgFull.get(ch) } }.getOrDefault(emptyList())
                    val found = withContext(Dispatchers.Default) { matchChannel(ch, shows, games, now) }
                    for ((k, h) in found) hits.getOrPut(k) { ArrayList() }.add(h)
                    left--
                    if (found.isNotEmpty() || left == 0) value = ArchiveState(games, hits.mapValues { it.value.toList() }, left == 0, false)
                }
            }.joinAll()
        }
        val s = ArchiveState(games, hits.mapValues { it.value.toList() }, true, false)
        value = s; SportArchiveMemory.key = key; SportArchiveMemory.state = s
    }

    // Rows: one per game with the nearest show; the sport bar counts only games that have one
    val st = state
    val rows = remember(st) {
        st?.let { s ->
            s.games.mapNotNull { g ->
                val ranked = SportArchiveLogic.rank(s.hits[g.key].orEmpty()) { it.id }
                if (ranked.isEmpty()) null else g to ranked
            }
        }.orEmpty()
    }
    val counts = SportFilterLogic.counts(rows, favOnly, { SportData.sportOf(it.first) }, { SportHubFavs.isFavGame(it.first) })
    val shown = SportArchiveLogic.order(
        SportFilterLogic.filter(rows, sport, favOnly, { SportData.sportOf(it.first) }, { SportHubFavs.isFavGame(it.first) }),
        { it.first.start }, { popularityOf(it.first) }, { it.first.groupName }
    )
    Column(Modifier.fillMaxSize()) {
        HubSportBar(sport, counts, favOnly, sportReq, onSport, onFavOnly)
        // T-321e: day chips (today and back to the archive) and the "Hide results" switch at the right (draft: archive.html)
        Row(Modifier.fillMaxWidth().padding(start = DS.PageX, end = DS.PageX, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                for (d in SportArchiveLogic.chips(range)) {
                    val sec = System.currentTimeMillis() / 1000 + d * 86_400L
                    val label = when (SportArchiveLogic.dayKind(d)) { 0 -> Lang.tr("Heute"); 1 -> Lang.tr("Gestern"); else -> dayLabel(sec) }
                    HubChip(label, null, d == shownDay, Modifier.trackFocus(), height = 36.dp) { day = d; SportArchiveMemory.day = d }
                }
            }
            HubToggle("Ergebnisse verbergen", SportHubPrefs.hideResults, Modifier.trackFocus()) { SportHubPrefs.setHideResults(ctx, !SportHubPrefs.hideResults) }
        }
        LazyColumn(contentPadding = PaddingValues(horizontal = DS.PageX, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(4.5.dp), modifier = Modifier.weight(1f)) {
            when {
                pool == null || st == null -> item(key = "load") { HubLoading("Suche im Archiv …") }
                pool.orEmpty().isEmpty() -> item(key = "nochannel") {
                    HubEmpty(AIcon.Catchup, "Kein Sender mit Archiv", "Beendete Spiele erscheinen hier, wenn ihre Sendung im TV-Programm eines Senders mit Archiv steht. Ob es ein Archiv gibt und wie weit es zurückreicht, bestimmt dein Anbieter.")
                }
                st.failed -> item(key = "err") {
                    HubEmpty(AIcon.Warning, "Daten konnten nicht geladen werden", "ESPN antwortet gerade nicht. Bitte versuche es erneut.", "Erneut versuchen", code = SportData.lastError) { SportArchiveMemory.state = null; retry++ }
                }
                shown.isEmpty() && st.done -> item(key = "empty") {
                    HubEmpty(AIcon.Info, "Keine Spiele im Archiv", "Beendete Spiele erscheinen hier, wenn ihre Sendung im TV-Programm eines Senders mit Archiv steht. Ob es ein Archiv gibt und wie weit es zurückreicht, bestimmt dein Anbieter.")
                }
                shown.isEmpty() -> item(key = "search") { HubLoading("Suche im Archiv …") }
                else -> {
                    items(shown, key = { "a" + it.first.key }) { (g, ranked) ->
                        HubArchiveRow(g, ranked.first()) {
                            val h = ranked.first()
                            // The same hand-over as the Live TV Archive page: the player starts the show from the archive for this channel
                            AppNav.archiveShow = h.channel.id to h.show
                            hub.play(h.channel, ranked.map { it.channel })
                        }
                    }
                    // T-321e: the search goes on below the rows: a small spinner and the text (before: the text alone)
                    if (!st.done) item(key = "more") {
                        Row(Modifier.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.5.dp)) {
                            Spinner(Accent2, Modifier.size(18.dp))
                            Text("Suche im Archiv …", color = Tok.TextLow, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
        // T-321e: two parts with a hairline between them, 22.5 dp above the screen edge (draft); on touch a tap does the same, so no hint there
        if (!isTouch()) HubHint(listOf("OK: von Anfang abspielen", "Nur Spiele auf Sendern mit Archiv"))
    }
}
