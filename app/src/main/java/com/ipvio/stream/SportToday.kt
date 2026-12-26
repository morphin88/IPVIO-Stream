package com.ipvio.stream

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext

/** Everything Today shows, computed off the main thread (filters, sorting and the channel match per game are too slow in composition). */
internal class TodayModel(
    val games: List<SportData.Game>,
    /** Running games: the ones on the user's channels first ([SportOverviewLogic.watchableFirst]). */
    val live: List<SportData.Game>,
    val upcoming: List<SportData.Game>,
    val finals: List<SportData.Game>,
    val top: SportData.Game?,
    /** T-262b: favourite games: live, next, results. */
    val yours: List<SportData.Game>,
    val newsLeagues: List<SportData.League>,
    /** Games per sport for the filter (the chosen sport is not applied). */
    val counts: Map<String, Int>,
    /** T-322 step 0 (measurement): games whose channels were checked, and the time spent in that check. */
    val checked: Int = 0,
    val chMs: Long = 0,
    /** T-336: number of feed games this model was built from (0 = built before any game arrived). */
    val source: Int = 0
)

/**
 * [quick] (T-336): no channel match at all (the sports channels or their word index are not ready yet, so a match would wait up to about 13 s
 * after a cold start): no game counts as "on your channels". [keepTop]: key of the featured game of an earlier quick build, kept while it is
 * listed and not ended (variant 1b).
 */
private fun buildOverview(
    raw: List<SportData.Game>, hub: HubCtx, sports: Set<String>, favOnly: Boolean,
    quick: Boolean = false, keepTop: String? = null, alive: () -> Unit = {}
): TodayModel {
    val all = current(raw)
    val counts = SportFilterLogic.counts(all, favOnly, { SportData.sportOf(it) }, { SportHubFavs.isFavGame(it) })
    val games = SportFilterLogic.filter(all, sports, favOnly, { SportData.sportOf(it) }, { SportHubFavs.isFavGame(it) })
    val chCount = HashMap<String, Int>()
    var chMs = 0L
    fun ch(g: SportData.Game): Boolean = !quick && chCount.getOrPut(g.key) {
        alive()   // T-322 step C: stops here when the hub was left or a newer build started
        val ts = SportPerf.now()
        hub.chans(g).size.also { chMs += SportPerf.now() - ts }
    } > 0
    val liveG = games.filter { it.state == 1 }.sortedWith(compareBy({ if (SportHubFavs.isFavGame(it)) 0 else 1 }, { popularity(it) }))
    val live = SportOverviewLogic.watchableFirst(liveG) { ch(it) }
    val upcoming = games.filter { canRemind(it) }.sortedBy { it.start }
    upcoming.take(30).forEach { ch(it) }
    val finals = games.filter { it.state == 2 }.sortedByDescending { it.start }
    val featured = { SportOverviewLogic.featured(games.map { SportOverviewLogic.Candidate(it, it.state, statusKind(it) == 0, it.solo, SportHubFavs.isFavGame(it), popularity(it), it.start) }) { ch(it) } }
    val top = SportOverviewLogic.keptTop(keepTop, games, { it.key }, { it.state == 2 }) ?: featured()
    val yours = SportFilterLogic.yourGames(games, { it.state }, { it.start }, { SportHubFavs.isFavGame(it) })
    val popular = SportData.POPULAR.mapNotNull { SportData.league(it) }.filter { SportLeagues.on(it) }
    val newsLeagues = (popular.filter { p -> games.any { it.league == p.name } } + games.mapNotNull { SportData.leagueOf(it) }).distinctBy { it.path }
    return TodayModel(games, live, upcoming, finals, top, yours, newsLeagues, counts, checked = chCount.size, chMs = chMs, source = raw.size)
}

/**
 * Overview (T-390, T-403): the parts of [SportHubLogic.SECTIONS]: the most important game the user can watch with "Today for you" beside it,
 * what runs now, what comes next, the results of today and the news, the games in two columns. Every game names its channel. Without games it shows the next games and latest results
 * of the user's teams and the sports of the TV guide instead of an empty page.
 */
@Composable
internal fun HubToday(feed: SportFeed.State, hub: HubCtx, filter: HubFilter, onSettings: () -> Unit, onRetry: () -> Unit) {
    val ctx = LocalContext.current
    // T-336 (variant 1b): featured game of the last quick build; full builds keep it while it is listed and not ended
    val pin = remember { java.util.concurrent.atomic.AtomicReference<String?>(null) }
    // produceState keeps the last value while a new filter is computed, so the page does not flash empty on a change
    val model by produceState<TodayModel?>(null, feed.games, filter.sports, filter.favOnly) {
        // T-322 step C: a build of a closed or replaced page stops between games instead of running to the end
        val job = coroutineContext.job
        suspend fun build(quick: Boolean): TodayModel = withContext(Dispatchers.Default) {
            val ts = SportPerf.now()
            val ready = SportWatch.readySportChannels(hub.live) != null
            try {
                buildOverview(feed.games, hub, filter.sports, filter.favOnly, quick, if (quick) null else pin.get()) { job.ensureActive() }
                    .also { SportPerf.build(SportPerf.now() - ts, feed.games.size, it.checked, it.chMs, ready) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                SportPerf.buildStopped(SportPerf.now() - ts)
                throw e
            }
        }
        // T-336: while the sports channels or their word index are not ready (about 13 s after a cold start on a big list), the
        // games are shown at once without channel hits; the full build follows as soon as the channel match can run
        if (!SportWatch.channelMatchReady(hub.live)) {
            val q = build(true)
            q.top?.let { pin.set(it.key) }
            value = q
            withContext(Dispatchers.IO) { runCatching { SportWatch.prepareChannelMatch(hub.live) } }
        }
        value = build(false)
    }
    val m = model
    if (m != null) LaunchedEffect(Unit) { SportPerf.shown(m.games.size) }   // T-322 step 0: first model on screen
    filter.Counts(m?.counts ?: emptyMap())
    val leagues = SportLeagues.enabled()
    val service = SportStateLogic.feed(leagues.map { SportData.state(it) }, feed.games.size)
    val loading = feed.loading || m == null || SportOverviewLogic.waitingForBuild(m.source, feed.games.size)
    val state = SportStateLogic.today(General.sportLive, leagues.size, loading, service, m?.games?.size ?: 0)
    val shows = if (state == SportStateLogic.Today.GAMES || state == SportStateLogic.Today.LOADING) null else rememberSportShows(filter)
    val pad = Modifier.padding(horizontal = DS.PageX)
    val per = hubColumns()
    val layout = SportHubPrefs.layout()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 2.dp, bottom = 20.dp)) {
        if (state == SportStateLogic.Today.GAMES && service == SportStateLogic.Feed.STALE) item(key = "stale") { Box(pad.padding(bottom = 9.dp)) { HubStaleNotice(leagues) { onRetry() } } }
        // T-404: every part switched off: say so and lead to the studio
        if (layout.sections.isEmpty()) {
            item(key = "custom") { Box(pad) { HubNoParts() } }
            return@LazyColumn
        }
        when (state) {
            SportStateLogic.Today.GAMES -> {
                val games = m ?: return@LazyColumn
                if (layout.sections.none { games.has(it) }) item(key = "custom") { Box(pad) { HubNoParts() } }
                else todayGames(games, hub, pad, per, layout)
            }
            SportStateLogic.Today.LOADING -> item(key = "load") { Box(pad) { HubLoading("Lade Spiele …") } }
            SportStateLogic.Today.RESULTS_OFF -> item(key = "off") { Box(pad) { HubResultsOff(ctx) } }
            SportStateLogic.Today.NO_LEAGUES -> item(key = "none") {
                Box(pad) { HubEmpty(AIcon.Info, "Keine Liga aktiv.", "Alle Wettbewerbe sind ausgeschaltet. Schalte in den Einstellungen die ein, die du verfolgen willst.", "Wettbewerbe auswählen") { onSettings() } }
            }
            SportStateLogic.Today.FAILED -> item(key = "err") {
                Box(pad) { HubEmpty(AIcon.Warning, "Der Ergebnisdienst antwortet gerade nicht.", "Prüfe die Internetverbindung oder versuche es später noch einmal.", "Erneut versuchen", code = SportData.lastError) { onRetry(); hub.stay(SportHubLogic.Tab.OVERVIEW) } }
            }
            SportStateLogic.Today.EMPTY -> {
                item(key = "empty") {
                    Box(pad) {
                        if (filter.active && feed.games.isNotEmpty()) HubEmpty(AIcon.Info, "Keine Spiele für diese Auswahl.", "Den Filter findest du oben rechts.", "Filter zurücksetzen") { filter.reset(); hub.stay(SportHubLogic.Tab.OVERVIEW) }
                        else HubEmpty(AIcon.Info, "Heute keine Spiele in deinen Ligen.", "Darunter stehen die nächsten Spiele deiner Teams und Sport aus dem TV-Programm.", "Spielplan öffnen") { hub.schedule() }
                    }
                }
                item(key = "teams") { TeamsAround(hub, filter, pad, per) }
            }
        }
        if (shows != null) sportNowItems(hub, shows, pad)
    }
}

/** Has [s] something to show? */
internal fun TodayModel.has(s: SportHubLogic.Section): Boolean = when (s) {
    SportHubLogic.Section.FEATURED -> top != null
    SportHubLogic.Section.LIVE -> live.isNotEmpty()
    SportHubLogic.Section.UPCOMING -> upcoming.isNotEmpty()
    SportHubLogic.Section.FINALS -> finals.isNotEmpty()
    SportHubLogic.Section.NEWS -> newsLeagues.isNotEmpty()
}

/** T-404: a studio row marks its part in the preview. */
private fun marked(s: SportHubLogic.Section): Modifier = Modifier.studioMark(ViewLive.active && ViewLive.spot.keys.firstOrNull() == SportHubLogic.sectionKey(s))

/** The parts of the overview, in the user's order. [news] draws the news row (the studio preview has its own, without a request). */
internal fun LazyListScope.todayGames(
    m: TodayModel, hub: HubCtx, pad: Modifier, per: Int, layout: SportHubLogic.Layout,
    news: @Composable (List<SportData.League>, Modifier) -> Unit = { l, p -> HubNewsRow(l, p) }
) {
    for (section in layout.sections) when (section) {
        SportHubLogic.Section.FEATURED -> m.top?.let { top ->
            item(key = section.id) {
                val hero = @Composable { mod: Modifier -> HubHero(top, hub.lineOf(top), mod, { hub.watch(top) }, { hub.open(top) }) }
                Box(marked(section)) {
                    if (!layout.yours) Box(pad) { hero(Modifier) }
                    else if (hubNarrow() || Design.narrow || hubLarge()) Column(pad, verticalArrangement = Arrangement.spacedBy(8.dp)) { hero(Modifier); YourGamesPanel(m.yours, hub, Modifier.fillMaxWidth()) }
                    else Row(pad.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        hero(Modifier.weight(1f).fillMaxHeight())
                        YourGamesPanel(m.yours, hub, Modifier.width(270.dp))
                    }
                }
            }
        }
        SportHubLogic.Section.LIVE -> if (m.live.isNotEmpty()) {
            item(key = section.id) { HubHead("Läuft jetzt", marked(section).then(pad), count = m.live.size, top = 8.dp, action = if (m.live.size > LIVE_GAMES) "Alle anzeigen" else null) { hub.go(SportHubLogic.Tab.LIVE) } }
            hubCells(m.live.take(LIVE_GAMES), per, { "l" + it.key }, pad) { g, mod -> GameCell(g, hub, mod) }
        }
        SportHubLogic.Section.UPCOMING -> if (m.upcoming.isNotEmpty()) {
            item(key = section.id) { HubHead("Als Nächstes", marked(section).then(pad), top = 4.dp, action = "Spielplan") { hub.schedule() } }
            hubCells(m.upcoming.take(NEXT_GAMES), per, { "u" + it.key }, pad) { g, mod -> GameCell(g, hub, mod) }
        }
        SportHubLogic.Section.FINALS -> if (m.finals.isNotEmpty()) {
            item(key = section.id) { HubHead("Ergebnisse von heute", marked(section).then(pad), top = 4.dp, action = "Im Archiv ansehen") { hub.schedule(archive = true) } }
            hubCells(m.finals.take(NEXT_GAMES), per, { "f" + it.key }, pad) { g, mod -> GameCell(g, hub, mod) }
        }
        SportHubLogic.Section.NEWS -> if (m.newsLeagues.isNotEmpty()) item(key = section.id) { Box(marked(section)) { news(m.newsLeagues, pad) } }
    }
}

/** Games of "Live now" and of "Up next" or the results on the overview; "Show all" leads to the tab with the rest. */
private const val LIVE_GAMES = 6
private const val NEXT_GAMES = 8

/**
 * The game cell with the actions of the hub: OK opens the page, Menu or long OK the menu; on touch a bell or play key is visible.
 * [archive] = the channel that has the finished game in its archive.
 */
@Composable
internal fun GameCell(g: SportData.Game, hub: HubCtx, modifier: Modifier, day: String? = null, channel: Boolean = true, comp: Boolean = true, archive: String? = null) {
    val ctx = LocalContext.current
    // The TV guide of the hub reaches 48 hours ahead: for a later game "no channel" would be a guess
    val line = if (channel && SportStateLogic.knowsChannel(g.state, g.start, System.currentTimeMillis() / 1000)) hub.lineOf(g) else null
    val touch = isTouch()
    HubGameCell(
        g, line, { hub.menu(g) }, modifier, day, archive = archive, comp = comp,
        onRemind = if (touch && canRemind(g)) ({ toggleGameReminder(ctx, g) }) else null,
        onPlay = if (touch && g.state == 1 && line?.state == SportStateLogic.Channel.FOUND) ({ hub.watch(g) }) else null
    ) { hub.open(g) }
}

/** "Today for you" beside the featured game: up to three games of the user's teams; without favourites the way to choose some. */
@Composable
private fun YourGamesPanel(yours: List<SportData.Game>, hub: HubCtx, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth().height(touchHeight(24.dp)), verticalAlignment = Alignment.CenterVertically) {
            Text("Heute für dich", color = Tok.TextHi, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f))
            if (!SportHubFavs.isEmpty()) HubMore("Alle", chevron = false) { hub.go(SportHubLogic.Tab.FAVORITES) }
        }
        if (yours.isEmpty()) {
            val none = SportHubFavs.isEmpty()
            Text(if (none) "Noch keine Teams gemerkt" else "Heute keine Spiele deiner Favoriten.", color = Tok.TextLow, fontSize = 13.sp, lineHeight = 17.sp)
            if (none) HubChip("Teams auswählen", null, false, aicon = AIcon.Star, translate = true) { hub.go(SportHubLogic.Tab.TEAMS) }
        }
        yours.forEach { g -> HubTodayRow(g, { hub.menu(g) }) { hub.open(g) } }
    }
}

/** Next games and latest results of the user's teams, from the data of the team pages (at most four teams). */
@Composable
private fun TeamsAround(hub: HubCtx, filter: HubFilter, pad: Modifier, per: Int) {
    val favs = SportHubFavs.teamList().filter { it.id.isNotBlank() }.take(4)
    val games by produceState<List<SportData.Game>>(emptyList(), favs.map { it.key }) {
        value = coroutineScope {
            favs.map { f -> async { SportData.LEAGUES.firstOrNull { it.path == f.path }?.let { l -> SportTeamData.fetch(l, f.team()) } } }.awaitAll()
        }.filterNotNull().flatMap { it.next.take(3) + it.last.take(3) }.distinctBy { it.key }
    }
    val shown = SportFilterLogic.filter(games, filter.sports, false, { SportData.sportOf(it) }, { true })
    val next = shown.filter { canRemind(it) }.sortedBy { it.start }.take(6)
    val last = shown.filter { it.state == 2 }.sortedByDescending { it.start }.take(6)
    Column(pad, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (next.isNotEmpty()) HubHead("Nächste Spiele", top = 4.dp)
        SportFilterLogic.rows(next, per).forEach { r -> CellRow(r, per, hub) }
        if (last.isNotEmpty()) HubHead("Letzte Ergebnisse", top = 6.dp)
        SportFilterLogic.rows(last, per).forEach { r -> CellRow(r, per, hub) }
    }
}

/** One row of game cells outside a lazy list, with the day of each game. */
@Composable
private fun CellRow(games: List<SportData.Game>, per: Int, hub: HubCtx) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        games.forEach { GameCell(it, hub, Modifier.weight(1f), day = dayNumLabel(it.start)) }
        repeat(per - games.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
    }
}

/** The games of the Live list and the one with the cursor. No Compose state: moving the cursor builds nothing again. */
private class LiveCursor {
    var games = emptyList<String>()
    var game: String? = null
}

/** Live: all running games, two columns, with the choice of a competition. */
@Composable
internal fun HubLive(feed: SportFeed.State, hub: HubCtx, filter: HubFilter) {
    var comp by remember { mutableStateOf<String?>(null) }
    val games = current(feed.games).distinctBy { it.key }   // T-263: LazyColumn keys must be unique
    val liveG = games.filter { it.state == 1 }
    filter.Counts(SportFilterLogic.counts(liveG, filter.favOnly, { SportData.sportOf(it) }, { SportHubFavs.isFavGame(it) }))
    val inSport = filter.of(liveG)
    val comps = SportFilterLogic.competitions(inSport, { it.groupName }, { popularity(it) })
    val c = comp?.takeIf { it in comps }
    val shown = SportFilterLogic.liveOrder(inSport.filter { c == null || it.groupName == c }, { SportHubFavs.isFavGame(it) }, { popularity(it) }, { it.groupName }, { it.start })
    val per = hubColumns()
    val pad = Modifier.padding(horizontal = DS.PageX)
    // T-603: the game under the cursor ends: the cursor moves to its neighbour. Decided while the old cell is still there
    val cursor = remember { LiveCursor() }
    val keys = shown.map { it.key }
    val heir = remember(keys) { SportGamePageLogic.heir(cursor.games, keys, cursor.game).also { cursor.games = keys } }
    val heirFocus = remember { FocusRequester() }
    LaunchedEffect(keys) { if (heir != null) focusSoon(600) { runCatching { heirFocus.requestFocus() }.getOrDefault(false) } }
    Column(Modifier.fillMaxSize()) {
        Row(pad.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HubHead("Läuft jetzt", Modifier.weight(1f), count = shown.size, top = 2.dp)
            if (comps.size > 1) HubDropdown("Wettbewerb", c ?: Lang.tr("Alle"), listOf(Lang.tr("Alle Wettbewerbe")) + comps, if (c == null) 0 else comps.indexOf(c) + 1, active = c != null, height = 28.dp) { i ->
                comp = if (i == 0) null else comps[i - 1]
            }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = 3.dp)) {
            when {
                feed.loading -> item(key = "load") { Box(pad) { HubLoading("Lade Spiele …") } }
                shown.isEmpty() -> item(key = "empty") {
                    Box(pad) {
                        HubEmpty(AIcon.Live, if (liveG.isEmpty()) "Gerade läuft nichts" else "Keine Spiele für diese Auswahl.",
                            if (liveG.isEmpty()) "Sobald ein Spiel deiner Ligen beginnt, erscheint es hier." else "Ändere die Filter oder schau in den Spielplan.",
                            "Spielplan öffnen") { hub.schedule() }
                    }
                }
                else -> hubCells(shown, per, { "g" + it.key }, pad) { g, mod ->
                    val seen = mod.onFocusChanged { f -> if (f.hasFocus) cursor.game = g.key else if (cursor.game == g.key) cursor.game = null }
                    GameCell(g, hub, if (g.key == heir) seen.focusRequester(heirFocus) else seen)
                }
            }
        }
        if (shown.isNotEmpty()) HubHint(listOf("OK: Zum Spiel", "Menü oder OK lang: Ansehen und Erinnern"))
    }
}

/** T-404: the overview has nothing to show because of the user's own choice of parts. */
@Composable
internal fun HubNoParts() = HubEmpty(
    AIcon.Sliders, "Die Übersicht ist leer", "Deine ausgewählten Abschnitte sind ausgeschaltet oder gerade leer.", "Anpassen"
) { openSportStudio(MenuLogic.SPORT) }
