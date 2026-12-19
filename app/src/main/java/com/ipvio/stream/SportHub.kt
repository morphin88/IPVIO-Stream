package com.ipvio.stream

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Shared data service of the hub: one refresh loop per league with a sport-specific interval, the newest version of every
 * game by key (pages read it from here instead of fetching again).
 */
object SportFeed {
    val latest = mutableStateMapOf<String, SportData.Game>()

    class State(val games: List<SportData.Game>, val done: Int, val total: Int, val failed: Boolean) {
        val loading: Boolean get() = done < total && games.isEmpty()
    }

    fun put(list: List<SportData.Game>) {
        if (latest.size > 4000) latest.clear()
        list.forEach { latest[it.key] = it }
    }

    /** Refresh interval per league: fast while something runs (depending on the sport), slow when nothing happens. */
    fun interval(l: SportData.League, games: List<SportData.Game>): Long {
        val now = System.currentTimeMillis() / 1000
        return when {
            games.any { it.state == 1 } -> when (l.kind) {
                SportData.KIND_GOLF, SportData.KIND_CRICKET -> 60_000L
                SportData.KIND_FIGHT -> 45_000L
                else -> 30_000L
            }
            games.any { it.state == 0 && it.start - now in 0..900 } -> 60_000L
            else -> 180_000L
        }
    }
}

/** T-337: the channel match of the hub is still running (see [SportWatch.matchPending]); read by the "no channel" texts. */
internal val LocalMatchPending = compositionLocalOf { false }

/** What the tabs and pages of the hub need: page stack, channels, play, change tab. */
class HubCtx(val nav: HubNav, val live: List<Item>, private val onPlay: (Item, List<Item>) -> Unit, val goTab: (Int, String?) -> Unit) {
    /** The channels of [g], computed here if needed: for actions (OK) and background jobs, not while composing. */
    fun chans(g: SportData.Game): List<Item> = SportWatch.channels(g, live)
    /** T-279: the channels of [g] while composing: stored ones, or empty while they are computed in the background. */
    fun chansShown(g: SportData.Game): List<Item> = SportWatch.hitsShown(g, live)?.map { it.ch }.orEmpty()
    /** Remember the open pages (Match Center, Watch Live …): Back from the player returns to exactly there. */
    fun play(ch: Item, list: List<Item>) { HubMemory.keep = nav.stack.toList(); nav.clear(); onPlay(ch, list) }
    /** Watch Live: start the best channel directly, otherwise show the Watch Live page (assign by hand). */
    fun watch(g: SportData.Game) {
        val c = chans(g)
        if (c.isNotEmpty()) play(c[0], c) else nav.open(HubPage.Watch(g))
    }
    fun open(g: SportData.Game) = nav.open(HubPage.Match(g))

    /**
     * OK on a game in a list (maintainer, 23 Nov 2026): a running game with a matching channel starts that channel,
     * every other game opens its Match Center with the details.
     */
    fun select(g: SportData.Game) {
        val c = if (g.state == 1) chans(g) else emptyList()
        if (c.isNotEmpty()) play(c[0], c) else open(g)
    }
}

/** Tab and filters survive leaving the hub (e.g. after Watch Live and back from the player). */
private object HubMemory {
    /** Pages that were open when a live stream started (restored when the hub comes back). */
    var keep: List<HubPage> = emptyList()
    var tab = -1   // -1 = not opened yet in this session: the start tab of the settings applies
    var sport: String? = null
    /** T-262a: "Favorites only" of the sport bar (session only, like [sport]). */
    var favOnly = false
    var day = 0
}

private val HUB_TABS = listOf("Übersicht", "Live", "Spielplan", "Ligen", "Teams", "Favoriten", "Sender", "Archiv")
/** One icon per tab (same order as [HUB_TABS]), so the tabs are told apart at a glance. */
private val HUB_ICONS = listOf(AIcon.Grid, AIcon.Live, AIcon.Catchup, AIcon.Lists, AIcon.Person, AIcon.Star, AIcon.Play, AIcon.History)

/**
 * Sports Hub: Overview, Live, Schedule, Leagues, Teams, Favorites and the channel area (previous sports page).
 * Match Center, League Center, Team Center, players and Watch Live open as pages above the tabs; Back closes them.
 */
@Composable
fun SportHub(live: List<Item>, onSettings: () -> Unit, onPlay: (Item, List<Item>) -> Unit) {
    SideEffect { ContentFocus.tab = MenuLogic.SPORT }
    val ctx = LocalContext.current
    SportFavs.init(ctx)
    SportLeagues.init(ctx)
    SportHubFavs.init(ctx)
    SportFix.init(ctx)
    SportHubPrefs.init(ctx)
    var tab by remember { mutableIntStateOf(SportHubLogic.resolve(if (HubMemory.tab >= 0) HubMemory.tab else SportHubPrefs.startTab, SportHubPrefs.hidden())) }
    var sport by remember { mutableStateOf(HubMemory.sport) }
    var favOnly by remember { mutableStateOf(HubMemory.favOnly) }
    // T-262f: "All sports channels" on the Channels tab shows the earlier channel page (SportTab) instead of the new view
    var allChannels by remember { mutableStateOf(false) }
    var quickOpen by remember { mutableStateOf(false) }   // T-262h: quick settings panel
    var retry by remember { mutableIntStateOf(0) }
    val nav = remember { HubNav().also { n -> HubMemory.keep.forEach { n.open(it) }; HubMemory.keep = emptyList() } }
    val hub = remember(live, nav) {
        HubCtx(nav, live, onPlay) { t, s -> tab = t; HubMemory.tab = t; if (s != null || t == 1) { sport = s; HubMemory.sport = s } }
    }

    // Today's games of all active leagues, each league with its own refresh interval
    val leaguesKey = SportLeagues.off.joinToString("|")
    val feed by produceState(SportFeed.State(emptyList(), 0, 0, false), leaguesKey, General.sportLive, retry) {
        if (!General.sportLive) { value = SportFeed.State(emptyList(), 0, 0, false); return@produceState }
        val ls = SportLeagues.enabled()
        val m = HashMap<String, List<SportData.Game>>()
        // Opening the hub again: the last loaded games appear at once (no "Loading games" wait), fresh ones replace them as they arrive
        val today = SportData.ymd(0, General.zone())
        for (l in ls) SportData.peek(l, today)?.let { m[l.path] = it }
        val cached = m.values.flatten()
        value = SportFeed.State(cached, if (cached.isEmpty()) 0 else m.size, ls.size, false)
        SportPerf.feedStart(m.size, ls.size, cached.size, SportWatch.readySportChannels(live) != null)   // T-322 step 0, test builds only
        coroutineScope {
            ls.forEach { l ->
                launch {
                    while (true) {
                        val ts = SportPerf.now()
                        val r = SportData.fetch(l, SportData.ymd(0, General.zone()), 15_000)
                        SportPerf.leagueDone(l.path, SportPerf.now() - ts, r.size)
                        m[l.path] = r
                        SportFeed.put(r)
                        val all = m.values.flatten()
                        value = SportFeed.State(all, m.size, ls.size, m.size == ls.size && all.isEmpty() && !SportData.lastOk)
                        delay(SportFeed.interval(l, r))
                    }
                }
            }
        }
    }
    // Sports shows of the TV guide for Watch Live (once a minute, off the main thread)
    // T-101: all sports shows of all channels (before: cut after 1,200 shows in playlist order), read again every 30 minutes
    // or when the guide changes; once a minute only the ended shows are dropped.
    // T-322 step B: the scan is stored in SportWatch (per list and guide load, 30 minutes), so opening the hub again reuses it
    LaunchedEffect(live, Xmltv.channelCount) {
        while (true) {
            val now = System.currentTimeMillis() / 1000
            val all = withContext(Dispatchers.Default) { SportWatch.guideScan(live, now) }
            SportWatch.setSlots(withContext(Dispatchers.Default) { SportLogic.current(all, now, 48 * 3600L) })
            delay(60_000)
        }
    }

    val sportReq = remember { FocusRequester() }
    // T-230 (audit B7): Up from the hub content goes to the chosen tab, not to the nearest one. The chosen tab's only requester
    // is ContentFocus.req (the channel tab: its own, as it hands ContentFocus.req to its content)
    val channelTabReq = remember { FocusRequester() }
    val tabChoice = remember { FocusChoice() }
    val oldChannels = tab == 6 && allChannels
    tabChoice.target = if (!oldChannels) ContentFocus.req else channelTabReq
    // T-323: Back in the hub content goes to the chosen tab at the top first, only from there into the sidebar
    // (Home's handler), like Movies and Series. On "All sports channels" Back first returns to the channel tab.
    val backScope = rememberCoroutineScope()
    var hubFocused by remember { mutableStateOf(false) }
    var inTabRow by remember { mutableStateOf(false) }
    val backStep = SportHubLogic.back(hubFocused, inTabRow, nav.stack.isNotEmpty(), quickOpen, oldChannels)
    BackHandler(enabled = backStep != SportHubLogic.Back.PASS) {
        if (backStep == SportHubLogic.Back.CLOSE_ALL_CHANNELS) allChannels = false
        // the chosen tab holds ContentFocus.req (also the channel tab once "All sports channels" is closed): after a page
        // change the requester is attached a frame later, so try a few frames
        backScope.launch {
            repeat(8) {
                if (runCatching { ContentFocus.req.requestFocus() }.getOrDefault(false)) return@launch
                delay(60)
            }
        }
    }
    // T-337: true while the channel match runs; the rows and the hero then show no "no channel" text (not indented on purpose)
    CompositionLocalProvider(LocalMatchPending provides SportWatch.matchPending(live)) {
    Column(Modifier.fillMaxSize().onFocusChanged { hubFocused = it.hasFocus }) {
        // T-321b: transparent tab bar after the draft (icons, accent underline on the chosen tab, no fill); the quick settings
        // button is a square at the right end, outside the scrolling row
        Row(Modifier.fillMaxWidth().enterRemembered(tabChoice).padding(vertical = 10.dp).onFocusChanged { inTabRow = it.hasFocus }, verticalAlignment = Alignment.CenterVertically) {
            LazyRow(
                Modifier.weight(1f),
                contentPadding = PaddingValues(start = DS.PageX, end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // T-262a: screen order (SportHubLogic.ORDER), the stored indices keep their meaning
                items(SportHubLogic.visible(SportHubPrefs.hidden()), key = { it }) { i ->
                    val t = HUB_TABS[i]
                    // The chosen tab is where the focus lands when coming from the sidebar (the channel tab has its own target)
                    val base = if (i == tab && !oldChannels) Modifier.focusRequester(ContentFocus.req) else if (i == tab) Modifier.trackFocus(channelTabReq) else Modifier.trackFocus()
                    // Live tab: Down goes to the sport filter first (not to the competition row below it)
                    HubTab(t, tab == i, if (SportFilterLogic.usesBar(tab) && !oldChannels && (General.sportLive || tab == 6)) base.focusProperties { down = sportReq } else base, aicon = HUB_ICONS.getOrNull(i)) {
                        tab = i; HubMemory.tab = i; allChannels = false
                    }
                }
            }
            // T-262a/T-262h: quick settings button at the end of the row, only an icon; it opens the quick settings panel
            // (SportQuick.kt), whose last row opens Settings > Sports Hub
            HubIconButton(AIcon.Sliders, Modifier.padding(end = DS.PageX).trackFocus()) { quickOpen = true }
        }
        if (!General.sportLive && tab != 6) {
            HubEmpty(AIcon.Live, "Live-Ergebnisse sind aus", "Ergebnisse, Tabellen und Spielpläne kommen von ESPN (inoffizielle Quelle). Schalte sie ein, um den Sports Hub zu nutzen.",
                "Einschalten") { General.setSportLive(ctx, true) }
        } else when (tab) {
            0 -> HubOverview(feed, hub, sport, favOnly, sportReq, { sport = it; HubMemory.sport = it }, { favOnly = it; HubMemory.favOnly = it }) { retry++ }
            1 -> HubLive(feed, hub, sport, favOnly, sportReq, { sport = it; HubMemory.sport = it }) { favOnly = it; HubMemory.favOnly = it }
            2 -> HubSchedule(hub, sport, favOnly, sportReq, { sport = it; HubMemory.sport = it }) { favOnly = it; HubMemory.favOnly = it }
            3 -> HubLeagues(hub, sport, favOnly, sportReq, { sport = it; HubMemory.sport = it }) { favOnly = it; HubMemory.favOnly = it }
            4 -> HubTeams(hub, sport, favOnly, sportReq, { sport = it; HubMemory.sport = it }) { favOnly = it; HubMemory.favOnly = it }
            5 -> HubFavorites(feed, hub, sport, favOnly, sportReq, { sport = it; HubMemory.sport = it }) { favOnly = it; HubMemory.favOnly = it }
            // T-262g: Archive (stored index 7, shown after Schedule)
            7 -> HubArchive(hub, sport, favOnly, sportReq, { sport = it; HubMemory.sport = it }) { favOnly = it; HubMemory.favOnly = it }
            else -> if (allChannels) Column(Modifier.fillMaxSize()) {
                FilterPill("Zurück", false, Modifier.padding(horizontal = DS.PageX).trackFocus(), aicon = AIcon.Left) { allChannels = false }
                SportTab(live, onPlay)
            } else HubChannels(hub, sport, favOnly, sportReq, { sport = it; HubMemory.sport = it }, { favOnly = it; HubMemory.favOnly = it }) { allChannels = true }
        }
    }
    if (quickOpen) SportQuickSettings(onClose = { quickOpen = false }, onAll = { quickOpen = false; onSettings() })
    HubFocusRestore(nav)
    nav.stack.forEachIndexed { i, p ->
        key(i, p) {
            when (p) {
                is HubPage.Match -> MatchCenterPage(p.g, hub)
                is HubPage.League -> LeagueCenterPage(p.l, hub)
                is HubPage.Team -> TeamCenterPage(p.l, p.t, hub)
                is HubPage.Player -> SportPlayerPage(p.l, p.id, p.name, hub)
                is HubPage.Watch -> WatchPage(p.g, hub)
            }
        }
    }
    }
}

private fun current(list: List<SportData.Game>): List<SportData.Game> = list.map { SportFeed.latest[it.key] ?: it }

private fun popularity(g: SportData.Game): Int = SportData.POPULAR.indexOf(g.league).let { if (it < 0) 99 else it }

/**
 * Featured game: prefer one the user can actually watch (own channel found): live favorite, live top competition,
 * then the next favorite or top game; without any channel match the same order over all games, at last the latest result.
 */
private fun featured(games: List<SportData.Game>, hasCh: (SportData.Game) -> Boolean): SportData.Game? {
    fun pick(live: List<SportData.Game>, up: List<SportData.Game>): SportData.Game? =
        live.firstOrNull { SportHubFavs.isFavGame(it) } ?: live.minByOrNull { popularity(it) }
            ?: up.firstOrNull { SportHubFavs.isFavGame(it) } ?: up.minByOrNull { popularity(it) * 100_000L + (it.start / 60) % 100_000L }
    val live = games.filter { it.state == 1 && !it.solo }
    val up = games.filter { it.state == 0 && statusKind(it) == 0 && !it.solo }.sortedBy { it.start }
    return pick(live.filter(hasCh), up.filter(hasCh))
        ?: pick(live, up)
        ?: games.filter { it.state == 1 }.firstOrNull()
        ?: games.filter { it.state == 2 && !it.solo }.maxByOrNull { it.start }
}

/** Everything the overview shows, computed off the main thread (filters, sorting and the channel match per game are too slow in composition). */
private class HubOverviewModel(
    val games: List<SportData.Game>,
    val liveMine: List<SportData.Game>,
    val upcoming: List<SportData.Game>,
    val finals: List<SportData.Game>,
    val top: SportData.Game?,
    /** T-321d: channels per game key (from the background count; 0 = none), for the "Coming up" rows. */
    val chanCount: Map<String, Int>,
    /** T-321d: all running games under the current filter (the "Live now" cards show only those with a channel; "Show all" shows all). */
    val liveTotal: Int,
    /** T-262b: "Your games today" (favourite games: live, next, results). */
    val yours: List<SportData.Game>,
    /** T-262b: favourite leagues, or the popular ones when there are none ([yourLeaguesFav] tells which). */
    val yourLeagues: List<SportData.League>,
    val yourLeaguesFav: Boolean,
    val leagueCounts: Map<String, SportFilterLogic.LeagueCount>,
    val newsLeagues: List<SportData.League>,
    /** Games per sport for the sport bar (the chosen sport is not applied). */
    val counts: Map<String, Int>,
    /** T-322 step 0 (measurement): games whose channels were checked, and the time spent in that check. */
    val checked: Int = 0,
    val chMs: Long = 0,
    /** T-336: number of feed games this model was built from (0 = built before any game arrived). */
    val source: Int = 0
)

/**
 * T-262b: the sport bar and "Favorites only" filter every section; [counts] stays unfiltered by sport so every chip shows its number.
 * [quick] (T-336): no channel match at all (the sports channels or their word index are not ready yet, so a match would wait
 * up to about 13 s after a cold start): no game counts as "on your channels", the featured game is chosen without that
 * condition. [keepTop]: key of the featured game of an earlier quick build, kept while it is listed and not ended (variant 1b).
 */
private fun buildOverview(
    raw: List<SportData.Game>, hub: HubCtx, sport: String?, favOnly: Boolean,
    quick: Boolean = false, keepTop: String? = null, alive: () -> Unit = {}
): HubOverviewModel {
    val all = current(raw)
    val counts = SportFilterLogic.counts(all, favOnly, { SportData.sportOf(it) }, { SportHubFavs.isFavGame(it) })
    val games = SportFilterLogic.filter(all, sport, favOnly, { SportData.sportOf(it) }, { SportHubFavs.isFavGame(it) })
    val chCount = HashMap<String, Int>()
    var chMs = 0L
    fun ch(g: SportData.Game): Boolean = !quick && chCount.getOrPut(g.key) {
        alive()   // T-322 step C: stops here when the hub was left or a newer build started
        val ts = SportPerf.now()
        hub.chans(g).size.also { chMs += SportPerf.now() - ts }
    } > 0
    val liveG = games.filter { it.state == 1 }.sortedWith(compareBy({ if (SportHubFavs.isFavGame(it)) 0 else 1 }, { popularity(it) }))
    val liveMine = liveG.filter { ch(it) }
    val upcoming = games.filter { it.state == 0 && statusKind(it) == 0 }.sortedBy { it.start }
    upcoming.take(30).forEach { ch(it) }
    val finals = games.filter { it.state == 2 }.sortedByDescending { it.start }
    val top = SportOverviewLogic.keptTop(keepTop, games, { it.key }, { it.state == 2 }) ?: featured(games) { ch(it) }
    val yours = SportFilterLogic.yourGames(games, { it.state }, { it.start }, { SportHubFavs.isFavGame(it) })
    val popular = SportData.POPULAR.mapNotNull { SportData.league(it) }.filter { SportLeagues.on(it) }
    val favKeys = SportHubFavs.leagues.toList().filter { p -> SportData.LEAGUES.any { it.path == p } }
    val keys = SportFilterLogic.yourLeagues(favKeys, popular.map { it.path })
    val yourLeagues = keys.mapNotNull { k -> SportData.LEAGUES.firstOrNull { it.path == k } }.filter { sport == null || it.sport == sport }.take(12)
    val newsLeagues = (popular.filter { p -> games.any { it.league == p.name } } + games.mapNotNull { SportData.leagueOf(it) }).distinctBy { it.path }
    val leagueCounts = SportFilterLogic.leagueCounts(games, { it.league }, { it.state })
    return HubOverviewModel(games, liveMine, upcoming, finals, top, chCount.toMap(), liveG.size, yours, yourLeagues, favKeys.isNotEmpty(), leagueCounts, newsLeagues, counts, checked = chCount.size, chMs = chMs, source = raw.size)
}

@Composable
private fun HubOverview(
    feed: SportFeed.State, hub: HubCtx, sport: String?, favOnly: Boolean, sportReq: FocusRequester,
    onSport: (String?) -> Unit, onFavOnly: (Boolean) -> Unit, onRetry: () -> Unit
) {
    // T-336 (variant 1b): featured game of the last quick build; full builds keep it while it is listed and not ended
    val pin = remember { java.util.concurrent.atomic.AtomicReference<String?>(null) }
    // produceState keeps the last value while a new filter is computed, so the page does not flash empty on a chip change
    val model by produceState<HubOverviewModel?>(null, feed.games, sport, favOnly) {
        // T-322 step C: a build of a closed or replaced Overview stops between games instead of running to the end
        val job = coroutineContext.job
        suspend fun build(quick: Boolean): HubOverviewModel = withContext(Dispatchers.Default) {
            val ts = SportPerf.now()
            val ready = SportWatch.readySportChannels(hub.live) != null
            try {
                buildOverview(feed.games, hub, sport, favOnly, quick, if (quick) null else pin.get()) { job.ensureActive() }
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
    Column(Modifier.fillMaxSize()) {
        HubSportBar(sport, m?.counts ?: emptyMap(), favOnly, sportReq, onSport, onFavOnly)
        if (m == null) { HubLoading("Lade Spiele …"); return@Column }
        HubOverviewBody(m, feed, hub, favOnly, onRetry)
    }
}

/**
 * T-321d: the Overview after the draft (`docs/design/sports-hub/overview.html`) and the real screenshot of 17 Dec 2026: featured game with
 * "Your games today" beside it, then Live now, Your leagues, Coming up, Today's results (headings with a "Show all" button each), news.
 * Spacing: 21 dp above a heading, 9 dp below, 9 dp between cards (before: 18 dp everywhere, no hierarchy).
 */
@Composable
private fun HubOverviewBody(m: HubOverviewModel, feed: SportFeed.State, hub: HubCtx, favOnly: Boolean, onRetry: () -> Unit) {
    val games = m.games
    val liveMine = m.liveMine
    val upcoming = m.upcoming
    val finals = m.finals
    val top = m.top
    LazyColumn(contentPadding = PaddingValues(start = DS.PageX, end = DS.PageX, top = 8.dp, bottom = 24.dp)) {
        when {
            top != null -> item(key = "featured") {
                Row(Modifier.fillMaxWidth().height(189.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f)) { HubHero(top, hub.chansShown(top), { hub.watch(top) }, { hub.open(top) }) }   // T-279: stored channels only
                    YourGamesPanel(m.yours, hub, Modifier.width(248.dp))
                }
            }
            feed.loading || SportOverviewLogic.waitingForBuild(m.source, feed.games.size) -> item(key = "load") { HubLoading("Lade Spiele …") }
            feed.failed -> item(key = "err") {
                HubEmpty(AIcon.Warning, "Daten konnten nicht geladen werden", "ESPN antwortet gerade nicht. Prüfe die Internetverbindung und versuche es erneut.", "Erneut versuchen", code = SportData.lastError) { onRetry() }
            }
            else -> item(key = "empty") { HubEmpty(AIcon.Info, "Heute keine Spiele gefunden.", "In deinen Ligen ist heute nichts angesetzt. Im Spielplan siehst du die nächsten Tage.", "Spielplan öffnen") { hub.goTab(2, null) } }
        }
        if (liveMine.isNotEmpty()) item(key = "live") {
            Column {
                HubHead("Jetzt live", count = m.liveTotal, action = "Alle zeigen") { hub.goTab(1, null) }
                HubGrid(liveMine.take(8)) { g, mod -> HubLiveCard(g, mod) { hub.select(g) } }
            }
        }
        if (m.yourLeagues.isNotEmpty()) item(key = "leagues") {
            Column {
                HubHead(if (m.yourLeaguesFav) "Deine Ligen" else "Beliebte Ligen", action = "Alle Ligen") { hub.goTab(3, null) }
                HubGrid(m.yourLeagues.take(8)) { l, mod ->
                    val c = m.leagueCounts[l.name]
                    val line = if (c == null) "" else Lang.tr("{0} live · {1} heute").replace("{0}", c.live.toString()).replace("{1}", c.total.toString())
                    HubLeagueTile(l, line, (c?.live ?: 0) > 0, SportHubFavs.leagues.contains(l.path), mod) { hub.nav.open(HubPage.League(l)) }
                }
            }
        }
        if (upcoming.isNotEmpty()) item(key = "up") {
            Column {
                HubHead("Demnächst", action = "Spielplan") { hub.goTab(2, null) }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    upcoming.take(3).forEach { g -> HubUpcomingRow(g, m.chanCount[g.key] ?: 0) { hub.open(g) } }
                }
            }
        }
        if (finals.isNotEmpty()) item(key = "fin") {
            Column {
                HubHead("Ergebnisse von heute", action = "Im Archiv ansehen") { hub.goTab(7, null) }
                HubGrid(finals.take(8)) { g, mod -> HubResultCard(g, mod) { hub.open(g) } }
            }
        }
        // D3: the "Sports" row is gone (the sport bar replaces it); the news row stays
        if (m.newsLeagues.isNotEmpty()) item(key = "news") { HubNewsRow(m.newsLeagues) }
        if (!SportData.lastOk && games.isNotEmpty()) item(key = "stale") {
            Text("Hinweis: Die letzte Aktualisierung hat nicht geklappt. Angezeigt wird der letzte Stand.", color = Muted, fontSize = 15.sp, modifier = Modifier.padding(top = 21.dp))
        }
    }
}

/**
 * "Your games today" beside the featured game (draft: 247 dp wide, same height): heading with "All" (opens Favorites), up to three rows.
 * Without games of the user's favourites one calm line stands under the heading instead of a detached box (real screenshot).
 */
@Composable
private fun YourGamesPanel(yours: List<SportData.Game>, hub: HubCtx, modifier: Modifier) {
    Column(modifier.fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Heute für dich", color = Tok.TextHi, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f))
            HubMore("Alle", chevron = false) { hub.goTab(5, null) }
        }
        if (yours.isEmpty()) Text("Heute keine Spiele deiner Favoriten.", color = Tok.TextLow, fontSize = 13.5.sp, modifier = Modifier.padding(horizontal = 3.dp))
        yours.forEach { g -> HubTodayRow(g) { hub.select(g) } }
    }
}

/** Live: all running events as a flat list (competition in each row), with the sport bar, a competition dropdown and "Favorites only". */
@Composable
private fun HubLive(feed: SportFeed.State, hub: HubCtx, sport: String?, favOnly: Boolean, sportReq: FocusRequester, onSport: (String?) -> Unit, onFavOnly: (Boolean) -> Unit) {
    val compReq = remember { FocusRequester() }
    var comp by remember { mutableStateOf<String?>(null) }
    val games = current(feed.games).distinctBy { it.key }   // T-263: LazyColumn keys must be unique
    val liveG = games.filter { it.state == 1 }
    val counts = SportFilterLogic.counts(liveG, favOnly, { SportData.sportOf(it) }, { SportHubFavs.isFavGame(it) })
    val inSport = SportFilterLogic.filter(liveG, sport, favOnly, { SportData.sportOf(it) }, { SportHubFavs.isFavGame(it) })
    val comps = SportFilterLogic.competitions(inSport, { it.groupName }, { popularity(it) })
    val c = comp?.takeIf { it in comps }
    // T-262c (D4): flat list, same order as before (favourites, popularity, competition, start)
    val shown = SportFilterLogic.liveOrder(inSport.filter { c == null || it.groupName == c }, { SportHubFavs.isFavGame(it) }, { popularity(it) }, { it.groupName }, { it.start })
    Column(Modifier.fillMaxSize()) {
        // T-262a: sport and "Favorites only" are the sport bar (same on every tab); the competition stays here
        HubSportBar(sport, counts, favOnly, sportReq, { onSport(it); comp = null }, onFavOnly)
        // T-321a: heading "Live games" with the red dot and the number of games (the games of the current choice) on the left,
        // the competition dropdown on the right (draft: live.html); before: a small "Live now · 19" next to the dropdown
        Row(Modifier.fillMaxWidth().padding(start = DS.PageX, end = DS.PageX, top = 10.5.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Live-Spiele", color = Tok.TextHi, fontSize = 25.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.width(12.dp))
            Box(Modifier.size(6.dp).clip(CircleShape).background(DS.LiveRed))
            Spacer(Modifier.width(7.dp))
            Text(raw = true, text = shown.size.toString(), color = Tok.TextLow, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Spacer(Modifier.weight(1f))
            val compLabels = listOf(Lang.tr("Alle Wettbewerbe")) + comps
            val ci = if (c == null) 0 else comps.indexOf(c) + 1
            HubDropdown("Wettbewerb", if (c == null) Lang.tr("Alle") else c, compLabels, ci, active = c != null, modifier = Modifier.focusRequester(compReq)) { i ->
                comp = if (i == 0) null else comps[i - 1]
            }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = DS.PageX, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.5.dp)) {
            when {
                feed.loading -> item(key = "load") { HubLoading("Lade Spiele …") }
                shown.isEmpty() -> {
                    item(key = "empty") {
                        HubEmpty(AIcon.Live, if (liveG.isEmpty()) "Gerade läuft nichts" else "Keine Spiele für diese Auswahl.",
                            if (liveG.isEmpty()) "Sobald ein Spiel deiner Ligen beginnt, erscheint es hier." else "Ändere die Filter oder schau in den Spielplan.",
                            "Spielplan öffnen") { hub.goTab(2, sport) }
                    }
                    val next = SportFilterLogic.filter(games.filter { it.state == 0 && statusKind(it) == 0 }, sport, favOnly, { SportData.sportOf(it) }, { SportHubFavs.isFavGame(it) }).sortedBy { it.start }.take(10)
                    if (next.isNotEmpty()) {
                        item(key = "nt") { HubSectionTitle("Als Nächstes") }
                        items(next, key = { "n" + it.key }) { g -> MatchRow(g, hub.chansShown(g).isNotEmpty(), timeFirst = true) { hub.select(g) } }
                    }
                }
                else -> items(shown, key = { "g" + it.key }) { g -> LiveRow(g, hub.chansShown(g).size, { hub.open(g) }) { hub.select(g) } }
            }
        }
        // T-321a: key hint at the foot (draft: three parts with hairlines between); on touch a long press does the same, so no hint there
        if (!isTouch() && shown.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(horizontal = DS.PageX, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("OK: Sender starten", color = Tok.TextLow, fontSize = 15.sp, maxLines = 1)
            Box(Modifier.padding(horizontal = 12.dp).width(1.dp).height(16.dp).background(DS.Hairline))
            Text("Lang OK: Match Center", color = Tok.TextLow, fontSize = 15.sp, maxLines = 1)
        }
    }
}

/** Schedule: sport bar, day chips (7 days back, 14 ahead; calendar button), heading with the full date, flat list of the day's games by kick-off time. */
@Composable
private fun HubSchedule(hub: HubCtx, sport: String?, favOnly: Boolean, sportReq: FocusRequester, onSport: (String?) -> Unit, onFavOnly: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    SportAlerts.init(ctx)
    var day by remember { mutableIntStateOf(HubMemory.day) }
    var retry by remember { mutableIntStateOf(0) }
    val leaguesKey = SportLeagues.off.joinToString("|")
    val games by produceState<List<SportData.Game>?>(null, day, leaguesKey, retry) {
        value = null
        val ymd = SportData.ymd(day, General.zone())
        // T-077: each league shows its games as soon as it answers (before: all leagues had to answer first, up to 12 s)
        val got = LinkedHashMap<String, List<SportData.Game>>()
        coroutineScope {
            SportLeagues.enabled().map { l ->
                launch {
                    val part = SportData.fetch(l, ymd, if (day == 0) 40_000 else 300_000)
                    got[l.path] = part
                    val all = got.values.flatten().distinctBy { it.key }
                    if (all.isNotEmpty()) value = all
                }
            }.joinAll()
        }
        val r = got.values.flatten().distinctBy { it.key }
        SportFeed.put(r)
        value = r
    }
    val list = current(games.orEmpty())
    val counts = SportFilterLogic.counts(list, favOnly, { SportData.sportOf(it) }, { SportHubFavs.isFavGame(it) })
    // T-262d: flat list by kick-off time (D4), the competition sits in each row
    val shown = SportFilterLogic.scheduleOrder(SportFilterLogic.filter(list, sport, favOnly, { SportData.sportOf(it) }, { SportHubFavs.isFavGame(it) }), { it.start }, { popularity(it) }, { it.groupName })
    Column(Modifier.fillMaxSize()) {
        // T-262a: the sport bar (same as on Live), then T-262d: day chips (Yesterday, Today, Tomorrow, weekdays) and the calendar button
        HubSportBar(sport, counts, favOnly, sportReq, onSport, onFavOnly)
        HubDayBar(day, SportFilterLogic.scheduleChips(day), SportFilterLogic.SCHEDULE_RANGE) { day = it; HubMemory.day = it }
        // T-321c: heading "Today – Saturday, 19 April" (draft: Outfit 30 px = 22.5 sp); the number of games is on the sport chips, not repeated here
        val daySec = System.currentTimeMillis() / 1000 + day * 86_400L
        val kindOfDay = SportFilterLogic.dayChipKind(day)
        val rel = when (kindOfDay) { -1 -> Lang.tr("Gestern"); 0 -> Lang.tr("Heute"); 1 -> Lang.tr("Morgen"); else -> "" }
        Text(raw = true, text = SportFilterLogic.dayHeading(kindOfDay, rel, headingDayLabel(daySec)), color = Tok.TextHi, fontSize = 22.5.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth().padding(start = DS.PageX, end = DS.PageX, top = 10.5.dp))
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = DS.PageX, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when {
                games == null -> item(key = "load") { HubLoading("Lade Spiele …") }
                list.isEmpty() && !SportData.lastOk -> item(key = "err") {
                    HubEmpty(AIcon.Warning, "Daten konnten nicht geladen werden", "ESPN antwortet gerade nicht. Bitte versuche es erneut.", "Erneut versuchen", code = SportData.lastError) { retry++ }
                }
                shown.isEmpty() -> item(key = "empty") {
                    HubEmpty(AIcon.Info, "Keine Spiele für diese Auswahl.", "An diesem Tag ist in deinen Ligen nichts angesetzt. Tennis, Formel 1, UFC, Golf und Cricket zeigt ESPN nur für die laufenden Turniere und Wochenenden.")
                }
                else -> items(shown, key = { "g" + it.key }) { g ->
                    // T-262f (D5): "Remind me" (Menu key or long OK) only for games that have not started
                    // T-321c: OK opens the Match Center for every game (draft hint "OK: Match Center"); a running game's channel starts on the Live tab
                    ScheduleRow(g, hub.chansShown(g).size, if (g.state == 0 && statusKind(g) == 0) ({ toggleGameReminder(ctx, g) }) else null) { hub.open(g) }
                }
            }
        }
        // T-321c: key hint at the foot (draft: parts with hairlines between); on touch a long press does the same, so no hint there.
        // The draft's third part "Left / Right in the day row: change day" is not shown: Left / Right only moves the focus between the chips, OK chooses the day.
        if (!isTouch() && shown.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(horizontal = DS.PageX, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("OK: Match Center", color = Tok.TextLow, fontSize = 15.sp, maxLines = 1)
            Box(Modifier.padding(horizontal = 12.dp).width(1.dp).height(16.dp).background(DS.Hairline))
            Text("Menü: Erinnern", color = Tok.TextLow, fontSize = 15.sp, maxLines = 1)
        }
    }
}
