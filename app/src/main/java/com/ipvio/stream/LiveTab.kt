package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

object ZapContext {
    var list: List<Item> = emptyList()
    /** Category from which playback was started (e.g. own channel list "L:3") – the player shows it when switching channels. */
    var key: String? = null
}

/** How long the focus must rest on a category before the channel column switches to it (ms). */
// T-069d: 140 ms (before 220 ms); still longer than the key repeat, so holding Down builds no list on the way
private const val CAT_REST_MS = 140L

/** Remembers the last chosen category / list in Live TV (also across a restart). */
object LiveMemory {
    fun sel(c: android.content.Context): String? = Profiles.sp(c, "ipvio_live").getString("sel", null)?.let { liveSelFromOld(it) }
    fun setSel(c: android.content.Context, k: String) { if (!PrivateCats.isPrivate(Kind.LIVE, liveGroupName(k))) Profiles.sp(c, "ipvio_live").edit().putString("sel", k).apply() }
}

/** Entering a name (new channel list, rename). */
private class NameAsk(val title: String, val initial: String, val onSave: (String) -> Unit)


/** Held Up/Down key in the channel list: time of the last repeat event (plain field, not state, so writing it never recomposes). */
object LiveHold {
    @Volatile var lastRepeat = 0L
    /** True while the key is held (a repeat arrived within the last 300 ms). */
    fun active(): Boolean = android.os.SystemClock.uptimeMillis() - lastRepeat < 300
    /** Time of the last repeat that was let through to the list (key-repeat throttle). */
    @Volatile var lastStep = 0L
}

/** T-265: held-key throttle of the Live channel list and of the Live category column (own trackers: the lists do not share timing). */
internal val liveChanHeld = HeldKeyLogic.Tracker(HeldKeyLogic.LIST_STEP_MS, throttleQuick = false)
internal val liveCatHeld = HeldKeyLogic.Tracker(HeldKeyLogic.LIST_STEP_MS, throttleQuick = false)

/**
 * While Up/Down is held, the list jumps to the focused row at once instead of animating every step: the scroll animation of
 * one step takes longer than the pause between two held steps, so the list was animating without a break while new rows
 * were built. Single key presses keep the soft scrolling. Does nothing when the row is already fully visible.
 */
internal suspend fun holdJump(state: LazyListState, index: Int) {
    if (!LiveHold.active()) return
    val info = state.layoutInfo
    val row = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return
    val peek = 90   // same margin as the app-wide soft scrolling
    if (row.offset < info.viewportStartOffset) state.scrollToItem(index, -peek)
    else if (row.offset + row.size > info.viewportEndOffset) state.scrollToItem(index, -(info.viewportEndOffset - peek - row.size).coerceAtLeast(0))
}

/** T-069: filtered channel lists of the last visit (playlist filter, private categories); emptied by [ScreenCaches]. */
internal object LiveListCache {
    // T-264: three entries (as many as the source filters of [GroupIndex]): stepping through the playlist sources and back finds the lists again
    val live = LastResults<List<Item>>(max = 3)
    /** T-264: the provider groups of the home data as an index; it keeps the source-filtered group maps of that list ([GroupIndex.forSources]). */
    val groups = LastResults<GroupIndex<Item>>(max = 1)
    fun clear() { live.clear(); groups.clear() }
}

/** No genre rows (yet): one shared object, so identity keys further down stay stable (T-277). */
private val NO_GENRES: Map<String, List<Item>> = emptyMap()

/** Last read recordings (session only), shown while the folder is read again in the background. */
private object LiveRecCache {
    @Volatile var items: List<Item> = emptyList()
}

/**
 * T-632: the last new channels (session only). The channel list is remembered by identity, so an earlier playlist is not held in
 * memory.
 */
private object LiveNewCache {
    class Result(val of: Int, val key: List<Any>, val items: List<Item>)
    @Volatile var last: Result? = null
}

/** T-718: (channel, row) of a quality chosen from another category (session only), for the way back from the player. */
private object LiveVariantPick {
    var last: Pair<String, String>? = null
}

/** Reads the focused channel only here, so a focus change recomposes the panel and not the whole Live TV tab. */
@Composable
private fun FocusedNowPanel(focused: State<Item?>, fallback: Item?, clock: LiveClock, compact: Boolean = false) { LiveNowPanel(focused.value ?: fallback, clock, compact = compact) }

@Composable
fun LiveTab(liveAll: List<Item>, groupsAll: Map<String, List<Item>>, favsAll: List<Item>, onOpen: (Item) -> Unit, onPlayNow: (Item) -> Unit = onOpen, onSettings: () -> Unit = {}) {
    val ctx = LocalContext.current
    // T-286: U3, the first channels are drawn (once per app process); counted from the moment the tab was opened
    val openedAt = remember { SpeedLog.now() }
    LaunchedEffect(liveAll.isNotEmpty()) { if (liveAll.isNotEmpty()) SpeedLog.milestone("U3", liveAll.size, "channels", openedAt) }
    // Several playlists: switch source with one press (All → Playlist 1 → Playlist 2 → …)
    val srcNames = PlaylistStore.sourceNames
    var plOpen by remember { mutableStateOf(false) }
    var plBack by remember { mutableStateOf(false) }
    val plFocus = remember { FocusRequester() }
    // After closing the selection bring the focus back to the row (otherwise it gets lost)
    LaunchedEffect(plBack) { if (plBack) { plBack = false; runCatching { plFocus.requestFocus() } } }
    val plScope = rememberCoroutineScope()
    // Playlists used by Live TV (T-051): source indices, empty = all shown playlists
    val srcVer = AreaSource.version
    val srcK = remember(srcVer, srcNames, PlaylistMode.version) { AreaSource.sources(ctx, SectionSourceLogic.SECTION_LIVE) }
    // Private categories (T-028) stay in their own category only: not in "All channels", genres, search, Multi view
    // T-069: the filtered lists come from LiveListCache, so every visit of Live TV gets the same list objects back: the genre
    // rows (LiveGenre.split, a pass with patterns over all channels) and the bundles are then found in their caches instead of
    // being computed again on the main thread each time the tab opens with a playlist filter or private categories.
    // T-264: identity keys for the big lists: a list key is compared by content (Item is a data class), which walks every channel
    // on every recomposition whenever a rebuilt list equals the remembered one but is another object
    val live = remember(IdentityKey(liveAll), srcK, PrivateCats.version) {
        LiveListCache.live.get(liveAll, srcK to PrivateCats.version) { PrivateCats.filter(if (srcK.isEmpty()) liveAll else liveAll.filter { it.src in srcK }) }
    }
    // T-264: one index per group map; a playlist source filter is computed once per source set and kept (before: one entry, so
    // stepping All > 1 > 2 > All filtered every group of every channel again)
    val groups = remember(IdentityKey(groupsAll), srcK) {
        if (srcK.isEmpty()) groupsAll else LiveListCache.groups.get(groupsAll) { GroupIndex.of(groupsAll) }.forSources(srcK) { it.src }
    }
    // Genres (sports, movies, documentary, kids, news, music) – detected by category and channel name
    // T-277 (ANR 01, 08, 10): the genre pass (patterns over every channel) runs in the background, never while composing.
    // The result carries the list it was made from, so after a source or playlist change no genre row of the previous list
    // shows; until the new one is ready the genre rows are left out (first time: no genre rows).
    val genresFor by produceState<Pair<Any, Map<String, List<Item>>>?>(LiveGenre.cached(live)?.let { live to it }, IdentityKey(live), ChannelData.version) {
        value = live to kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { LiveGenre.split(live) }
    }
    val genres: Map<String, List<Item>> = ListWorkLogic.forInput(genresFor, live) ?: LiveGenre.cached(live) ?: NO_GENRES
    val favs = remember(favsAll, srcK) { if (srcK.isEmpty()) favsAll else favsAll.filter { it.src in srcK } }
    CatFavs.init(ctx)
    ChannelLists.init(ctx)
    LaunchedEffect(Unit) { LiveQuality.load(ctx) }
    // Last chosen category / list (round 14): the same one again after Back from the player and after a restart
    // The tab opens on "Start" (home), except when coming back from a stream: then the last category with its channel list.
    // LastFocus.pending is set exactly in that case (MainActivity, back from the player).
    var sel by remember { mutableStateOf(if (LastFocus.pending != null) LiveMemory.sel(ctx) ?: LIVE_HOME else LIVE_HOME) }
    // The highlighted category follows the focus at once; the channel column (and everything computed from it) follows
    // [sel] only after the focus has rested for a moment. Holding Down in the category column used to rebuild the channel
    // list (grouping, quality bundling, all rows) for every category it passed, which made the scrolling stutter.
    var hot by remember { mutableStateOf(sel) }
    val restore = remember { LiveRestore(sel, Calm.keyCount, android.os.SystemClock.uptimeMillis()) }   // T-568: way back from the player, see below
    LaunchedEffect(sel) { if (hot != sel) hot = sel }   // other places set [sel] directly (menus, new list, search)
    LaunchedEffect(hot) { if (hot != sel) { kotlinx.coroutines.delay(CAT_REST_MS); sel = hot } }
    // T-160c: a colour key (remote or phone) opens one Live TV category; consumed once
    LaunchedEffect(AppNav.liveSel) { AppNav.liveSel?.let { k -> AppNav.liveSel = null; restore.done = true; val key = liveGroupKey(k); hot = key; sel = key } }
    HiddenCats.init(ctx)
    CatOrder.init(ctx)
    // Channel name search ("SEARCH" entry): text is kept while the tab is open
    val allQuery = remember { mutableStateOf("") }
    // T-636: search inside the shown category; while it is open, [query] is its text
    val find = remember { LiveListSearch() }
    LaunchedEffect(sel) { find.leave(sel) }
    val inFind = find.on(sel)
    val searching = sel == LIVE_SEARCH || inFind
    var query by (if (inFind) find.text else allQuery)
    var showMulti by remember { mutableStateOf(false) }
    if (showMulti) MultiViewScreen(live) { showMulti = false }
    val searchReq = remember { FocusRequester() }
    val filters = remember { LiveSearchFilterState() }   // T-649
    // First key of the on-screen keyboard shown in the search (right side)
    val kbFirst = remember { FocusRequester() }
    val myLists = ChannelLists.lists.toList()
    // Channels of the own lists, looked up when one is on screen. T-568: once per list, not at every recomposition of its row; and
    // without building the index of all channels on the main thread when it is not ready (one pass that keeps only the wanted ones)
    val ownItems = remember(IdentityKey(live)) { OwnListItems { ids -> ChannelIndexes.of(live).lookup(ids) } }
    // Order: favorites, own channel lists, "New channel list", all channels, categories
    // Recordings (round 20): own category as soon as there are any
    // Reading the recordings folder (also USB storage) is file I/O: done in the background, the last result shows meanwhile
    val recs by produceState(LiveRecCache.items, Recorder.active.size, sel == LIVE_REC) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Recorder.list(ctx).map { Recorder.itemOf(it) } }
        LiveRecCache.items = value
    }
    remember { LiveSettings.init(ctx); 0 }   // #96: switch for the automatic genre categories
    // T-077: genre rows take part in the category order (they can be moved); default order unchanged: genres, favourites, providers
    // T-632: channels the provider added, read in the background. The last result is kept, so the row and a selection that
    // comes back from the player are there at once
    val newVer = NewChannels.version
    val srcUrls = PlaylistStore.sourceUrls
    val hiddenForNew = HiddenCats.list.toList()
    val newKey = listOf(newVer, hiddenForNew, srcUrls)
    val liveId = System.identityHashCode(live)
    val newFor by produceState(LiveNewCache.last, IdentityKey(live), newKey) {
        val r = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { NewChannels.pick(ctx, live, srcUrls, hiddenForNew.toHashSet()) }
        val out = LiveNewCache.Result(liveId, newKey, r)
        LiveNewCache.last = out
        value = out
    }
    // Only the result for this list; a category hidden since then is left out at once
    val newOfList = newFor?.takeIf { it.of == liveId }
    val newReady = newOfList?.takeIf { it.key == newKey }
    val newChannels = remember(newOfList, hiddenForNew) { newOfList?.items?.filter { it.group !in hiddenForNew }.orEmpty() }
    // Nothing new any more (7 days are over, category hidden, playlist changed): back to "All channels"
    LaunchedEffect(sel, newReady) { if (sel == NEW_CAT && newReady != null && newReady.items.isEmpty()) { sel = LIVE_ALL; hot = LIVE_ALL } }
    // T-264: the rows of the category column are built once and reused while the highlight moves (the tab recomposes for every
    // highlighted category; sorting and de-duplicating all groups each time was the work of a held Down key). Built again when
    // one of its inputs changes: the groups, the genre rows, the favourite / hidden categories, own lists, the order (CatOrder.version).
    // T-700: channels with an event in their name and no guide of their own, soonest first; looked at again every 5 minutes
    EventNames.init(ctx)
    val eventsOn = EventNames.on
    val eventKey = listOf(eventsOn, EventNames.zoneChoice, Xmltv.logoVersion, Xmltv.channelCount)
    val eventsFor by produceState<Pair<Any, List<Item>>?>(null, IdentityKey(live), eventKey) {
        while (eventsOn) {
            value = live to kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                val nowSec = System.currentTimeMillis() / 1000
                EventNameLogic.byTime(live, nowSec) { if (Xmltv.realForItem(it).isEmpty()) EventNames.of(it) else null }
            }
            kotlinx.coroutines.delay(300_000)
        }
        value = null
    }
    val eventsReady = eventsFor?.takeIf { it.first === live }
    val eventChannels = remember(eventsReady, HiddenCats.list.toList()) {
        val hidden = HiddenCats.list.toHashSet()
        if (eventsOn) eventsReady?.second?.filter { it.group !in hidden }.orEmpty() else emptyList()
    }
    LaunchedEffect(sel, eventsOn, eventsReady) { if (sel == EVENTS_CAT && (!eventsOn || (eventsReady != null && eventChannels.isEmpty()))) { sel = LIVE_ALL; hot = LIVE_ALL } }
    val hiddenNow = HiddenCats.list.toList()
    val favCatsNow = CatFavs.list.toList()
    val ownListKeys = myLists.map { ChannelListLogic.key(it) }
    val multiPl = PlaylistStore.lists.size > 1
    val hasRecs = recs.isNotEmpty()
    val genresOn = LiveSettings.genres
    val orderVer = CatOrder.version
    val hasNew = newChannels.isNotEmpty()
    val layout = remember(IdentityKey(groups), IdentityKey(genres), IdentityKey(groupsAll), hiddenNow, favCatsNow, ownListKeys, multiPl, hasRecs, hasNew, genresOn, orderVer, eventChannels.isNotEmpty()) {
        LiveCatLayoutLogic.build(
            genres.keys, genresOn, favCatsNow, hiddenNow, groups, groupsAll.keys, ownListKeys, multiPl, hasRecs,
            { CatOrder.sorted(CatOrder.LIVE, it) }, hasNew, eventChannels.isNotEmpty()
        )
    }
    val liveOrderKeys = layout.orderKeys
    // Every move saves the whole own order: include hidden categories and genre rows, or they would be dropped (T-077)
    // (moveKeys = liveOrderKeys + groupsAll.keys.toList(), de-duplicated: see LiveCatLayoutLogic)
    val liveMoveKeys = layout.moveKeys
    val names = layout.names
    val catKeys = remember(names) { val seen = HashSet<String>(); names.mapIndexed { i, n -> if (seen.add(n)) n else "$n#$i" } }
    val curList = ChannelLists.byKey(sel)
    // Own list currently being filled (OK on a channel adds it); declared early because bundling depends on it
    var addTo by remember { mutableStateOf<Int?>(null) }
    // Adding channels opens the name search (stays open: add several channels, change the search text in between)
    var addFocusTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(addFocusTick) { if (addFocusTick > 0) { kotlinx.coroutines.delay(300); runCatching { kbFirst.requestFocus() } } }
    // Name search in the background: typing stays smooth, the previous hits stay visible until the new ones are there
    val searchOn = sel == LIVE_SEARCH
    // T-649: the filters of the search. "Categories only" lists categories instead of channels (not while a list is filled)
    val catsOnly = searchOn && filters.categoriesOnly && addTo == null
    val catchupOnly = searchOn && filters.catchupOnly
    val catchupVer = if (catchupOnly) Catchup.version else 0
    val searchRes by produceState(if (addTo != null && query.isBlank()) live else emptyList(), IdentityKey(live), query, addTo, searchOn, catchupOnly, catchupVer) {
        if (!searchOn) return@produceState
        // Short pause while typing: a new letter cancels the pending search instead of queueing a full pass over all channels
        if (query.isNotBlank()) kotlinx.coroutines.delay(120)
        value = if (addTo != null && query.isBlank() && !catchupOnly) live
            else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                LiveSearchFilterLogic.channels(live, query, addTo != null, catchupOnly, { Catchup.has(it) }) { ensureActive() }
            }
    }
    // The categories of the column (provider and genre rows) that match; hidden ones are not in [names]
    val catHits by produceState<List<LiveSearchFilterLogic.Category>?>(null, names, IdentityKey(groups), IdentityKey(genres), query, catsOnly, catchupOnly, catchupVer) {
        if (!catsOnly) { value = null; return@produceState }
        if (query.isNotBlank()) kotlinx.coroutines.delay(120)
        val keys = names.filter { LiveGenre.isGenreKey(it) || (liveIsGroupKey(it) && groups.containsKey(liveGroupName(it))) }
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            LiveSearchFilterLogic.categories(
                keys, { k -> if (LiveGenre.isGenreKey(k)) Lang.tr(LiveGenre.byKey(k)?.label ?: k) else liveGroupName(k) },
                { k -> (if (LiveGenre.isGenreKey(k)) genres[k] else groups[liveGroupName(k)]).orEmpty() }, query, catchupOnly, { Catchup.has(it) }
            ) { ensureActive() }
        }
    }
    val catList = when {
        sel == NEW_CAT -> newChannels
        sel == EVENTS_CAT -> eventChannels
        sel == FAV_CAT -> favs
        sel == LIVE_ALL -> live
        sel == LIVE_SEARCH -> if (catsOnly) emptyList() else searchRes
        sel == LIVE_HOME -> emptyList()
        LiveGenre.isGenreKey(sel) -> genres[sel].orEmpty()
        sel == LIVE_REC -> recs
        curList != null -> ownItems.of(curList)
        else -> groups[liveGroupName(sel)].orEmpty()
    }
    val rawList = find.hits(sel, catList, hiddenNow)
    val findBar = LiveListSearchLogic.offered(sel, catList.size)
    // Quality variants of one channel as a single row (not in favorites, own lists, recordings or while filling a list)
    val bundleOn = General.bundleLive && sel != FAV_CAT && sel != LIVE_REC && sel != EVENTS_CAT && curList == null && addTo == null
    // T-277: a small list is bundled at once; a big one (all channels, a big genre) in the background, and until it is ready
    // the unbundled channels of the same list show. The result carries its list, so no row of the previous category stays.
    val bundleNow = remember(IdentityKey(rawList), bundleOn) {
        if (!bundleOn) null else if (rawList.size <= LiveBundleLogic.CACHE_MIN) LiveBundleLogic.bundle(rawList) else LiveBundleLogic.cached(rawList)
    }
    val bundledFor by produceState<Pair<Any, LiveBundleLogic.Result>?>(bundleNow?.let { rawList to it }, IdentityKey(rawList), bundleOn) {
        if (bundleOn && bundleNow == null) value = rawList to kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { LiveBundleLogic.bundle(rawList) }
    }
    val bundled = if (!bundleOn) null else bundleNow ?: ListWorkLogic.forInput(bundledFor, rawList)
    val list = bundled?.list ?: rawList
    // T-230 (audit C1): stable row keys of an own channel list (the channel id; a repeated id gets "#2", "#3" ...)
    val ownKeys = remember(IdentityKey(list), curList != null) { if (curList != null) FocusSwapLogic.uniqueKeys(list.map { it.id }) else emptyList() }
    val variantsOf = bundled?.variants.orEmpty()
    // requestFocus() returns false (no exception) when the row is not composed (scrolled away). Check that result,
    // otherwise runCatching reports success and no retry happens.
    fun focusOk(r: FocusRequester): Boolean = runCatching { r.requestFocus() }.getOrDefault(false)
    val firstChan = remember { FocusRequester() }
    // Back from the player: the last watched channel gets the focus (not the sidebar)
    val chanState = remember { LazyListState() }
    val restoreReq = remember { FocusRequester() }
    // Up/Down wrap-around at the ends of the channel list (#107): last row requester and the focused row index
    val lastChan = remember { FocusRequester() }
    var chanFocusIdx by remember { androidx.compose.runtime.mutableIntStateOf(-1) }
    fun wrapChan(target: Int) {
        plScope.launch {
            chanState.scrollToItem(target)
            val req = if (target == 0) firstChan else lastChan
            // The target row is composed after the scroll; retry briefly until its focus requester is attached
            repeat(20) {
                if (focusOk(req)) return@launch   // T-568: "not attached yet" is false, not an exception
                kotlinx.coroutines.delay(30)
            }
        }
    }
    // T-359 (#432): channel last focused per category (session only), and the row that gets the focus when the list is entered again
    val chanMemo = remember { mutableMapOf<String, String>() }
    val backReq = remember { FocusRequester() }
    var backId by remember { mutableStateOf<String?>(null) }
    val restoreId = remember { LastFocus.pending }
    var restoreRow by remember { mutableStateOf(restoreId) }   // T-568: id of its row: another quality version may stand for it
    val restoreTouch = isTouch()
    // T-568: tried again when the list changes (genre rows and bundled versions of a big playlist come from the background; before,
    // only the first list was looked at), as long as no key was pressed since. No cursor on touch: first list only.
    LaunchedEffect(IdentityKey(list), IdentityKey(genres)) {
        val id = restoreId ?: return@LaunchedEffect
        if (!restore.next(restoreTouch, Calm.keyCount, android.os.SystemClock.uptimeMillis())) return@LaunchedEffect
        if (sel != restore.sel) {
            // The genre row was not there yet and the cursor fell on another category by itself: back, then the new list comes here again
            if (restore.sel in names) { hot = restore.sel; sel = restore.sel }
            return@LaunchedEffect
        }
        val i = LiveListLogic.rowBack(list, variantsOf, id, LiveVariantPick.last) { it.id }
        if (i < 0) return@LaunchedEffect
        restoreRow = list[i].id
        runCatching { chanState.scrollToItem(maxOf(i - 2, 0)) }
        repeat(15) {
            kotlinx.coroutines.delay(80)
            if (focusOk(restoreReq)) { LastFocus.pending = null; if (!bundleOn || bundled != null) restore.done = true; return@LaunchedEffect }
        }
    }
    var askDelete by remember { mutableStateOf(false) }
    val catState = remember { LazyListState() }
    // Focus is in the channel list (set by enterChannels, cleared when the focus goes back to the categories)
    var inChannels by remember { mutableStateOf(false) }
    // Like Movies/Series ("Mit Hoch/Runter verschieben"): the category floats, Up/Down move it, OK or Back puts it down
    var floatingCat by remember { mutableStateOf<String?>(null) }
    // Issue 15: Right (like OK) on a category enters the channel list. The first row is not composed when the list is still
    // scrolled from another category; then scroll to the top first and focus it once it is laid out.
    fun enterChannels() {
        inChannels = true
        if (sel != hot) {
            // Right/OK before the channel column caught up with the focused category: show it now, then focus its first row
            sel = hot
            plScope.launch {
                kotlinx.coroutines.delay(40)
                runCatching { chanState.scrollToItem(0) }
                repeat(15) { kotlinx.coroutines.delay(30); if (focusOk(firstChan)) return@launch }
            }
            return
        }
        // T-359 (#432): back to the channel that was focused last in this category; it stays in view if it still is
        val back = LiveChanReturnLogic.target(chanMemo, sel, list.seenAs { it.id })
        if (back > 0) {
            backId = list[back].id
            plScope.launch {
                if (chanState.layoutInfo.visibleItemsInfo.none { it.index == back }) runCatching { chanState.scrollToItem(maxOf(back - 2, 0)) }
                repeat(15) { kotlinx.coroutines.delay(30); if (focusOk(backReq)) return@launch }
                runCatching { chanState.scrollToItem(0) }
                focusOk(firstChan)
            }
            return
        }
        if (focusOk(firstChan)) return
        plScope.launch {
            runCatching { chanState.scrollToItem(0) }
            repeat(10) { kotlinx.coroutines.delay(30); if (focusOk(firstChan)) return@launch }
        }
    }
    // Issue 14: Left from the channel list goes back to the chosen category, not to whatever row is next to the focused channel.
    // The chosen row may be scrolled out of the category column: bring it into view first. False = let the default handle it.
    fun backToCategory(): Boolean {
        inChannels = false
        val idx = names.indexOf(hot)
        if (idx < 0) return false
        if (catState.layoutInfo.visibleItemsInfo.any { it.index == idx } && focusOk(ContentFocus.req)) return true
        plScope.launch {
            runCatching { catState.scrollToItem(maxOf(idx - 3, 0)) }
            repeat(10) { kotlinx.coroutines.delay(30); if (focusOk(ContentFocus.req)) return@launch }
        }
        return true
    }
    // T-641: back from the player, but the channel has no row here (Home, the search, a category without it): the cursor goes to the
    // first card or to the shown category. A list that comes later still moves it to the channel (see the step above) until a key is pressed.
    LaunchedEffect(IdentityKey(list), IdentityKey(genres)) {
        val id = restoreId ?: return@LaunchedEffect
        kotlinx.coroutines.delay(LiveRestore.FALLBACK_WAIT_MS)
        val row = LiveListLogic.rowBack(list, variantsOf, id, LiveVariantPick.last) { it.id }
        repeat(15) {
            val ok = when (restore.fallback(sel, row, live.isNotEmpty(), restoreTouch, Calm.keyCount, android.os.SystemClock.uptimeMillis())) {
                LiveRestore.Fallback.NONE -> return@LaunchedEffect
                LiveRestore.Fallback.FIRST_CARD -> focusOk(firstChan)
                LiveRestore.Fallback.CATEGORY -> backToCategory()
            }
            if (ok) { LastFocus.pending = null; return@LaunchedEffect }
            kotlinx.coroutines.delay(80)
        }
    }
    // Focus is in the channel list: BACK goes to the chosen category like Left does, instead of opening the sidebar.
    // Not while an own list is being filled (there BACK finishes adding, see BackHandler below).
    // T-224e (L8): on touch there is no focus to move, so Back leaves the Live tab at once
    androidx.activity.compose.BackHandler(enabled = LiveTouchLogic.backToCategory(isTouch(), inChannels, addTo != null)) { backToCategory() }
    // Floating category: Back puts it down (does not leave the tab)
    androidx.activity.compose.BackHandler(enabled = floatingCat != null) { floatingCat = null }
    // Keep the floating category in view while it moves (moving to the top or bottom jumps far)
    LaunchedEffect(names, floatingCat) {
        val f = floatingCat ?: return@LaunchedEffect
        val j = names.indexOf(f)
        if (j >= 0 && catState.layoutInfo.visibleItemsInfo.none { it.index == j }) runCatching { catState.scrollToItem(maxOf(j - 3, 0)) }
    }
    fun openFind() { find.open(sel); addFocusTick++ }
    // T-649: OK on a category found by the search shows it in the column and puts the cursor on its channels
    var openCatTick by remember { mutableIntStateOf(0) }
    fun openCat(key: String) { hot = key; sel = key; openCatTick++ }
    LaunchedEffect(openCatTick) {
        if (openCatTick == 0) return@LaunchedEffect
        val i = names.indexOf(sel)
        if (i >= 0) runCatching { catState.scrollToItem(maxOf(i - 3, 0)) }
        kotlinx.coroutines.delay(40)
        enterChannels()
    }
    // T-636: the search was ended: back into the full list, on the channel that had the cursor last
    LaunchedEffect(find.returnTick) { if (find.returnTick > 0) { kotlinx.coroutines.delay(40); enterChannels() } }
    var ask by remember { mutableStateOf<NameAsk?>(null) }
    SideEffect { ContentFocus.tab = 3 }
    // Selection points to a deleted list: back to "All channels"
    LaunchedEffect(sel, myLists.size) { if (ChannelListLogic.idOfKey(sel) != null && curList == null) sel = LIVE_ALL }
    // #96: the selected automatic genre category is switched off: back to "All channels"
    LaunchedEffect(sel, LiveSettings.genres) { if (!LiveSettings.genres && LiveGenre.isGenreKey(sel)) sel = LIVE_ALL }

    // Add a channel to an own list: in "All channels"/categories OK adds the channel (instead of starting it)
    val addList = addTo?.let { id -> myLists.firstOrNull { it.id == id } }
    fun finishAdd() { val id = addTo; addTo = null; if (id != null) sel = ChannelListLogic.PREFIX + id }
    androidx.activity.compose.BackHandler(enabled = addList != null) { finishAdd() }
    androidx.activity.compose.BackHandler(enabled = inFind) { find.close() }   // T-636: first Back ends the search

    // Without a window and without a keyboard: the list is created right away with a default name (renaming works any time)
    fun newList(first: String?) {
        val id = ChannelLists.create(ctx, Lang.tr("Senderliste " + (myLists.size + 1)), first)
        sel = ChannelListLogic.PREFIX + id
        if (first == null) AppToast.show(ctx, Lang.tr("Liste angelegt. Mit „Sender hinzufügen“ füllen."))
    }

    // Round 17b: the selected channel determines the big display on the right ("What is on now")
    // Kept as State and read only in FocusedNowPanel (see there)
    val focusedState = remember { mutableStateOf<Item?>(null) }
    val clock = rememberLiveClock()   // T-568: one clock for the rows on screen and the panel
    // 17c: switch only after a short dwell (no loading of logo and program while paging quickly)
    var focusTarget by remember { mutableStateOf<Item?>(null) }
    // snapshotFlow instead of LaunchedEffect(focusTarget): reading the state in composition would recompose the whole tab on every focus move
    // (held Down key = dozens of recompositions per second on a Fire TV stick)
    LaunchedEffect(Unit) {
        // T-069d: the info follows after 200 ms of rest (before 300 ms)
        snapshotFlow { focusTarget }.collectLatest { t -> if (focusedState.value != null) kotlinx.coroutines.delay(200); focusedState.value = t }
    }
    // T-387: list of the "Start" page of Live TV; the quick settings button leaves with its first row, like the header of the start page
    val homeState = remember { LazyListState() }
    val quickOnTop by remember { derivedStateOf { homeState.firstVisibleItemIndex == 0 && homeState.firstVisibleItemScrollOffset < 24 } }
    Box(Modifier.fillMaxSize()) {
        // T-635: no background of its own; the window already paints the calm page colour (before: a full-screen tint and logo per channel)
        Row(Modifier.fillMaxSize().padding(top = 20.dp)) {
            // Up on the first category goes to the last one and Down on the last goes to the first (like the channel list, #107).
            // Same pattern as the channel list: one key handler on the list, the focused row index is tracked.
            val firstCat = remember { FocusRequester() }
            val lastCat = remember { FocusRequester() }
            var catFocusIdx by remember { androidx.compose.runtime.mutableIntStateOf(-1) }
            fun wrapCat(target: Int) {
                plScope.launch {
                    catState.scrollToItem(target)
                    val req = if (target == 0) firstCat else lastCat
                    // The target row is composed after the scroll; retry briefly until its focus requester is attached
                    repeat(20) {
                        if (focusOk(req)) return@launch
                        kotlinx.coroutines.delay(30)
                    }
                }
            }
            // T-504: with "Very large" the category column is wider, so a long word does not break in the middle
            val catGrow = if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.2f) 1.2f else 1f
            LazyColumn(
                Modifier.width((if (Design.narrow) 190.dp else if (isTouch()) 204.dp else 228.dp) * catGrow).fillMaxHeight().padding(start = 8.dp, end = 8.dp).onPreviewKeyEvent { e ->
                    // T-265: a held Up/Down is throttled (not while a category is being moved)
                    val code = e.nativeKeyEvent.keyCode
                    if (e.type == KeyEventType.KeyUp && HeldKeyLogic.isDpad(code)) { liveCatHeld.release(code, android.os.SystemClock.uptimeMillis()); false }
                    // Edge wrap only when no category is being moved (a moved category uses Up/Down itself)
                    else if (e.type == KeyEventType.KeyDown && (e.key == Key.DirectionDown || e.key == Key.DirectionUp) && !liveCatHeld.isRepeat(code, e.nativeKeyEvent.repeatCount, android.os.SystemClock.uptimeMillis()) && floatingCat == null &&
                        GuideWrapLogic.wrapTarget(catFocusIdx, names.size, e.key == Key.DirectionDown)?.let { wrapCat(it) } != null) true
                    else if (e.type == KeyEventType.KeyDown && (e.key == Key.DirectionDown || e.key == Key.DirectionUp) && floatingCat == null) {
                        liveCatHeld.press(code, e.nativeKeyEvent.repeatCount, android.os.SystemClock.uptimeMillis())
                    } else false
                },
                state = catState, verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Stable keys: after moving a category, focus and menu state move with the row (duplicates get an index suffix)
                itemsIndexed(names, key = { i, n -> catKeys.getOrElse(i) { "$n#$i" } }, contentType = { _, _ -> "cat" }) { i, n ->
                    val ml = ChannelLists.byKey(n)
                    // The provider group name of the row (escaped row keys collide with no internal row, genre or own list key)
                    val gk = liveGroupName(n)
                    val isGroup = liveIsGroupKey(n)
                    // Edge wrap targets: the first and the last row must carry their focus requester whatever kind of row they are
                    // (the first row can be the playlist chooser, the last one the "hidden" row; before, only plain rows had them)
                    val edgeMod = (if (i == 0) Modifier.focusRequester(firstCat) else Modifier)
                        .then(if (i == names.lastIndex) Modifier.focusRequester(lastCat) else Modifier)
                    if (n == LIVE_GUIDE) {
                        // TV guide as in the design: starts the last watched (otherwise first) channel of the selection and opens the guide
                        CatRow("TV-Guide", -1, false, Modifier, onFocus = { catFocusIdx = i }, onRight = { enterChannels() }, onFav = {}, icon = AIcon.Grid) {
                            val src = list.ifEmpty { live }
                            val known = ScreenCacheLogic.byIds(History.ids, src.asReversed()) { it.id }   // the first channel of an id; no index cache entry for a category list
                            val ch = History.ids.firstNotNullOfOrNull { id -> known[id]?.takeIf { !ParentalLogic.isAdult(it) } } ?: src.firstOrNull()
                            if (ch != null) { ZapContext.list = src; ZapContext.key = sel; AppNav.openGuide = true; onOpen(ch) }
                        }
                        return@itemsIndexed
                    }
                    if (n == LIVE_MULTI) {
                        CatRow(Lang.tr("Mehrfachansicht"), -1, false, Modifier, onFocus = { catFocusIdx = i }, onRight = { enterChannels() }, onFav = {}, icon = AIcon.Layers, raw = true) { showMulti = true }
                        return@itemsIndexed
                    }
                    if (n == LIVE_SEARCH) {
                        CatRow(
                            Lang.tr("Sender suchen") + if (allQuery.value.isNotBlank()) ": ${allQuery.value}" else "", -1, hot == LIVE_SEARCH,
                            if (hot == LIVE_SEARCH) Modifier.focusRequester(ContentFocus.req) else Modifier,
                            onFocus = { hot = LIVE_SEARCH; sel = LIVE_SEARCH; catFocusIdx = i },
                            onRight = { runCatching { kbFirst.requestFocus() } },
                            onFav = {}, icon = AIcon.Search, raw = true
                        ) { hot = LIVE_SEARCH; sel = LIVE_SEARCH; runCatching { kbFirst.requestFocus() } }   // touch: no focus change on tap
                        return@itemsIndexed
                    }
                    if (n == LIVE_PL) {
                        // Choose playlists (T-051): tick several shown playlists, "All", or activate one that is not shown yet
                        var plChanged by remember { mutableStateOf(false) }
                        val lbl = Lang.tr("Playlist") + ": " + sectionPlaylistValue(ctx, SectionSourceLogic.SECTION_LIVE, AreaSource.selectedKeys(ctx, SectionSourceLogic.SECTION_LIVE))
                        Box {
                            CatRow(lbl, -1, false, Modifier.focusRequester(plFocus).then(edgeMod), onFocus = { catFocusIdx = i }, onRight = { enterChannels() }, onFav = {}, icon = AIcon.Download, raw = true) { plChanged = false; plOpen = true }
                            if (plOpen) SectionPlaylistPopup(SectionSourceLogic.SECTION_LIVE, onChanged = { plChanged = true }) {
                                plOpen = false; plBack = true
                                // The chosen category may not exist in the new selection: then "All channels"
                                if (plChanged) sel = LIVE_ALL
                            }
                        }
                        return@itemsIndexed
                    }
                    if (n == "SRC") {
                        val lbl = Lang.tr("Quelle") + ": " + (if (srcK.isEmpty()) Lang.tr("Alle") else srcK.sorted().mapNotNull { srcNames.getOrNull(it) }.joinToString(", ").ifEmpty { Lang.tr("Keine Playlist") })
                        CatRow(lbl, -1, false, Modifier, onFocus = { catFocusIdx = i }, onRight = { enterChannels() }, onFav = {}, icon = AIcon.Sliders, raw = true) {
                            // One press: All -> first shown playlist -> next -> ... -> All (same order as before)
                            val cur = if (srcK.size == 1) srcK.first() else -1
                            val next = cur + 1
                            AreaSource.selectSource(ctx, SectionSourceLogic.SECTION_LIVE, if (next >= srcNames.size) -1 else next)
                            // The chosen category may not exist in the other source: then "All channels"
                            if (sel != FAV_CAT && sel != LIVE_ALL && ChannelLists.byKey(sel) == null) sel = LIVE_ALL
                        }
                        return@itemsIndexed
                    }
                    if (n == LIVE_HIDDEN) {
                        var hidMenu by remember { mutableStateOf(false) }
                        val hid = HiddenCats.list.filter { it in groups || it in genres }
                        Box {
                            CatRow(Lang.tr("Ausgeblendete") + " (" + hid.size + ")", -1, false, edgeMod, onFocus = { catFocusIdx = i }, onRight = {}, onFav = {}, icon = AIcon.Sliders, raw = true) { hidMenu = true }
                            if (hidMenu) OptionPopup(listOf("Alle wieder einblenden") + hid.map { LiveGenre.byKey(it)?.label ?: it }, -1, { hidMenu = false }) { i ->
                                hidMenu = false
                                if (i == 0) HiddenCats.showAll(ctx) else HiddenCats.show(ctx, hid[i - 1])
                            }
                        }
                        return@itemsIndexed
                    }
                    if (n == LIVE_NEW_ROW) {
                        CatRow("Neue Senderliste", -1, false, Modifier, onFocus = { catFocusIdx = i }, onRight = { enterChannels() }, onFav = {}, icon = AIcon.Plus) { newList(null) }
                        return@itemsIndexed
                    }
                    val label = when {
                        n == FAV_CAT -> "Favoriten"
                        n == LIVE_HOME -> "Start"
                        n == LIVE_ALL -> "Alle Sender"
                        n == NEW_CAT -> "Neu dabei"
                        n == EVENTS_CAT -> "Events nach Uhrzeit"
                        n == LIVE_REC -> "Aufnahmen"
                        LiveGenre.isGenreKey(n) -> LiveGenre.byKey(n)?.label ?: n
                        ml != null -> ml.name
                        else -> gk
                    }
                    val icon = when {
                        n == FAV_CAT || gk in CatFavs.list -> AIcon.Star
                        n == LIVE_REC -> AIcon.Download
                        n == LIVE_HOME -> AIcon.Live
                        n == NEW_CAT -> AIcon.Sparkle
                        n == EVENTS_CAT -> AIcon.Live
                        LiveGenre.isGenreKey(n) -> AIcon.Live
                        ml != null -> AIcon.Lists
                        else -> null
                    }
                    val count = when {
                        n == FAV_CAT -> favs.size
                        n == LIVE_ALL -> live.size
                        n == NEW_CAT -> newChannels.size
                        n == EVENTS_CAT -> eventChannels.size
                        n == LIVE_HOME -> -1   // T-396: a page, not a list: no number
                        n == LIVE_REC -> recs.size
                        LiveGenre.isGenreKey(n) -> genres[n]?.size ?: 0
                        ml != null -> ownItems.of(ml).size
                        else -> groups[gk]?.size ?: 0
                    }
                    var listMenu by remember { mutableStateOf(false) }
                    var deleteId by remember { mutableStateOf<Int?>(null) }
                    var catMenu by remember { mutableStateOf(false) }
                    var genMenu by remember { mutableStateOf(false) }
                    val plainCat = ml == null && n != FAV_CAT && n != NEW_CAT && n != EVENTS_CAT && n != LIVE_ALL && n != LIVE_REC && n != LIVE_HOME && !LiveGenre.isGenreKey(n) && isGroup && groups.containsKey(gk)
                    // Movable: provider categories and genre rows (T-077)
                    val moveCat = plainCat || LiveGenre.isGenreKey(n)
                    Box {
                        CatRow(
                            label, count, n == hot,
                            (if (n == hot) Modifier.focusRequester(ContentFocus.req) else Modifier).then(
                                if (i == names.lastIndex) Modifier.focusRequester(lastCat) else Modifier
                            ).then(
                                if (i == 0) Modifier.focusRequester(firstCat) else Modifier
                            ).then(
                                if (moveCat && floatingCat == n) Modifier.onPreviewKeyEvent { k ->
                                    // While floating every key belongs to the move: Up/Down move, OK puts it down, Left/Right do nothing
                                    if (k.type != KeyEventType.KeyDown) return@onPreviewKeyEvent k.key != Key.Back
                                    when (k.key) {
                                        Key.DirectionUp -> { CatOrder.move(ctx, CatOrder.LIVE, liveMoveKeys, gk, -1); true }
                                        Key.DirectionDown -> { CatOrder.move(ctx, CatOrder.LIVE, liveMoveKeys, gk, 1); true }
                                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> { floatingCat = null; true }
                                        Key.Back -> false
                                        else -> true
                                    }
                                } else Modifier
                            ),
                            onFocus = { hot = n; inChannels = false; catFocusIdx = i }, onRight = { enterChannels() },
                            onFav = { if (ml != null) listMenu = true else if (plainCat) catMenu = true else if (LiveGenre.isGenreKey(n)) genMenu = true else if (n != FAV_CAT && n != NEW_CAT && n != EVENTS_CAT && n != LIVE_ALL && n != LIVE_REC && !LiveGenre.isGenreKey(n)) CatFavs.toggle(ctx, gk) },
                            icon = icon, raw = ml != null,
                            floating = moveCat && floatingCat == n
                        ) { if (floatingCat == null) { hot = n; enterChannels() } }   // touch: a tap does not move focus, so set the category here
                        // Menu of a provider category: favorite on/off, hide, move, sorting of all categories
                        var sortMenu by remember { mutableStateOf(false) }
                        // Menu of a genre category (Sports, Movies, ...): hide
                        if (genMenu && LiveGenre.isGenreKey(n)) {
                        // T-224e (L2): on touch "Mit Hoch/Runter verschieben" (needs the D-pad) is left out; up, down, top and bottom stay
                        val genAll = listOf("Kategorie ausblenden", "Mit Hoch/Runter verschieben", "Nach oben verschieben", "Nach unten verschieben", "An den Anfang verschieben", "Ans Ende verschieben")
                        val genKeep = LiveTouchLogic.menuIndices(genAll.size, 1, isTouch())
                        OptionPopup(genKeep.map { genAll[it] }, -1, { genMenu = false }) { j ->
                            genMenu = false
                            when (genKeep[j]) {
                                0 -> { if (sel == n) sel = LIVE_ALL; HiddenCats.hide(ctx, gk) }
                                1 -> floatingCat = n
                                2 -> CatOrder.move(ctx, CatOrder.LIVE, liveMoveKeys, gk, -1)
                                3 -> CatOrder.move(ctx, CatOrder.LIVE, liveMoveKeys, gk, 1)
                                4 -> CatOrder.toTop(ctx, CatOrder.LIVE, liveMoveKeys, gk)
                                else -> CatOrder.toBottom(ctx, CatOrder.LIVE, liveMoveKeys, gk)
                            }
                        }
                        }
                        if (catMenu && plainCat) {
                        val catAll = listOf(
                            if (gk in CatFavs.list) "Aus Favoriten entfernen" else "Zu Favoriten hinzufügen", "Kategorie ausblenden",
                            if (PrivateCats.isPrivate(Kind.LIVE, gk)) "Nicht mehr privat" else "Privat machen",
                            "Mit Hoch/Runter verschieben", "Nach oben verschieben", "Nach unten verschieben", "An den Anfang verschieben", "Ans Ende verschieben", "Kategorien sortieren …"
                        )
                        val catKeep = LiveTouchLogic.menuIndices(catAll.size, 3, isTouch())   // T-224e (L2): no key-only move on touch
                        OptionPopup(catKeep.map { catAll[it] }, -1, { catMenu = false }) { j ->
                            catMenu = false
                            val all = liveMoveKeys
                            when (catKeep[j]) {
                                0 -> CatFavs.toggle(ctx, gk)
                                1 -> { if (sel == n) sel = LIVE_ALL; HiddenCats.hide(ctx, gk) }
                                2 -> privateToggle(ctx, Kind.LIVE, gk)
                                3 -> floatingCat = n
                                4 -> CatOrder.move(ctx, CatOrder.LIVE, all, gk, -1)
                                5 -> CatOrder.move(ctx, CatOrder.LIVE, all, gk, 1)
                                6 -> CatOrder.toTop(ctx, CatOrder.LIVE, all, gk)
                                7 -> CatOrder.toBottom(ctx, CatOrder.LIVE, all, gk)
                                else -> sortMenu = true
                            }
                        }
                        }
                        if (sortMenu) OptionPopup(listOf("Anbieter-Reihenfolge", "A–Z", "Eigene Reihenfolge"), CatOrder.mode(CatOrder.LIVE), { sortMenu = false }) { i ->
                            sortMenu = false
                            CatOrder.setMode(ctx, CatOrder.LIVE, i)
                        }
                        // Menu of an own list: rename, delete
                        if (listMenu && ml != null) OptionPopup(listOf("Umbenennen", "Liste löschen"), -1, { listMenu = false }) { i ->
                            listMenu = false
                            if (i == 0) ask = NameAsk("Liste umbenennen", ml.name) { ChannelLists.rename(ctx, ml.id, it) }
                            else deleteId = ml.id   // T-391: asks first, like the button above the channels
                        }
                        deleteId?.let { id -> AskDialog("Liste löschen?", ChannelLists.lists.firstOrNull { it.id == id }?.name, yes = "Löschen", rawText = true, onNo = { deleteId = null }) {
                            deleteId = null; ChannelLists.delete(ctx, id); sel = LIVE_ALL
                        } }
                    }
                }
            }
            // With no live channels at all the plain list shows the hint instead of an empty home
            if (sel == LIVE_HOME && live.isNotEmpty()) Box(Modifier.weight(2f).fillMaxHeight().padding(end = 24.dp)) {
                LiveHome(live, genres.filterKeys { it !in HiddenCats.list }, favs, firstChan, homeState, onOpen = { ch, l -> ZapContext.list = l; ZapContext.key = LIVE_ALL; onOpen(ch) })
            } else {
            // T-399: the list takes room from the panel on the right; the search keeps half for its keyboard
            val listShare = if (searching) 1f else 1.3f
            val panelShare = if (searching) 1f else if (isTouch()) 0.75f else 0.85f
            Column(Modifier.weight(listShare).fillMaxHeight().padding(end = 16.dp)) {
                // Own list: rename and delete clearly visible above the channels (before only via long OK on the list)
                if (curList != null && !inFind) Column(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // T-634: the name on its own line and the three actions as one set below, on TV and touch. One shared row was
                    // too narrow: it cut the name off and squeezed "Delete list" down to its icon.
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AppIcon(AIcon.Lists, AccentMark, size = 22.dp)
                        Text(raw = true, text = curList.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    }
                    KeyGroup { group ->
                        FlowRow(group, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SmallPill("Sender hinzufügen", if (list.isEmpty()) Modifier.focusRequester(firstChan) else Modifier, icon = AIcon.Plus) { addTo = curList.id; query = ""; sel = LIVE_SEARCH; addFocusTick++ }
                            SmallPill("Umbenennen", icon = AIcon.Edit) { ask = NameAsk("Liste umbenennen", curList.name) { ChannelLists.rename(ctx, curList.id, it) } }
                            SmallPill("Liste löschen", icon = AIcon.Close, danger = true) { askDelete = true }
                        }
                    }
                    // T-391: a question with the cursor on "Cancel" (before: a menu with the cursor on "Delete")
                    if (askDelete) AskDialog("Liste löschen?", curList.name, yes = "Löschen", rawText = true, onNo = { askDelete = false }) {
                        askDelete = false
                        ChannelLists.delete(ctx, curList.id); sel = LIVE_ALL; LiveMemory.setSel(ctx, LIVE_ALL)
                    }
                }
                if (addList != null) Row(
                    Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppIcon(AIcon.Plus, AccentMark, size = 22.dp)
                    Text(raw = true, text = Lang.tr("Zu „") + addList.name + Lang.tr(if (isTouch()) "“ hinzufügen: Tippe auf einen Sender, um ihn hinzuzufügen oder wieder zu entfernen" else "“ hinzufügen: OK auf einem Sender fügt ihn hinzu bzw. entfernt ihn wieder"),
                        color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    PillButton("Fertig", light = true) { finishAdd() }
                }
                if (findBar) LiveListSearchBar(
                    find, sel, onOpen = { openFind() },
                    // above an own list or the "add channels" line the normal way up stays; otherwise round to the last channel
                    onUp = { curList == null && addList == null && list.isNotEmpty() && run { wrapChan(list.lastIndex); true } },
                    onDown = { list.isNotEmpty() && run { wrapChan(0); true } },
                    onLeft = { backToCategory() }
                )
                if (Design.narrow && searching) {
                    if (searchOn) LiveSearchFilterRow(filters, addList == null, Modifier.padding(bottom = 8.dp))
                    LiveSearchField(query, { query = it.take(40) }, searchHint(catsOnly), Modifier.fillMaxWidth().padding(bottom = 12.dp), Modifier.focusRequester(kbFirst))
                }
                if (catsOnly) catHits?.let { hits ->
                    if (hits.isEmpty()) EmptyState(AIcon.Categories, "Keine Treffer", "Gesucht wird nur in den Kategorienamen.")
                    else LazyColumn(
                        Modifier.onPreviewKeyEvent { e ->
                            e.type == KeyEventType.KeyDown && e.key == Key.DirectionLeft && e.nativeKeyEvent.repeatCount == 0 && backToCategory()
                        },
                        verticalArrangement = Arrangement.spacedBy(4.dp), contentPadding = PaddingValues(start = 4.dp, end = 4.dp, bottom = 40.dp)
                    ) {
                        itemsIndexed(hits, key = { i, h -> h.key + "#" + i }) { i, h ->
                            CatRow(
                                h.name, h.count, false, if (i == 0) Modifier.focusRequester(firstChan) else Modifier,
                                onFocus = { inChannels = true; chanFocusIdx = -1 }, onRight = { runCatching { kbFirst.requestFocus() } },
                                onFav = {}, icon = if (LiveGenre.isGenreKey(h.key)) AIcon.Live else null, raw = true
                            ) { openCat(h.key) }
                        }
                    }
                } else if (list.isEmpty()) EmptyState(
                    if (sel == FAV_CAT) AIcon.Heart else AIcon.Live,
                    if (sel == FAV_CAT) "Noch keine Favoriten" else if (searching) (if (query.isBlank()) "Sender suchen" else "Keine Treffer") else if (curList != null) "Diese Liste ist noch leer" else "Keine Sender",
                    when {
                        catchupOnly -> "Gezeigt werden nur Sender mit Catch-up."
                        searching -> if (isTouch()) "Gesucht wird im Sendernamen und in der Kategorie." else "Tippe rechts mit der Tastatur. Gesucht wird im Sendernamen und in der Kategorie."
                        // T-224e (L1): touch wording ("touch and hold" instead of "hold OK")
                        sel == FAV_CAT -> if (isTouch()) "Einen Sender lange berühren und „Zu Favoriten“ wählen." else "Auf einem Sender OK gedrückt halten und „Zu Favoriten“ wählen."
                        curList != null -> if (isTouch()) "In „Alle Sender“ oder einer Kategorie einen Sender lange berühren und „Zu …“ wählen." else "In „Alle Sender“ oder einer Kategorie auf einem Sender OK gedrückt halten und „Zu …“ wählen."
                        // The whole playlist has no live channels: most likely the content mode is "movies & series only"
                        live.isEmpty() -> "There are no live channels. If there should be some, check Settings > Playlists: the content mode of this playlist may be set to movies & series only."
                        else -> "In dieser Kategorie gibt es keine Sender. Links eine andere Kategorie wählen."
                    }
                ) else LazyColumn(
                    state = chanState,
                    // Held Down/Up key: at most ~9 steps per second, so a weak box is not flooded with scroll animations and rebinds
                    // T-265: the throttle is the shared held-key helper (HeldKeyLogic); the action keys above it run first
                    modifier = Modifier.onPreviewKeyEvent { e ->
                        val code = e.nativeKeyEvent.keyCode
                        if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionLeft && e.nativeKeyEvent.repeatCount == 0 && backToCategory()) true
                        // T-636: Up on the first channel goes to the search button (a second Up wraps to the last one)
                        else if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionUp && findBar && chanFocusIdx == 0 && !liveChanHeld.isRepeat(code, e.nativeKeyEvent.repeatCount, android.os.SystemClock.uptimeMillis()) && focusOk(find.button)) true
                        else if (e.type == KeyEventType.KeyDown && (e.key == Key.DirectionDown || e.key == Key.DirectionUp) && !liveChanHeld.isRepeat(code, e.nativeKeyEvent.repeatCount, android.os.SystemClock.uptimeMillis()) &&
                            GuideWrapLogic.wrapTarget(chanFocusIdx, list.size, e.key == Key.DirectionDown)?.let { wrapChan(it) } != null) true
                        else if (e.type == KeyEventType.KeyUp && HeldKeyLogic.isDpad(code)) { liveChanHeld.release(code, android.os.SystemClock.uptimeMillis()); false }
                        else if (e.type == KeyEventType.KeyDown && (e.key == Key.DirectionDown || e.key == Key.DirectionUp)) {
                            val now = android.os.SystemClock.uptimeMillis()
                            if (liveChanHeld.isRepeat(code, e.nativeKeyEvent.repeatCount, now)) LiveHold.lastRepeat = now   // R-19: also remotes that send a held key as new presses
                            liveChanHeld.press(code, e.nativeKeyEvent.repeatCount, now)
                        } else false
                    },
                    verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 40.dp)
                ) {
                    // In own lists the focus moves along with the channel when moving it (key = channel).
                    // T-230 (audit C1): the key is the channel id (ownKeys); the old "id#index" changed with every move, so the moved
                    // channel was a new row and the focus did not follow it.
                    itemsIndexed(list, key = if (curList != null) { ix, ch -> ownKeys.getOrElse(ix) { ch.id + "#" + ix } } else null, contentType = { _, _ -> "ch" }) { i, ch ->
                        ChannelLine(
                            ch, clock, (if (i == 0) Modifier.focusRequester(firstChan) else Modifier)
                                .then(if (ch.id == restoreRow) Modifier.focusRequester(restoreReq) else Modifier)
                                .then(if (ch.id == backId) Modifier.focusRequester(backReq) else Modifier)
                                .then(if (i == list.lastIndex) Modifier.focusRequester(lastChan) else Modifier)
                                // Favorites: the focus follows a channel that was just moved
                                .then(if (sel == FAV_CAT) Modifier.followFav(ch.id) else Modifier), curList,
                            onNewList = { newList(ch.id) },
                            onFocus = { focusTarget = ch; inChannels = true; chanFocusIdx = i; chanMemo[sel] = ch.id; plScope.launch { holdJump(chanState, i) } },
                            variants = variantsOf[ch.id].orEmpty(),
                            favShown = if (sel == FAV_CAT) list else null,
                            onSearch = if (findBar) ({ openFind() }) else null,
                            allChannels = if (bundleOn && General.bundleAll) live else null,
                            onVariant = { v ->
                                val zap = LiveBundleLogic.zapList(list, ch, v, variantsOf[ch.id].orEmpty())
                                LiveVariantPick.last = if (zap !== list) v.id to ch.id else null
                                ZapContext.list = zap; ZapContext.key = sel; LiveMemory.setSel(ctx, sel); onOpen(v)
                            }
                        ) {
                            if (addList != null) {
                                val has = ch.id in addList.ids
                                if (has) ChannelLists.remove(ctx, addList.id, ch.id) else ChannelLists.add(ctx, addList.id, ch.id)
                                AppToast.show(ctx, (if (has) Lang.tr("Entfernt: ") else Lang.tr("Hinzugefügt: ")) + ch.title)
                            } else if (sel == LIVE_REC) onPlayNow(ch)   // Recording: play like a movie (seekable)
                            else { ZapContext.list = list; ZapContext.key = sel; LiveMemory.setSel(ctx, sel); onOpen(ch) }
                        }
                    }
                }
            }
            // Right: what is on the selected channel
            // T-394: held upright there is no room for it; the search then has its field above the list
            if (!Design.narrow) Box(Modifier.weight(panelShare).fillMaxHeight().padding(start = dpx(20), end = dpx(40), top = dpx(if (searching) 70 else 150))) {
                if (searching) Column(Modifier.fillMaxSize()) {
                    // Compact info on top, then the input field directly above the keyboard (the field has room, the info is smaller)
                    Box(Modifier.weight(1f).fillMaxWidth()) { FocusedNowPanel(focusedState, list.firstOrNull(), clock, compact = true) }
                    Spacer(Modifier.height(10.dp))
                    // T-649: the filters stand above the field
                    if (searchOn) LiveSearchFilterRow(filters, addList == null, Modifier.fillMaxWidth().padding(bottom = 8.dp))
                    // Setting "device keyboard" (Wishbox): a normal text field opens Gboard & co. (all languages, voice input)
                    // T-224e (L6): on touch always the device keyboard, so the TV keyboard does not take the column
                    if (LiveTouchLogic.deviceKeyboard(AppSettings.systemKeyboard, isTouch())) LiveSearchField(
                        query, { query = it.take(40) }, searchHint(catsOnly), Modifier.fillMaxWidth().padding(bottom = dpx(24)), Modifier.focusRequester(kbFirst)
                    ) else {
                        LiveSearchField(query, { query = it.take(40) }, searchHint(catsOnly), Modifier.fillMaxWidth().padding(bottom = 8.dp), Modifier.focusRequester(searchReq))
                        SearchKeyboard(
                            Modifier.fillMaxWidth().padding(bottom = dpx(24)),
                            onKey = { query = (query + it).take(40) },
                            onSpace = { if (query.isNotEmpty() && !query.endsWith(" ")) query += " " },
                            onDelete = { query = query.dropLast(1) },
                            onClear = { query = "" },
                            onPhone = null, onVoice = null,
                            firstKey = kbFirst, onFocusChange = {}, onRight = { true }
                        )
                    }
                } else FocusedNowPanel(focusedState, list.firstOrNull(), clock)
            }
                    }
}
        // T-387: Live TV has no header, so the quick settings button stands alone where a header ends (free space above the info panel).
        // Right from a channel leads to it, Left or Down goes back into the page. Not in the touch search: its input field is there.
        if (LiveTouchLogic.quickButton(isTouch(), home = sel == LIVE_HOME && live.isNotEmpty(), atTop = quickOnTop, search = searching)) {
            val badge = Classifier.running && Classifier.total > 0
            QuickSettings(
                Modifier.align(Alignment.TopEnd).padding(top = dpx(16), end = dpx(36))
                    .padding(end = if (badge) HeaderRoomLogic.reserveDp(MetaBadgeWidth.value, MetaBadgeEnd.value, dpx(36).value).dp else 0.dp)
                    .onPreviewKeyEvent { e ->
                        if (e.type != KeyEventType.KeyDown || (e.key != Key.DirectionLeft && e.key != Key.DirectionDown)) false
                        else if (sel == LIVE_HOME) focusOk(firstChan)
                        else if (searching && e.key == Key.DirectionDown) focusOk(kbFirst)
                        else if (list.isEmpty() && catHits.isNullOrEmpty()) backToCategory()
                        else { enterChannels(); true }
                    },
                text = !Design.narrow
            ) { close, leave ->
                // The chosen category may not exist in the new selection of playlists: then "All channels" (the start page always exists)
                LiveQuickSettings(onPlaylist = { if (sel != LIVE_HOME) sel = LIVE_ALL }, onClose = close, onAll = { leave(); onSettings() })
            }
        }
        ask?.let { a -> NameDialog(a.title, a.initial, onDismiss = { ask = null }) { a.onSave(it); ask = null } }
    }
}

/**
 * T-224e (L7): on touch a dark scrim takes the taps and closes its dialog (before, a tap next to the card reached the list below).
 * Not on TV. Use [touchCard] on the card, so a tap inside it does not close the dialog.
 */
@Composable
internal fun Modifier.touchScrim(onClose: () -> Unit): Modifier {
    if (!isTouch()) return this
    val close by rememberUpdatedState(onClose)
    return this.pointerInput(Unit) { detectTapGestures { close() } }
}

/**
 * T-601 (S19-02, S19-03): a window that was drawn inside the page. On TV it is a real window now ([AppDialog]): the cursor cannot
 * leave it, and after closing it is where it was before. It looks the same: the content brings its own scrim, the window adds no
 * darkening and no animation. Phone and tablet keep the drawing inside the page.
 */
@Composable
internal fun PageWindow(onClose: () -> Unit, content: @Composable () -> Unit) {
    if (isTouch()) {
        androidx.activity.compose.BackHandler { onClose() }
        content()
    } else AppDialog(onClose, dim = 0f) {
        (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.setWindowAnimations(0)
        content()
    }
}

/** T-224e: the card of a dialog swallows taps that no button took, on touch only (see [touchScrim]). */
@Composable
internal fun Modifier.touchCard(): Modifier =
    if (isTouch()) this.pointerInput(Unit) { detectTapGestures { } } else this

/** Small dialog: enter a name (on-screen keyboard), save or cancel. */
@Composable
internal fun NameDialog(
    title: String, initial: String, onDismiss: () -> Unit, maxLength: Int = ChannelListLogic.MAX_NAME, label: String = "Name", onSave: (String) -> Unit
) {
    var text by remember { mutableStateOf(initial) }
    val fr = remember { FocusRequester() }
    // Focus on "Save", not in the text field: otherwise the on-screen keyboard opens immediately and "Back" first closes it, only then the window
    PageWindow(onDismiss) { CompositionLocalProvider(LocalInWindow provides true) {
    // T-230 (C2); T-601: inside the window, so the request starts when its content exists
    LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(600)) { runCatching { fr.requestFocus() }.getOrDefault(false) } }
    Box(Modifier.fillMaxSize().background(DS.Scrim).touchScrim(onDismiss), contentAlignment = Alignment.Center) {
        Column(
            Modifier.width(520.dp).touchCard().windowSurface().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            WindowTitle(title)
            Field(text, { text = it.take(maxLength) }, label, onDone = { onSave(text) }, phone = PhoneKeyboardLogic.Mode.SHARED)
            KeyGroup { group ->
                Row(group, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PillButton("Speichern", Modifier.focusRequester(fr), light = true) { onSave(text) }
                    PillButton("Abbrechen") { onDismiss() }
                }
            }
        }
    } } }
}

/** T-649: what the field of the search asks for. */
private fun searchHint(categoriesOnly: Boolean): String = if (categoriesOnly) "Kategorien suchen, z. B. EU | DE" else "Sender suchen"

@Composable
private fun CatRow(
    label: String, count: Int, selected: Boolean, modifier: Modifier,
    onFocus: () -> Unit, onRight: () -> Unit, onFav: () -> Unit, icon: AIcon? = null, raw: Boolean = false, floating: Boolean = false, onClick: () -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val focus = focusColors()
    val shape = RoundedCornerShape(DS.RadiusKey)
    // T-114 (DESIGN.md 3): focus = deep accent fill with light text, colours follow with the shared focus timing
    val bgC by animateColorAsState(
        if (floating) Accent2.copy(alpha = 0.30f) else focusFill(f), focusTween(), label = "catBg")
    val ink by animateColorAsState(if (!floating) keyCategoryInk(f, selected) else Color.White, focusTween(), label = "catInk")
    val inkMuted by animateColorAsState(if (!floating && (f || selected)) keyCategoryInk(f, selected) else Muted, focusTween(), label = "catMuted")
    FocusInkScope(f && !floating) {
        Row(
            modifier.fillMaxWidth().clip(shape)
                .focusZoom { if (floating) ThemeMath.FOCUS_SCALE_MAX else 1f }
                .background(bgC)
                .focusOutline(f && !floating, shape)
                .onFocusChanged { f = it.isFocused; if (it.isFocused) onFocus() }
                .onPreviewKeyEvent { e ->
                    if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionRight && e.nativeKeyEvent.repeatCount == 0) { onRight(); true } else false
                }
                .favKeys { onFav() }
                .tapOrHold(onLong = { onFav() }, onClick = onClick)   // T-224e (L2): long press on touch opens the category menu
                .touchTarget()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
        ) {
            Row(Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) AppIcon(icon, if (icon == AIcon.Star && !f) DS.Gold else ink, size = 17.dp)
                Text(label, color = ink, fontSize = 16.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    // T-504: with "Very large" a long name takes a second line instead of being cut
                    maxLines = if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.2f) 2 else 1, overflow = TextOverflow.Ellipsis, raw = raw)
            }
            if (floating) AppIcon(AIcon.Sliders, Accent2, size = 16.dp)
            else if (count >= 0) Text("$count", color = inkMuted, fontSize = 15.sp)
        }
    }
}

@Composable
private fun ChannelLine(item: Item, clock: LiveClock, modifier: Modifier, inList: ChList?, onNewList: () -> Unit, onFocus: () -> Unit = {}, variants: List<Item> = emptyList(), onVariant: (Item) -> Unit = {}, favShown: List<Item>? = null, onSearch: (() -> Unit)? = null, allChannels: List<Item>? = null, onClick: () -> Unit) {
    var f by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    Box {
    if (menu) {
        // T-718 (#612): the qualities of the other categories are looked for only while the menu is open, off the main thread;
        // it opens at once with those of this category. [allChannels] = null: this list is not bundled.
        val choices by produceState(variants, item.id, IdentityKey(variants), allChannels?.let { IdentityKey(it) }) {
            val all = allChannels ?: return@produceState
            val hidden = HiddenCats.list.toHashSet()
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { LiveBundleLogic.menuQualities(item, variants, all, hidden) }
        }
        ChannelMenu(item, inList, onNewList, variants, onVariant, favShown, onSearch = onSearch, choices = choices) { menu = false }
    }
    val shape = RoundedCornerShape(DS.RadiusKey)
    // Wait briefly before loading the guide data: rows that only fly past while scrolling are cancelled and cost nothing
    // While Up/Down is held no guide data is loaded: the row would grow by two lines and the list would re-measure while it scrolls
    // Start with the cached guide data: a row that comes into view is composed once with its program, not first empty
    // T-568: read again when the running show ends or the guide arrives later ([liveShows])
    val shows by liveShows(item, clock, restMs = 150)
    val epg = shows.list.orEmpty()
    // T-114 (DESIGN.md 3): the focused channel row has the deep accent fill and light text; the colours follow with the shared focus timing
    val nowE = Epg.current(epg)
    val sc by androidx.compose.animation.core.animateFloatAsState(if (f) focusScale(1.03f) else 1f, focusTween(), label = "chl")
    val kd = ChannelRowLogic.dims(General.channelRowSize)
    // T-472: read while drawing only; read in composition it composed the whole content of two rows again on every frame of the fade
    val fill = animateColorAsState(keySurface(f), focusTween(), label = "chlKey")
    FocusInkScope(f) {
        Row(
            modifier.fillMaxWidth().height(textRoom(kd.height.dp))   // fixed height: rows do not grow when guide data arrives, so the list never measures again while it scrolls
                .focusZoom(pivotX = 0f) { sc }
                .keyClip(shape) { f }
                .drawBehind { drawRect(fill.value) }
                .edgeProgress(nowE?.let { channelProgress(it) }, f)
                .focusOutline(f, shape)
                .onFocusChanged { f = it.isFocused; if (it.isFocused) onFocus() }
                .menuKeys(onMenu = { menu = true }, onLong = { menu = true })
                .tapOrHold(onLong = { menu = true }, onClick = onClick)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) { KeyChannelContent(item, epg, nowE, variants.size, kd, f) }
    }
    }
}

/** Content of a channel row in the key look: the logo up to the edge and the text lines ([ChannelRowLines]). */
@Composable
private fun RowScope.KeyChannelContent(item: Item, epg: List<EpgEntry>, nowE: EpgEntry?, variantCount: Int, d: ChannelRowLogic.Dims, f: Boolean) {
    val soft = if (f) Color.White else Muted
    KeyChannelLogo(Xmltv.logoFor(item), item.shownTitle, d.logo.dp)
    // the space at the bottom belongs to the progress line
    ChannelRowLines(item, epg, nowE, d, Color.White, soft, Modifier.weight(1f).padding(bottom = DS.EdgeProgress)) {
        val lq = remember(item.id, LiveQuality.version) { LiveQuality.get(item.id) ?: item.quality }
        if (lq != null) KeyMark(if (d.nextLine) lq else ChannelRowLogic.shortQuality(lq), soft)
        if (variantCount > 1) KeyMark("+" + (variantCount - 1), soft)
        if (Catchup.version >= 0 && Catchup.has(item)) AppIcon(AIcon.Catchup, if (f) Color.White else Accent2, size = d.icon.dp)
        if (DeadLinks.count >= 0 && DeadLinks.isDead(item.url)) AppIcon(AIcon.Warning, if (f) Color.White else DS.Warning, size = d.icon.dp)
        if (Library.isFav(item.id)) AppIcon(AIcon.Star, if (f) Color.White else DS.Gold, size = d.icon.dp)
    }
}

/** Share of the running show that is over. */
internal fun channelProgress(e: EpgEntry): Float =
    ((System.currentTimeMillis() / 1000 - e.start).toFloat() / (e.end - e.start).coerceAtLeast(1)).coerceIn(0f, 1f)

/**
 * T-399: the lines of a channel row, also used by the channel list of the player. The channel name has the first line to itself;
 * the running show stands below with its time; [marks] (quality, versions, archive, favorite) sit at the end of the last line.
 */
@Composable
internal fun ChannelRowLines(
    item: Item, epg: List<EpgEntry>, nowE: EpgEntry?, d: ChannelRowLogic.Dims, titleInk: Color, soft: Color, modifier: Modifier,
    weight: FontWeight = FontWeight.Bold, marks: @Composable RowScope.() -> Unit
) {
    val nextE = if (nowE != null && d.nextLine) epg.firstOrNull { it.start >= nowE.end } else null
    val three = nowE != null && d.nextLine
    // T-472: formatting a clock time is not repeated each time the row gains or loses the focus
    val time = remember(nowE, General.timeFmt, General.sys24, General.tzId) { nowE?.let { ChannelRowLogic.time(hhmm(it.start), hhmm(it.end)) }.orEmpty() }
    val next = remember(nextE, General.timeFmt, General.sys24, General.tzId) { nextE?.let { "${hhmm(it.start)}  ${it.title}" }.orEmpty() }
    Column(modifier) {
        Text(raw = true, text = item.shownTitle, color = titleInk, fontSize = d.title.sp, fontWeight = weight, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                raw = true, text = nowE?.title ?: item.group, color = if (nowE != null) titleInk else soft, fontSize = d.epg.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
            )
            if (nowE != null) Text(raw = true, text = time, color = soft, fontSize = 12.sp, style = TNUM, maxLines = 1)
            if (!three) marks()
        }
        if (three) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                raw = true, text = next, color = soft, fontSize = 12.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
            )
            marks()
        }
    }
}

/** Outline mark in a channel row (quality, number of variants). */
@Composable
private fun KeyMark(text: String, ink: Color) = Text(
    raw = true, text = text, color = ink, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1,
    modifier = Modifier.border(DS.Line, ink.copy(alpha = 0.6f), RoundedCornerShape(DS.RadiusSign)).padding(horizontal = 4.dp)
)

/** Logo field of a channel row in the key look: full height at the left edge. Plain parameters, so a focus change skips it. */
@Composable
private fun KeyChannelLogo(logo: String?, title: String, width: Dp) {
    LogoPlate(Modifier.width(width).fillMaxHeight(), DS.Overlay1) {
        if (logo != null) AsyncImage(logo, null, Modifier.fillMaxSize().padding(6.dp), contentScale = ContentScale.Fit)
        else Text(raw = true, text = title.take(2).uppercase(), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

/** Logo of a channel row. Own composable with plain String parameters, so a focus change of the row skips it (no new image request). */
@Composable
internal fun ChannelLogo(logo: String?, title: String, size: Dp) {
    LogoPlate(Modifier.size(size).clip(RoundedCornerShape(DS.RadiusCard)), DS.Overlay2) {
        if (logo != null) AsyncImage(logo, null, Modifier.fillMaxSize().padding(6.dp), contentScale = ContentScale.Fit)
        else Text(raw = true, text = title.take(2).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
    }
}

/**
 * Menu of a channel (menu key or hold OK): favorite, own lists (add/remove),
 * move within the list, new list. [onNewList] = null hides "New channel list" (player).
 */
@Composable
fun ChannelMenu(item: Item, inList: ChList?, onNewList: (() -> Unit)?, variants: List<Item> = emptyList(), onVariant: (Item) -> Unit = {}, favShown: List<Item>? = null, beforeUnfav: () -> Unit = {}, onSearch: (() -> Unit)? = null, choices: List<Item> = variants, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val acts = ArrayList<Triple<String, AIcon?, () -> Unit>>()
    // Quality variants: pick one to play (best first). [choices] may hold more than the row's [variants] (T-718)
    if (choices.size > 1) for (v in choices) acts.add(Triple(Lang.tr("Qualität") + ": " + (v.quality ?: v.title), AIcon.Play) { onVariant(v) })
    acts.add(Triple(if (Library.isFav(item.id)) "Aus Favoriten entfernen" else "Zu Favoriten", AIcon.Star) { toggleFavKeepingCursor(Library.isFav(item.id), beforeUnfav) { Library.toggleFav(ctx, item.id) } })
    // In the favorites category of the Live tab: move the channel (favShown = the favorites on screen)
    if (favShown != null) acts.addAll(favMoveActions(ctx, item, favShown))
    if (inList != null) {
        acts.add(Triple("Nach oben", AIcon.Up) { ChannelLists.move(ctx, inList.id, item.id, -1) })
        acts.add(Triple("Nach unten", AIcon.Down) { ChannelLists.move(ctx, inList.id, item.id, 1) })
        acts.add(Triple("Aus „${inList.name}“ entfernen", AIcon.Close) { ChannelLists.remove(ctx, inList.id, item.id) })
    }
    for (l in ChannelLists.lists.toList()) {
        if (l.id == inList?.id) continue
        if (item.id in l.ids) acts.add(Triple("In „${l.name}“ – entfernen", AIcon.Check) { ChannelLists.remove(ctx, l.id, item.id) })
        else acts.add(Triple("Zu „${l.name}“", AIcon.Plus) { ChannelLists.add(ctx, l.id, item.id) })
    }
    if (onNewList != null) acts.add(Triple("Neue Senderliste …", AIcon.Plus, onNewList))
    // T-532: own fallback channels, chosen in two steps: on this channel, then in the menu of the other one
    val own = LiveFallbacks.entries(ctx, item.id)
    PlaybackPrefs.init(ctx)
    val choosing = LiveFallbacks.choosing
    fun toast(text: String) = AppToast.show(ctx, Lang.tr(text))
    if (choosing != null && choosing.first != item.id) acts.add(0, Triple("Als Fallback für „${choosing.second}“", AIcon.Plus) {
        LiveFallbacks.add(ctx, choosing.first, item.id, item.title)
        LiveFallbacks.choosing = null
        toast("Fallback gespeichert")
    })
    if (choosing?.first == item.id) acts.add(Triple("Fallback-Auswahl abbrechen", AIcon.Close) { LiveFallbacks.choosing = null })
    else if (own.size < LiveFallbackLogic.MAX_OWN) acts.add(Triple("Fallback-Sender wählen", AIcon.Plus) {
        LiveFallbacks.choosing = item.id to item.title
        toast(if (PlaybackPrefs.autoFallback && PlaybackPrefs.liveFallback) "Jetzt beim Ersatzsender das Menü öffnen"
        else "Jetzt beim Ersatzsender das Menü öffnen. Zum Wechseln „Live TV: bei Ruckeln andere Qualität“ einschalten.")
    })
    for ((id, title) in own) acts.add(Triple("Fallback „$title“ entfernen", AIcon.Close) { LiveFallbacks.remove(ctx, item.id, id) })
    // #210: this channel plays at start (with "Play last channel at start" on)
    acts.add(Triple(if (General.startChannel == item.id) "Startsender entfernen" else "Als Startsender festlegen", AIcon.Play) {
        General.setStartChannel(ctx, StartChannelLogic.toggle(General.startChannel, item.id))
    })
    // T-153: tie the channel to any channel of the TV guide by hand
    acts.add(Triple(if (Xmltv.manualFor(item) != null) "TV-Guide wählen (eigene Wahl) …" else "TV-Guide wählen …", AIcon.Edit) { EpgPicker.open(item, variants) })
    // T-728 (#555): own time offset of the guide
    acts.add(Triple(Lang.tr("Zeitversatz im TV-Guide") + (Xmltv.offsetOf(item).takeIf { it != 0 }?.let { " (" + EpgOffsetLogic.label(it) + ")" } ?: "") + " …", AIcon.Edit) { EpgPicker.openOffset(item, variants) })
    // T-703: an own logo by address
    acts.add(Triple("Eigenes Logo …", AIcon.Edit) { ChannelLogos.asking = (listOf(item) + variants).distinctBy { it.id } })
    // T-636: from any row; last, so the other entries keep their place
    if (onSearch != null) acts.add(Triple("Sender suchen", AIcon.Search, onSearch))
    OptionPopup(acts.map { it.first }, -1, onClose, acts.map { it.second }) { i -> onClose(); acts[i].third() }
}

/**
 * T-601 (S19-03): remembers the element that has the cursor, to give it back when something drawn over the page has taken it.
 * The element is found again by its id, so one that is gone by then is simply not found.
 */
internal class CursorPlace(private val view: android.view.View) {
    private var id: Int? = null

    private fun find(match: (SemanticsNode) -> Boolean): SemanticsNode? {
        val root = (view as? RootForTest)?.semanticsOwner?.unmergedRootSemanticsNode ?: return null
        fun walk(n: SemanticsNode): SemanticsNode? = if (match(n)) n else n.children.firstNotNullOfOrNull { walk(it) }
        return walk(root)
    }

    fun keep() { id = find { it.config.getOrNull(SemanticsProperties.Focused) == true }?.id }

    /** False when there is nothing to return to or the element did not take the cursor. */
    fun giveBack(): Boolean {
        val want = id ?: return false
        return find { it.id == want }?.config?.getOrNull(SemanticsActions.RequestFocus)?.action?.invoke() == true
    }
}

@Composable
internal fun rememberCursorPlace(): CursorPlace {
    val view = androidx.compose.ui.platform.LocalView.current
    return remember(view) { CursorPlace(view) }
}

/**
 * Reminder while the app is open (also in the player): "In 5 min: Tagesschau · Das Erste" with Switch/Close.
 * Disappears by itself after a minute.
 */
@Composable
fun ReminderCard(r: Reminder, modifier: Modifier, onClose: () -> Unit, onSwitch: () -> Unit) {
    val fr = remember { FocusRequester() }
    var nowSec by remember { mutableLongStateOf(System.currentTimeMillis() / 1000) }
    // T-601: closing gives the cursor back to where it was, unless it has left the card in the meantime
    val place = rememberCursorPlace()
    var held by remember { mutableStateOf(false) }
    fun close() { if (held) place.giveBack(); onClose() }
    androidx.activity.compose.BackHandler { close() }
    LaunchedEffect(r.key) {
        kotlinx.coroutines.delay(150)
        if (!held) place.keep()
        focusSoon(FocusSwapLogic.waitMs(600)) { runCatching { fr.requestFocus() }.getOrDefault(false) }
        repeat(4) { kotlinx.coroutines.delay(15_000); nowSec = System.currentTimeMillis() / 1000 }
        close()
    }
    // T-114 (DESIGN.md 4.4): window surface with a hairline instead of an accent frame
    KeyGroup { group ->
        Row(
            modifier.then(group).onFocusChanged { held = it.hasFocus }.widthIn(max = 760.dp).windowSurface().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AppIcon(AIcon.Bell, Accent2, size = 30.dp)
            Column(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(raw = true, text = Reminders.whenText(r, nowSec), color = Accent2, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(raw = true, text = r.title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(raw = true, text = r.chTitle, color = Muted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            PillButton("Umschalten", Modifier.focusRequester(fr), light = true) { onSwitch() }
            PillButton("Schließen") { close() }
        }
    }
}


/** Start in the Live TV area: last watched, favorites and a row of channels per genre. */
@Composable
private fun LiveHome(live: List<Item>, genres: Map<String, List<Item>>, favs: List<Item>, firstReq: FocusRequester, state: LazyListState, onOpen: (Item, List<Item>) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // T-069: one pass that keeps only the watched channels, instead of a map of every channel on each visit
    val recent = remember(IdentityKey(live), History.ids.size, ChannelData.version) { Parental.filter(ScreenCacheLogic.inOrder(History.ids.toList(), live) { it.id }).take(24) }
    val rows = ArrayList<Pair<String, List<Item>>>()
    if (recent.isNotEmpty()) rows.add("Zuletzt gesehen" to recent)
    if (favs.isNotEmpty()) rows.add("Favoriten" to favs.take(40))
    // T-640: these rows are the start of a genre; each is grouped when it is composed. Recent channels and favorites stay as they are
    val whole = HashSet<Int>()
    for ((k, l) in genres) { whole.add(rows.size); rows.add((LiveGenre.byKey(k)?.label ?: k) to l) }
    if (rows.isEmpty()) { whole.add(0); rows.add("Alle Sender" to live) }
    // T-266: row titles can repeat (a genre label equal to "Favoriten"): unique keys, a duplicate key would crash the list
    val rowKeys = LazyKeysLogic.unique(rows.map { it.first })
    LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = PaddingValues(bottom = 48.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(rows, key = { i, _ -> rowKeys[i] }, contentType = { _, _ -> "row" }) { ri, r ->
            val bundle = General.bundleLive
            val genre = ri in whole
            val cards = remember(IdentityKey(r.second), genre, bundle) { if (genre) HomeLiveRowLogic.genre(r.second, bundle) else r.second }
            Column {
                Text(r.first, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp, top = 12.dp))
                androidx.compose.foundation.lazy.LazyRow(
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    itemsIndexed(cards, key = { i, c -> c.id + "#" + i }, contentType = { _, _ -> "ch" }) { i, c ->
                        // W-009: in "Recently watched" a long OK removes the channel from the history (e.g. adult channels)
                        val onLong: (() -> Unit)? = if (r.second === recent) ({ removeRecent(ctx, c) }) else null
                        LiveCard(c, { onOpen(c, cards) }, Modifier.width(260.dp).then(if (ri == 0 && i == 0) Modifier.focusRequester(firstReq) else Modifier), onLong, colored = LiveSettings.cardColors)
                    }
                }
            }
        }
    }
}

/** W-009: removes a channel from "Recently watched" (long OK on the card). Playing it again adds it back. */
internal fun removeRecent(ctx: android.content.Context, item: Item) {
    History.remove(ctx, item.id)
    AppToast.show(ctx, Lang.tr("Aus „Zuletzt gesehen“ entfernt"))
}
