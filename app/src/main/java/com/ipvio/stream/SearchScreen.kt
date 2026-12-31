package com.ipvio.stream

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val S_SORT_AZ = 6
private const val S_SORT_PLAYLIST = 8

/** Index of the current list – is kept when leaving and coming back. */
internal object SearchCache {
    // T-281 (ANR 09): the index, the live-only list and the word suggestions are built outside any lock (LastResults builds
    // outside its lock and locks only the look-up and the store). Before, build() and suggest() held the same lock as get()
    // for the whole build, so get() on the main thread (SearchScreen) waited for a build of the whole list in the background.
    private val idx = LastResults<SearchIndex>(max = 1)
    // T-108: in the database mode movies and series are searched in the database (SearchDb); the in-memory index then
    // holds only the live channels (before: every title of the window, about 2 s and several MB for 110,000 titles)
    private val live = LastResults<List<Item>>(max = 1)
    private val sug = LastResults<WordSuggest>(max = 1)

    /** T-583: the live channels of the last list, kept as the same object when a new list only added movies and series. */
    @Volatile private var lastLive: List<Item> = emptyList()

    private fun targetOf(all: List<Item>): List<Item> =
        if (PlaylistStore.dbKey == null) all else live.get(all) { liveOf(all, lastLive).also { lastLive = it } }

    /** The live channels of [all]; [old] itself when they are the same channels. Background thread. */
    private fun liveOf(all: List<Item>, old: List<Item>): List<Item> = SearchRowLogic.keepSame(old, all.filter { it.kind == Kind.LIVE })

    /**
     * T-583: the live channels of [all] for the programme search; the same object as before ([old]) when only movies or series were added.
     * In the memory mode nothing is kept here, so no list of an earlier playlist stays behind.
     */
    fun live(all: List<Item>, old: List<Item>): List<Item> = if (PlaylistStore.dbKey == null) liveOf(all, old) else targetOf(all)

    /** The built index for [all], or null. Never builds and never waits for a build: safe on the main thread. */
    fun get(all: List<Item>): SearchIndex? {
        val t = if (PlaylistStore.dbKey == null) all else live.peek(all) ?: return null
        return idx.peek(t)
    }

    /** Builds the index for [all] (background only); a finished index for the same list is returned as it is. */
    fun build(all: List<Item>): SearchIndex {
        val t = targetOf(all)
        idx.peek(t)?.let { return it }
        // One build at a time (start-up prewarm, the search screen, the phone remote): two indexes of a very large list at once
        // could run out of memory. get() never takes this lock.
        return synchronized(buildLock) { idx.get(t) { SearchIndex(t) } }
    }

    private val buildLock = Any()

    /** T-108: releases the index and the word suggestions (before a database-mode reload, to make room). */
    fun clear() { idx.clear(); sug.clear(); live.clear(); lastLive = emptyList() }

    fun suggest(all: List<Item>): WordSuggest = sug.peek(all) ?: synchronized(buildLock) { sug.get(all) { WordSuggest(all) } }
}

/**
 * Programme hits for the typed text: [live] = shows on other channels running now, [sport] = sport shows running now or in the next 24 hours.
 * [items] = the channels of these hits by id (T-069: found in the background, so opening the search no longer builds a map of the whole playlist).
 */
private class ProgState(val live: List<ProgSearchLogic.Hit>, val sport: List<ProgSearchLogic.Hit>, val items: Map<String, Item> = emptyMap())

/** One card of a result row: the channel, and the programme when the card is a programme hit (null = channel name hit). */
private class HitCard(val item: Item, val program: ProgSearchLogic.Hit?)

/**
 * Programme search for the TV (T-051b): the running shows of the live channels and the sport shows, matched against the typed text.
 * XMLTV guide first; Xtream channels without XMLTV get their short guide (at most [ProgSearchLogic.XTREAM_FETCH_PER_REQUEST], 9 s).
 */
private suspend fun progHits(all: List<Item>, q: String): ProgState {
    // T-069: both passes over all channels run off the main thread (before, they ran on it after every typing pause).
    // The guide caches read here are thread safe (ConcurrentHashMap, LruCache, volatile maps).
    val xt = withContext(Dispatchers.Default) {
        // T-584: channels that were empty or failed a moment ago are left out, so the later ones get their turn
        ProgAskLogic.next(all, { ensureActive() }, { it.kind == Kind.LIVE && !Xmltv.hasItem(it) && Epg.supported(it) && Epg.peek(it) == null }, EpgNet::resting)
    }
    if (xt.isNotEmpty()) withTimeoutOrNull(9_000) { coroutineScope { xt.map { async { Epg.now(it) } }.awaitAll() } }
    return withContext(Dispatchers.Default) { progMatch(all, q) }
}

private suspend fun progMatch(all: List<Item>, q: String): ProgState {
    val now = System.currentTimeMillis() / 1000
    val sportIds = HashSet<String>()
    val hits = ArrayList<ProgSearchLogic.Hit>()
    var seen = 0
    for (c in all) {
        if (c.kind != Kind.LIVE) continue
        if (++seen % ProgSearchLogic.CANCEL_CHECK_EVERY == 0) currentCoroutineContext().ensureActive()   // T-518: stops when typing goes on
        if (SearchSport.isSport(c)) sportIds.add(c.id)
        val list = if (Xmltv.hasItem(c)) Xmltv.forItem(c) else Epg.peek(c).orEmpty()
        for (e in list) if (ProgSearchLogic.matches(e.title, q)) hits.add(ProgSearchLogic.Hit(c.id, c.title, e.title, e.start, e.end))
    }
    val live = ProgSearchLogic.select(hits.filter { it.channelId !in sportIds }, now, ProgSearchLogic.Mode.LIVE)
    val sport = (ProgSearchLogic.select(hits.filter { it.channelId in sportIds }, now, ProgSearchLogic.Mode.LIVE) +
        ProgSearchLogic.select(hits.filter { it.channelId in sportIds }, now, ProgSearchLogic.Mode.UPCOMING)).sortedBy { it.start }
    val ids = HashSet<String>()
    for (h in live) ids.add(h.channelId)
    for (h in sport) ids.add(h.channelId)
    return ProgState(live, sport, ScreenCacheLogic.byIds(ids, all) { it.id })
}

/** Live channel cards: the channel name hits (with their running show if one matches), then the programme hits of other channels. */
private fun liveCardsOf(names: List<Item>, progs: List<ProgSearchLogic.Hit>, byId: Map<String, Item>): List<HitCard> {
    val nameIds = names.mapTo(HashSet()) { it.id }
    val out = ArrayList<HitCard>()
    for (c in names) out.add(HitCard(c, progs.firstOrNull { it.channelId == c.id }))
    for (h in progs) if (h.channelId !in nameIds) byId[h.channelId]?.let { out.add(HitCard(it, h)) }
    return out
}

/** Share of a running show that has passed, 0..1. */
private fun progressOf(h: ProgSearchLogic.Hit): Float {
    val now = System.currentTimeMillis() / 1000
    return ((now - h.start).toFloat() / (h.end - h.start).coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
}

/** Search (tab 4). T-051b layout (from the maintainer's sketch, 1920x1080): navigation on the left, a fixed search column
 *  (heading, field, hit count, suggestions or last searches, on-screen keyboard), and on the right the hero of the focused hit,
 *  the category tiles and the result rows. Search logic and filters are unchanged; programme hits are added for the live and sport rows. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    tab: Int, state: LazyListState,
    onOpen: (Item) -> Unit, onBrowse: (BrowseReq) -> Unit, onTab: (Int) -> Unit, onPerson: (PersonRef) -> Unit = {}
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // Private categories (T-028) are not searchable; they stay reachable through their own category
    // T-290: the list without private categories is filtered in the background when it is not cached (before: on the main thread,
    // a pass over the whole list on the first open); until then the list is empty and the database hits come first
    val allRaw = PlaylistStore.channels
    val all by produceState(PrivateCats.visiblePeek(allRaw) ?: emptyList(), allRaw, PrivateCats.version) {
        val peek = PrivateCats.visiblePeek(allRaw)
        value = peek ?: withContext(Dispatchers.Default) { PrivateCats.visible(allRaw) }
    }
    val openedAt = remember { SpeedLog.now() }   // T-286: U4 counts from the moment the search was opened
    // Build the index in the background; searches also run in the background and only after a short typing pause
    // With very large playlists memory can run out while the index is built: then free the image cache and try once more,
    // and if it still does not fit, the search stays empty instead of the app crashing.
    val index by produceState(SearchCache.get(all), all) {
        value = withContext(Dispatchers.Default) {
            if (Mem.heapTight(0.6)) Mem.trim(ctx)
            // T-108b: S4 timing line, only when the index is really built (not when the kept one is reused)
            val t0 = if (SearchCache.get(all) == null) SpeedLog.now() else -1L
            try { SearchCache.build(all).also { if (t0 >= 0 && it !== value) SpeedLog.since("S4", "search index built", t0, all.size) } } catch (e: OutOfMemoryError) {
                Mem.trim(ctx)
                try { SearchCache.build(all) } catch (e2: OutOfMemoryError) { null }
            }
        }
    }
    // Word suggestions are optional: built only after the index, skipped when memory is tight
    val suggestIdx by produceState<WordSuggest?>(null, all, index != null) {
        if (index == null) return@produceState
        value = withContext(Dispatchers.Default) {
            if (Mem.heapTight(0.7)) null else try { SearchCache.suggest(all) } catch (e: OutOfMemoryError) { null }
        }
    }
    val firstSugg = remember { FocusRequester() }
    // Recently watched: resolved in one pass over the playlist in the background (order of the history is kept)
    // T-583: made again when the history itself changes, not only its length (a full history keeps its length)
    val want = History.ids.toList()
    val hist by produceState(emptyList<Item>(), all, want) {
        value = withContext(Dispatchers.Default) {
            val pos = HashMap<String, Int>(want.size * 2)
            want.forEachIndexed { i, id -> pos.putIfAbsent(id, i) }
            val out = arrayOfNulls<Item>(want.size)
            for (x in all) { val p = pos[x.id] ?: continue; if (out[p] == null) out[p] = x }
            out.filterNotNull()
        }
    }
    val firstRes = remember { FocusRequester() }
    val firstHistory = remember { FocusRequester() }
    val sideFocus = remember { FocusRequester() }
    val tilesFirst = remember { FocusRequester() }
    val heroFirst = remember { FocusRequester() }
    // "Show all hits" on an empty category: Down from the tiles goes there, because there is no result row to go to
    val noHitsBtn = remember { FocusRequester() }
    var inSidebar by remember { mutableStateOf(false) }

    SideEffect { NavState.tab = tab; ContentFocus.tab = tab }
    var canVoice by remember { mutableStateOf(VoiceSearch.available(ctx)) }
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        res.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.takeIf { it.isNotBlank() }?.let {
            SearchState.query = it
            AppSettings.addSearch(ctx, it)
        }
    }
    var fieldFocused by remember { mutableStateOf(false) }
    // T-224i (D9): device keyboard by default on touch; the app keyboard stays the TV default (setting and its key unchanged)
    val touch = isTouch()
    val sysKb = SearchTouchLogic.deviceKeyboard(AppSettings.systemKeyboard, touch)
    var focusItem by remember { mutableStateOf<Item?>(null) }
    // When opening the search go straight to the search field (not when returning from a detail page: then to the chosen title).
    // Only stop when the field REALLY has the focus – the sidebar still holds it briefly when switching.
    LaunchedEffect(Unit) {
        if (LastFocus.pending != null) return@LaunchedEffect
        AppNav.focusTab = -1
        repeat(20) {
            delay(100)
            if (fieldFocused) return@LaunchedEffect
            runCatching { ContentFocus.req.requestFocus() }
        }
    }
    BackHandler(enabled = inSidebar && tab != 0) { onTab(0) }

    val q = SearchState.query.trim()
    val none = Triple(emptyList<Item>(), emptyList<Item>(), emptyList<Item>())
    // A result always belongs to exactly one input: while still searching it says "Searching …" instead of "No hits"
    LaunchedEffect(SmartCatSettings.version, Profiles.active) { HubHide.refresh(ctx) }
    // T-583: in the database mode the index of the live channels stays when only movies and series are added: then the list starts the search
    val found by produceState("" to none, q, index, HubHide.version, if (PlaylistStore.dbKey != null) all else null) {
        val idx = index
        // T-290: in the database mode movies and series do not wait for the in-memory index of the live channels
        if (!SearchStartLogic.canSearch(idx != null, PlaylistStore.dbKey != null)) return@produceState
        if (q.length < 2) { value = q to none; return@produceState }
        delay(SearchStartLogic.pauseMs(value.first, q, 250))
        // Also the de-duplication of movie versions runs here in the background (for short queries it can be tens of
        // thousands of hits, before it ran on the main thread while typing)
        val res = withContext(Dispatchers.Default) {
            val t0 = SpeedLog.now()
            // T-099: and one hit per movie or series across languages (the app language first)
            // T-108e (E18): database mode: movies and series from the database's search keys (memory holds the window)
            // T-584: ensureActive ends the pass when the typing went on (the result was not shown before either)
            val db = SearchDb.find(ctx, q) { ensureActive() }
            if (SearchStartLogic.waitsForIndex(idx != null, db != null)) return@withContext null
            // Without the index (T-290) only the database hits show; the live channels follow when the index is ready
            (idx?.find(q) { ensureActive() } ?: Triple(emptyList<Item>(), emptyList<Item>(), emptyList<Item>())).let { (m0, s0, l) ->
                // T-358: titles that came from the portal later are in memory only: add them to the database's hits
                // (the in-memory index holds only live channels then, so the later titles are matched on their own)
                val later = if (db == null) emptySet() else LangVersions.foundIds() + StalkerMore.addedIds()
                val (lm, ls, _) = StalkerFindLogic.laterHits(all, later, q)
                // T-509: the exact titles of both before the typo matches of the database
                val m = SearchIndex.exactFirst(StalkerFindLogic.withLater(db?.first, if (db == null) m0 else lm, later) { it.id }, q) { ensureActive() }
                val s = SearchIndex.exactFirst(StalkerFindLogic.withLater(db?.second, if (db == null) s0 else ls, later) { it.id }, q) { ensureActive() }
                ensureActive()
                // T-276i: hidden hub titles are not found here
                Triple(LangVersions.merge(PlaylistLogic.firstPerKey(HubHide.filter(m)) { it.mk + "|" + it.lang }), LangVersions.merge(HubHide.filter(s)), l)
            }
                .also { SpeedLog.since("S4", "search", t0, it.first.size + it.second.size + it.third.size, "hits") }   // T-108b, no search text
                .also { if (it.first.isNotEmpty() || it.second.isNotEmpty() || it.third.isNotEmpty()) SpeedLog.milestone("U4", it.first.size + it.second.size + it.third.size, "hits", openedAt) }
        }
        if (res != null) value = q to res
    }
    // T-356: a Stalker portal's titles that the first load left out: look on the portal too, once per text, after typing stops.
    // New titles change the list, so the index and the hits above are made again by themselves.
    // T-363: how the portal look-up of this text is going, shown next to the hit count (only for the text it was made for)
    var portal by remember { mutableStateOf<Pair<String, StalkerFind.SearchResult>?>(null) }
    // T-365: an unfinished portal search waits for its request budget: when it goes on (ms), and how long the wait is
    var waitUntil by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    LaunchedEffect(q) {
        StalkerFind.typing(q)
        waitUntil = null
        if (q.trim().length >= StalkerFindLogic.MIN_QUERY && !DemoMode.active) {
            delay(1500)
            val running = { portal = q to StalkerFind.SearchResult(StalkerFindLogic.Phase.RUNNING) }
            var r = StalkerFind.search(ctx, q, running)
            // Budget used up: go on by itself once it is free again (leaving the screen or a new text cancels this)
            var retries = StalkerFindLogic.SEARCH_RETRIES
            while (r.phase == StalkerFindLogic.Phase.UNFINISHED) {
                portal = q to StalkerFind.SearchResult(StalkerFindLogic.afterUnfinished(retries), r.added)
                if (retries == 0) break
                retries--
                val wait = StalkerFind.searchFreeInMs() + 1000
                waitUntil = System.currentTimeMillis() + wait to wait
                delay(wait)
                waitUntil = null
                val before = r.added
                r = StalkerFind.search(ctx, q, running).let { StalkerFind.SearchResult(it.phase, it.added + before) }
            }
            if (r.phase != StalkerFindLogic.Phase.UNFINISHED) portal = q to r
        }
    }
    // T-365: while the portal's own search runs it counts the categories: "40 of 120" and a bar under the hit count
    val portalProgress = StalkerFind.progress?.takeIf { it.text == q.trim().lowercase() &&
        portal?.takeIf { p -> p.first == q }?.second?.phase == StalkerFindLogic.Phase.RUNNING }
    // T-365: the wait of an unfinished portal search for its request budget, shown as a countdown
    val portalWait = waitUntil?.takeIf { portal?.first == q && portal?.second?.phase == StalkerFindLogic.Phase.WAITING }
    val portalNote = portal?.takeIf { it.first == q }?.second?.let { r ->
        r.phase?.let { Lang.tr(StalkerFindLogic.note(it, r.added)).replace("{0}", r.added.toString()) }
    }
    val searching = q.length >= 2 && found.first != q
    val (rm0, rs0, rl0) = if (q.length < 2 || searching) none else found.second
    val fl = SearchState.filter
    // Word suggestions for the word being typed
    val sugg = remember(SearchState.query, suggestIdx) { suggestIdx?.suggest(WordSuggest.lastWord(SearchState.query)).orEmpty() }
    // Programme hits (running shows, sport shows); the result is kept only for the query it was made for
    // T-583: only for other live channels: movies and series added from the portal do not start it again
    val liveList by produceState(emptyList<Item>(), all) { value = withContext(Dispatchers.Default) { SearchCache.live(all, value) } }
    // T-733: also searched again when a new guide is there, unless the cursor is on a hit
    val inHits = remember { booleanArrayOf(false) }
    val guideStep by rememberGuideStep { inHits[0] }
    val progFor by produceState(q to ProgState(emptyList(), emptyList()), q, liveList, guideStep) {
        if (q.length < 2) { value = q to ProgState(emptyList(), emptyList()); return@produceState }
        delay(250)
        value = q to progHits(liveList, q)
    }
    val prog = if (progFor.first == q && !searching) progFor.second else ProgState(emptyList(), emptyList())
    // Sport: channel name hits that look like sports channels (sport filter), and the sport shows
    val rlSport = remember(rl0) { rl0.filter { SearchSport.isSport(it) } }
    val liveAll = remember(rl0, prog.live, prog.items) { liveCardsOf(rl0, prog.live, prog.items) }
    val sportAll = remember(prog.sport, prog.items) { prog.sport.mapNotNull { h -> prog.items[h.channelId]?.let { HitCard(it, h) } } }
    // People (T-053c): TMDB person search, debounced; empty without a TMDB key
    val people by produceState(emptyList<PersonRef>(), q) {
        if (q.length < 2) { value = emptyList(); return@produceState }
        delay(350)
        value = CreditsRepo.searchPeople(q)
    }
    val pe = if (fl == 0 || fl == 5) people else emptyList()
    // Rows of the selected category
    val rm = if (fl == 0 || fl == 1) rm0 else emptyList()
    val rs = if (fl == 0 || fl == 2) rs0 else emptyList()
    val liveCards: List<HitCard> = when (fl) { 0, 3 -> liveAll; 4 -> rlSport.map { HitCard(it, null) }; else -> emptyList() }
    val sportCards: List<HitCard> = if (fl == 0 || fl == 4) sportAll else emptyList()
    // Result rows: the row of the best hit comes first. T-615: only the hits decide, not the focused card (the rows swapped under the cursor)
    val liveFirst = liveCards.firstOrNull()?.item?.id
    val rowOrder = SearchRowLogic.order(rm.isNotEmpty(), rs.isNotEmpty(), liveFirst != null, sportAll.any { it.item.id == liveFirst }, sportCards.isNotEmpty())
    val filledRows = buildSet {
        if (rm.isNotEmpty()) add("rm"); if (rs.isNotEmpty()) add("rs"); if (liveCards.isNotEmpty()) add("rl")
        if (sportCards.isNotEmpty()) add("sp"); if (pe.isNotEmpty()) add("pe")
    }
    val firstKey = SearchRowLogic.firstRow(rowOrder, filledRows)
    // Back: from a hit (or any other element) first to the input (field or app keyboard); from the input to the sidebar
    BackHandler(enabled = !inSidebar) {
        // T-224i (M20): on touch Back leaves the search at once
        if (SearchTouchLogic.backLeavesAtOnce(touch)) { onTab(0); return@BackHandler }
        // requestFocus returns false (no exception) when the target is not on screen: then go on to the sidebar instead of doing nothing
        val toInput = !fieldFocused && runCatching { ContentFocus.req.requestFocus() }.getOrDefault(false)
        if (!toInput) runCatching { sideFocus.requestFocus() }
    }

    // Hero: the focused hit, or the first hit (the best match) when nothing is focused
    val preview = focusItem ?: (rm.firstOrNull() ?: rs.firstOrNull() ?: liveCards.firstOrNull()?.item ?: sportCards.firstOrNull()?.item ?: hist.firstOrNull())
    // Category tiles: the counts are derived from the hits (sport channels are part of the live channels too)
    val countAll = rm0.size + rs0.size + liveAll.size + sportAll.size + people.size
    val tileCounts = listOf(
        Triple(0, AIcon.Grid, countAll),
        Triple(2, AIcon.Layers, rs0.size),
        Triple(3, AIcon.Live, liveAll.size),
        Triple(4, AIcon.Pulse, rlSport.size + sportAll.size),
        Triple(1, AIcon.Categories, rm0.size),
        Triple(5, AIcon.Person, people.size)
    )
    // Suggestions: titles of the hits that match the typed text
    val suggItems = remember(rm0, rs0, rl0, q, searching) {
        if (q.length < 2 || searching) emptyList() else (rm0 + rs0 + rl0).distinctBy { it.title }.take(3)
    }
    val selectedEmpty = when (fl) {
        1 -> rm.isEmpty()
        2 -> rs.isEmpty()
        3 -> liveCards.isEmpty()
        4 -> liveCards.isEmpty() && sportCards.isEmpty()
        5 -> people.isEmpty()
        else -> rm.isEmpty() && rs.isEmpty() && liveCards.isEmpty() && sportCards.isEmpty()
    }

    // T-583: Down on the category tiles. requestFocus returns false (no exception) when its target is not on screen: the list or the row stands
    // further on (another text before), so both go to their start first. The key stays taken: without a target the cursor stays on the tile.
    val hubBtn = remember { FocusRequester() }
    val peopleState = remember { arrayOfNulls<LazyListState>(1) }
    val downJob = remember { arrayOfNulls<Job>(1) }
    val histKey = when { hist.any { it.kind == Kind.MOVIE } -> "hm"; hist.any { it.kind == Kind.SERIES } -> "hs"; hist.isNotEmpty() -> "hl"; else -> "" }
    fun toResults(): Boolean {
        val typed = q.length >= 2
        val target = if (!typed && histKey.isEmpty()) hubBtn else (if (selectedEmpty && q.length >= 2) noHitsBtn else firstRes)
        if (focusOk(target)) return true
        if (downJob[0]?.isActive == true) return true
        val key = if (typed) firstKey else histKey
        val places = if (typed && target === firstRes) SearchRowLogic.places(rowOrder, filledRows, key, if (fl == 4) 1 else 0) else listOf(0)
        val row = if (target !== firstRes) null else if (key == "pe") peopleState[0] else ROW_TITLES[key]?.let { RowStates.get("${NavState.tab}|$it") }
        downJob[0] = scope.launch {
            for (at in places) {
                state.scrollToItem(at)
                repeat(2) { withFrameNanos { } }
                // A row that was never drawn does not scroll: do not wait for it
                if (row != null) withTimeoutOrNull(300) { row.scrollToItem(0) }
                repeat(3) { withFrameNanos { } }
                if (focusOk(target)) return@launch
            }
        }
        return true
    }

    Box(Modifier.fillMaxSize()) {
        // Backdrop of the focused title; the left panel covers its part. Darkened (dim 0.5) so white text stays readable. Plain page on a weak device
        if (!DevicePerf.reduceVisuals) BillboardBackdrop(preview, Modifier.fillMaxSize(), dim = 0.5f)
        // T-394: next to each other; held upright the results stand below the input
        SidePanes(Modifier.fillMaxSize().sidebarPad(), Design.narrow, sk(601), sk(600), start = { pane ->
            // Left panel (sketch: 601 px wide, 37 px side margins, own background, thin line on the right):
            // heading, field, hit count, fixed area (suggestions or last searches), on-screen keyboard
            Column(
                pane.background(if (DevicePerf.reduceVisuals) Bg else Bg.copy(alpha = 0.94f))
                    .drawBehind { drawLine(DS.Hairline, Offset(size.width - 1f, 0f), Offset(size.width - 1f, size.height), 2f) }
                    .padding(start = sk(37), end = sk(37), top = sk(44), bottom = sk(40))
            ) {
                // Typeset: page title 38 sp (was 36 sp)
                Text(Lang.tr("Suche"), color = Color.White, fontSize = skf(38), fontWeight = FontWeight.ExtraBold, raw = true)
                Spacer(Modifier.height(sk(22)))
                val fieldH = touchHeight(sk(79))
                Box(Modifier.fillMaxWidth()) {
                    if (sysKb) {
                        // The device's own keyboard (e.g. Gboard) in a normal text field: OK or a tap opens it
                        Field(
                            SearchState.query, { SearchState.query = it.take(60) }, "Filme, Serien oder Sender suchen…",
                            Modifier.fillMaxWidth(),
                            inner = Modifier.focusRequester(ContentFocus.req).onFocusChanged { fieldFocused = it.isFocused || it.hasFocus },
                            onDone = { SearchState.query.trim().takeIf { it.length >= 2 }?.let { AppSettings.addSearch(ctx, it) } },
                            height = fieldH, trailing = {}, phone = PhoneKeyboardLogic.Mode.SHARED_ON_SCREEN   // T-476: keeps the text clear of the X
                        )
                    } else {
                        // Tappable: OK or a tap opens the device keyboard for typing (the app keyboard below stays available).
                        // Deliberately not wired to fieldFocused: that flag belongs to the BackHandler and tracks the app keyboard only.
                        Field(
                            SearchState.query, { SearchState.query = it.take(60) }, "Filme, Serien oder Sender suchen…",
                            Modifier.fillMaxWidth(),
                            onDone = { SearchState.query.trim().takeIf { it.length >= 2 }?.let { AppSettings.addSearch(ctx, it) } },
                            height = fieldH, trailing = {}, phone = PhoneKeyboardLogic.Mode.SHARED_ON_SCREEN
                        )
                    }
                    // Clear button (X) at the right end of the field. T-476: it keeps its place when the text is gone, dimmed,
                    // so the cursor stays on it (before: it vanished with the text and the cursor jumped to the sidebar).
                    // Without text it is no stop for the cursor unless the cursor is already there.
                    var onClearKey by remember { mutableStateOf(false) }
                    val hasText = SearchState.query.isNotEmpty()
                    InputKey(
                        "", Modifier.align(Alignment.CenterEnd).padding(end = if (touch) 0.dp else sk(14)).width(touchHeight(sk(48)))
                            .alpha(if (hasText || onClearKey) 1f else 0.4f)
                            .focusProperties { canFocus = SearchClearLogic.focusable(hasText, onClearKey) },
                        if (touch) fieldH else sk(48), skf(20),
                        special = true, icon = AIcon.Close, spoken = "Alles löschen", onFocus = { onClearKey = it }
                    ) { SearchState.query = "" }
                }
                Spacer(Modifier.height(sk(12)))
                val kinds = listOf(rm0.size, rs0.size, liveAll.size, sportAll.size).count { it > 0 }
                // T-502: before anything is typed, the line says that the phone can type, until a phone is connected
                val phoneHint = !touch && SearchState.query.isEmpty() && !RemoteHub.phoneNear()
                PortalLine(
                    if (phoneHint) Lang.tr(if (sysKb) "Mit dem Handy tippen: „Handy-Suche“" else "Mit dem Handy tippen: Taste „Handy“")
                    else Lang.tr(if (kinds <= 1) "Treffer: {0}" else "{0} Treffer in {1} Kategorien").replace("{0}", countAll.toString()).replace("{1}", kinds.toString()),
                    portalProgress, portalWait, portalNote,
                )
                // Fixed area: the same height in both states, so the keyboard below never moves
                // T-224i: on touch the area takes the free height (no app keyboard below) and scrolls, so taller rows are never cut
                Column(
                    if (SearchTouchLogic.panelAreaScrolls(touch)) Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                    else Modifier.fillMaxWidth().height(sk(290)).clipToBounds(),
                    verticalArrangement = Arrangement.spacedBy(sk(9))
                ) {
                    if (SearchState.query.isNotBlank()) {
                        // Up to 4 rows: titles of the hits first, then completions of the word being typed
                        val titleRows = suggItems.take(4)
                        val wordRows = sugg.map { WordSuggest.apply(SearchState.query, it) }
                            .filter { w -> titleRows.none { it.title.equals(w.trim(), ignoreCase = true) } }
                            .distinct().take(4 - titleRows.size)
                        if (titleRows.isNotEmpty() || wordRows.isNotEmpty())
                            Text(Lang.tr("Vorschläge"), color = Muted, fontSize = skf(20), fontWeight = FontWeight.Bold, raw = true)
                        titleRows.forEachIndexed { i, item ->
                            SuggestionRow(item.title, suggestLabel(item), q, if (i == 0) Modifier.focusRequester(firstSugg) else Modifier) {
                                SearchState.query = item.title.take(60)
                                runCatching { ContentFocus.req.requestFocus() }
                            }
                        }
                        wordRows.forEachIndexed { i, w ->
                            SuggestionRow(w.trim(), "Alle", q, if (i == 0 && titleRows.isEmpty()) Modifier.focusRequester(firstSugg) else Modifier) {
                                SearchState.query = w.take(60)
                                // #101: the list changes after a pick and the focused row disappears, so focus would fall
                                // to the sidebar. Keep it in the search screen: back to the input (same target as Back).
                                runCatching { ContentFocus.req.requestFocus() }
                            }
                        }
                    } else {
                        // Field empty: last searches as chips, "Clear history" on the right of the heading
                        val allRecent = AppSettings.searchHistory.toList()
                        val recent = allRecent.take(3)
                        var showAllHistory by remember { mutableStateOf(false) }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(Lang.tr("Letzte Suchen"), color = Muted, fontSize = skf(20), fontWeight = FontWeight.Bold, raw = true, modifier = Modifier.weight(1f))
                            if (allRecent.isNotEmpty()) SearchLink("Verlauf löschen") {
                                // T-476: this link and the chips go away with the history; the cursor stays in the search screen
                                AppSettings.clearSearch(ctx); runCatching { ContentFocus.req.requestFocus() }
                            }
                        }
                        if (allRecent.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(sk(10)), verticalAlignment = Alignment.CenterVertically) {
                            recent.forEachIndexed { i, term ->
                                // OK searches again, long OK / menu key removes just this entry
                                MiniChip(term, false, (if (i == 0) Modifier.focusRequester(firstHistory) else Modifier)
                                    .menuKeys(onMenu = { AppSettings.removeSearch(ctx, term) }, onLong = { AppSettings.removeSearch(ctx, term) }), raw = true, icon = AIcon.History,
                                    onLong = { AppSettings.removeSearch(ctx, term) }) {   // T-224i (M18): long press removes one search on touch
                                    // Same as #101 above: the chips disappear after a pick, so keep focus in the search screen
                                    SearchState.query = term
                                    runCatching { ContentFocus.req.requestFocus() }
                                }
                            }
                            if (allRecent.size > 3) MiniChip("Alle anzeigen", false) { showAllHistory = true }
                        }
                        CatalogIndexSearchNote(skf(19), Modifier.padding(top = sk(10)))   // T-488: how far the title index is
                        if (showAllHistory) AppDialog({ showAllHistory = false }) {
                            val first = rememberStartFocus()
                            WindowCard(620.dp, if (touch) Modifier.fillMaxHeight(0.92f) else Modifier.heightIn(max = 640.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    WindowTitle("Letzte Suchanfragen", Modifier.weight(1f))
                                    if (touch) QuickClose { showAllHistory = false }
                                }
                                FlowRow(Modifier.verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    allRecent.forEachIndexed { i, term ->
                                        MiniChip(term, false, if (i == 0) Modifier.focusRequester(first) else Modifier, raw = true, icon = AIcon.History) { SearchState.query = term; showAllHistory = false }
                                    }
                                }
                            }
                        }
                    }
                }
                // Keyboard at the bottom of the panel (maintainer, 23 Nov 2026: no empty space below it)
                if (!SearchTouchLogic.panelAreaScrolls(touch)) Spacer(Modifier.weight(1f))
                if (!sysKb) {
                // Own on-screen keyboard (instead of the TV's keyboard): hits appear while typing
                SketchKeyboard(
                    Modifier.fillMaxWidth(),
                    onKey = { SearchState.query = (SearchState.query + it).take(60) },
                    onSpace = { if (SearchState.query.isNotEmpty() && !SearchState.query.endsWith(" ")) SearchState.query += " " },
                    onDelete = { SearchState.query = SearchState.query.dropLast(1) },
                    onClear = { SearchState.query = "" },
                    onPhone = { RemoteUi.show = true },
                    onVoice = if (canVoice) ({ runCatching { voice.launch(VoiceSearch.intent()) }.onFailure { canVoice = false } }) else null,
                    firstKey = ContentFocus.req,
                    onFocusChange = { fieldFocused = it },
                    onRight = { focusOk(tilesFirst) },
                    // T-079: Up from the number row: first suggestion if any are shown, else the first recent search
                    // T-583: with neither of them the key stays taken: the normal focus search would jump to the category tiles (B-013)
                    onUp = { focusOk(firstSugg) || focusOk(firstHistory); true }
                )
                }
            }
        }, end = { pane ->
            // Right side (sketch: 64 px margins): hero of the focused hit, its buttons, category tiles, result rows
            Column(pane) {
                // Fixed height, so the tiles below do not jump when the focused hit changes
                SearchHeroInfo(preview, Modifier.fillMaxWidth().height(sk(337)).padding(start = sk(64), end = sk(64), top = sk(56)))
                Spacer(Modifier.height(sk(20)))
                // Detail page: a marked title is opened with OK (no own "Watch" button, maintainer decision 22 and 23 Nov 2026)
                KeyGroup { group ->
                    if (preview != null) Row(group.padding(start = sk(64)), horizontalArrangement = Arrangement.spacedBy(sk(14)), verticalAlignment = Alignment.CenterVertically) {
                        val watched = Library.isWatch(preview.id)
                        KeyButton("Details", AIcon.Info, KeyRole.MAIN, Modifier.focusRequester(heroFirst), HERO_KEY, on = false, label = "Details", showText = true) { onOpen(preview) }
                        val listText = if (watched) "Auf der Merkliste" else "Merkliste"
                        KeyButton(listText, if (watched) AIcon.Check else AIcon.Plus, KeyRole.TITLE, Modifier, HERO_KEY, on = watched, label = listText, showText = false) { Library.toggleWatch(ctx, preview.id) }
                    } else Spacer(Modifier.height(dpx(HERO_KEY + HERO_LABEL)))
                }
                // Category tiles: the selected one filters the rows below; tiles with 0 hits are dimmed but still focusable
                Row(
                    (if (Design.narrow) Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()) else Modifier.fillMaxWidth()).padding(start = sk(64), end = sk(64), top = sk(if (touch) 36 else 4)).onPreviewKeyEvent { e ->
                        if (e.type != KeyEventType.KeyDown) false
                        else when (e.key) {
                            Key.DirectionUp -> runCatching { heroFirst.requestFocus() }.isSuccess
                            Key.DirectionDown -> toResults()
                            else -> false
                        }
                    },
                    horizontalArrangement = Arrangement.spacedBy(sk(15))
                ) {
                    tileCounts.forEachIndexed { i, (filter, icon, count) ->
                        CategoryTile(
                            icon, count, SEARCH_FILTERS[filter], fl == filter,
                            (if (Design.narrow) Modifier.width(sk(230)) else Modifier.weight(1f)).then(if (i == 0) Modifier.focusRequester(tilesFirst) else Modifier)
                        ) { SearchState.filter = filter }
                    }
                }
                // Result rows (scroll below the tiles)
                Box(Modifier.weight(1f).fillMaxWidth().onFocusChanged { inHits[0] = it.hasFocus }) {
                CompositionLocalProvider(LocalSearchFocus provides { focusItem = it }) {
                    LazyColumn(Modifier.returnLevel().fillMaxWidth(), state = state, contentPadding = PaddingValues(bottom = sk(48))) {   // T-228: levels for Right from the sidebar
                if (fl == 4) item(key = "hubbtn") {
                    Row(Modifier.padding(start = sk(64), end = sk(64), top = sk(24))) {
                        PillButton("Sports Hub öffnen", Modifier.focusRequester(hubBtn), icon = AIcon.Pulse) { onTab(MenuLogic.SPORT) }
                    }
                }
                if (q.length < 2) {
                    val hm = hist.filter { it.kind == Kind.MOVIE }
                    val hs = hist.filter { it.kind == Kind.SERIES }
                    val hl = hist.filter { it.kind == Kind.LIVE }
                    if (hm.isNotEmpty()) item(key = "hm") {
                        SearchRow("Zuletzt geschaut · Filme", hm.take(30), onOpen, if (histKey == "hm") firstRes else null) {
                            onBrowse(BrowseReq("Zuletzt geschaut · Filme", hm, S_SORT_PLAYLIST))
                        }
                    }
                    if (hs.isNotEmpty()) item(key = "hs") {
                        SearchRow("Zuletzt geschaut · Serien", hs.take(30), onOpen, if (histKey == "hs") firstRes else null) {
                            onBrowse(BrowseReq("Zuletzt geschaut · Serien", hs, S_SORT_PLAYLIST))
                        }
                    }
                    if (hl.isNotEmpty()) item(key = "hl") {
                        SearchRow("Zuletzt geschaut · Live TV", hl.take(30), onOpen, if (histKey == "hl") firstRes else null) {
                            onBrowse(BrowseReq("Zuletzt geschaut · Live TV", hl, S_SORT_PLAYLIST))
                        }
                    }
                } else {
                    val openS: (Item) -> Unit = { i -> AppSettings.addSearch(ctx, q); onOpen(i) }
                    if (searching) item {
                        LoadingLine("Suche …", Modifier.padding(horizontal = sk(64), vertical = sk(32)))
                    } else if (selectedEmpty) {
                        if (fl == 0) item {
                            NoHits(
                                AIcon.Search, Lang.tr("Keine Treffer zu „{0}“").replace("{0}", q),
                                listOf(Lang.tr("Prüfe die Schreibweise oder suche nach einem Teil des Titels. Kleine Tippfehler findet die Suche trotzdem.")),
                                "Neue Suche", noHitsBtn
                            ) { SearchState.query = ""; runCatching { ContentFocus.req.requestFocus() } }
                        } else item(key = "nohits") {
                            // Selected category has no hits: say so, name the categories that do have hits, offer all hits
                            val others = listOf("Filme" to rm0.size, "Serien" to rs0.size, "Live TV" to liveAll.size, "Sport" to sportAll.size, "Personen" to people.size)
                                .filter { it.second > 0 }.joinToString(", ") { Lang.tr(it.first) }
                            NoHits(
                                tileCounts.firstOrNull { it.first == fl }?.second ?: AIcon.Info,
                                Lang.tr("Keine {0} zu „{1}“").replace("{0}", Lang.tr(SEARCH_FILTERS[fl])).replace("{1}", q),
                                listOfNotNull(
                                    if (others.isNotEmpty()) Lang.tr("Treffer gibt es in {0}.").replace("{0}", others) else null,
                                    if (fl == 5 && !MetaRepo.enabled()) Lang.tr("Personen-Suche braucht einen TMDB-Schlüssel.") else null
                                ), "Alle Treffer zeigen", noHitsBtn
                            ) { SearchState.filter = 0 }
                        }
                    }
                    rowOrder.forEach { key ->
                        when (key) {
                            "rm" -> if (rm.isNotEmpty()) item(key = "rm") {
                                SearchRow("Filme", rm, openS, if (firstKey == "rm") firstRes else null) {
                                    AppSettings.addSearch(ctx, q); onBrowse(BrowseReq("Suche „$q“ · Filme", rm, S_SORT_AZ))
                                }
                            }
                            "rs" -> if (rs.isNotEmpty()) item(key = "rs") {
                                SearchRow("Serien", rs, openS, if (firstKey == "rs") firstRes else null) {
                                    AppSettings.addSearch(ctx, q); onBrowse(BrowseReq("Suche „$q“ · Serien", rs, S_SORT_AZ))
                                }
                            }
                            "rl" -> if (liveCards.isNotEmpty()) item(key = "rl") {
                                HitRow("Live TV", liveCards, false, openS, if (firstKey == "rl") firstRes else null) {
                                    AppSettings.addSearch(ctx, q); onBrowse(BrowseReq("Suche „$q“ · Live TV", liveCards.map { it.item }, S_SORT_AZ))
                                }
                            }
                            "pe" -> if (pe.isNotEmpty()) item(key = "pe") { PeopleRow(pe, if (firstKey == "pe") firstRes else null, { peopleState[0] = it }, onPerson) }
                            "sp" -> if (sportCards.isNotEmpty()) item(key = "sp") {
                                HitRow("Sport", sportCards, true, openS, if (firstKey == "sp") firstRes else null) {
                                    AppSettings.addSearch(ctx, q); onBrowse(BrowseReq("Suche „$q“ · Sport", sportCards.map { it.item }, S_SORT_AZ))
                                }
                            }
                        }
                    }
                }
                    }
                }
                }
            }
        })
        Sidebar(
            tab,
            { id -> if (id == tab) scope.launch { state.scrollToItem(0) }; onTab(id) },
            Modifier.align(SidebarPrefs.align()), sideFocus
        ) { inSidebar = it }
    }
}

/**
 * Sizes of the maintainer's search sketch (1920 x 1080 px) in sketch pixels. The app's design scale ([dpx], [spx]) is based on
 * a 1658 px wide design, so sketch pixels are converted with 1658 / 1920: the screen then has the proportions of the sketch
 * on every TV width.
 */
private const val SKETCH = 1658f / 1920f
private fun sk(px: Number): Dp = dpx(px.toFloat() * SKETCH)
private fun skf(px: Number): androidx.compose.ui.unit.TextUnit = spx(px.toFloat() * SKETCH)

/** Category label of a suggested title (sketch: "Serie", "Live TV", "Sport", "Film"). */
private fun suggestLabel(i: Item): String = when (i.kind) {
    Kind.MOVIE -> "Film"
    Kind.SERIES -> "TV-Serie"   // T-483: own key; "Serie" is the winning or losing streak of the sports tables
    Kind.LIVE -> if (SearchSport.isSport(i)) "Sport" else "Live TV"
}

/** True when the cursor is on the element: "not on screen" is false, not an exception. */
private fun focusOk(r: FocusRequester): Boolean = runCatching { r.requestFocus() }.getOrDefault(false)

/** T-583: titles of the rows by their list key; the position of a row is kept under its title ([RowStates]). */
private val ROW_TITLES = mapOf(
    "hm" to "Zuletzt geschaut · Filme", "hs" to "Zuletzt geschaut · Serien", "hl" to "Zuletzt geschaut · Live TV",
    "rm" to "Filme", "rs" to "Serien", "rl" to "Live TV", "sp" to "Sport"
)

/** Height of the two buttons below the title, and the line under them for the name of the icon key (design pixels). */
private const val HERO_KEY = 52
private const val HERO_LABEL = 30

/** Nothing found: what was searched, what to try, and one button that goes on. All texts are given in the user's language, [action] is a German key. */
@Composable
private fun NoHits(icon: AIcon, title: String, lines: List<String>, action: String, req: FocusRequester, onAction: () -> Unit) {
    Row(
        Modifier.padding(start = sk(64), end = sk(64), top = sk(32)).fillMaxWidth().clip(RoundedCornerShape(DS.RadiusKey)).background(Surf)
            .padding(horizontal = sk(30), vertical = sk(26)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(icon, Accent2, size = sk(40))
        Spacer(Modifier.width(sk(26)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(sk(6))) {
            Text(title, color = Tok.TextHi, fontSize = skf(24), fontWeight = FontWeight.Bold, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, raw = true)
            lines.forEach { Text(it, color = Tok.TextMid, fontSize = skf(20), lineHeight = skf(27), raw = true) }
        }
        Spacer(Modifier.width(sk(26)))
        PillButton(action, Modifier.focusRequester(req), light = true) { onAction() }
    }
}

/**
 * Category tile (sketch: 91 px high): icon, big hit count, name below. A solid key; the chosen one has an accent line and accent text. A tile
 * with 0 hits is muted but stays focusable.
 */
@Composable
private fun CategoryTile(icon: AIcon, count: Int, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusKey)
    val ink = if (f) Color.White else if (selected) Accent2 else if (count == 0) Tok.TextLow else Tok.TextHi
    // T-396: icon and number share the first line, so the name has the whole width (long words in some languages)
    FocusInkScope(f) {
        Column(
            modifier.height(sk(91)).keyClip(shape) { f }.background(focusFill(f, Surf2)).focusOutline(f, shape).keyEdge()
                .border(if (selected && !f) DS.Border else DS.Line, if (f) Accent2 else if (selected) AccentMark else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused }
                .semantics { this.selected = selected }
                .clickable(role = Role.Tab, onClick = onClick)
                .padding(horizontal = sk(14)),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sk(10))) {
                AppIcon(icon, ink, size = sk(26))
                Text(count.toString(), color = ink, fontSize = skf(30), lineHeight = skf(34), fontWeight = FontWeight.Bold, maxLines = 1, style = TNUM, raw = true)
            }
            Text(label, color = if (f || selected) ink else Tok.TextMid, fontSize = skf(18), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
    }
}

/** Suggestion row (sketch: 53 px high): the typed part in bold, the rest normal, the category on the right. */
@Composable
private fun SuggestionRow(text: String, label: String, typed: String, modifier: Modifier = Modifier, onPick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val starts = typed.isNotEmpty() && text.startsWith(typed, ignoreCase = true)
    FocusInkScope(f) {
        Row(
            modifier.fillMaxWidth().height(touchHeight(sk(53))).clip(RoundedCornerShape(DS.RadiusKey)).background(keySurface(f)).focusOutline(f, RoundedCornerShape(DS.RadiusKey))
                .onFocusChanged { f = it.isFocused }
                .clickable(onClick = onPick)
                .padding(horizontal = sk(16)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(Modifier.weight(1f)) {
                if (starts) Text(text.take(typed.length), color = Tok.TextHi, fontSize = skf(20), fontWeight = FontWeight.Bold, maxLines = 1, raw = true)
                Text(if (starts) text.drop(typed.length) else text, color = Tok.TextHi, fontSize = skf(20), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, raw = true)
            }
            Spacer(Modifier.width(sk(10)))
            Text(label, color = if (f) Color.White else Tok.TextMid, fontSize = skf(18), fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

/** Small text button (sketch: "Clear history" next to "Last searches"): no surface at rest. */
@Composable
private fun SearchLink(label: String, modifier: Modifier = Modifier, trailing: AIcon? = null, showAll: Boolean = false, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val ink = if (f) Color.White else if (showAll) Tok.TextMid else Accent2
    val shape = RoundedCornerShape(DS.RadiusKey)
    FocusInkScope(f) {
        Row(
            modifier.then(if (showAll && !isTouch()) Modifier.solidKey(shape, f) else Modifier.clip(shape).background(focusFill(f, Color.Transparent)).focusOutline(f, shape))   // T-396: "Show all" looks like on the start page
                .onFocusChanged { f = it.isFocused }
                .clickable(onClick = onClick)
                .touchTarget()   // T-224i (M19)
                .then(if (showAll && isTouch()) Modifier.wrapContentSize().solidKey(shape, f) else Modifier)   // the key is as low as on TV, the touch target around it is not
                .padding(horizontal = sk(if (showAll) 16 else 12), vertical = sk(5)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sk(6))
        ) {
            Text(label, color = ink, fontSize = skf(if (showAll) 17 else 19), fontWeight = if (showAll) FontWeight.Normal else FontWeight.SemiBold, maxLines = 1)
            if (trailing != null) AppIcon(trailing, ink, size = sk(18))
        }
    }
}

/** Row heading (sketch): title and count badge on the left, "Show all ›" on the right (focus target above the cards). */
@Composable
private fun SearchRowHeader(title: String, count: Int, headerReq: FocusRequester, firstCard: FocusRequester, rowState: androidx.compose.foundation.lazy.LazyListState, onAll: () -> Unit) {
    val sc = rememberCoroutineScope()
    val downJob = remember { arrayOfNulls<Job>(1) }
    val key = NavState.tab.toString() + "|" + title
    LaunchedEffect(Unit) {
        if (PillMemory.key == key) {
            delay(250)
            runCatching { headerReq.requestFocus() }
            PillMemory.key = null
        }
    }
    Row(Modifier.fillMaxWidth().padding(start = sk(64), end = sk(64), top = sk(32)), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, fontSize = skf(26), fontWeight = FontWeight.Bold, maxLines = 1)
        Spacer(Modifier.width(sk(12)))
        Text(count.toString(), color = Tok.TextLow, fontSize = skf(22), fontWeight = FontWeight.SemiBold, style = TNUM, raw = true)
        Spacer(Modifier.weight(1f))
        SearchLink("Alle anzeigen", Modifier.focusRequester(headerReq).onPreviewKeyEvent { ev ->
            if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown) {
                // First card not in view (row shifted sideways) or not yet composed: first to the start, then highlight.
                // T-583: requestFocus says so with false, not with an exception; one try at a time while the key is held
                if (!focusOk(firstCard) && downJob[0]?.isActive != true) downJob[0] = sc.launch {
                    rowState.scrollToItem(0)
                    repeat(3) { withFrameNanos { } }
                    focusOk(firstCard)
                }
                true
            } else false
        }, trailing = AIcon.Right, showAll = true) { PillMemory.key = key; onAll() }
    }
}

/** T-583: the card of a result row that has the cursor, and the keys the row was last drawn with. Main thread only, no Compose state. */
private class RowHold { var held: SearchRowLogic.Held? = null; var keys: List<String>? = null }

/** T-583: the cards of a result row. With the cursor in the row its card stays where it is when hits are added; otherwise the row keeps its place, as without keys. */
@Composable
private fun <T> rowCards(list: List<T>, hold: RowHold, rowState: LazyListState, idOf: (T) -> String): SearchRowLogic.Cards<T> {
    val cards = remember(list) { SearchRowLogic.cards(list, hold.held, idOf).also { hold.held = it.held } }
    SideEffect {
        if (cards.keys != hold.keys) {
            hold.keys = cards.keys
            if (hold.held == null && !rowState.isScrollInProgress) rowState.requestScrollToItem(rowState.firstVisibleItemIndex, rowState.firstVisibleItemScrollOffset)
        }
    }
    return cards
}

/** Row of movies or series (sketch: posters 168 px wide, 22 px apart). */
@Composable
private fun SearchRow(
    title: String, list: List<Item>, onOpen: (Item) -> Unit,
    firstReq: FocusRequester? = null, onAll: () -> Unit
) {
    val rowState = RowStates.get("${NavState.tab}|$title")
    val hold = remember { RowHold() }
    val cards = rowCards(list, hold, rowState) { it.id }
    val headerReq = remember { FocusRequester() }
    val firstCard = firstReq ?: remember { FocusRequester() }
    val report = LocalSearchFocus.current
    // A focused card brings its whole row into view, heading included: before, the list scrolled just enough for the card
    // and the heading with "Show all" slid under the category tiles
    val bring = remember { BringIntoViewRequester() }
    val rowScope = rememberCoroutineScope()
    val showRow: () -> Unit = { rowScope.launch { runCatching { bring.bringIntoView() } } }
    Column(Modifier.bringIntoViewRequester(bring)) {
        SearchRowHeader(title, list.size, headerReq, firstCard, rowState, onAll)
        Box(
            Modifier.onFocusChanged { if (!it.hasFocus) hold.held = null }.onPreviewKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionUp && e.nativeKeyEvent.repeatCount == 0) {
                    runCatching { headerReq.requestFocus() }.isSuccess
                } else false
            }
        ) {
            LazyRow(
                Modifier.returnLevel(),   // T-228
                state = rowState,
                contentPadding = PaddingValues(horizontal = sk(64), vertical = sk(16)),
                horizontalArrangement = Arrangement.spacedBy(sk(22))
            ) {
                itemsIndexed(cards.items, key = { i, _ -> cards.keys[i] }) { i, x ->
                    val fr = (if (i == 0) Modifier.focusRequester(firstCard) else Modifier).onFocusChanged { if (it.hasFocus) { hold.held = SearchRowLogic.Held(cards.keys[i], x.id, i); report(x); showRow() } }
                    if (x.kind == Kind.LIVE) LiveCard(x, { onOpen(x) }, Modifier.width(sk(300)).then(fr))
                    else PosterCard(x, { onOpen(x) }, Modifier.width(sk(168)).restoreFocus(x.id).then(fr), kindBadge = false)
                }
            }
        }
    }
}

/** Row of live channels or sport shows (T-051b): a live card shows the running show and its progress, a sport card the event, time and channel. */
@Composable
private fun HitRow(
    title: String, list: List<HitCard>, sport: Boolean, onOpen: (Item) -> Unit,
    firstReq: FocusRequester? = null, onAll: () -> Unit
) {
    val rowState = RowStates.get("${NavState.tab}|$title")
    // A channel can have several shows in the sport row
    val idOf: (HitCard) -> String = { if (sport) it.item.id + "|" + it.program?.start else it.item.id }
    val hold = remember { RowHold() }
    val cards = rowCards(list, hold, rowState, idOf)
    val headerReq = remember { FocusRequester() }
    val firstCard = firstReq ?: remember { FocusRequester() }
    val report = LocalSearchFocus.current
    // A focused card brings its whole row into view, heading included: before, the list scrolled just enough for the card
    // and the heading with "Show all" slid under the category tiles
    val bring = remember { BringIntoViewRequester() }
    val rowScope = rememberCoroutineScope()
    val showRow: () -> Unit = { rowScope.launch { runCatching { bring.bringIntoView() } } }
    Column(Modifier.bringIntoViewRequester(bring)) {
        SearchRowHeader(title, list.size, headerReq, firstCard, rowState, onAll)
        Box(
            Modifier.onFocusChanged { if (!it.hasFocus) hold.held = null }.onPreviewKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionUp && e.nativeKeyEvent.repeatCount == 0) {
                    runCatching { headerReq.requestFocus() }.isSuccess
                } else false
            }
        ) {
            LazyRow(
                Modifier.returnLevel(),   // T-228
                state = rowState,
                contentPadding = PaddingValues(horizontal = sk(64), vertical = sk(16)),
                horizontalArrangement = Arrangement.spacedBy(sk(22))
            ) {
                itemsIndexed(cards.items, key = { i, _ -> cards.keys[i] }) { i, c ->
                    val fr = (if (i == 0) Modifier.focusRequester(firstCard) else Modifier).onFocusChanged { if (it.hasFocus) { hold.held = SearchRowLogic.Held(cards.keys[i], idOf(c), i); report(c.item); showRow() } }
                    val w = Modifier.width(sk(300)).then(fr)
                    if (sport) SportCard(c, { onOpen(c.item) }, w)
                    else LiveCard(c.item, { onOpen(c.item) }, w, nowTitle = c.program?.title, progress = c.program?.let { progressOf(it) })
                }
            }
        }
    }
}

/** Sport card (T-051b): league (the channel group) and event on top, the event title, time and channel below. */
@Composable
private fun SportCard(c: HitCard, onClick: () -> Unit, modifier: Modifier) {
    var f by remember { mutableStateOf(false) }
    val s by animateFloatAsState(if (f) focusScale(1.04f) else 1f, focusTween(), label = "sportcard")
    val fb = animateColorAsState(if (f) Color.White else Color.Transparent, focusTween(), label = "sportFb")
    val shape = RoundedCornerShape(DS.RadiusCard)
    val p = c.program
    Column(
        modifier.focusZoom { s }.clip(shape).background(Surf)
            .drawnBorder(DS.PictureFocusBorder, DS.RadiusCard) { fb.value }
            .onFocusChanged { f = it.isFocused }
            .clickable(onClick = onClick)
    ) {
        Box(
            Modifier.fillMaxWidth().height(110.dp)
                .background(lerp(Surf2, colorFor(c.item), 0.45f))
                .padding(12.dp)
        ) {
            Text(raw = true, text = c.item.group.ifBlank { c.item.title }, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.TopStart))
        }
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(raw = true, text = p?.title ?: c.item.shownTitle, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Text(raw = true, text = (if (p != null) hhmm(p.start) + " – " + hhmm(p.end) + "  ·  " else "") + c.item.shownTitle, color = Muted, fontSize = 15.sp,
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
    }
}

private val SEARCH_FILTERS = listOf("Alle", "Filme", "Serien", "Live TV", "Sport", "Personen")

/** Heuristic for the sports hub filter: channel name or category looks like sports. */
internal object SearchSport {
    private val WORDS = listOf("sport", "dazn", "espn", "eurosport", "bein", "arena", "sky sport", "nba", "nfl", "nhl", "ufc", "f1", "fußball", "fussball", "football", "soccer", "tennis", "golf")
    fun isSport(i: Item): Boolean {
        val t = (i.title + " " + i.group).lowercase()
        return WORDS.any { it in t }
    }
}

private val KB_DIGITS = "1234567890"
private val KB_LETTERS = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
private val KB_SYMBOLS = listOf("-/:;()&@\"", ".,?!'+=_%", "#*<>[]{}~")
// Special letters for other languages (German, French, Spanish, Turkish, Nordic, Slavic ...)
private val KB_SPECIAL = listOf("äöüßéèêàâç", "ñışğčćšžđå", "øæœíóúáãõ")

/** T-176 (#243): letter rows of a layer (see [KeyboardLayersLogic]). */
private fun kbRows(layer: String): List<String> = when (layer) {
    KeyboardLayersLogic.ARABIC -> KeyboardLayersLogic.ARABIC_ROWS
    KeyboardLayersLogic.SPECIAL -> KB_SPECIAL
    else -> KB_LETTERS
}

/**
 * QWERTY on-screen keyboard: a number row on top (no extra layer needed), three key rows, then layer switch (symbols / special letters),
 * backspace, wide space bar and clear.
 */
@Composable
internal fun SearchKeyboard(
    modifier: Modifier, onKey: (String) -> Unit, onSpace: () -> Unit, onDelete: () -> Unit, onClear: () -> Unit,
    onPhone: (() -> Unit)?, onVoice: (() -> Unit)?,
    firstKey: FocusRequester, onFocusChange: (Boolean) -> Unit, onRight: () -> Boolean
) {
    var symbols by remember { mutableStateOf(false) }
    // T-176 (#243): letter layer; Arabic first when the app language is Arabic, otherwise as before (letters, special letters)
    var layer by remember { mutableStateOf(KeyboardLayersLogic.initial(Lang.code())) }
    val rows = if (symbols) KB_SYMBOLS else kbRows(layer)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Number row (always visible)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            KB_DIGITS.forEachIndexed { c, k ->
                KbKey(k.toString(), Modifier.weight(1f).then(if (c == 0) Modifier.focusRequester(firstKey) else Modifier), onFocusChange, if (c == KB_DIGITS.lastIndex) onRight else null) { onKey(k.toString()) }
            }
        }
        rows.forEachIndexed { r, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                // Row 2 is indented half a key like on a real keyboard
                if (r == 1 && !symbols) Spacer(Modifier.weight(0.5f))
                if (r == 2) KbKey(if (symbols) "ABC" else "#+=", Modifier.weight(1.5f), onFocusChange, null) { symbols = !symbols }
                row.forEachIndexed { c, k ->
                    KbKey(k.toString(), Modifier.weight(1f), onFocusChange, if (r < 2 && c == row.lastIndex) onRight else null) { onKey(k.toString()) }
                }
                if (r == 1 && !symbols) Spacer(Modifier.weight(0.5f))
                if (r == 2) KbKey("", Modifier.weight(1.5f), onFocusChange, onRight, icon = AIcon.Backspace, spoken = "Letztes Zeichen löschen") { onDelete() }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            KbKey(SPACE, Modifier.weight(if (onPhone == null) (if (onVoice != null) 3.9f else 4.5f) else if (onVoice != null) 2f else 2.6f), onFocusChange, null) { onSpace() }
            if (onPhone != null) KbKey("Handy", Modifier.weight(1.9f), onFocusChange, null, icon = AIcon.Phone) { onPhone() }
            if (onVoice != null) KbKey("", Modifier.weight(0.9f), onFocusChange, null, icon = AIcon.Mic, spoken = "Sprachsuche") { onVoice() }
            KbKey(KeyboardLayersLogic.keyLabel(KeyboardLayersLogic.next(Lang.code(), layer)), Modifier.weight(1.5f), onFocusChange, null) { layer = KeyboardLayersLogic.next(Lang.code(), layer); symbols = false }
            KbKey("Alles", Modifier.weight(1.8f), onFocusChange, onRight) { onClear() }
        }
    }
}

/** Key of [SearchKeyboard]. More than one letter or an icon = a special key, except the space bar. */
@Composable
private fun KbKey(label: String, modifier: Modifier, onFocusChange: (Boolean) -> Unit, onRight: (() -> Boolean)?, icon: AIcon? = null, spoken: String? = null, onClick: () -> Unit) =
    InputKey(
        label, modifier.toTheRight(onRight), 48.dp, if (label.length > 1) 16.sp else 20.sp,
        special = icon != null || (label.length > 1 && label != SPACE), icon = icon, spoken = spoken, onFocus = onFocusChange, onClick = onClick
    )

/** The last key of a row can send Right to the element next to the keyboard. */
private fun Modifier.toTheRight(onRight: (() -> Boolean)?): Modifier =
    if (onRight == null) this else onPreviewKeyEvent { e -> e.type == KeyEventType.KeyDown && e.key == Key.DirectionRight && onRight() }

private const val SPACE = "Leer"

/**
 * On-screen keyboard (sketch: keys 57 px high, 9 px apart, 5 rows): numbers, three letter rows with backspace at the end of
 * the second one and "-" at the end of the third one, then special letters, space, phone input and "Clear all".
 * The voice key appears only on devices with speech input (it is not in the sketch). Used by the search screen only;
 * the TV guide and channel searches keep [SearchKeyboard].
 */
@Composable
private fun SketchKeyboard(
    modifier: Modifier, onKey: (String) -> Unit, onSpace: () -> Unit, onDelete: () -> Unit, onClear: () -> Unit,
    onPhone: (() -> Unit)?, onVoice: (() -> Unit)?,
    firstKey: FocusRequester, onFocusChange: (Boolean) -> Unit, onRight: () -> Boolean,
    onUp: () -> Boolean = { false }
) {
    var symbols by remember { mutableStateOf(false) }
    var layer by remember { mutableStateOf(KeyboardLayersLogic.initial(Lang.code())) }   // T-176 (#243)
    // QWERTY in every language except an Arabic app language (maintainer, 23 Nov 2026), not the German QWERTZ of the sketch
    val rows = if (symbols) KB_SYMBOLS else kbRows(layer)
    val gap = sk(9)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(sk(10))) {
        // Number row (always visible)
        // Up from the number row goes to the first recent search (the keyboard sits left, the recent searches right)
        Row(horizontalArrangement = Arrangement.spacedBy(gap), modifier = Modifier.fillMaxWidth().onPreviewKeyEvent { e ->
            e.type == KeyEventType.KeyDown && e.key == Key.DirectionUp && onUp()
        }) {
            KB_DIGITS.forEachIndexed { c, k ->
                SketchKey(k.toString(), Modifier.weight(1f).then(if (c == 0) Modifier.focusRequester(firstKey) else Modifier), onFocusChange, if (c == KB_DIGITS.lastIndex) onRight else null) { onKey(k.toString()) }
            }
        }
        rows.forEachIndexed { r, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap), modifier = Modifier.fillMaxWidth()) {
                if (r == 2) SketchKey(if (symbols) "ABC" else "#+=", Modifier.weight(1.5f), onFocusChange, null) { symbols = !symbols }
                row.forEachIndexed { c, k ->
                    val last = c == row.lastIndex && r == 0
                    SketchKey(k.toString(), Modifier.weight(1f), onFocusChange, if (last) onRight else null) { onKey(k.toString()) }
                }
                if (r == 1) SketchKey("", Modifier.weight(1f), onFocusChange, onRight, icon = AIcon.Backspace, spoken = "Letztes Zeichen löschen") { onDelete() }
                if (r == 2) SketchKey("-", Modifier.weight(1f), onFocusChange, onRight) { onKey("-") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(gap), modifier = Modifier.fillMaxWidth()) {
            SketchKey(KeyboardLayersLogic.keyLabel(KeyboardLayersLogic.next(Lang.code(), layer)), Modifier.weight(103f), onFocusChange, null) { layer = KeyboardLayersLogic.next(Lang.code(), layer); symbols = false }
            SketchKey(SPACE, Modifier.weight(147f), onFocusChange, null) { onSpace() }
            if (onPhone != null) SketchKey("Handy", Modifier.weight(102f), onFocusChange, null) { onPhone() }
            if (onVoice != null) SketchKey("", Modifier.weight(55f), onFocusChange, null, icon = AIcon.Mic, spoken = "Sprachsuche") { onVoice() }
            SketchKey("Alles löschen", Modifier.weight(148f), onFocusChange, onRight) { onClear() }
        }
    }
}

@Composable
private fun SketchKey(label: String, modifier: Modifier, onFocusChange: (Boolean) -> Unit, onRight: (() -> Boolean)?, icon: AIcon? = null, spoken: String? = null, onClick: () -> Unit) =
    InputKey(
        label, modifier.toTheRight(onRight), sk(57), if (label.length > 1) skf(20) else skf(25),
        special = icon != null || (label.length > 1 && label != SPACE), icon = icon, spoken = spoken, onFocus = onFocusChange, onClick = onClick
    )

private val LocalSearchFocus = compositionLocalOf<(Item) -> Unit> { {} }

/** Cinema-style info of the highlighted title on top of the scene image: kind, big title, year | genre | length | rating, description. */
@Composable
private fun SearchHeroInfo(item: Item?, modifier: Modifier) {
    Box(modifier) {
        if (item == null) {
            Text("Suche nach einem Titel: hier erscheinen Beschreibung, Bewertung und Format des markierten Treffers.", color = Muted, fontSize = 16.sp,
                modifier = Modifier.align(Alignment.CenterStart).widthIn(max = 560.dp))
            return@Box
        }
        val m = rememberFullMeta(item, rememberMeta(item))
        // Live channels: what is on right now
        val step by rememberGuideStep()   // T-733
        val stepSeen = remember(item.id) { intArrayOf(step) }
        val epg by produceState(emptyList<EpgEntry>(), item.id, step) {
            if (stepSeen[0] == step) value = emptyList() else stepSeen[0] = step
            if (item.kind != Kind.LIVE) return@produceState
            delay(200)
            value = kotlinx.coroutines.withContext(Dispatchers.Default) { Epg.now(item) }
        }
        val nowE = Epg.current(epg)
        Column(verticalArrangement = Arrangement.spacedBy(sk(14))) {
            // Light label with the kind (no "Best match" label, maintainer decision 22 and 23 Nov 2026); the picture quality next to it
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sk(12))) {
                KeySign(kindLabel(item.kind))
                qualityOf(item)?.let { Text(it.uppercase(), color = Tok.TextMid, fontSize = skf(20), maxLines = 1, raw = true) }
            }
            Text(
                raw = true, text = item.shownTitle, color = Tok.TextHi,
                fontSize = skf(if (item.title.length <= 28) 72 else if (item.title.length <= 40) 60 else 50), lineHeight = skf(80),
                fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            if (item.kind != Kind.LIVE) HeroMetaLine(item, m, dots = false)
            val body = when {
                item.kind == Kind.LIVE && nowE != null -> hhmm(nowE.start) + " – " + hhmm(nowE.end) + "  ·  " + nowE.title
                item.kind == Kind.LIVE -> item.group
                else -> m?.overview.orEmpty()
            }
            if (body.isNotBlank()) Text(raw = true, text = TitleText.short(body, 220), color = Tok.TextMid, fontSize = skf(22), lineHeight = skf(33),
                maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = sk(780)))
        }
    }
}

/** Compact chip for the quick filters, suggestions and last searches above the keyboard (no check mark). */
@Composable
private fun MiniChip(label: String, selected: Boolean, modifier: Modifier = Modifier, raw: Boolean = false, icon: AIcon? = null, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusKey)
    val ink = if (f) Color.White else if (selected) Accent2 else Tok.TextHi
    FocusInkScope(f) {
        Row(
            modifier.height(touchHeight(sk(48))).clip(shape)
                .background(focusFill(f, Surf2)).focusOutline(f, shape).keyEdge()
                .border(DS.Line, if (f) Accent2 else if (selected) AccentMark else Color.Transparent, shape)
                .onFocusChanged { f = it.isFocused }
                .tapOrHold(onLong, onClick)
                .padding(horizontal = sk(16)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sk(8))
        ) {
            if (icon != null) AppIcon(icon, if (f) Color.White else Tok.TextMid, size = sk(18))
            Text(label, color = ink, fontSize = skf(19), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, raw = raw, modifier = Modifier.widthIn(max = sk(360)))
        }
    }
}

/** Row of people found by the search (T-053c): round photo and name; a tap opens the person page. */
@Composable
private fun PeopleRow(list: List<PersonRef>, first: FocusRequester?, onState: (LazyListState) -> Unit, onPerson: (PersonRef) -> Unit) {
    val rowState = rememberLazyListState()
    SideEffect { onState(rowState) }
    Column(Modifier.padding(top = sk(32))) {
        Text(Lang.tr("Personen"), color = Color.White, fontSize = skf(26), fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = sk(64)))
        LazyRow(
            Modifier.returnLevel(),   // T-228
            state = rowState,
            contentPadding = PaddingValues(horizontal = sk(64), vertical = sk(16)),
            horizontalArrangement = Arrangement.spacedBy(sk(22))
        ) {
            itemsIndexed(list.take(40)) { i, p -> PersonCard(p, 130.dp, if (i == 0 && first != null) Modifier.focusRequester(first) else Modifier) { onPerson(p) } }
        }
    }
}

@Composable
private fun PersonCard(p: PersonRef, w: Dp, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    val s by animateFloatAsState(if (f) focusScale(1.06f) else 1f, label = "personcard")
    Column(
        // T-226 (audit A1): the focus search must see the real size, as in CastUi.PersonCard (T-225): zoomed with graphicsLayer
        // first, a neighbour with a two-line name counted as "below" and Down jumped sideways in the people row. T-229: focusZoom
        // (drawn zoom, real layout size)
        modifier.width(w).focusZoom { s }
            .onFocusChanged { f = it.isFocused }
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier.size(w).clip(CircleShape).background(Surf2).then(if (f) Modifier.border(DS.PictureFocusBorder, Color.White, CircleShape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            if (p.photo != null) AsyncImage(p.photo, p.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Text(raw = true, text = p.name.take(1), color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
        }
        Text(raw = true, text = p.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

/**
 * T-363/T-365: the hit count line with the portal note, and the thin bar under it. Its own composable, so the clock for
 * the time left and the countdown ([progress] running, or [wait]: until when and how long) ticks here once a second
 * instead of recomposing the whole search screen. [note]: the note after the look-up (no clock).
 */
@Composable
private fun PortalLine(count: String, progress: StalkerFind.Progress?, wait: Pair<Long, Long>?, note: String?) {
    val now by produceState(System.currentTimeMillis(), progress != null, wait) {
        while (progress != null || wait != null) { value = System.currentTimeMillis(); delay(1000) }
    }
    val waitLeft = wait?.let { (until, total) -> (until - now).coerceAtLeast(0) to total }
    val text = progress?.let { pr ->
        val eta = StalkerFindLogic.etaMs(pr.done, pr.all, now - pr.started)
        Lang.tr(if (eta == null) StalkerFindLogic.PROGRESS_NOTE else StalkerFindLogic.PROGRESS_ETA_NOTE)
            .replace("{0}", pr.done.toString()).replace("{1}", pr.all.toString()).replace("{2}", StalkerFindLogic.clock(eta ?: 0))
    } ?: waitLeft?.let { (left, _) ->
        Lang.tr(StalkerFindLogic.WAIT_NOTE).replace("{0}", StalkerFindLogic.clock(left))
    } ?: note
    Text(count + (text?.let { " · $it" } ?: ""),
        color = Muted, fontSize = skf(19), modifier = Modifier.padding(start = sk(4)), raw = true,
        maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)   // T-363: one line, so the keyboard below never moves
    // T-365: progress of the portal search; the same height with and without the bar, so the keyboard never moves
    Spacer(Modifier.height(sk(10)))
    Box(Modifier.fillMaxWidth().height(DS.ProgressHeight)) {
        val share = progress?.let { StalkerFindLogic.progressFraction(it.done, it.all) }
            ?: waitLeft?.let { (left, total) -> StalkerFindLogic.waitFraction(left, total) }
        if (share != null) {
            Box(Modifier.fillMaxSize().background(DS.KeyTrack))
            // The wait fills in a calmer colour than the search itself
            Box(Modifier.fillMaxWidth(share).fillMaxHeight().background(if (progress != null) Accent2 else Muted))
        }
    }
    Spacer(Modifier.height(sk(24) - sk(10) - DS.ProgressHeight))
}
