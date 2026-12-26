package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/** T-603: the sport a channel name and its category stand for; they do not change with a new reading of the guide. */
private val channelNameSports = SportTextMemo<String, String>(40_000) { SportFilterLogic.sportKeyOfCat(SportLogic.catName(SportLogic.categoryOf("", it))) }

/** A sports channel of the list: the show that runs (or the next one), and the sports it stands under. */
private class ListChannel(val ch: Item, val sports: Set<String>)

/**
 * T-403, "All sports channels" (the earlier channel page, in the new look): at the left All, Calendar, My teams and the sports with their
 * number; at the right the channels of the chosen entry as channel rows. A channel whose sport is not recognized stays under "All" and
 * "Other". Calendar lists the games of the user's teams of the next seven days; My teams the channels whose guide names one of them.
 */
@Composable
internal fun AllChannelsPage(hub: HubCtx) {
    val first = remember { FocusRequester() }
    var group by remember { mutableStateOf(HubMemory.channelGroup) }
    val everything = remember { HubFilter(emptySet(), false) { _, _ -> } }
    val shows = rememberSportShows(everything)
    val channels = rememberSportChannels(hub.live)
    val nowSec = shows.nowSec
    val list by produceState<List<ListChannel>?>(null, channels, shows.all) {
        val chs = channels
        val all = shows.all
        value = if (chs == null || all == null) null else withContext(Dispatchers.Default) {
            val bySlot = all.groupBy({ it.s.ch.id }, { it.sport })
            chs.distinctBy { it.id }.map { c ->
                ListChannel(c, SportHubLogic.channelSports(channelNameSports[c.title + " " + c.group], bySlot[c.id].orEmpty(), SPORT_OTHER))
            }
        }
    }
    val mine = remember(shows.all) { shows.all.orEmpty().filter { it.fav }.map { it.s }.sortedBy { it.prog.start }.distinctBy { it.ch.id } }
    val mineChannels = remember(mine) { mine.map { it.ch } }
    val minePrograms = remember(mine) { mine.associate { it.ch.id to it.prog } }
    val counts = remember(list) { list.orEmpty().flatMap { it.sports }.groupingBy { it }.eachCount() }
    val groups = SportHubPrefs.SPORT_KEYS.filter { (counts[it] ?: 0) > 0 }
    val cur = group.takeIf { it == CAL || it == TEAMS || it in groups }.orEmpty()
    val pick = { g: String -> group = g; HubMemory.channelGroup = g }
    val calendar = rememberCalendar(cur == CAL)
    val narrow = hubNarrow() || Design.narrow
    val total = list?.size
    HubPageFrame(Lang.tr("Alle Sportsender"), "", { hub.nav.pop() }, first) {
        val entries = listOf("" to (Lang.tr("Alle") to total), CAL to (Lang.tr("Kalender") to calendar?.size?.takeIf { it > 0 }), TEAMS to (Lang.tr("Meine Teams") to mine.size.takeIf { it > 0 })) +
            groups.map { it to (Lang.tr(sportName(it)) to counts[it]) }
        @Composable
        fun entry(e: Pair<String, Pair<String, Int?>>, modifier: Modifier) =
            GroupKey(e.second.first, e.second.second, cur == e.first, modifier, if (cur == e.first) first else null) { pick(e.first) }
        val start = rememberLazyListState(maxOf(0, entries.indexOfFirst { it.first == cur } - 4))
        val body: @Composable (Modifier) -> Unit = { m ->
            Box(m) {
                when (cur) {
                    CAL -> CalendarList(hub, calendar)
                    TEAMS -> ChannelList(hub, mineChannels, shows, minePrograms, nowSec, teams = true)
                    else -> {
                        val l = list
                        if (l == null) HubLoading("Lade …")
                        else ChannelList(hub, remember(l, cur) { l.filter { cur.isEmpty() || cur in it.sports }.map { it.ch } }, shows, emptyMap(), nowSec, teams = false)
                    }
                }
            }
        }
        if (narrow) Column(Modifier.fillMaxSize()) {
            LazyRow(state = start, horizontalArrangement = Arrangement.spacedBy(5.dp)) { items(entries, key = { it.first }) { entry(it, Modifier) } }
            body(Modifier.weight(1f).fillMaxWidth().padding(top = 6.dp))
        } else Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LazyColumn(Modifier.width(190.dp).fillMaxHeight(), state = start, verticalArrangement = Arrangement.spacedBy(2.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                items(entries, key = { it.first }) { entry(it, Modifier.fillMaxWidth()) }
            }
            body(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

private const val CAL = "cal"
private const val TEAMS = "teams"

/** Entry of the left column: name and number; the chosen one has an accent line. [name] is shown as given. */
@Composable
private fun GroupKey(name: String, count: Int?, chosen: Boolean, modifier: Modifier, req: FocusRequester?, onClick: () -> Unit) {
    HubKey(onClick, modifier.height(touchHeight(34.dp)).semantics { selected = chosen }, fill = if (chosen) Surf2 else Color.Transparent,
        line = if (chosen) AccentMark else Color.Transparent, req = req, alignment = Alignment.CenterStart) {
        Row(Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(raw = true, text = name, color = hubHi(), fontSize = 14.sp, fontWeight = if (chosen) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (count != null) HubNum(count.toString(), hubLow(), 12.sp, weight = FontWeight.Medium)
        }
    }
}

/** Channels as the channel rows of Live TV. [progs] = the show to name for a channel instead of the running one (My teams). */
@Composable
private fun ChannelList(hub: HubCtx, channels: List<Item>, shows: SportShows, progs: Map<String, EpgEntry>, nowSec: Long, teams: Boolean) {
    if (channels.isEmpty()) {
        if (shows.all == null) HubLoading("Lade …")
        else if (teams) HubEmpty(AIcon.StarOutline, "Kein Sender mit deinen Teams", "Hier stehen Sender, deren Programm in den nächsten 48 Stunden eines deiner Teams nennt.")
        else HubEmpty(AIcon.Live, "Keine Sportsender gefunden", "Sportsender werden an Kategorie und Namen erkannt (z. B. „Sport“, „DAZN“, „Eurosport“). Sport-Sendungen erscheinen, sobald der TV-Guide geladen ist.")
        return
    }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
        items(channels.size, key = { channels[it].id + "#" + it }) { i ->
            val c = channels[i]
            SportChannelRow(c, progs[c.id], nowSec) { hub.play(c, channels) }
        }
    }
}

/** One channel row ([ChannelRowLines], progress along the lower edge); [prog] null = the running show of the guide. */
@Composable
internal fun SportChannelRow(c: Item, prog: EpgEntry?, nowSec: Long, onClick: () -> Unit) {
    val epg = remember(c.id, Xmltv.channelCount, nowSec / 60) { Xmltv.forItem(c) }
    val now = prog ?: epg.firstOrNull { it.start <= nowSec && it.end > nowSec }
    val d = ChannelRowLogic.dims(0)
    val frac = now?.takeIf { it.start <= nowSec }?.let { SportFilterLogic.progress(it.start, it.end, nowSec) }
    var focused = false
    HubKey(onClick, Modifier.fillMaxWidth().height(textRoom(d.height.dp)), alignment = Alignment.CenterStart) {
        focused = LocalHubFocus.current
        Row(
            Modifier.fillMaxSize().edgeProgress(frac, focused).padding(start = 6.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!DevicePerf.reduceVisuals) ChannelLogo(Xmltv.logoFor(c), c.title, (d.height - 10).dp)
            ChannelRowLines(c, epg, now, d, hubHi(), hubLow(), Modifier.weight(1f)) {
                if (Library.isFav(c.id)) AppIcon(AIcon.Star, hubStar(), size = d.icon.dp)
            }
        }
    }
}

/** Games of the user's teams of the next seven days; null while they load. Empty without teams or with results switched off. */
@Composable
private fun rememberCalendar(wanted: Boolean): List<SportData.Game>? {
    val favs = SportHubFavs.teamList().size
    val games by produceState<List<SportData.Game>?>(null, wanted, favs, General.sportLive) {
        if (!wanted) return@produceState
        if (!General.sportLive || favs == 0) { value = emptyList(); return@produceState }
        val out = ArrayList<SportData.Game>()
        for (d in 0..6) {
            val ymd = SportData.ymd(d, General.zone())
            out.addAll(coroutineScope { SportLeagues.enabled().filter { it.kind == SportData.KIND_TEAM }.map { l -> async { SportData.fetch(l, ymd, if (d == 0) 40_000 else 300_000) } }.awaitAll() }.flatten())
            val got = out.filter { SportHubFavs.isFavGame(it) }.distinctBy { it.key }.sortedBy { it.start }
            if (got.isNotEmpty()) value = got
        }
        value = out.filter { SportHubFavs.isFavGame(it) }.distinctBy { it.key }.sortedBy { it.start }
    }
    return games
}

@Composable
private fun CalendarList(hub: HubCtx, games: List<SportData.Game>?) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    when {
        !General.sportLive -> HubResultsOff(ctx)
        SportHubFavs.teamList().isEmpty() -> HubEmpty(AIcon.StarOutline, "Noch keine Teams gemerkt", "Du hast noch keine Teams gemerkt. Unter „Meine Teams“ kannst du Teams merken.", "Teams auswählen") { hub.nav.pop(); hub.go(SportHubLogic.Tab.TEAMS) }
        games == null -> HubLoading("Kalender wird geladen …")
        games.isEmpty() -> HubEmpty(AIcon.Info, "Keine Spiele für diese Auswahl.", "In den nächsten 7 Tagen spielt keines deiner Teams.")
        else -> {
            var pick by remember { mutableStateOf<SportData.Game?>(null) }
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                items(games, key = { it.key }) { g -> CalendarCell(SportFeed.latest[g.key] ?: g, hub) { pick = it } }
            }
            pick?.let { g -> CalendarPick(g, hub) { pick = null } }
        }
    }
}
