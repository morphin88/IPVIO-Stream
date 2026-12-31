package com.ipvio.stream

import androidx.compose.animation.animateColorAsState
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object SearchState {
    var query by mutableStateOf("")
    /** Quick filter: 0 all, 1 movies, 2 series, 3 live TV, 4 sports hub. Survives switching between keyboard and results. */
    var filter by mutableIntStateOf(0)
}

/** T-276f/g: the switch of each hub ([AnimeHubLogic.VIEW_NAMES]); kept while the app runs, not stored. */
private object HubViews {
    var anime by mutableIntStateOf(AnimeHubLogic.ALL)
    var kids by mutableIntStateOf(AnimeHubLogic.ALL)
}

/** Titles of the big picture per area (tab) with the candidate ids they were picked from. */
private object HeroCache {
    val byTab = HashMap<Int, Pair<List<String>, List<Item>>>()
    /** T-285e: the tab whose titles the big picture shows now (-1: none yet) */
    var shownTab = -1
    /** T-734: the day those titles were picked for */
    var shownDay = -1L
}

/** T-734: today's number for the choice of the big picture. */
private fun heroToday(): Long = System.currentTimeMillis().let { HeroPickLogic.day(it, java.util.TimeZone.getDefault().getOffset(it)) }

private object HomeReturn {
    var returning = false
}

/**
 * T-069b: results of the home screen's background lookups for the last inputs (compared by object), kept when the screen is
 * built again (back from the player, a title list or the search): the "Because you watched" row is there
 * at once instead of appearing late and pushing the rows down. A new playlist or new home data gives a new [HomeData.build],
 * so the lookup runs again as before (T-574: not the lookup by id, which stays the same object for the same list).
 */
private object HomeLookCache {
    class Because(val srcIds: List<String>, val build: Any, val row: Pair<Item, List<Item>>?)
    @Volatile var because: Because? = null
}

/** Last adopted genre state and trend list – kept when leaving the home screen. */
private object HomeVer {
    var value = -1
    var trend: Set<String> = emptySet()
    /** T-498: the step of the smart collections the Home screen took over last. */
    var colls = -1
}

/**
 * T-578: the first full build waits a moment for the rule "Show anime / kids titles only in the hub" ([HubHide]) when it is switched on.
 * Before, the build could run without the rule and then a second time, and the hidden titles could show in between.
 */
private object HubRuleWait {
    private var done = false
    suspend fun once(ctx: Context) {
        if (done) return
        if (!HubHide.active && withContext(BgWork.io) { SmartCatSettings.settings(ctx).let { s -> MetaRepo.enabled().let { s.hidesAnime(it) || s.hidesKids(it) } } })
            withTimeoutOrNull(HomeWorkLogic.HUB_RULE_WAIT_MS) { snapshotFlow { HubHide.version }.first { HubHide.active } }
        done = true
    }
}

private const val SORT_NEW = 0
private const val SORT_RATING = 2
private const val SORT_PLAYLIST = 8

private fun ipvioGroups(list: List<Item>): Map<String, List<Item>> =
    GenreLogic.groups(list) { item -> MetaRepo.cached(item)?.let { Genres.categoriesOf(it) } ?: emptyList() }   // T-291a: same rule, in GenreLogic

/** T-099: each category with one entry per title across languages (same map when nothing changes). */
private fun mergeGroups(g: Map<String, List<Item>>, merge: (List<Item>) -> List<Item> = { LangVersions.merge(it) }): Map<String, List<Item>> {
    var changed = false
    val out = LinkedHashMap<String, List<Item>>(g.size)
    for ((k, v) in g) { val m = merge(v); if (m !== v) changed = true; out[k] = m }
    return if (changed) out else g
}


private fun providerGroups(list: List<Item>): Map<String, List<Item>> =
    GroupIndexLogic.byGroup(list, { it.group }, PlaylistStore.catOrder)   // T-264: same result as groupBy + sort by catOrder, one pass

/**
 * T-264 (R3): the live channels of a list and their index (channels per provider group), kept for the last list. A rebuild of the
 * home data that did not change the list or the category order (genre progress, trending, adult filter, start page switch) takes
 * both from here instead of splitting the list and grouping every live channel again.
 */
private class LiveHomeIndex(val live: List<Item>, val index: GroupIndex<Item>)

/** T-289: the live channels read from the database over the home snapshot, with their index and a lookup by id (built in the background). */
private class LiveEarly(val idx: LiveHomeIndex, val byId: Map<String, Item>)

private object LiveHomeCache {
    private val last = LastResults<LiveHomeIndex>(max = 1)

    fun build(all: List<Item>, order: Map<String, Int>): LiveHomeIndex {
        val live = ArrayList<Item>()
        for (i in all) if (i.kind == Kind.LIVE) live.add(i)
        return LiveHomeIndex(live, GroupIndex.build(live, { it.group }, order))
    }

    /** The index of [all] for [order]; the category order is compared by content, so an equal order read again is no change. */
    fun get(all: List<Item>, order: Map<String, Int>): LiveHomeIndex = last.get(all, order) { build(all, order) }

    fun clear() = last.clear()
}

/**
 * T-574: the lookup by id of a list, kept for the last list. Before, every rebuild of the home data (genre progress, trending,
 * the metadata index) made an equal new map, and the screen compared the two title by title, in up to six places at every recomposition.
 */
private object ByIdCache {
    private val last = LastResults<Map<String, Item>>(max = 1)
    fun get(all: List<Item>): Map<String, Item> = last.get(all) { all.associateBy { it.id } }
    fun clear() = last.clear()
}

/**
 * Everything the home screen derives from the playlist. Computed on a background thread (with 100,000+ titles
 * this takes noticeable time); the UI shows the previous state or the loading skeleton meanwhile.
 */
private class HomeData(
    val live: List<Item>, val movies: List<Item>, val series: List<Item>,
    val liveP: Map<String, List<Item>>, val movieP: Map<String, List<Item>>, val seriesP: Map<String, List<Item>>,
    val movieG: Map<String, List<Item>>, val seriesG: Map<String, List<Item>>,
    val topM: List<Item>, val topS: List<Item>, val byId: Map<String, Item>, val trendItems: List<Item>,
    val genresOk: Boolean,
    /** Movies/series for the home rows: without adult titles when Parental control > "never on the home pages" is on. */
    val rowMovies: List<Item> = movies, val rowSeries: List<Item> = series,
    /** T-285c: built from the home snapshot (part of the playlist) while the full list is not there yet. */
    val partial: Boolean = false,
    /** T-291c: the genres of this list come from the database (more than 60,000 movies and series), not from [movies] / [series]. */
    val genresDb: Boolean = false,
    /** T-276i: the lists the hubs are made of: [rowMovies] / [rowSeries] and the trending titles before hub titles are hidden. */
    val hubMovies: List<Item> = rowMovies, val hubSeries: List<Item> = rowSeries, val hubTrend: List<Item> = trendItems,
    /** T-574: the row "Recently added" from the list in memory (#125, #219), chosen here in the background, not while drawing. */
    val newMovies: List<Item> = emptyList(), val newSeries: List<Item> = emptyList(),
    /** T-663: the cards of the rows of [movieG] / [seriesG], newest first as on their "Show all" page; chosen here in the background. */
    val movieNew: Map<String, List<Item>> = emptyMap(), val seriesNew: Map<String, List<Item>> = emptyMap(),
    /** T-574: a new object for every build of the home data (see [HomeLookCache]). */
    val build: Any = Any()
)

/** The row "Recently added" of [list]: dated newest first, undated spread over the categories (#125, #219). */
private fun newRow(list: List<Item>): List<Item> = RecentSortLogic.homeRowN(list, HomeDb.NEW_ROW, { it.added }) { it.group }

/** T-578: one build of the home data at a time, for the screen and the categories page. */
private val homeBuilds = HomeWorkLogic.OneAtATime()

/** [step]: called between the parts; ends a build nobody waits for any more (T-578, [HomeWorkLogic.OneAtATime]). */
private suspend fun buildHome(all: List<Item>, ipvioWanted: Boolean, trend: Set<String>, noAdult: Boolean = false, dbTotal: Int? = null, liveCached: Boolean = true, partial: Boolean = false, step: suspend () -> Unit): HomeData {
    val moviesEvery = ArrayList<Item>(); val seriesEvery = ArrayList<Item>()
    for (i in all) when (i.kind) { Kind.MOVIE -> moviesEvery.add(i); Kind.SERIES -> seriesEvery.add(i); Kind.LIVE -> {} }
    // T-276i: everything below is Movies, Series and Home: without the hidden hub titles. byId and the hubs keep them.
    val movies0 = HubHide.filter(moviesEvery); val series0 = HubHide.filter(seriesEvery)
    // T-264: live channels and their groups come from the index of this list (see LiveHomeCache); the categories page asks without the cache
    val liveIdx = if (liveCached) LiveHomeCache.get(all, PlaylistStore.catOrder) else LiveHomeCache.build(all, PlaylistStore.catOrder)
    val live = liveIdx.live
    step()
    // T-243 follow-up (12 Dec): a title is the same title when its normalized name and year are equal (a year-less entry joins
    // the only known year of its title). Movie lists use this key instead of Item.mk; the year is resolved over all movies.
    val titleKey = TitleYearLogic.keyFn(movies0, { it.title }, { it.year })
    // The movie lists keep one card per title and year (titleKey); the other lists keep Item.mk
    val mergeMovies: (List<Item>) -> List<Item> = { LangVersions.mergeByTitle(it, titleKey) }
    // Show the same movie in several versions (HD, 4K, …) only once; the version is chosen on the detail page (source)
    val moviesAll = PlaylistLogic.firstPerKey(movies0) { titleKey(it) + "|" + it.lang }
    step()
    // T-108 (E19): database mode: automatic genres only when the whole playlist would allow them ([dbTotal]), not the window
    // T-291c: above 60,000 titles the genres are built from the database (HomeDb.lists / HomeDb.genres), for the detected titles
    val genresDb = MetaRepo.enabled() && HomeDbLogic.genresFromDatabase(dbTotal, Classifier.MAX_TITLES)
    val genresOk = genresDb || (MetaRepo.enabled() && Classifier.supported(moviesAll.size + series0.size) &&
        HomeDbLogic.genresAllowed(moviesAll.size + series0.size, dbTotal, Classifier.MAX_TITLES))
    val ipvio = ipvioWanted && genresOk && !genresDb
    // Provider categories keep everything; private categories (T-028) are left out of "All", genres, rows and Top lists
    // T-099: inside a category the same title in several languages is shown once (categories of one language stay as they are)
    // T-243 (issue #220): a provider category lists every title it holds, once per title and language. Before, the rule ran over
    // the whole playlist, so a title first listed in an earlier category was missing from this one (65 instead of 619 in 4K).
    // The same title in another category is listed there too; inside one category it is still shown once (LangVersions.merge)
    val movieP = mergeGroups(providerGroups(CategoryTitlesLogic.firstPerKeyInGroup(movies0, { it.group }) { titleKey(it) + "|" + it.lang }), mergeMovies)
    step()
    // Home rows by provider category keep the whole-playlist rule (unchanged by T-243)
    val movieGlobalP = mergeGroups(providerGroups(moviesAll), mergeMovies)
    step()
    val seriesP = mergeGroups(providerGroups(series0))
    step()
    // T-099: rows, genres, Top lists, "Popular" and "All": one card per title across languages (the app language first);
    // the other languages are on the detail page. T-243 follow-up: one card per title and year (titleKey)
    val movies = mergeMovies(PrivateCats.filter(moviesAll))
    val series = LangVersions.merge(PrivateCats.filter(series0))
    step()
    // Home rows never show adult titles if wanted; categories, "All movies" and Live TV keep them (whoever looks finds them there)
    val rm = if (noAdult) movies.filterNot { ParentalLogic.isAdult(it.group, it.title) } else movies
    val rs = if (noAdult) series.filterNot { ParentalLogic.isAdult(it.group, it.title) } else series
    // T-099: the trending list matches by title only, so a title is taken once (also when the provider gives versions with
    // different years)
    val trendItems = HomeDbLogic.trendOf(rm, rs, trend)
    val rowMP = if (rm === movies) movieGlobalP else providerGroups(rm)
    val rowSP = if (rs === series) seriesP else providerGroups(rs)
    step()
    // T-276i: only while something is hidden the hubs need their own lists
    // T-552: the movies with a title key made of every movie (titleKey only knows the ones shown on Movies and Home)
    fun hubRows(l: List<Item>) = if (noAdult) l.filterNot { ParentalLogic.isAdult(it.group, it.title) } else l
    val hm = if (movies0.size == moviesEvery.size) rm else
        hubRows(HubMoviesLogic.movies(moviesEvery, { it.title }, { it.year }, { it.lang }, PrivateCats::filter, LangVersions::mergeByTitle))
    val hs = if (series0.size == seriesEvery.size) rs else hubRows(LangVersions.merge(PrivateCats.filter(seriesEvery)))
    val ht = if (hm === rm && hs === rs) trendItems else HomeDbLogic.trendOf(hm, hs, trend)
    step()
    val movieG = if (ipvio) ipvioGroups(rm) else rowMP
    val seriesG = if (ipvio) ipvioGroups(rs) else rowSP
    step()
    val movieNew = RecentSortLogic.groupRows(movieG) { it.added }
    val seriesNew = RecentSortLogic.groupRows(seriesG) { it.added }
    step()
    val topM = topRated(rm)
    val topS = topRated(rs)
    step()
    return HomeData(
        live, movies, series, liveIdx.index.groups, movieP, seriesP,
        movieG, seriesG, topM, topS, if (liveCached) ByIdCache.get(all) else all.associateBy { it.id }, trendItems, genresOk, rm, rs, partial, genresDb, hm, hs, ht,
        newRow(rm), newRow(rs), movieNew, seriesNew
    )
}

/**
 * T-287: the title [id] of a home snapshot row read from the playlist database while the full list is not in memory yet:
 * the shown language choice, parental control, broken-title and ignored-category filters ([DbMatch.byId]) and the private
 * categories apply, series come with their episodes. Null when the title is not there or not shown. Background thread only.
 */
private fun snapshotTitle(id: String): Item? {
    val i = DbMatch.byId(id) ?: return null
    return PrivateCats.filter(listOf(i)).firstOrNull()
}

/** The categories page of movies (tab 1) or series (tab 2) from the computed home data. */
private suspend fun catReqOf(ctx: Context, tab: Int, data: HomeData, builtFor: CatStamp = catStamp(), made: CatContent = catContent()): CatReq {
    val vodBase = if (tab == 1) data.movies else data.series
    // T-287: over the home snapshot (a part of the playlist) neither the genres nor the imported lists are built: they would show only those titles
    val g: Map<String, List<Item>> = if (!data.genresOk || data.partial) emptyMap()
    else if (data.genresDb) {
        // T-291c: above 60,000 titles: the lists of the Home data when they hold the genres, else read now (titles without a genre are left out)
        val kind0 = if (tab == 1) Kind.MOVIE else Kind.SERIES
        val cached = HomeDb.cached(data)?.let { if (tab == 1) it.genM else it.genS }
        cached ?: withContext(BgWork.io) { runCatching { HomeDb.genres(kind0, Parental.adultOffHome) }.getOrNull() } ?: emptyMap()
    } else withContext(Dispatchers.Default) { ipvioGroups(vodBase) }
    // Own imported lists (Letterboxd, Trakt, MyAnimeList) come first, next to the genres
    val kind = if (tab == 1) Kind.MOVIE else Kind.SERIES
    val imported = if (data.partial) emptyMap() else ImportedLists.groups(ctx, kind, data.byId)
    val prov0 = if (tab == 1) data.movieP else data.seriesP
    // T-108e (E16): in the database mode every category of the playlist comes from the database (memory holds the window)
    val db = if (PlaylistStore.dbKey != null) withContext(BgWork.io) { runCatching { dbProvider(ctx, kind, prov0) }.getOrNull() } else null
    val prov = db?.first ?: prov0
    val vodNoun = if (tab == 1) "Filme" else "Serien"
    // T-276d: the smart collections follow the genres (source "Auto genres"); none while they are off
    val colls = if (data.partial) emptyMap() else SmartCatTitles.get(ctx, data, data.rowMovies, data.rowSeries, Parental.adultOffHome).of(kind)
        .mapKeys { SmartCatTexts.name(it.key) }
    return CatReq("$vodNoun · Kategorien", imported + g + colls, imported + prov, SORT_NEW, area = if (tab == 1) CatOrder.MOVIE else CatOrder.SERIES,
        counts = db?.second ?: emptyMap(), dbKind = if (db != null) kind else null, builtFor = builtFor, made = made)
}

/** T-659: what a categories page is built from now. Read before building, so a change meanwhile builds it again. */
private fun catStamp() = CatStamp(AreaSource.version, PlaylistStore.sourceNames)

/** T-732: what there is to show now (all state, so a flow follows it). Read before building, as [catStamp]. */
internal fun catContent() = CatContent(Classifier.version, SmartCatFetch.version, PlaylistStore.channels.let { if (it.isEmpty()) 0 else System.identityHashCode(it) })

/**
 * T-108e (E16): the provider categories of [kind] in the database mode: every category of the database in the provider's
 * order and the user's category order ([PlaylistStore.catOrder], as [providerGroups]), without the categories the in-memory
 * list leaves out (ignored categories; adult categories with parental control). Each maps to its titles in the window, or to
 * one placeholder card of the category ([CatPlaceholder]); the counts are the database's. Null without a database.
 */
private fun dbProvider(ctx: Context, kind: Kind, window: Map<String, List<Item>>): Pair<Map<String, List<Item>>, Map<String, Int>>? {
    val cat = PlaylistStore.catalog(ctx) ?: return null
    // T-108 (E16): cards per category (as the old path) once counted in the background, until then entries of the shown languages
    val shown = DbCats.shown(ctx, cat, kind)
    val m = LinkedHashMap<String, List<Item>>(shown.size * 2)
    val counts = HashMap<String, Int>(shown.size * 2)
    for ((c, n) in shown) {
        m[c.name] = window[c.name] ?: listOf(CatPlaceholder.of(kind, c.name))
        counts[c.name] = n
    }
    return m to counts
}

/**
 * T-098: the categories page again for the current playlist selection of the section (1 movies, 2 series), used when the
 * selection is changed on the categories page itself (the home screen is not composed then). Same steps as the home screen.
 */
internal suspend fun catReqFor(ctx: Context, tab: Int): CatReq {
    val stamp = catStamp()
    val made = catContent()
    val data = withContext(Dispatchers.Default) {
        val raw = PlaylistStore.channels
        val ks = AreaSource.sources(ctx, tab)
        val all = AreaCache.get(raw, tab, ks)
        homeBuilds.run { step -> buildHome(all, AppSettings.ipvioFilter, HomeVer.trend, Parental.adultOffHome, PlaylistStore.dbVodTotal, liveCached = false, step = step) }
    }
    return catReqOf(ctx, tab, data, stamp, made)
}

/**
 * Applies the user's category order ([CatOrder]) and ignored categories ([IgnoredGroups]) to the provider groups, so the
 * home rows match the category page. Genre groups ([g] is not [provider]) are left as they are.
 */
private fun orderedGroups(g: Map<String, List<Item>>, provider: Map<String, List<Item>>, area: String, kind: Kind): Map<String, List<Item>> {
    if (g !== provider) return g
    val names = g.keys.filter { !IgnoredGroups.has(IgnoredGroups.groupKey(kind, it)) }
    return CatOrder.sorted(area, names).associateWith { g.getValue(it) }
}

/**
 * The home data is rebuilt when only the genre progress changed (every 45 s while genres are detected); the live channels are the
 * same then. Reusing the previous list objects lets Live TV keep its cached genres and bundles instead of recomputing them on the
 * main thread while it is open. T-574: the rows and categories of movies and series are kept the same way ([HomeRowsKeepLogic]).
 */
private fun keepLiveLists(d: HomeData, prev: HomeData?): HomeData {
    if (prev == null) return d
    val live = if (sameItems(d.live, prev.live)) prev.live else d.live
    val liveP = if (d.liveP === prev.liveP) prev.liveP else if (d.liveP.size == prev.liveP.size && d.liveP.keys.zip(prev.liveP.keys).all { (a, b) -> a == b } &&
        d.liveP.all { (k, l) -> sameItems(l, prev.liveP[k]) }) prev.liveP else d.liveP
    val m = HomeRowsKeepLogic.keep(HomeRowsKeepLogic.Groups(d.movieG, d.movieP), HomeRowsKeepLogic.Groups(prev.movieG, prev.movieP))
    val s = HomeRowsKeepLogic.keep(HomeRowsKeepLogic.Groups(d.seriesG, d.seriesP), HomeRowsKeepLogic.Groups(prev.seriesG, prev.seriesP))
    if (live === d.live && liveP === d.liveP && m.rows === d.movieG && m.provider === d.movieP && s.rows === d.seriesG && s.provider === d.seriesP) return d
    return HomeData(live, d.movies, d.series, liveP, m.provider, s.provider, m.rows, s.rows, d.topM, d.topS, d.byId, d.trendItems, d.genresOk, d.rowMovies, d.rowSeries, d.partial, d.genresDb, d.hubMovies, d.hubSeries, d.hubTrend,
        d.newMovies, d.newSeries,
        if (m.rows === prev.movieG) prev.movieNew else d.movieNew, if (s.rows === prev.seriesG) prev.seriesNew else d.seriesNew, d.build)
}

private fun sameItems(a: List<Item>, b: List<Item>?): Boolean = HomeRowsKeepLogic.sameEntries(a, b)

/**
 * Filtered lists per area, so the same list object comes back and [HomeCache] can recognize it (no full recompute on every tab switch).
 * T-578: only of the shown list, and only the selections used last; before, those of every earlier list stayed in memory.
 */
private object AreaCache {
    private val lists = HomeWorkLogic.ListCache<String, List<Item>>(HomeWorkLogic.AREA_LISTS)
    /** The titles of [all] from the playlists [ks]; the list itself when nothing is selected. */
    fun get(all: List<Item>, tab: Int, ks: Set<Int>): List<Item> {
        if (ks.isEmpty()) { lists.keepOnly(all); return all }
        return lists.get(all, "$tab|" + ks.sorted().joinToString(",")) { AreaSource.filter(all, tab, ks) }
    }
    fun clear() = lists.clear()
}

/** Last result: when returning to the home screen (e.g. from the detail page) nothing has to be recomputed. */
private object HomeCache {
    private var all: List<Item>? = null
    private var order: Map<String, Int>? = null
    private var want = false
    private var noAdult = false
    private var ver = -1
    private var trend: Set<String>? = null
    private var data: HomeData? = null

    @Synchronized fun get(all: List<Item>, order: Map<String, Int>, want: Boolean, ver: Int, trend: Set<String>, noAdult: Boolean): HomeData? =
        if (all === this.all && order === this.order && want == this.want && ver == this.ver && trend === this.trend && noAdult == this.noAdult) data else null

    @Synchronized fun put(all: List<Item>, order: Map<String, Int>, want: Boolean, ver: Int, trend: Set<String>, noAdult: Boolean, d: HomeData) {
        this.all = all; this.order = order; this.want = want; this.ver = ver; this.trend = trend; this.noAdult = noAdult; data = d
    }

    /** For the wait after a change: better show the previous state than an empty skeleton. */
    @Synchronized fun last(): HomeData? = data

    /** T-732: [d] was built from the list [all]. */
    @Synchronized fun madeFrom(d: HomeData, all: List<Item>): Boolean = d === data && all === this.all

    /** T-108 (F36): forget the kept Home data (it holds the whole previous list) before a database-mode reload. */
    @Synchronized fun clear() { all = null; order = null; trend = null; data = null; ver = -1 }
}

/** T-108 (F36): see [HomeCache.clear]. */
internal fun clearHomeCache() { HomeCache.clear(); LiveHomeCache.clear(); ByIdCache.clear(); AreaCache.clear() }

private val EMPTY_HOME = HomeData(
    emptyList(), emptyList(), emptyList(), emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptyMap(),
    emptyList(), emptyList(), emptyMap(), emptyList(), false
)

// T-073: one entry per TMDB title (the best-rated copy), so the same film from several provider entries shows once
private fun topRated(list: List<Item>): List<Item> {
    val scored = list.mapNotNull { i ->
        val m = MetaRepo.cached(i)
        val sc = m?.score()
        if (m != null && (m.votes >= 300 || m.tmdbId <= 0) && sc != null) Triple(i, sc, m) else null
    }.sortedByDescending { it.second }
    return TopRatedLogic.distinctByKey(scored) { t -> TopRatedLogic.keyOf(t.first.tmdb, t.third.tmdbId, t.third.isTv) }.map { it.first }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    tab: Int, onTab: (Int) -> Unit, states: List<LazyListState>,
    onOpen: (Item) -> Unit, onPlayNow: (Item) -> Unit,
    onResume: (Entry, Item) -> Unit, onBrowse: (BrowseReq) -> Unit,
    onCategories: (CatReq) -> Unit, onAdd: () -> Unit, onRestore: () -> Unit,
    // T-069b: true while a detail or person page lies on top and this screen is kept composed (not laid out, not drawn)
    hidden: Boolean = false,
    // T-285a: the start-up load of a saved playlist has not returned yet (skeleton instead of the empty state)
    startupPending: Boolean = false
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val allRaw = PlaylistStore.channels
    // Movies/series: playlist selection at the top (with several shown playlists) – only titles of this playlist
    // Selection changes or shown playlists change: recompute the source set, not on every recomposition
    val areaVer = AreaSource.version
    val areaK = remember(tab, areaVer, PlaylistStore.sourceNames, PlaylistMode.version) {
        if (tab in 1..2) AreaSource.sources(ctx, tab) else emptySet()
    }
    val allShown = remember(allRaw, areaK, tab) { AreaCache.get(allRaw, tab, areaK) }
    // T-285c: at a cold start the home page builds its rows from the home snapshot until the full list is there
    val snap = PlaylistStore.homeSnap
    val useSnap = HomeSnapshotLogic.use(
        tab, allRaw.isEmpty(), startupPending, snap != null, PlaylistStore.loading && PlaylistStore.heavy,
        PlaylistStore.langAsk != null || PlaylistStore.contentAsk != null, PlaylistStore.error != null,
        reparsing = PlaylistStore.reparse   // T-367: after a profile switch the snapshot shows while the stored list is parsed again
    )
    val all = if (useSnap && snap != null) snap else allShown
    val order = PlaylistStore.catOrder
    val collsShown = SmartCatRefreshLogic.shows(tab, hidden)
    val rowsSeen by rememberUpdatedState(collsShown)
    // Adopt genre progress at most every 45 s: every adoption recomputes rows and top lists
    var ver by remember { mutableIntStateOf(HomeVer.value.takeIf { it >= 0 } ?: Classifier.version) }
    // T-096: and only after 8 s without a key, so the rows do not change while the viewer moves through them
    // T-578: and only while a page with these rows is on the screen; Live TV, the settings and a detail page read none of it
    LaunchedEffect(Unit) {
        while (true) {
            delay(45_000)
            HomeWorkLogic.seenAndCalm({ rowsSeen }, { snapshotFlow { rowsSeen }.first { it } }) {
                while (!Calm.isCalm(CalmLogic.HOME_QUIET_MS)) delay(2_000)
            }
            if (ver != Classifier.version) { ver = Classifier.version; HomeVer.value = ver }
        }
    }
    // T-093: the stored metadata index is read right after the start: take it over at once, not at the next 45 s step
    LaunchedEffect(MetaRepo.indexReady) { if (MetaRepo.indexReady && ver != Classifier.version) { ver = Classifier.version; HomeVer.value = ver } }
    // T-285e: the stored trending list is there at the first frame (read at launch), so the big picture and the trending row
    // do not wait for TMDB and do not change when it answers
    var trend by remember { mutableStateOf(HomeVer.trend.ifEmpty { Trending.known().also { HomeVer.trend = it } }) }
    LaunchedEffect(all.isNotEmpty()) {
        if (all.isNotEmpty()) {
            trend = Trending.titles(ctx); HomeVer.trend = trend
            if (!HomeFlags.trendTimed) { HomeFlags.trendTimed = true; SpeedLog.sinceStart("S1", "trending titles received", trend.size) }
            // An old stored list is fetched again later, in a calm moment, for the next start (this session keeps its list)
            if (Trending.claimRefresh()) {
                delay(TrendingLogic.REFRESH_DELAY_MS)
                while (AppNav.playing) delay(10_000)   // not while a film or channel plays
                Calm.await()
                withContext(BgWork.io) { runCatching { Trending.refresh(ctx) } }
            }
        }
    }
    val wantIpvio = AppSettings.ipvioFilter
    val noAdult = Parental.adultOffHome
    // T-498 (H9): while the smart collections load, their steps are taken over only while Home, Movies, Series or a hub can be
    // seen and nothing plays, and after 8 s without a key, so the rows do not change under the cursor (T-276d). A change of the
    // settings counts at once
    // T-578: the steps are read in effects only: read here, each one recomposed the whole screen, also under Live TV and the settings
    var collVer by remember { mutableIntStateOf(if (collsShown || HomeVer.colls < 0) Snapshot.withoutReadObservation { SmartCatFetch.version } else HomeVer.colls) }
    SideEffect { HomeVer.colls = collVer }
    LaunchedEffect(collsShown) {
        snapshotFlow { SmartCatFetch.version }.collectLatest { fetched ->
            if (!collsShown || collVer == fetched) return@collectLatest
            while (AppNav.playing || !Calm.isCalm(CalmLogic.HOME_QUIET_MS)) delay(2_000)
            collVer = fetched
        }
    }
    // Private categories (T-028) change the rows too: their version is part of the cache key
    // T-276i: so do the hidden hub titles
    LaunchedEffect(SmartCatSettings.version, collVer, Profiles.active, MetaRepo.indexReady) {
        snapshotFlow { SmartCatFetch.ageVersion }.collectLatest { HubHide.refresh(ctx) }
    }
    val verP = ver * 1000 + PrivateCats.version + HubHide.version * 1_000_000
    val cached = HomeCache.get(all, order, wantIpvio, verP, trend, noAdult)
    // When inputs change, the previous state stays visible until the new result (produceState keeps the value)
    val dataState = produceState(cached, all, order, wantIpvio, verP, trend, noAdult) {
        // T-285g: the cached rows wait for the stored covers (read at launch, usually ready 30–60 ms later) at most 0.3 s, so
        // the rows, their info and the big picture come in one frame. Seen on a TV: when the rows came first, the first frame
        // of the rows kept the screen busy for about 0.7 s and the big picture came only then.
        if (all === snap && !MetaRepo.indexReady) withTimeoutOrNull(HomeSnapshotLogic.INDEX_WAIT_MS) { snapshotFlow { MetaRepo.indexReady }.first { it } }
        if (all !== snap && all.isNotEmpty()) HubRuleWait.once(ctx)
        value = HomeCache.get(all, order, wantIpvio, verP, trend, noAdult)
            ?: withContext(Dispatchers.Default) {
                homeBuilds.run { step -> keepLiveLists(buildHome(all, wantIpvio, trend, noAdult, PlaylistStore.dbVodTotal, partial = all === snap, step = step), HomeCache.last()) }
            }.also { if (!it.partial) HomeCache.put(all, order, wantIpvio, verP, trend, noAdult, it) }
    }
    // While recomputing: show the previous state, the loading skeleton only the very first time
    val prev = HomeCache.last()
    val data = dataState.value ?: prev?.takeIf { it.byId.isNotEmpty() && all.isNotEmpty() } ?: EMPTY_HOME
    // T-285b: also while the rows on screen were built from the empty list before the start-up load (kept by produceState until
    // the real rows are built). Before, the page showed only "Customize home" and the no-movies hint for about a second.
    // T-285c: on the other tabs also while the rows still come from the home snapshot
    // T-289: Live TV over the snapshot: the channels come from the playlist database at once (one query), not after the stored list.
    // Null while they are read, when no database is readable, or when the heap is tight: Live TV then waits for the list as before.
    val liveEarly by produceState<LiveEarly?>(null, data.partial, tab) {
        if (!HomeSnapshotLogic.liveEarlyWanted(data.partial, tab, true)) { value = null; return@produceState }
        if (value != null) return@produceState
        // The database check of the start takes about 0.25 s: a press on the Live TV key before it waits for the key (dbKey is state)
        if (PlaylistStore.dbKey == null) snapshotFlow { PlaylistStore.dbKey != null }.first { it }
        val t0 = SpeedLog.now()
        value = withContext(BgWork.io) {
            runCatching { PlaylistStore.earlyLive(ctx)?.let { l -> LiveEarly(LiveHomeCache.build(l, PlaylistStore.catOrder), l.associateBy { it.id }) } }.getOrNull()
        }
        value?.let { SpeedLog.since("U3a", "live channels read from the database", t0, it.idx.live.size, "channels") }
    }
    val computing = HomeSnapshotLogic.computing(listEmpty = all.isEmpty(), rowsEmpty = data.byId.isEmpty(), partial = data.partial, tab = tab, liveEarly = liveEarly != null)
    // T-286: U1, the first rows (from the snapshot or the whole list) are on screen; once per app process
    LaunchedEffect(computing, data.byId.isEmpty()) {
        if (!computing && data.byId.isNotEmpty()) {
            SpeedLog.milestone("U1", data.byId.size, if (data.partial) "titles (snapshot)" else "titles")
            if (StartGate.homeShownAtMs == 0L) StartGate.homeShownAtMs = android.os.SystemClock.uptimeMillis()   // T-318b
            StartGate.homeShown = true   // T-313: background jobs of a weak device may start now
            HomeMemory.noteOnce(ctx)   // T-307a: one Diagnostics line with the memory 3 s later
        }
    }
    val live = data.live
    val movies = data.movies
    val series = data.series
    val movieP = data.movieP
    val seriesP = data.seriesP
    val liveP = data.liveP
    // Provider categories follow the order / ignore settings of the category page. Only re-sorts the map keys when
    // CatOrder or IgnoredGroups change (cheap, not per recomposition); genre groups keep their own order.
    CatOrder.init(ctx)
    val catVer = CatOrder.version
    val ignVer = IgnoredGroups.version
    // T-291c: the genre rows of a list above 60,000 titles are the database genres below (until they are read, or while no title
    // has a genre yet, the provider rows of the window as before); defined after dbLists
    // T-108 (E19): database mode: Top lists and trending row over the whole database (read in the background; until then,
    // and outside the database mode, the lists of the in-memory data)
    val dbLists by produceState(HomeDb.cached(data) ?: HomeDb.latest(noAdult), data, collsShown) {
        if (PlaylistStore.dbKey == null || data.byId.isEmpty() || data.partial) { value = null; return@produceState }
        HomeDb.cached(data)?.let { value = it; CatCounts.homeDone(); return@produceState }
        // T-498: out of sight the lists computed last are kept
        if (!SmartCatRefreshLogic.mayBuild(collsShown, HomeDb.latest(noAdult) != null)) { CatCounts.homeDone(); return@produceState }
        // T-286: the category counts start after the lists below finished or failed
        try {
            value = withContext(BgWork.io) { runCatching { HomeDb.lists(data, trend, noAdult, genres = data.genresDb && wantIpvio) { topRated(it) } }.getOrNull() } ?: value
        } finally {
            if (this.coroutineContext[kotlinx.coroutines.Job]?.isActive != false) CatCounts.homeDone()
        }
    }
    val genM = dbLists?.genM?.takeIf { it.isNotEmpty() } ?: data.movieG
    val genS = dbLists?.genS?.takeIf { it.isNotEmpty() } ?: data.seriesG
    // T-663: what the rows show of these groups (the database genres bring their own)
    val movieNew = dbLists?.takeIf { it.genM === genM }?.genNewM ?: data.movieNew
    val seriesNew = dbLists?.takeIf { it.genS === genS }?.genNewS ?: data.seriesNew
    val movieG = remember(IdentityKey(genM), IdentityKey(data.movieP), catVer, ignVer) { orderedGroups(genM, data.movieP, CatOrder.MOVIE, Kind.MOVIE) }
    val seriesG = remember(IdentityKey(genS), IdentityKey(data.seriesP), catVer, ignVer) { orderedGroups(genS, data.seriesP, CatOrder.SERIES, Kind.SERIES) }
    val topM = dbLists?.topM ?: data.topM
    val topS = dbLists?.topS ?: data.topS
    // T-276d: smart collections
    val colls by produceState(
        SmartCatTitles.cached(data, collVer, noAdult) ?: SmartCatTitles.latest(noAdult) ?: SmartCatTitles.EMPTY,
        data, collVer, SmartCatSettings.version, noAdult, collsShown
    ) {
        if (data.partial || data.byId.isEmpty()) return@produceState
        if (!SmartCatRefreshLogic.mayBuild(collsShown, SmartCatTitles.latest(noAdult) != null)) return@produceState
        val hit = SmartCatTitles.cached(data, collVer, noAdult)
        if (hit == null) delay(300)   // several switches in a row
        value = hit ?: SmartCatTitles.get(ctx, data, data.rowMovies, data.rowSeries, noAdult, collVer)
    }
    val homeColls = remember(colls) { SmartCatTitles.today(colls.both, 5) }
    val vodColls = remember(colls, tab) { if (tab in 1..2) SmartCatTitles.today(colls.of(if (tab == 1) Kind.MOVIE else Kind.SERIES), VodPageLogic.COLLS_MAX) else emptyList() }
    val vodCollCount = if (tab in 1..2) colls.of(if (tab == 1) Kind.MOVIE else Kind.SERIES).size else 0
    // T-276f/g: the Anime and the Kids hub. Null = not a hub, or its titles are not matched yet (a skeleton is shown)
    val kidsTab = tab == MenuLogic.KIDS
    val hub = tab == MenuLogic.ANIME || kidsTab
    val hubAge = if (kidsTab) SmartCatFetch.ageVersion else 0
    val hubBuilt by produceState<Pair<Int, SmartCatTitles.Hub?>?>(null, data, collVer, SmartCatSettings.version, noAdult, tab, MetaRepo.indexReady, hubAge, collsShown) {
        if (!hub || data.partial || data.byId.isEmpty()) return@produceState
        if (!SmartCatRefreshLogic.mayBuild(collsShown, value?.first == tab && SmartCatTitles.hubCurrent(tab, noAdult))) return@produceState
        value = tab to SmartCatTitles.hub(ctx, tab, data, data.hubMovies, data.hubSeries, noAdult, collVer)
    }
    // The stored state belongs to one hub; it is never shown on the other one
    val hubData = if (hub) SmartCatTitles.cachedHub(tab, data, collVer, noAdult) ?: hubBuilt?.takeIf { it.first == tab }?.second else null
    val hubView = if (kidsTab) HubViews.kids else HubViews.anime
    val hubList = remember(hubData, hubView) { hubData?.let { AnimeHubLogic.pick(hubView, it.movies, it.series) }.orEmpty() }
    val hubCats = remember(hubData, hubView) {
        hubData?.let { a ->
            AnimeHubLogic.categories(hubView, a.movieColls, a.seriesColls, if (kidsTab) CollectionRules.KIDS else CollectionRules.ANIME)
                .mapKeys { SmartCatTexts.name(it.key) }
        }.orEmpty()
    }
    val hubRows = remember(hubCats) { hubCats.toList() }
    val hubTop by produceState<List<Item>>(emptyList(), hubList) { value = withContext(Dispatchers.Default) { topRated(hubList) } }
    val hubNew = remember(hubList) { RecentSortLogic.homeRowN(hubList, HomeDb.NEW_ROW, { it.added }) { it.group } }
    val byId = data.byId
    val byIdKey = IdentityKey(byId)   // T-574: as a plain key the whole map would be compared, title by title
    // T-285c: a title chosen on a row of the home snapshot opens once the full list is there (looked up by id; nothing when it is
    // gone). "Show all" and the categories need the full list and do nothing until then (about 1–2 s after the first frame).
    var snapWait by remember { mutableStateOf<HomeSnapshotLogic.Pending?>(null) }
    // The chosen "Continue watching" card itself: a series can have several (next episode, other seasons)
    var snapEntry by remember { mutableStateOf<Entry?>(null) }
    // T-367: after a profile switch the full list can take several seconds: a press on the snapshot says so (before, nothing
    // happened on screen until the title opened, and "Show all" and the categories did nothing without a word)
    val stillLoading = { AppToast.show(ctx, Lang.tr("Die Playlist wird noch geladen.")) }
    val snapOpen: (Item) -> Unit = { i -> if (data.partial) { snapWait = HomeSnapshotLogic.Pending(HomeSnapshotLogic.Action.OPEN, i.id); stillLoading() } else onOpen(i) }
    val snapPlay: (Item) -> Unit = { i -> if (data.partial) { snapWait = HomeSnapshotLogic.Pending(HomeSnapshotLogic.Action.PLAY, i.id); stillLoading() } else onPlayNow(i) }
    val snapResume: (Entry, Item) -> Unit = { e, i -> if (data.partial) { snapEntry = e; snapWait = HomeSnapshotLogic.Pending(HomeSnapshotLogic.Action.RESUME, i.id); stillLoading() } else onResume(e, i) }
    // T-287: with only the snapshot on screen, "Show all" (a database list) and the categories open when the playlist database can be read
    val snapBrowse: (BrowseReq) -> Unit = { r -> if (HomeSnapshotLogic.browseAllowed(data.partial, PlaylistStore.dbKey != null, r.db != null)) onBrowse(r) else stillLoading() }
    val snapCats: (CatReq) -> Unit = { r -> if (HomeSnapshotLogic.categoriesAllowed(data.partial, PlaylistStore.dbKey != null)) onCategories(r) else stillLoading() }
    LaunchedEffect(data, snapWait) {
        val p = snapWait ?: return@LaunchedEffect
        val title: Item
        if (data.partial) {
            // T-287: only the snapshot is there: the title is looked up by id in the playlist database (parental control, private
            // categories and the language choice applied); not found or no database: the click stays held for the full list (T-285c)
            // A click before the database check of the start (about 0.25 s) waits for it here; the full list arriving first cancels this
            if (PlaylistStore.dbKey == null) snapshotFlow { PlaylistStore.dbKey != null }.first { it }
            if (HomeSnapshotLogic.route(true, PlaylistStore.dbKey != null) != HomeSnapshotLogic.Route.DATABASE) return@LaunchedEffect
            val t0 = SpeedLog.now()
            val hit = withContext(BgWork.io) { runCatching { snapshotTitle(p.id) }.getOrNull() }
            if (HomeSnapshotLogic.afterLookup(hit != null) != HomeSnapshotLogic.Outcome.OPEN || hit == null) return@LaunchedEffect
            SpeedLog.since("U2a", "home click resolved from the database", t0)
            title = hit
        } else {
            title = byId[p.id] ?: run { snapWait = null; return@LaunchedEffect }
        }
        snapWait = null
        when (p.action) {
            HomeSnapshotLogic.Action.OPEN -> onOpen(title)
            HomeSnapshotLogic.Action.PLAY -> onPlayNow(title)
            HomeSnapshotLogic.Action.RESUME -> snapEntry?.takeIf { it.itemId == p.id }?.let { onResume(it, title) } ?: onOpen(title)
        }
    }
    val cardW = AppSettings.cardW
    // Adult titles never show up in the history rows (home, movie/series tab, history page), independent of the parental switch
    // derivedStateOf: the lists are rebuilt only when history / favorites / My list really change, not on every
    // recomposition; the same list object lets the rows below skip instead of recomposing all their cards
    val hist by remember(byIdKey, ChannelData.version) { derivedStateOf { Parental.filter(History.ids.mapNotNull { byId[it] }) } }
    val watchList by remember(byIdKey) { derivedStateOf { Library.watch.mapNotNull { byId[it] } } }
    val favLive by remember(byIdKey) { derivedStateOf { Library.favs.mapNotNull { byId[it] }.filter { it.kind == Kind.LIVE } } }
    // Home rows: the same short lists without adult titles if wanted (Live TV, favorites tab and history keep them)
    // T-563: a private title can be in the history merged from another device
    val histShown = remember(hist, PrivateCats.version) { PrivateCats.filter(hist) }
    val histHome = remember(histShown, noAdult, ChannelData.version) { homeSafe(histShown, noAdult) }
    val watchHome = remember(watchList, noAdult) { homeSafe(watchList, noAdult) }
    val favLiveHome = remember(favLive, noAdult, ChannelData.version) { homeSafe(favLive, noAdult) }
    val rowMovies = data.rowMovies
    val rowSeries = data.rowSeries
    // Row lists that were built anew inside the rows on every recomposition
    // T-246 (#219): home row reads the database lists in the database mode (HomeDb.newest)
    // #125 / #219: in the database mode the rows come from the database lists (the same order as the "Neu hinzugefügt" page,
    // [HomeDb.newest]); otherwise from the in-memory list (dated: newest first; undated: spread over the categories), T-574: chosen in [buildHome]
    val newMovies = dbLists?.newM ?: data.newMovies
    val newSeries = dbLists?.newS ?: data.newSeries
    // Movies and series in "Recently watched"; live channels get their own row ("histlive")
    val histVod = remember(histHome) { histHome.filter { it.kind != Kind.LIVE } }
    val histTop = remember(histVod) { histVod.take(30) }
    val histLiveRow = remember(histHome) { histHome.filter { it.kind == Kind.LIVE }.take(30) }
    // T-645: titles found in the title index are only in the in-memory list, not in the database
    val trendItems = remember(dbLists, data) { HomeDbLogic.joinTrend(dbLists?.trend, data.trendItems) }
    // T-645: trending titles outside the loaded part of a Stalker portal come from the title index, in a calm moment (the rows change)
    LaunchedEffect(data.partial, data.byId.isEmpty(), trend) {
        if (data.partial || data.byId.isEmpty() || trend.isEmpty()) return@LaunchedEffect
        delay(TrendingLogic.INDEX_DELAY_MS)
        while (AppNav.playing) delay(10_000)
        Calm.await()
        StalkerFind.trending(ctx, trend)
    }
    val trendTop = remember(trendItems) { trendItems.take(10) }
    val wlVod = remember(watchHome) { watchHome.filter { it.kind != Kind.LIVE } }
    // Live TV opens faster: genres and quality bundling of all channels are prepared in the background (both keep their result)
    LaunchedEffect(live) {
        if (live.isEmpty() || data.partial) return@LaunchedEffect   // T-285c: not over the home snapshot
        delay(2500)
        // T-340: both jobs run at background priority (BgWork.io, nice 5). They scan the whole live list (56,600 channels in the measured
        // list) 2.5 s after the list arrived, when the user starts to move; at normal priority they compete with the main and render thread
        // on a 4-core stick. The results are the same; Live TV opened at once still waits for the same lock.
        withContext(BgWork.io) {
            runCatching { LiveGenre.split(live) }
            if (General.bundleLive) runCatching { LiveBundleLogic.bundle(live) }
        }
        withContext(BgWork.io) { runCatching { SportWatch.prewarm(live) } }   // T-337: runs the whole filter and waits for its lock, so not on the Default pool (BgWork.io is the IO pool at lower priority)
    }
    // "Because you watched X": similar titles (TMDB) of the last 3 started movies/series, matched against the own playlist.
    // The titles of all sources are merged; the row is named after the most recent source that has matches.
    val becauseSrcs = histHome.filter { it.kind != Kind.LIVE }.take(BecauseLogic.SOURCES)
    val becauseIds = becauseSrcs.map { it.id }
    val becauseHit = HomeLookCache.because?.takeIf { it.srcIds == becauseIds && it.build === data.build }
    val because by produceState(becauseHit?.row, becauseIds, byId.size) {
        if (becauseHit != null) { value = becauseHit.row; return@produceState }
        if (becauseSrcs.isEmpty() || data.partial) return@produceState   // T-285c: matched once the full list is there
        val seen = History.ids.toSet()
        var label: Item? = null
        val found = LinkedHashMap<String, Item>()
        for (src in becauseSrcs) {
            val m = MetaRepo.extended(ctx, src) ?: continue
            if (m.tmdbId <= 0) continue
            val c = CreditsRepo.credits(ctx, m) ?: continue
            val l = withContext(Dispatchers.Default) {
                // T-108 (E20): database mode: matched against the whole database
                homeSafe((DbMatch.matches(c.similar, 40) ?: LibMatch.matches(PlaylistStore.channels, c.similar, 40)).filter { it.id != src.id && it.id !in seen && it.kind != Kind.LIVE }, noAdult)
            }
            if (l.isNotEmpty() && label == null) label = src
            for (x in l) found.putIfAbsent(x.id, x)
        }
        val src = label
        // T-099: one card per title across languages
        val merged = LangVersions.merge(found.values.toList())
        if (src != null && BecauseLogic.show(merged.size)) value = src to merged.take(20)
        HomeLookCache.because = HomeLookCache.Because(becauseIds, data.build, value)
    }

    // Check new episodes of favorite series (bell)
    LaunchedEffect(byId.size, Library.favs.size) {
        if (byId.isNotEmpty() && !data.partial) NewEpisodes.checkLoading(ctx, Library.favs.mapNotNull { byId[it] }.filter { it.kind == Kind.SERIES })   // T-348
    }

    // T-276f: the hub was switched off (settings, profile) while it is the open area
    LaunchedEffect(hub, SmartCatSettings.version, Profiles.active) {
        if (!hub) return@LaunchedEffect
        val s = SmartCatSettings.settings(ctx)
        if (!(if (kidsTab) s.kidsHub(MetaRepo.enabled()) else s.animeHub(MetaRepo.enabled()))) onTab(0)
    }

    SideEffect { if (!hidden) { NavState.tab = tab; ContentFocus.tab = if (tab in 0 until MenuLogic.COUNT) tab else -1 } }

    // Header (search, reminders, profile) and quick access as in the design
    var picker by remember { mutableStateOf(false) }
    // T-601 (S19-03): the cursor goes back to where the profile picker was opened from
    val pickerPlace = rememberCursorPlace()
    fun closePicker() {
        picker = false
        scope.launch {
            androidx.compose.runtime.withFrameNanos { }   // the picker has left; before, it keeps the cursor
            focusSoon(FocusSwapLogic.MIN_WAIT_MS) { pickerPlace.giveBack() }
        }
    }
    val ready = remember { mutableStateListOf<Item>() }
    // Also use the sizes of movies/series as a key: if the computed home screen arrives only after the list (and without trend titles,
    // i.e. the same empty trend list), the selection stayed empty and the big picture was missing.
    // Only titles of the hub, of the kind the switch shows
    val hubFilter: (Item) -> Boolean = { i -> hubData != null && AnimeHubLogic.shows(hubView, i.kind == Kind.SERIES) && hubData.has(i) }
    val trendHub = remember(hubData, hubView, data.hubTrend) { data.hubTrend.filter(hubFilter) }
    val watchHub = remember(hubData, hubView, watchHome) { watchHome.filter(hubFilter) }
    val recentHub = remember(hubData, hubView, histHome) { histHome.filter(hubFilter) }
    // T-734: other titles every day; a new day counts in a pause without key presses
    val heroDay by produceState(heroToday()) {
        while (true) {
            delay(HeroPickLogic.DAY_CHECK_MS)
            if (heroToday() != value) { Calm.await(); value = heroToday() }
        }
    }
    val candidates = remember(all, trendItems, rowMovies.size, rowSeries.size, tab, trendHub, hubNew, heroDay) {
        when (tab) {
            MenuLogic.ANIME, MenuLogic.KIDS -> HeroPickLogic.candidates(trendHub, hubNew, heroDay) { it.id }
            1 -> HeroPickLogic.candidates(trendItems.filter { it.kind == Kind.MOVIE }, rowMovies.takeLast(30), heroDay) { it.id }
            2 -> HeroPickLogic.candidates(trendItems.filter { it.kind == Kind.SERIES }, rowSeries.takeLast(30), heroDay) { it.id }
            else -> HomeSnapshotLogic.heroCandidates(trendItems, rowMovies, rowSeries, heroDay) { it.id }
        }
    }
    // T-338: the big picture's candidates of the home page, on every tab (the snapshot is written on every tab)
    val homeCandidates = remember(all, trendItems, rowMovies.size, rowSeries.size, heroDay) {
        HomeSnapshotLogic.heroCandidates(trendItems, rowMovies, rowSeries, heroDay) { it.id }
    }
    // T-285f: until the lookup below has filled the big picture, the titles the stored index has a picture for are drawn in the
    // same frame as the rows (memory only). Before, the picture came about 0.4 s after the cached rows and pushed them down.
    val heroSeed = remember(candidates, MetaRepo.indexReady) {
        if (!MetaRepo.indexReady) emptyList() else TrendingLogic.quickPick(candidates) { MetaRepo.cached(it)?.backdrop != null }
    }
    val heroItems: List<Item> = if (ready.isEmpty()) heroSeed else ready.toList()
    // T-276g: in a hub the big picture shows only its titles, also while it still holds those of the area left before
    val pageHero = if (hub) heroItems.filter(hubFilter) else heroItems
    // Movies/series: tabs at the top next to the search (instead of the big buttons under the picture)
    val isVod = tab == 1 || tab == 2
    val vodBase = if (tab == 1) movies else series
    // T-108e: "All" and "Newly added" are the whole kind; the test build can page them from the database
    val vodDb = if (tab in 1..2) BrowseDbReq(if (tab == 1) Kind.MOVIE else Kind.SERIES, null) else null
    val vodTop = if (tab == 1) topM else topS
    val vodNoun = if (tab == 1) "Filme" else "Serien"
    val isAreaPage = isVod || hub   // T-276f/g: Movies, Series and the hubs look and behave alike
    val hubNoun = if (kidsTab) SmartCatTexts.KIDS_NOUN else "Anime"
    val hubTitle = if (kidsTab) "Kinder" else "Anime"
    // T-732: a category row opened as a list; "New info" there reads the category again
    val rowFrom: (Int, String, Boolean) -> BrowseFrom = { area, name, auto -> BrowseFrom(area, name, auto, if (HomeCache.madeFrom(data, all)) catContent().list else 0) }
    val genreRows = wantIpvio && data.genresOk
    val openCats: () -> Unit = {
        // The hub's own categories and nothing else
        if (hub) snapCats(CatReq("$hubTitle · Kategorien", hubCats, emptyMap(), SORT_NEW, fixed = true))
        else {
            // T-732: the Home data can be older than the list or the genres: then the page builds itself again in a calm moment
            val made = catContent().let { m -> m.copy(genres = if (data.genresDb) ver else m.genres, list = if (HomeCache.madeFrom(data, all)) m.list else 0) }
            scope.launch { snapCats(catReqOf(ctx, tab, data, made = made)) }
        }
    }
    // One header button per imported service (Letterboxd, Trakt, MyAnimeList) that has titles in this area
    val importedTabs = if (!isVod) emptyList() else remember(tab, byIdKey, PrivateCats.version) {
        val g = ImportedLists.groups(ctx, if (tab == 1) Kind.MOVIE else Kind.SERIES, byId)
        ImportedLists.SOURCES.mapNotNull { src ->
            val l = g.filter { it.key.startsWith("$src · ") }.values.flatten().distinctBy { it.id }
            if (l.isEmpty()) null else Triple(src, l, "tb:imp$src$tab")
        }
    }
    // W-002: chosen in the menu with "straight to the categories" on: open them once the titles of this area are there
    LaunchedEffect(AppNav.pendingVodCats, tab, vodBase.isNotEmpty()) {
        if (AppNav.pendingVodCats == tab && tab in 1..2 && vodBase.isNotEmpty()) { AppNav.pendingVodCats = -1; openCats() }
    }
    // Asked by the View settings' live preview (consumed at once so a later visit does not open it again)
    LaunchedEffect(AppNav.openCatsSignal) { if (AppNav.openCatsSignal > 0) { AppNav.openCatsSignal = 0; if (tab == 1) openCats() } }
    LaunchedEffect(AppNav.openBrowseSignal) {
        if (AppNav.openBrowseSignal > 0) { AppNav.openBrowseSignal = 0; if (tab == 1) snapBrowse(BrowseReq("Alle $vodNoun", vodBase, SORT_NEW, db = vodDb)) }
    }
    // T-388: the studio brings the block into view that the marked setting changes, and follows it when it moves. Jumps without
    // animation; the whole list is searched, because a lazy list only knows the items on screen.
    val homeOrderNow = if (ViewLive.active) HomeLayout.order to HomeLayout.hidden else null
    LaunchedEffect(ViewLive.active, ViewLive.spot, homeOrderNow, General.homeTiles, General.homeClassic, tab) {
        ViewLive.missing = false
        val spot = ViewLive.spot
        if (!ViewLive.active || tab != MenuLogic.HOME || spot.screen != StudioLogic.Screen.HOME) return@LaunchedEffect
        delay(120)   // a quick move over several rows of the rail jumps once
        val st = states[0]
        if (spot.keys.isEmpty()) { st.scrollToItem(0); return@LaunchedEffect }
        if (spot.mark && !HomeLayout.shown(spot.keys[0])) return@LaunchedEffect
        repeat(STUDIO_TRIES) {
            val at = findBlock(st, spot.keys)
            if (at == 0) { ViewLive.missing = false; st.scrollToItem(0); return@LaunchedEffect }
            if (at > 0) { ViewLive.missing = false; st.scrollToItem(at, -(st.layoutInfo.viewportSize.height * 0.25f).toInt()); return@LaunchedEffect }
            st.scrollToItem(0)
            ViewLive.missing = spot.mark && st.layoutInfo.totalItemsCount > 0
            delay(600)   // the row can still be on its way (just opened)
        }
    }
    // T-276f/g: the switch All / Movies / Series, then the buttons of Movies and Series with the hub's titles
    val hubTabs = if (!hub) emptyList() else AnimeHubLogic.VIEW_NAMES.mapIndexed { i, name ->
        val id = "tb:view$i$tab"
        HeaderTab(name, listOf(AIcon.Grid, AIcon.Play, AIcon.Layers)[i], id, selected = hubView == i) {
            if (kidsTab) HubViews.kids = i else HubViews.anime = i
            // The return mark is only needed when the header moves to another row; dropped afterwards
            scope.launch { delay(1_000); if (HeaderFocus.returnTo == id) HeaderFocus.returnTo = null }
        }
    } + listOf(
        HeaderTab("Kategorien", AIcon.Categories, "tb:cats$tab") { openCats() },
        HeaderTab("Top bewertet", AIcon.Star, "tb:top$tab") { snapBrowse(BrowseReq("Top bewertet · $hubNoun", hubTop, SORT_RATING)) },
        HeaderTab("Neu hinzugefügt", AIcon.Sparkle, "tb:new$tab") { snapBrowse(BrowseReq("Neu hinzugefügt · $hubNoun", hubList, SORT_NEW)) },
        HeaderTab("Alle $hubNoun", AIcon.Lists, "tb:all$tab") { snapBrowse(BrowseReq("Alle $hubNoun", hubList, SORT_NEW)) }
    )
    val navTabs = if (hub) hubTabs else if (!isVod) emptyList() else listOf(
        HeaderTab("Kategorien", AIcon.Categories, "tb:cats$tab") { openCats() },
        HeaderTab("Top bewertet", AIcon.Star, "tb:top$tab") { snapBrowse(BrowseReq("Top bewertet · $vodNoun", vodTop, SORT_RATING)) },
        HeaderTab("Neu hinzugefügt", AIcon.Sparkle, "tb:new$tab") { snapBrowse(BrowseReq("Neu hinzugefügt · $vodNoun", vodBase, SORT_NEW, db = vodDb)) },
        HeaderTab("Alle $vodNoun", AIcon.Grid, "tb:all$tab") { snapBrowse(BrowseReq("Alle $vodNoun", vodBase, SORT_NEW, db = vodDb)) }
    ) + importedTabs.map { (src, l, id) -> HeaderTab(src, AIcon.Download, id) { snapBrowse(BrowseReq("$src · $vodNoun", l, SORT_NEW)) } }
    var inHeader by remember { mutableStateOf(false) }
    // Declared before the header: Left from the search pill goes into the sidebar (see HeaderBar onLeftEdge)
    val sideFocus = remember { FocusRequester() }
    val header: @Composable (Modifier) -> Unit = { m ->
        HeaderBar(
            m.onFocusChanged { inHeader = it.hasFocus },
            onSearch = { onTab(4) },
            onLeftEdge = { runCatching { sideFocus.requestFocus() }.getOrDefault(false) },
            onReminder = { r -> byId[r.chId]?.let(snapOpen) },
            onNewEpisode = { id -> byId[id]?.let(snapOpen) },
            // Only one profile: go directly to the profile page of settings (before: general settings)
            onProfile = { if (Profiles.list.size > 1) { pickerPlace.keep(); picker = true } else { SettingsNav.openPage = SettingsNav.PROFILES; onTab(MenuLogic.SETTINGS) } },
            tabs = navTabs,
            areaTab = tab,
            // T-387: quick settings of the start page
            quick = if (tab == MenuLogic.HOME) ({ close, leave ->
                HomeQuickSettings(onClose = close, onAll = { leave(); SettingsNav.openPage = QuickPanelLogic.PAGE_HOME; onTab(MenuLogic.SETTINGS) })
            }) else if (isAreaPage) ({ close, leave ->
                // T-388: the start pages of Movies and Series; "All view settings" leads to the lists. T-479: the Anime hub too
                VodQuickSettings(
                    if (hub) hubTitle else if (tab == 2) "Serien" else "Filme", heroItems.isNotEmpty(), onClose = close,
                    onAll = { leave(); SettingsNav.openPage = QuickPanelLogic.PAGE_VIEW; onTab(MenuLogic.SETTINGS) }, straightCats = !hub
                )
            }) else null,
            // Without a big picture (no title images yet): the first tab is the target from the sidebar
            firstIsContent = isAreaPage && pageHero.isEmpty(),
            showSearch = tab != MenuLogic.SETTINGS
        )
    }
    // T-633: HD, FHD and 4K of one channel are one card, as in the Live TV list
    val nowChannels = remember(favLiveHome, histHome, live, General.bundleLive, noAdult, ChannelData.version) {
        HomeLiveRowLogic.own(favLiveHome + histHome.filter { it.kind == Kind.LIVE }, General.bundleLive)
            .ifEmpty { HomeLiveRowLogic.first(homeSafe(live.take(40), noAdult), General.bundleLive) }
    }
    val favVod by remember(byIdKey) { derivedStateOf { Library.favs.mapNotNull { byId[it] }.filter { it.kind != Kind.LIVE } } }
    // #109: after playback the list is rebuilt and briefly empty; show the last count while it loads instead of 0
    val lastLive = remember { IntArray(1) }
    if (live.isNotEmpty()) lastLive[0] = live.size
    // T-285c: the counts of the whole playlist while the rows come from the home snapshot
    val snapCounts = remember(data.partial) { if (data.partial) PlaylistStore.savedUrl(ctx)?.let { u -> PlaylistLogic.normalizeUrl(u)?.let { PlaylistStore.typeCounts(ctx, it) } } else null }
    val liveCount = snapCounts?.live ?: if (live.isEmpty() && PlaylistStore.loading) lastLive[0] else live.size
    // #109: the same for movies and series (their lists are rebuilt after playback as well)
    val lastMovies = remember { IntArray(1) }
    val lastSeries = remember { IntArray(1) }
    if (movies.isNotEmpty()) lastMovies[0] = movies.size
    if (series.isNotEmpty()) lastSeries[0] = series.size
    val movieCount = snapCounts?.movies ?: if (movies.isEmpty() && PlaylistStore.loading) lastMovies[0] else movies.size
    val seriesCount = snapCounts?.series ?: if (series.isEmpty() && PlaylistStore.loading) lastSeries[0] else series.size
    // T-212c: the style decides between the areas' own hues and the neutral tone (DS.tileTone)
    val tLive = DS.tileTone(DS.TileLive); val tMovies = DS.tileTone(DS.TileMovies); val tSeries = DS.tileTone(DS.TileSeries)
    val tFavs = DS.tileTone(DS.TileFavorites); val tMyList = DS.tileTone(DS.TileMyList)
    val tiles = listOf(
        QuickTile("Live TV", "$liveCount Sender", 3, tLive) { onTab(3) },
        QuickTile("Filme", "$movieCount Filme", 1, tMovies) { onTab(1) },
        QuickTile("Serien", "$seriesCount Serien", 2, tSeries) { onTab(2) },
        QuickTile("Favoriten", "Deine Auswahl", 7, tFavs) { onTab(MenuLogic.FAVS) },
        QuickTile("Meine Liste", "${watchList.count { it.kind != Kind.LIVE }} Titel", 8, tMyList) { onTab(MenuLogic.MYLIST) }
    )
    DisposableEffect(Unit) { onDispose { HomeReturn.returning = true } }

    // T-578: only where the big picture is shown. Before, Live TV, Favorites and the settings asked for up to 48 titles as well
    val bigPicture = HomeWorkLogic.hasBigPicture(tab)
    LaunchedEffect(candidates, bigPicture) {
        if (!bigPicture) return@LaunchedEffect
        // Switching between Home / Movies / Series: the big picture of this area is taken over at once instead of
        // vanishing and being looked up title by title again
        val ids = candidates.map { it.id }
        val hit = HeroCache.byTab[tab]
        if (hit != null && hit.first == ids) {
            if (ready.toList() != hit.second) { ready.clear(); ready.addAll(hit.second) }
            HeroCache.shownTab = tab; HeroCache.shownDay = heroDay
            return@LaunchedEffect
        }
        // T-285e: the pictures shown stay when they are all still candidates of the same tab (the full list replaced the cached
        // rows, the trending list arrived): no switch to another title; the items are taken from the new list and missing
        // ones are looked up and appended. Otherwise the old pictures stay until the first new one is found and are then
        // replaced at once (before: cleared first, so the picture vanished and the rows moved up while it was looked up).
        val byId = candidates.associateBy { it.id }
        val kept = TrendingLogic.keepHero(ready.map { it.id }, ids, HeroCache.shownTab == tab && HeroCache.shownDay == heroDay).mapNotNull { byId[it] }
        if (kept.isNotEmpty() && kept != ready.toList()) { ready.clear(); ready.addAll(kept) }
        HeroCache.shownTab = tab; HeroCache.shownDay = heroDay
        var swapped = kept.isNotEmpty() || ready.isEmpty()
        val taken = kept.mapTo(HashSet()) { it.id }
        // T-285e: two passes. First the titles the stored index knows with a backdrop (no file read, no network), so the first
        // picture is there as soon as the index is (it is read at launch; waited for here at most 1.5 s); then the others
        // (file read or TMDB search), appended behind them. Before, a title of the week not looked up yet was searched at
        // TMDB before any picture showed. Without a TMDB key the info comes straight from the provider (Xtream).
        if (!MetaRepo.indexReady) withTimeoutOrNull(1_500) { snapshotFlow { MetaRepo.indexReady }.first { it } }
        // T-285f: the first pass does not suspend: a full list arriving in between (it cancels this effect) can no longer stop the
        // first pictures from being taken. Before, the read of the first title's full entry came first, and at a cold start the
        // full list cancelled it, so the picture was found only by the next run, about 0.4 s after the cached rows.
        var quickFirst: Item? = null
        loop@ for (pass in 0..1) for (c in candidates) {
            if (taken.size >= TrendingLogic.HERO_MAX) break@loop
            if (c.id in taken) continue
            if (pass == 1 && quickFirst != null) {
                // T-285d: the first picture reads its full entry, so its description is there early (now after the quick pass)
                MetaRepo.basic(ctx, quickFirst); quickFirst = null
            }
            val quick = MetaRepo.cached(c)?.takeIf { it.backdrop != null }
            if (pass == 0 && quick == null) continue
            val m = if (pass == 0) quick else MetaRepo.basic(ctx, c) ?: MetaRepo.providerMeta(ctx, c)
            if (m?.backdrop == null) continue
            if (taken.isEmpty() && pass == 0) quickFirst = c
            if (!swapped) { ready.clear(); swapped = true }
            ready.add(c); taken.add(c.id)
            if (ready.size == 1 && !HomeFlags.heroTimed) { HomeFlags.heroTimed = true; SpeedLog.sinceStart("S1", "first big picture found") }
        }
        quickFirst?.let { MetaRepo.basic(ctx, it) }
        if (!swapped) ready.clear()   // none of the new candidates has a picture
        HeroCache.byTab[tab] = ids to ready.toList()
        // T-734: titles already looked up are taken first, so a trending title without stored info would never get its turn:
        // look the day's ones up now, for the next start
        Calm.await()
        for (c in candidates.take(HeroPickLogic.TREND_MAX)) if (MetaRepo.cached(c) == null) MetaRepo.basic(ctx, c)
    }
    // Switched here from another screen via the sidebar (e.g. search): focus the content
    // T-069b: composed while hidden under a page (e.g. back from the player to a detail page): the focus steps below run
    // when the screen is shown, never while it is hidden (they would take the focus away from the page on top)
    LaunchedEffect(Unit) {
        if (hidden) return@LaunchedEffect
        if (AppNav.focusTab == tab && LastFocus.pending == null) {
            AppNav.focusTab = -1
            // T-069d: first attempts right after the content is laid out (before: after 150 ms)
            if (focusSoon(150) { runCatching { ContentFocus.req.requestFocus() }.getOrDefault(false) }) return@LaunchedEffect
            repeat(9) {
                delay(150)
                if (runCatching { ContentFocus.req.requestFocus() }.isSuccess) return@LaunchedEffect
            }
        }
    }
    LaunchedEffect(Unit) {
        if (hidden) return@LaunchedEffect
        if (HomeReturn.returning) {
            HomeReturn.returning = false
            // T-069d: the cards restore their focus within a few frames now (before 150 ms): the fallback waits 0.5 s (before 1.2 s)
            delay(500)
            if (LastFocus.pending != null) {
                LastFocus.pending = null
                val st = states[tab]
                val atTop = (tab == 0 && st.firstVisibleItemIndex == 0) || ((tab in 1..2 || hub) && st.firstVisibleItemIndex <= 1)
                if (atTop) runCatching { ContentFocus.req.requestFocus() }
            }
        }
    }
    // T-069b: shown again after a page that lay on top (this screen stayed composed). The cards are still there, so their own
    // restore step does not run again: the same rules as after a rebuild are applied here. The card of the opened title takes
    // the focus; without one, "Watch now" at the top after 0.5 s; switched here from the menu: the content.
    var wasHidden by remember { mutableStateOf(hidden) }
    LaunchedEffect(hidden) {
        if (hidden) { wasHidden = true; return@LaunchedEffect }
        if (!wasHidden) return@LaunchedEffect
        wasHidden = false
        HomeReturn.returning = false
        val id = LastFocus.pending
        if (id != null) {
            // As soon as the screen is laid out and placed again (T-069d)
            if (focusSoon(150) { FocusReturn.request(id) }) { LastFocus.pending = null; return@LaunchedEffect }
            delay(350)
            if (LastFocus.pending != null) {
                LastFocus.pending = null
                val st = states[tab]
                val atTop = (tab == 0 && st.firstVisibleItemIndex == 0) || ((tab in 1..2 || hub) && st.firstVisibleItemIndex <= 1)
                if (atTop) runCatching { ContentFocus.req.requestFocus() }
            }
        } else if (AppNav.focusTab == tab) {
            AppNav.focusTab = -1
            if (focusSoon(150) { runCatching { ContentFocus.req.requestFocus() }.getOrDefault(false) }) return@LaunchedEffect
            repeat(9) {
                delay(150)
                if (runCatching { ContentFocus.req.requestFocus() }.isSuccess) return@LaunchedEffect
            }
        }
    }

    var inSidebar by remember { mutableStateOf(false) }
    val touch = isTouch()   // T-224d: no calm trailer, a short Back path and a scrolling sidebar on tablet and phone (TV unchanged)
    // App start: focus on "Watch now" instead of the sidebar. The top picture appears only once playlist and info are loaded
    // (can take a few seconds); so it retries, and the marker is set only on success.
    // T-285g: only until the viewer presses a D-pad, OK or Back key (before: for 3 s even after keys, then while the focus was
    // in the sidebar): after that key nothing is moved again in this app run. Waits for the picture as drawn (also the one
    // picked from the stored covers), tries right after the next frame, and never on touch (nothing is focused there).
    val heroNow by rememberUpdatedState(heroItems)
    LaunchedEffect(heroItems.isNotEmpty(), tab, hidden) {
        if (hidden || tab != 0 || touch || HomeFlags.heroDone || LastFocus.pending != null) return@LaunchedEffect
        var waited = 0
        withFrameNanos { }
        while (waited < 45000) {
            if (StartKeys.pressed) { HomeFlags.heroDone = true; return@LaunchedEffect }
            if (heroNow.isNotEmpty() || waited >= 6000) {
                if (runCatching { ContentFocus.req.requestFocus() }.getOrDefault(false)) { HomeFlags.heroDone = true; return@LaunchedEffect }
            }
            delay(150); waited += 150
        }
    }
    // Quit: back twice within 2.5 s. Independent of where the focus currently is (otherwise the second
    // back led to the home screen again instead of quitting).
    var lastBack by remember { mutableLongStateOf(0L) }
    fun exitApp() {
        val act = generateSequence<android.content.Context>(ctx) { (it as? android.content.ContextWrapper)?.baseContext }
            .filterIsInstance<android.app.Activity>().firstOrNull()
        act?.finishAffinity()
    }
    // T-069b: no Back handling while hidden under a page (the page handles Back)
    BackHandler(enabled = !hidden && !inSidebar && all.isNotEmpty()) {
        val now = System.currentTimeMillis()
        if (touch) {
            // T-224d (G5): nothing is focused on touch, so Back must not walk the focus; at most two steps to leave
            when (HomeTouchLogic.backStep(tab, General.confirmExit, now - lastBack)) {
                HomeTouchLogic.BackStep.GO_HOME -> onTab(0)
                HomeTouchLogic.BackStep.QUIT -> exitApp()
                HomeTouchLogic.BackStep.WARN -> { lastBack = now; AppToast.show(ctx, Lang.tr("Noch einmal Zurück drücken zum Beenden")) }
            }
            return@BackHandler
        }
        if (tab == 0 && General.confirmExit && now - lastBack < 2500) exitApp()
        // Round 17: Back goes up exactly one level – further down the home screen first up to "Watch now",
        // only from there into the sidebar (like in Movies/Series)
        else if (tab == 0 && states[0].firstVisibleItemIndex > 0) scope.launch {
            runCatching { states[0].scrollToItem(0) }
            repeat(8) {
                delay(60)
                if (runCatching { ContentFocus.req.requestFocus() }.getOrDefault(false)) return@launch
            }
            runCatching { sideFocus.requestFocus() }
        }
        else runCatching { sideFocus.requestFocus() }
    }
    // Movies/series: Back from the rows leads first to the tabs at the top, from there into the sidebar
    BackHandler(enabled = !hidden && !inSidebar && !inHeader && isAreaPage && all.isNotEmpty() && !touch) {
        scope.launch {
            runCatching { states[tab].scrollToItem(0) }
            repeat(8) {
                delay(60)
                if (runCatching { HeaderFocus.firstTab.requestFocus() }.getOrDefault(false)) return@launch
            }
            runCatching { sideFocus.requestFocus() }
        }
    }
    BackHandler(enabled = !hidden && inSidebar && tab != 0) { onTab(0) }
    BackHandler(enabled = !hidden && inSidebar && tab == 0 && General.confirmExit) {
        val now = System.currentTimeMillis()
        if (now - lastBack < 2500) exitApp()
        else { lastBack = now; AppToast.show(ctx, Lang.tr("Noch einmal Zurück drücken zum Beenden")) }
    }

    val resumeAll by remember(byIdKey) { derivedStateOf { WatchNextLogic.row(WatchStore.entries, byId, noAdult = false) } }
    val resumeList = remember(resumeAll, noAdult, PrivateCats.version) { WatchNextLogic.visible(resumeAll, noAdult, PrivateCats::isPrivate) }   // T-563
    // T-285c: keep the home snapshot up to date: what the home page shows now, written a few seconds after it changed.
    // T-338: on every tab, not only on Home: after a playlist load the next start must find a snapshot even when the app was
    // left on another tab (the inputs below do not depend on the tab; the big picture's candidates are the home page's own)
    LaunchedEffect(data, dbLists, homeCandidates, histHome, watchHome, favLiveHome, favVod, resumeList, areaK) {
        if (!HomeSnapshotLogic.writeWanted(all.isEmpty(), data.partial, PlaylistStore.sourceNames.size, PlaylistStore.sublistOn, areaK.isNotEmpty()))
            return@LaunchedEffect
        val profile = Profiles.active   // the profile these rows belong to (a switch changes it before the old process ends)
        delay(HomeSnapshotLogic.WRITE_DELAY_MS)
        while (!Calm.isCalm(CalmLogic.HOME_QUIET_MS)) delay(2_000)
        val n = HomeSnapshotLogic.PERSONAL_ROW
        // T-734: the trending titles of the next days too, so the big picture of the next start does not change when the list is there
        val nextHero = (1..HeroPickLogic.DAYS_AHEAD).flatMap { d -> HeroPickLogic.trending(trendItems, heroDay + d) { it.id } }
        val picked = homeCandidates + nextHero + newMovies + newSeries + trendItems.take(n) + topM.take(n) + topS.take(n) + nowChannels +
            live.take(HomeSnapshotLogic.LIVE_ROW) + resumeList.take(n).map { it.second } + histHome.take(n) + watchHome.take(n) +
            favLiveHome.take(n) + favVod.take(n)
        withContext(BgWork.io) { PlaylistStore.writeHomeSnapshot(ctx, all, picked, profile) }
    }
    val resumeHub = remember(hubData, hubView, resumeList) { resumeList.filter { hubFilter(it.second) } }
    // Movies/series tab: the same lists filtered by kind, kept between recompositions
    val vodKind = if (tab == 1) Kind.MOVIE else Kind.SERIES
    val resumeK = remember(resumeList, vodKind) { resumeList.filter { it.second.kind == vodKind } }
    val watchK = remember(watchHome, vodKind) { watchHome.filter { it.kind == vodKind } }
    val histK = remember(histHome, vodKind) { histHome.filter { it.kind == vodKind } }
    val trendK = remember(trendItems, vodKind) { trendItems.filter { it.kind == vodKind } }
    val reload: () -> Unit = { PlaylistStore.savedUrl(ctx)?.let { u -> scope.launch { PlaylistStore.load(ctx, u, false) } } }

    // Round 17b (Cinematic Remake): background and info follow the selected title once the big picture has scrolled away
    // T-070: "Weak device" without the background picture: Home, Movies and Series then scroll like Favorites and My list
    val bbTab = (tab in 0..2 || hub) && !DevicePerf.reduceVisuals
    val bbState = states[tab.coerceIn(0, states.lastIndex)]
    // Round 18: even when the big picture is still partly visible (e.g. first row "Popular series"), the background shows
    // the info of the selected title – and the big picture (slideshow) pauses.
    // Info at the top only for the normal title rows (from "Top 10 today" or "Newly added"), not for tiles, Live TV, Continue watching,
    // My list and Recently watched. And only if the row is low enough not to cover the info.
    val listTop = remember { floatArrayOf(0f) }
    // T-103: also in Continue watching, My list and Recently watched (the preview stays while the focus is in any title row)
    // T-106: while "Big preview" / "Classic" is edited in the studio, the big preview is shown with a sample title so the
    // choice is visible at once (the focus is in the rail, not on a card)
    val viewDemo = ViewLive.demo == StudioLogic.Demo.BIG
    LaunchedEffect(viewDemo, rowMovies) {
        if (viewDemo && (Billboard.focused == null || Billboard.focused?.kind == Kind.LIVE)) rowMovies.firstOrNull()?.let { Billboard.focused = it }
    }
    val bbOnState = remember(tab) {
        derivedStateOf {
            if (bbTab && ViewLive.demo == StudioLogic.Demo.BIG && Billboard.focused != null) return@derivedStateOf true
            if (!bbTab || !Billboard.cardFocus || Billboard.focused == null) return@derivedStateOf false
            val co = Billboard.focusCo
            if (co == null || !co.isAttached) return@derivedStateOf false
            val li = bbState.layoutInfo
            val y = co.positionInRoot().y - listTop[0]
            val row = li.visibleItemsInfo.lastOrNull { it.offset <= y } ?: return@derivedStateOf false
            BillboardLogic.showsFor(row.key as? String, General.homeClassic) && row.index > 0 &&
                row.offset >= (li.viewportEndOffset - li.viewportStartOffset) * 0.33f
        }
    }
    // Read only in effects and in BillboardLayer: reading it here would recompose the whole home screen
    LaunchedEffect(bbOnState) { snapshotFlow { bbOnState.value }.collect { Billboard.active = it } }
    LaunchedEffect(inSidebar) { if (inSidebar) Billboard.cardFocus = false }
    LaunchedEffect(tab) { Billboard.cardFocus = false }
    val bbItemState = remember { mutableStateOf<Item?>(Billboard.focused) }
    // 17c: switch only after a short dwell (no big images are loaded while browsing quickly)
    // snapshotFlow instead of LaunchedEffect(Billboard.focused): reading the focused title here recomposed the whole home screen
    // (all visible rows and cards) on every move of the highlight
    LaunchedEffect(Unit) {
        // T-069d: the info follows after 280 ms of rest (before 450 ms); paging through still updates nothing
        // T-293: the rule is in BillboardSettleLogic (300 ms; the bit NO_SETTLE of the measurement mask switches it off).
        // bbItemState is the shown title: picture and info of the billboard read only this, trailer / calm / keys read Billboard.focused
        snapshotFlow { Billboard.focused }.collectLatest { f ->
            val w = BillboardSettleLogic.waitMs(bbItemState.value?.id, f?.id, !BbSwitch.off(BillboardPerfLogic.NO_SETTLE), BbSwitch.on2(BillboardBakeMask.SETTLE_LONG))
            if (w == BillboardSettleLogic.NO_CHANGE) return@collectLatest
            if (w > 0L) delay(w)
            bbTrace("bb.switch") { bbItemState.value = f }
        }
    }
    val bbAnim = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(bbOnState) {
        snapshotFlow { bbOnState.value && bbItemState.value != null }.collectLatest { on ->
            val t = if (on) 1f else 0f
            if (Look.motion == 0) bbAnim.snapTo(t) else bbAnim.animateTo(t, tween(520))
        }
    }
    // Read only in draw / layer lambdas and in BillboardLayer (no recomposition per animation frame)
    val bbA: () -> Float = remember(bbAnim) { { bbAnim.value } }
    // T-107: calm trailer. While the trailer is on the screen and no key was pressed for 3 s, everything but the two buttons
    // ("Watch now", "Stop trailer") fades out. Any other key brings everything back (and is not passed on).
    val hiddenNow by rememberUpdatedState(hidden)
    val calmAnim = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        snapshotFlow {
            (BillboardLogic.calmWanted(TrailerHole.rect != null, Billboard.active, hiddenNow, touch, undo = ResumeUndo.last != null) && Billboard.focused?.kind != Kind.LIVE) to Billboard.keyTick
        }.collectLatest { (wanted, _) ->
            Billboard.calm = false
            if (wanted) { delay(BillboardLogic.CALM_IDLE_MS); Billboard.calmSel = BillboardLogic.CALM_STOP; Billboard.calm = true }
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { Billboard.calm }.collect { on ->
            if (Look.motion == 0) calmAnim.snapTo(if (on) 1f else 0f)
            else calmAnim.animateTo(if (on) 1f else 0f, tween(if (on) BillboardLogic.CALM_FADE_MS else BillboardLogic.CALM_WAKE_MS))
        }
    }
    val calmA: () -> Float = remember(calmAnim) { { calmAnim.value } }
    val swallowed = remember { HashSet<Key>() }
    // T-401: after "Stop trailer" a second or held OK starts nothing
    val trailerKeys = remember { TrailerGuard() }
    val pivotSpec = remember(tab, General.homeClassic) { PivotSpec(BillboardLogic.rowPivot(General.homeClassic)) { states[tab.coerceIn(0, states.lastIndex)] } }
    Box(Modifier.fillMaxSize().trailerGuard(trailerKeys).onPreviewKeyEvent { ev ->
        val k = ev.key
        if (ev.type == KeyEventType.KeyUp) return@onPreviewKeyEvent swallowed.remove(k)
        if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        // T-107: Back while the trailer is on the screen = "Stop trailer" (not "leave to the top of the home screen")
        if (k == Key.Back && BillboardLogic.calmWanted(TrailerHole.rect != null, Billboard.active, hidden, touch) && !Billboard.trailerStopped && Billboard.focused?.kind != Kind.LIVE) {
            swallowed.add(k); Billboard.trailerStopped = true; Billboard.keyTick++
            return@onPreviewKeyEvent true
        }
        // A held key acts once
        if (k in swallowed && ev.nativeKeyEvent.repeatCount > 0) return@onPreviewKeyEvent true
        if (!Billboard.calm) { swallowed.remove(k); Billboard.keyTick++; return@onPreviewKeyEvent false }
        swallowed.add(k)
        when (k) {
            Key.DirectionLeft -> Billboard.calmSel = BillboardLogic.calmMove(Billboard.calmSel, -1)
            Key.DirectionRight -> Billboard.calmSel = BillboardLogic.calmMove(Billboard.calmSel, 1)
            Key.DirectionCenter, Key.Enter, Key.NumPadEnter ->
                if (Billboard.calmSel == BillboardLogic.CALM_PLAY) bbItemState.value?.let { snapPlay(it) }
                else { trailerKeys.closed(); Billboard.trailerStopped = true; Billboard.keyTick++ }
            else -> Billboard.keyTick++
        }
        true
    }) {
        val showClock = rememberPageClock(hidden)   // T-579
        if (bbTab) CompositionLocalProvider(LocalShowClock provides showClock) { BillboardLayer(bbA, calmA, bbItemState, hidden || ViewLive.active, Modifier.padding(start = SideStart + dpx(56), top = dpx(64) + (if (SidebarPrefs.pos == SidebarPrefs.TOP) TopBarH else 0.dp))) }
        if (tab == MenuLogic.FAVS) FollowMovedChannel(favLive, states[tab])
        if (tab == MenuLogic.FAVS) FollowMovedCard(favLive.size, byId, states[tab])
        // C4 (UI loop): demo mode marker, outline badge in the top right corner
        // In the free middle of the header (between search and clock), so it covers no content or header button
        if (DemoMode.active) Box(Modifier.fillMaxSize().padding(top = dpx(22)), contentAlignment = Alignment.TopCenter) { Badge("DEMO", fg = Accent2) }
        BoxWithConstraints(Modifier.fillMaxSize().sidebarPad()) {
            // Card widths and height of the big picture from the available space (as in the design: everything at a glance)
            // T-400: the card size alone decides the cards per row (Normal, the default, keeps 8 posters; T-107 forced 8 for Large too)
            val grid = remember(maxWidth, Design.k, Design.narrow, General.cardSize) { cardGrid(maxWidth - RowPadX * 2) }
            // Design: big picture 420 px high (start), 345 px (movies/series)
            // T-107: in the new home screen the big picture fills the screen down to the Live TV row (reference picture)
            val heroH = if (tab == 0) {
                val screenDp = (maxHeight.value / dpx(1).value).toInt()
                dpx(BillboardLogic.heroHeightDp(screenDp, General.homeClassic, 540))
            } else dpx(if (Design.narrow) 640 else 450)   // upright the header has a second line
            val keepSettings = AddFlowLogic.keepsSettingsPage(tab, PlaylistStore.lists.isNotEmpty())
            when {
                // Download/parse without a shown list: loading screen with progress (and possibly language selection)
                // On the settings tab only when a language choice is waiting: a mode switch re-parses the stored copy (heavy)
                // and would otherwise unmount the settings, which then reopen on their first page
                all.isEmpty() && PlaylistStore.loading && PlaylistStore.heavy && (!keepSettings || PlaylistStore.langAsk != null || PlaylistStore.contentAsk != null) -> PlaylistLoadingOverlay()
                // The settings page stays mounted while the list is empty or being rebuilt (e.g. after a playlist mode switch):
                // replacing it would drop the focus, and the next OK press could land on "Add playlist"
                !keepSettings && StartupLogic.showSkeleton(PlaylistStore.loading, startupPending, PlaylistStore.error != null, all.isEmpty(), computing) -> SkeletonHome()
                // T-276f: until the hub's titles are matched, not "no anime"
                hub && hubData == null && all.isNotEmpty() -> SkeletonHome()
                !keepSettings && all.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    // T-481: the QR code of the matching help page stands beside the error (TV), so the text and the buttons keep their height
                    val help = HelpLinkLogic.forPlaylist(PlaylistStore.error)
                    Row(horizontalArrangement = Arrangement.spacedBy(48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f, fill = false), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        val err = PlaylistStore.error
                        // Load error: a warning icon in an outline circle (maintainer decision, 7 Dec 2026); otherwise the brand mark
                        if (err != null) Box(
                            Modifier.size(72.dp).clip(RoundedCornerShape(DS.RadiusPillPercent))
                                .border(DS.Line, DS.Warning, RoundedCornerShape(DS.RadiusPillPercent)),
                            contentAlignment = Alignment.Center
                        ) { AppIcon(AIcon.Warning, DS.Warning, size = 34.dp) }
                        else BrandMark(Modifier.size(72.dp))
                        // Everything hidden (language filter does not fit this playlist): be able to get it back directly
                        val allHidden = err == null && PlaylistStore.langCounts.isNotEmpty() && PlaylistStore.langCounts.keys.all { it in LangFilter.hidden }
                        Text(
                            when { err != null -> "Die Playlist konnte nicht geladen werden"; allHidden -> "Alle Sprachen dieser Playlist sind ausgeblendet"; else -> "Noch keine Sender" },
                            color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold
                        )
                        if (err == null && PlaylistStore.unreadable) Text("Die gespeicherten Zugangsdaten konnten nicht gelesen werden. Bitte füge die Playlist erneut hinzu.", color = Muted, fontSize = 16.sp)
                        if (err != null) {
                            Text(err, color = Muted, fontSize = 16.sp)
                            Text("Prüfe die Internetverbindung, die Adresse und die Zugangsdaten.", color = Muted, fontSize = 16.sp)
                        }
                        KeyGroup { group ->
                            val main = EmptyHomeLogic.main(err != null, allHidden)
                            FlowRow(group, horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                for (b in EmptyHomeLogic.buttons(err != null, allHidden, Profiles.list.size, help != null && isTouch())) when (b) {
                                    EmptyHomeLogic.Button.SHOW_LANGUAGES -> PillButton("Alle Sprachen zeigen", light = b == main) { LangFilter.setAndApply(ctx, emptySet()) }
                                    EmptyHomeLogic.Button.RETRY -> PillButton("Erneut versuchen", light = b == main) { reload() }
                                    EmptyHomeLogic.Button.ADD -> PillButton("Playlist hinzufügen", light = b == main) { onAdd() }
                                    // T-633 (#526): someone who comes from another device
                                    EmptyHomeLogic.Button.RESTORE -> PillButton("Sicherung wiederherstellen") { onRestore() }
                                    EmptyHomeLogic.Button.PROFILE -> PillButton("Profil wechseln") { pickerPlace.keep(); picker = true }
                                    EmptyHomeLogic.Button.HELP -> PillButton("Hilfe") { help?.let { openHelp(ctx, it) } }
                                }
                            }
                        }
                    }
                    if (help != null && !isTouch()) HelpQr(help)
                    }
                }
                tab == 3 -> {
                    val liveSettings = { SettingsNav.openPage = QuickPanelLogic.PAGE_LIVE; onTab(MenuLogic.SETTINGS) }
                    // T-289: over the snapshot the channels of the database; the same order as the stored list, so the hand-over keeps the position
                    val early = liveEarly?.takeIf { data.partial }
                    if (early != null) {
                        val favEarly = Library.favs.mapNotNull { early.byId[it] }
                        LiveTab(early.idx.live, early.idx.index.groups, favEarly, snapOpen, snapPlay, onSettings = liveSettings)
                    } else LiveTab(live, liveP, favLive, snapOpen, snapPlay, onSettings = liveSettings)
                }
                tab == MenuLogic.ARCHIVE -> ArchivePage(live) { c, e, l -> ZapContext.list = l; ZapContext.key = null; AppNav.archiveShow = c.id to e; snapOpen(c) }
                tab == MenuLogic.SPORT -> SportHub(live, onSettings = { SettingsNav.openPage = SettingsNav.SPORT; onTab(MenuLogic.SETTINGS) }) { ch, l -> ZapContext.list = l; ZapContext.key = null; snapOpen(ch) }
                // The selected row stays in the lower half (PivotSpec); rows above are hidden so that at the top
                // title and info of the selected title are free (billboard)
                else -> CompositionLocalProvider(
                    LocalCardGrid provides grid, LocalShowClock provides showClock, LocalScrollTop provides { states[tab].scrollToItem(0) },
                    androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides (if (bbTab) pivotSpec else SmoothSpec)
                ) { LazyColumn(Modifier.returnLevel().fillMaxSize().then(if (BbSwitch.off(BillboardPerfLogic.NO_LIST_LAYER)) Modifier else Modifier.graphicsLayer { alpha = 1f - calmA() }).onGloballyPositioned { listTop[0] = it.positionInRoot().y }.drawWithContent {
                    // While the info is at the top (also while fading out): everything above the selected row is gone, the big picture always.
                    val ct = if (bbTab && bbA() > 0.01f) {
                        val li = states[tab].layoutInfo
                        val co = Billboard.focusCo
                        var edge = size.height * 0.5f - dpx(140).toPx()
                        if (Billboard.focused != null && co != null && co.isAttached) {
                            val y = co.positionInRoot().y - listTop[0]
                            val row = li.visibleItemsInfo.lastOrNull { it.offset <= y }
                            if (row != null && row.index > 0) edge = row.offset.toFloat()
                        }
                        li.visibleItemsInfo.firstOrNull { it.index == 0 }?.let { edge = maxOf(edge, (it.offset + it.size).toFloat()) }
                        edge.coerceIn(0f, size.height * 0.75f)
                    } else 0f
                    if (ct > 1f && !BbSwitch.off(BillboardPerfLogic.NO_LIST_CLIP)) clipRect(top = ct) { this@drawWithContent.drawContent() } else drawContent()
                    // T-388: frame around the block the marked row of the studio is about
                    val spot = ViewLive.spot
                    if (ViewLive.active && spot.mark && tab == MenuLogic.HOME) {
                        val hits = states[tab].layoutInfo.visibleItemsInfo.filter { StudioLogic.isBlock(it.key, spot.keys[0]) }
                        if (hits.isNotEmpty()) {
                            val w = DS.PictureFocusBorder.toPx()
                            val y0 = hits.first().offset + w / 2; val y1 = hits.last().offset + hits.last().size - w / 2
                            drawRoundRect(AccentMark, androidx.compose.ui.geometry.Offset(w, y0), androidx.compose.ui.geometry.Size(size.width - 2 * w, y1 - y0),
                                androidx.compose.ui.geometry.CornerRadius(DS.RadiusField.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(w))
                        }
                    }
                }, state = states[tab], contentPadding = PaddingValues(bottom = dpx(420))) {
                    when (tab) {
                        0 -> {
                            // Order and selection of the blocks: Settings > Customize home (HomeLayout)
                            if (heroItems.isNotEmpty() && HomeLayout.shown("hero")) item(key = "hero") { Hero(heroItems, heroH, true, snapOpen, snapPlay, header, { heroScroll(states[0]) }) { scope.launch { states[0].animateScrollToItem(0) } } }
                            else item(key = "top") { header(Modifier) }
                            val wl = wlVod
                            for (blockId in BillboardLogic.homeOrder(HomeLayout.order, General.homeClassic, General.homeTiles)) {
                                if (blockId == "hero") continue
                                if (!HomeLayout.shown(blockId)) continue
                                when (blockId) {
                                    "tiles" -> { item(key = "tiles") { QuickTiles(tiles) } }
                                    "clock" -> { item(key = "clock") { ClockWidget() } }
                                    // Continue watching directly under the tiles: whoever watches a lot wants to continue in few clicks
                                    "resume" -> { if (resumeList.isNotEmpty() || ResumeUndo.last != null) item(key = "resume") { ResumeRow(resumeList, cardW, snapResume) } }
                                    "favch" -> { if (favLiveHome.isNotEmpty()) item(key = "favch") { ItemsRow("Meine Sender", favLiveHome, cardW, snapOpen) { onTab(3) } } }
                                    "chnow" -> { if (nowChannels.isNotEmpty()) item(key = "chnow") { ChannelNowRow("Live TV", nowChannels, snapOpen) { onTab(3) } } }
                                    // Top 10 always as whole covers (independent of the picture setting)
                                    "trend" -> { if (trendItems.size >= 3) item(key = "trend") {
                                        ItemsRow("Top 10 heute", trendTop, cardW, snapOpen, style = CARD_TOP10, total = trendItems.size, link = "Im Trend") { snapBrowse(BrowseReq("Im Trend", trendItems, SORT_PLAYLIST)) }
                                    } }
                                    "because" -> { because?.let { (src, l) ->
                                        item(key = "because") { ItemsRow("Weil du „" + src.title + "“ geschaut hast", l, cardW, snapOpen, total = l.size) { snapBrowse(BrowseReq("Ähnlich wie " + src.title, l, SORT_PLAYLIST)) } }
                                    } }
                                    "wl" -> { if (wl.isNotEmpty()) item(key = "wl") { ItemsRow("Meine Liste", wl, cardW, snapOpen, total = wl.size) { onTab(MenuLogic.MYLIST) } } }
                                    "hist" -> { if (histVod.isNotEmpty()) item(key = "hist") { ItemsRow("Zuletzt geschaut", histTop, cardW, snapOpen, total = histVod.size) { snapBrowse(BrowseReq("Zuletzt geschaut", histVod, SORT_PLAYLIST)) } } }
                                    // Recently watched live channels: own row with the channel card (see LiveRecentRow)
                                    "histlive" -> { if (histLiveRow.isNotEmpty()) item(key = "histlive") { LiveRecentRow(Lang.tr("Zuletzt geschaut") + " · " + Lang.tr("Live TV"), histLiveRow, snapOpen) { onTab(3) } } }
                                    "newm" -> { if (rowMovies.isNotEmpty()) item(key = "newm") {
                                        ItemsRow("Neu hinzugefügt · Filme", newMovies, cardW, snapOpen) { snapBrowse(BrowseReq("Neu hinzugefügt · Filme", rowMovies, SORT_NEW, db = BrowseDbReq(Kind.MOVIE, null))) }
                                    } }
                                    "topm" -> { if (topM.size >= 8) item(key = "topm") {
                                        ItemsRow("Top bewertet · Filme", topM, cardW, snapOpen, total = topM.size) { snapBrowse(BrowseReq("Top bewertet · Filme", topM, SORT_RATING)) }
                                    } }
                                    "news" -> { if (rowSeries.isNotEmpty()) item(key = "news") {
                                        ItemsRow("Neu hinzugefügt · Serien", newSeries, cardW, snapOpen) { snapBrowse(BrowseReq("Neu hinzugefügt · Serien", rowSeries, SORT_NEW, db = BrowseDbReq(Kind.SERIES, null))) }
                                    } }
                                    "tops" -> { if (topS.size >= 8) item(key = "tops") {
                                        ItemsRow("Top bewertet · Serien", topS, cardW, snapOpen, total = topS.size) { snapBrowse(BrowseReq("Top bewertet · Serien", topS, SORT_RATING)) }
                                    } }
                                    // T-285c: genre rows need the full list (not shown from the home snapshot)
                                    "sg" -> if (!data.partial) { seriesG.entries.take(3).forEach { (g, l) ->
                                        item(key = "sg:$g", contentType = "row") { ItemsRow("Serien · $g", seriesNew[g] ?: l, cardW, snapOpen, total = l.size) { snapBrowse(BrowseReq("Serien · $g", l, SORT_NEW, from = rowFrom(2, g, genreRows))) } }
                                    } }
                                    "mg" -> if (!data.partial) { movieG.entries.take(3).forEach { (g, l) ->
                                        item(key = "mg:$g", contentType = "row") { ItemsRow("Filme · $g", movieNew[g] ?: l, cardW, snapOpen, total = l.size) { snapBrowse(BrowseReq("Filme · $g", l, SORT_NEW, from = rowFrom(1, g, genreRows))) } }
                                    } }
                                    // T-276d: up to 5 smart collections, others every day; empty while the smart categories are off
                                    HomeLayout.COLLECTIONS -> homeColls.forEach { (g, l) ->
                                        item(key = "coll:$g", contentType = "row") { ItemsRow(g, l, cardW, snapOpen, total = l.size) { snapBrowse(BrowseReq(g, l, SORT_PLAYLIST)) } }
                                    }
                                }
                            }
                            // Build own home screen: entry at the end of the page
                            item(key = "editHome") {
                                Row(Modifier.padding(start = RowPadX + dpx(2), top = dpx(24))) {
                                    SmallPill("Startseite anpassen", icon = AIcon.Sliders) { SettingsNav.openPage = SettingsNav.HOME; onTab(MenuLogic.SETTINGS) }
                                }
                            }
                            if (movies.isEmpty() && series.isEmpty()) {
                                item(key = "emptyA", contentType = "hint") { EmptyHint("Diese Playlist enthält keine Filme oder Serien. Live TV findest du links.") }
                                item(key = "emptyB", contentType = "hint") { EmptyHint(CONTENT_MODE_HINT.format("Filme oder Serien", "Nur Live TV")) }
                            }
                        }
                        1, 2 -> {
                            val isM = tab == 1
                            val noun = if (isM) "Filme" else "Serien"
                            vodPage(
                                VodPage(
                                    id = tab, noun = noun, popTitle = if (isM) "Beliebte Filme" else "Beliebte Serien",
                                    empty = (if (isM) movies else series).isEmpty(), hero = heroItems, trend = trendK, top = if (isM) topM else topS,
                                    resume = resumeK, watch = watchK, recent = histK,
                                    new = if (isM) newMovies else newSeries, newAll = if (isM) rowMovies else rowSeries,
                                    newDb = BrowseDbReq(if (isM) Kind.MOVIE else Kind.SERIES, null), groups = if (isM) movieG else seriesG, from = { name, coll -> rowFrom(if (isM) 1 else 2, name, coll || genreRows) }, groupNew = if (isM) movieNew else seriesNew,
                                    colls = vodColls, collCount = vodCollCount, undo = ResumeUndo.last?.item?.kind == vodKind
                                ),
                                states[tab], scope, heroH, cardW, header, snapOpen, snapPlay, snapResume, snapBrowse
                            )
                        }
                        MenuLogic.ANIME, MenuLogic.KIDS -> {
                            // T-276f/g: the same page as Movies and Series; every list holds only titles of the hub, of the kind the switch shows
                            vodPage(
                                VodPage(
                                    id = tab, noun = hubNoun, popTitle = if (kidsTab) SmartCatTexts.KIDS_POPULAR else SmartCatTexts.ANIME_POPULAR, empty = hubList.isEmpty(),
                                    hero = pageHero, trend = trendHub, top = hubTop,
                                    resume = resumeHub, watch = watchHub, recent = recentHub,
                                    new = hubNew, newAll = hubList, newDb = null, groups = emptyMap(), colls = hubRows, modeHint = false, undo = ResumeUndo.last?.item?.let(hubFilter) == true
                                ),
                                states[tab], scope, heroH, cardW, header, snapOpen, snapPlay, snapResume, snapBrowse
                            )
                        }
                        MenuLogic.FAVS -> {
                            // Round 14: besides channels also movies and series (detail page > "Add to favorites")
                            val favM = Library.favs.mapNotNull { byId[it] }.filter { it.kind == Kind.MOVIE }
                            val favS = Library.favs.mapNotNull { byId[it] }.filter { it.kind == Kind.SERIES }
                            item(key = "favtop") { header(Modifier) }
                            if (favLive.isEmpty() && favM.isEmpty() && favS.isEmpty()) {
                                item(key = "favh") { RowTitle("Favoriten", null, null, onAll = null) }
                                item(key = "fave") {
                                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        EmptyState(AIcon.Heart, "Noch keine Favoriten", if (isTouch()) "Einen Sender lange berühren, bei Filmen und Serien auf der Detailseite „Zu Favoriten“ wählen." else "Auf einem Sender OK gedrückt halten, bei Filmen und Serien auf der Detailseite „Zu Favoriten“ wählen.",
                                            action = "Zu Live TV", actionModifier = Modifier.focusRequester(ContentFocus.req)) { onTab(3) }
                                    }
                                }
                            }
                            if (favLive.isNotEmpty()) {
                                item(key = "favh") { RowTitle("Favoriten · Sender", null, null, onAll = null) }
                                channelDetailItems("favg", favLive, ContentFocus.req, snapOpen, reorder = favLive)
                            }
                            if (favM.isNotEmpty()) {
                                item(key = "favmh") { RowTitle("Favoriten · Filme", null, null, onAll = null) }
                                cardGridItems("favm", favM, if (General.cardArt == 1) CARD_LAND else CARD_POSTER, if (favLive.isEmpty()) ContentFocus.req else null, snapOpen, reorder = favM)
                            }
                            if (favS.isNotEmpty()) {
                                item(key = "favsh") { RowTitle("Favoriten · Serien", null, null, onAll = null) }
                                cardGridItems("favs", favS, if (General.cardArt == 1) CARD_LAND else CARD_POSTER, if (favLive.isEmpty() && favM.isEmpty()) ContentFocus.req else null, snapOpen, reorder = favS)
                            }
                            val favCats = LazyKeysLogic.favouriteCategoryRows(CatFavs.list, liveP.keys)   // R-16: each name once (it is the row key)
                            if (favCats.isNotEmpty()) favCats.forEach { g ->
                                item(key = "fc:$g", contentType = "row") { ItemsRow(g, liveP[g].orEmpty(), cardW, snapOpen) { onTab(3) } }
                            }
                        }
                        MenuLogic.MYLIST -> {
                            item(key = "mltop") { header(Modifier) }
                            val wm = watchList.filter { it.kind == Kind.MOVIE }
                            val ws = watchList.filter { it.kind == Kind.SERIES }
                            if (wm.isEmpty() && ws.isEmpty()) {
                                item(key = "mlh") { RowTitle("Meine Liste", null, null, onAll = null) }
                                item(key = "mle") {
                                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        EmptyState(AIcon.Plus, "Noch nichts in deiner Liste", "Auf der Seite eines Films oder einer Serie „Meine Liste“ wählen.",
                                            action = "Filme entdecken", actionModifier = Modifier.focusRequester(ContentFocus.req)) { onTab(1) }
                                    }
                                }
                            }
                            if (wm.isNotEmpty()) {
                                item(key = "mlmh") { RowTitle("Meine Liste · Filme", null, null, onAll = null) }
                                cardGridItems("mlm", wm, CARD_POSTER, ContentFocus.req, snapOpen)
                            }
                            if (ws.isNotEmpty()) {
                                item(key = "mlsh") { RowTitle("Meine Liste · Serien", null, null, onAll = null) }
                                cardGridItems("mls", ws, CARD_POSTER, if (wm.isEmpty()) ContentFocus.req else null, snapOpen)
                            }
                        }
                        MenuLogic.VERLAUF -> {
                            // Recently watched; for series only the series title (the history stores one line per series)
                            item(key = "vltop") { header(Modifier) }
                            val vm = histShown.filter { it.kind == Kind.MOVIE }
                            val vs = histShown.filter { it.kind == Kind.SERIES }
                            if (vm.isEmpty() && vs.isEmpty()) {
                                item(key = "vlh") { RowTitle("Verlauf", null, null, onAll = null) }
                                item(key = "vle") {
                                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        EmptyState(AIcon.History, "Noch nichts angesehen", "Hier erscheinen die zuletzt gestarteten Filme und Serien.",
                                            action = "Filme entdecken", actionModifier = Modifier.focusRequester(ContentFocus.req)) { onTab(1) }
                                    }
                                }
                            }
                            if (vm.isNotEmpty()) {
                                item(key = "vlmh") { RowTitle("Verlauf · Filme", null, null, onAll = null) }
                                cardGridItems("vlm", vm, CARD_POSTER, ContentFocus.req, snapOpen)
                            }
                            if (vs.isNotEmpty()) {
                                item(key = "vlsh") { RowTitle("Verlauf · Serien", null, null, onAll = null) }
                                cardGridItems("vls", vs, CARD_POSTER, if (vm.isEmpty()) ContentFocus.req else null, snapOpen)
                            }
                        }
                        else -> {
                            item(key = "settop") { header(Modifier) }
                            item(key = "settings") { SettingsHub(onAdd, reload) }
                        }
                    }
                } }
            }
        }
        if (picker) {
            BackHandler(enabled = !hidden) { closePicker() }
            ProfilePicker { id -> closePicker(); if (id != Profiles.active) Profiles.switchTo(ctx, id) }
        }
        // T-107: the two buttons of the calm trailer (not focusable: the keys are handled above)
        if (bbTab) CalmButtons(calmA, bbItemState.value, Modifier.align(Alignment.BottomStart).padding(start = SideStart + dpx(56), bottom = dpx(64)))
        Sidebar(
            tab,
            { id -> scope.launch { states.getOrNull(id)?.scrollToItem(0) }; onTab(id) },
            Modifier.align(SidebarPrefs.align()).graphicsLayer { alpha = 1f - calmA() }, sideFocus
        ) { inSidebar = it }
    }
}

/**
 * T-276e: what the page of one area (Movies, Series, later the Anime and Kids hub) shows. [id] = menu id of the area; it is part
 * of the row keys, which the big preview, the focus and the scroll position depend on. [newAll] and [newDb]: the list behind
 * "Show all" of the new titles. The texts are dictionary keys.
 */
private class VodPage(
    val id: Int, val noun: String, val popTitle: String, val empty: Boolean, val hero: List<Item>, val trend: List<Item>, val top: List<Item>,
    val resume: List<Pair<Entry, Item>>, val watch: List<Item>, val recent: List<Item>,
    val new: List<Item>, val newAll: List<Item>, val newDb: BrowseDbReq?, val groups: Map<String, List<Item>>,
    /** T-663: the cards of the rows of [groups], newest first; the whole group goes to "Show all". */
    val groupNew: Map<String, List<Item>> = emptyMap(),
    /** T-276d: today's smart collections (name, titles) and how many there are in all. */
    val colls: List<Pair<String, List<Item>>> = emptyList(), val collCount: Int = 0,
    /** T-276f: false = an empty page does not point to the playlist's content mode (Anime hub: titles may not be recognised yet). */
    val modeHint: Boolean = true,
    /** T-633: a title of this page was just removed from "Continue watching": the row stays for its "Undo". */
    val undo: Boolean = false,
    /** T-732: where the list of a category row comes from (name, is it a smart collection); null = it cannot be read again (hubs). */
    val from: ((String, Boolean) -> BrowseFrom)? = null
)

/**
 * T-276e: the rows of an area page, moved out of [HomeScreen] unchanged; which rows appear is decided in [VodPageLogic].
 *
 * [p] is a new object on every run of the list content. The rows must not use it directly: a click handler that holds [p] is new
 * each time as well, and every card of the row would be composed again. So its values are read into locals first.
 */
private fun LazyListScope.vodPage(
    p: VodPage, state: LazyListState, scope: CoroutineScope, heroH: Dp, cardW: Int, header: @Composable (Modifier) -> Unit,
    onOpen: (Item) -> Unit, onPlay: (Item) -> Unit, onResume: (Entry, Item) -> Unit, onBrowse: (BrowseReq) -> Unit
) {
    val id = p.id
    val noun = p.noun
    val hero = p.hero
    if (hero.isNotEmpty()) item(key = "hero$id") { Hero(hero, heroH, false, onOpen, onPlay, header, { heroScroll(state) }) { scope.launch { state.animateScrollToItem(0) } } }
    else item(key = "top$id") { header(Modifier) }
    // Popular (trending, otherwise top rated) directly under the big picture. First row:
    // "Show all" up = profile at the top right, left = "To list" in the picture
    val top = p.top
    val pop = VodPageLogic.popular(p.trend, top)
    val popTitle = p.popTitle
    if (VodPageLogic.showsPopular(pop.size)) item(key = "pop$id") {
        ItemsRow(popTitle, pop, cardW, onOpen,
            total = pop.size, upReq = HeaderFocus.profile, leftReq = if (hero.isNotEmpty()) HeroFocus.second else null) {
            onBrowse(BrowseReq(popTitle, pop, SORT_PLAYLIST))
        }
    }
    if (VodPageLogic.showsHint(p.empty, hero.isNotEmpty(), pop.size)) item(key = "hint$id") { EmptyHint("Oben findest du alle $noun, Neuheiten, Top bewertet und Kategorien.") }
    val rl = p.resume
    if (rl.isNotEmpty() || p.undo) item(key = "res$id") { ResumeRow(rl, cardW, onResume) }
    val wl = p.watch
    if (wl.isNotEmpty()) item(key = "wl$id") { ItemsRow("Meine Liste", wl, cardW, onOpen, total = wl.size) { onBrowse(BrowseReq("Meine Liste · $noun", wl, SORT_PLAYLIST)) } }
    val recent = p.recent
    if (recent.isNotEmpty()) item(key = "hr$id") { ItemsRow("Zuletzt geschaut", recent, cardW, onOpen, total = recent.size) { onBrowse(BrowseReq("Zuletzt geschaut · $noun", recent, SORT_PLAYLIST)) } }
    if (p.empty) {
        item(key = "empty$id", contentType = "hint") { EmptyHint("Keine $noun in dieser Playlist") }
        if (p.modeHint) {
            item(key = "emptyMode$id", contentType = "hint") { EmptyHint(CONTENT_MODE_HINT.format(noun, "Nur Live TV")) }
        }
    }
    val new = p.new
    val newAll = p.newAll
    val newDb = p.newDb
    if (!p.empty && new.isNotEmpty()) item(key = "new$id") { ItemsRow("Neu hinzugefügt", new, cardW, onOpen) { onBrowse(BrowseReq("Neu hinzugefügt · $noun", newAll, SORT_NEW, db = newDb)) } }
    if (VodPageLogic.showsTop(top.size)) item(key = "best$id") { ItemsRow("Top bewertet", top, cardW, onOpen, total = top.size) { onBrowse(BrowseReq("Top bewertet · $noun", top, SORT_RATING)) } }
    val from = p.from
    p.groups.entries.take(VodPageLogic.GROUPS_MAX).forEach { (g, l) ->
        val row = p.groupNew[g] ?: l   // T-663
        item(key = "G$id:$g", contentType = "row") { ItemsRow(g, row, cardW, onOpen, total = l.size) { onBrowse(BrowseReq(g, l, SORT_NEW, from = from?.invoke(g, false))) } }
    }
    p.colls.forEach { (g, l) -> item(key = "C$id:$g", contentType = "row") { ItemsRow(g, l, cardW, onOpen, total = l.size) { onBrowse(BrowseReq(g, l, SORT_PLAYLIST, from = from?.invoke(g, true))) } } }
    if (VodPageLogic.showsMoreHint(p.groups.size, p.collCount)) item(key = "more$id", contentType = "hint") { EmptyHint("Weitere Kategorien findest du unter „Kategorien“ oben.") }
}


/** T-107, T-401: "Watch now" and "Stop trailer" over the calm trailer. Drawn only while visible; the selected one is filled. */
@Composable
private fun CalmButtons(fade: () -> Float, item: Item?, modifier: Modifier) {
    val shown by remember { derivedStateOf { fade() > 0.01f } }
    if (!shown) return
    Row(modifier.graphicsLayer { alpha = fade() }, horizontalArrangement = Arrangement.spacedBy(dpx(16))) {
        val started = item != null && ResumeTextLogic.startEntry(item, WatchStore.entries) != null   // T-534
        TrailerViewKey(if (started) "Fortsetzen" else "Jetzt ansehen", AIcon.Play, Billboard.calmSel == BillboardLogic.CALM_PLAY, main = true)
        TrailerViewKey("Trailer stoppen", AIcon.Stop, Billboard.calmSel == BillboardLogic.CALM_STOP, main = false)
    }
}


/** Shown when the playlist has no movies/series; most likely its content mode hides them. Args: kind of content, mode name. */
private const val CONTENT_MODE_HINT = "Es gibt keine %s. Falls es welche geben sollte, prüfe Einstellungen > Playlists: Der Inhaltsmodus dieser Playlist steht vielleicht auf „%s“."

@Composable
private fun EmptyHint(text: String) {
    // Round 17: notice with icon, larger and calmer (instead of a small gray line)
    Row(Modifier.padding(horizontal = DS.PageX, vertical = dpx(20)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(14))) {
        AppIcon(AIcon.Info, Accent2, size = dpx(26))
        Text(text, color = Tok.TextMid, fontSize = spx(19))
    }
}

object PillMemory {
    var key: String? = null
}

@Composable
private fun ItemsRow(
    title: String, list: List<Item>, cardW: Int, onOpen: (Item) -> Unit,
    firstReq: FocusRequester? = null, style: Int = -1,
    upReq: FocusRequester? = null, leftReq: FocusRequester? = null, total: Int? = null, link: String = "Alle anzeigen", onAll: () -> Unit
) {
    // After "Show all" and back: focus the link of this row again
    val key = NavState.tab.toString() + "|" + title
    val headerReq = remember { FocusRequester() }
    val firstCard = firstReq ?: remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (PillMemory.key == key) {
            focusSoon(250) { runCatching { headerReq.requestFocus() }.getOrDefault(false) }   // T-069d (before: after 250 ms)
            PillMemory.key = null
        }
    }
    // Picture type from "View" (default: cover); Top 10 always cover
    val st = if (style >= 0) style else if (General.cardArt == 1) CARD_LAND else CARD_POSTER
    CardRow(title, list, st, onOpen, { PillMemory.key = key; onAll() }, RowStates.get("${NavState.tab}|$title"), headerReq, firstCard,
        upReq = upReq, leftReq = leftReq, total = total, link = link)
}

@Composable
private fun ResumeRow(list: List<Pair<Entry, Item>>, cardW: Int, onResume: (Entry, Item) -> Unit) {
    val ctx = LocalContext.current
    // T-227 (audit B4): the row has no keys, so after a removal the next card moves into the focused slot; only the last card
    // loses its slot: move the cursor to the card before it first (the only card: to "Undo", T-633)
    val cardFocus = rememberFocusRemove(slotKeeps = true)
    val ids = list.map { it.second.id }
    val scope = rememberCoroutineScope()
    val undoReq = remember { FocusRequester() }
    Column {
        val g = LocalCardGrid.current
        Row(Modifier.padding(start = dpx(29), top = dpx(26), end = dpx(28)), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(dpx(16))) {
            // Typeset: row heading 26 sp, as the other row headings (was 23 sp)
            Text("Weiterschauen", color = Color.White, fontSize = spx(26), fontWeight = FontWeight.Bold)
            ResumeUndoKey(Modifier.focusRequester(undoReq)) {
                val r = ResumeUndo.restore(ctx)
                // The cursor goes to the card that is back; only then the button leaves
                scope.launch { if (r != null) focusSoon(800) { cardFocus.requester(r.item.id).takeFocus() }; ResumeUndo.clear(r) }
            }
            Text(if (isTouch()) "Lange berühren = entfernen" else "OK lange drücken = entfernen", color = Muted, fontSize = DS.TextHint, modifier = Modifier.padding(bottom = dpx(3)))
        }
        LazyRow(
            // T-633: Up goes to "Undo" while it is there
            modifier = Modifier.onPreviewKeyEvent { ev -> ResumeUndo.last != null && ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp && undoReq.takeFocus() },
            state = RowStates.get("${NavState.tab}|resume"),
            contentPadding = PaddingValues(start = RowPadX, end = RowPadX, top = dpx(12), bottom = dpx(10)),
            horizontalArrangement = Arrangement.spacedBy(g.gap)
        ) {
            items(list) { pair ->
                val e = pair.first
                val item = pair.second
                val se = if (e.season > 0 || e.ep > 0) e.season to e.ep else ResumeLogic.seasonEp(e.title)
                val multi = item.kind == Kind.SERIES && item.episodes.any { it.season != (se?.first ?: 1) }
                val epText = se?.let { if (multi) "S${it.first} · Folge ${it.second}" else "Folge ${it.second}" }
                val sub = when {
                    item.kind != Kind.SERIES -> ResumeTextLogic.card(e.pos)
                    e.next && epText != null -> "Als Nächstes: $epText"
                    epText != null -> epText
                    else -> e.title.removePrefix(item.title).trim()
                }
                // Long OK (and, T-224a, a long press on touch) removes the title from "Continue watching"
                val remove: () -> Unit = {
                    ResumeUndo.offer(e, item)
                    val take = {
                        WatchStore.remove(ctx, e.itemId)
                        AppToast.show(ctx, Lang.tr("Aus „Weiterschauen“ entfernt"))
                    }
                    // T-633: the only card: the cursor goes to "Undo", which is on screen one frame later
                    if (cardFocus.before(ids, item.id)) take() else scope.launch { focusSoon(300) { undoReq.takeFocus() }; take() }
                }
                WideCard(
                    item, sub, if (e.dur > 0) (e.pos.toFloat() / e.dur).coerceIn(0f, 1f) else 0f,
                    Modifier.width(g.wide).restoreFocus(item.id).then(cardFocus.target(item.id)).favKeys(remove), onLong = remove
                ) { onResume(e, item) }
            }
        }
    }
}

/** Wide landscape card (backdrop) with title and progress bar, like "Continue watching" in Netflix. */
@Composable
private fun WideCard(item: Item, sub: String?, progress: Float, modifier: Modifier, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    val m = rememberMeta(item)
    var f by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (f && !BbSwitch.off(BillboardPerfLogic.NO_WIDE_ZOOM)) focusScale(1.06f) else 1f, focusTween(), label = "wide")
    val fb = animateColorAsState(if (f) DS.FocusFill else Color.Transparent, focusTween(), label = "wideFb")
    val shape = RoundedCornerShape(DS.RadiusCard)
    val img = m?.backdrop ?: m?.poster ?: item.logo
    Column(modifier.focusZoom { sc }.billboardFocus(item) { f = it }.tapOrHold(onLong, onClick)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(shape)
                .background(Brush.linearGradient(listOf(colorFor(item).copy(alpha = .75f), Surf2)))
                .drawnBorder(DS.PictureFocusBorder, DS.RadiusCard) { fb.value }
        ) {
            if (img != null) ArtImage(img, item.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().captionShade(0.45f, 0.72f, Color.Black.copy(alpha = 0.87f)))
            AppIcon(AIcon.Play, Color.White, Modifier.align(Alignment.Center), 30.dp)
            Text(raw = true, text = item.shownTitle, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, end = 12.dp, bottom = if (progress > 0f) 14.dp else 10.dp))
            if (progress > 0f) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(DS.ProgressHeight)) {
                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(Accent2))
            }
        }
        if (sub != null) Text(sub, color = Muted, fontSize = DS.TextHint, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
    }
}

/** Second button in the big picture ("More info" / "To list"): target for Left from "Show all" of the first row. */
object HeroFocus { val second = FocusRequester() }

/** T-388: how often the studio looks for a block that is not there yet. */
private const val STUDIO_TRIES = 4

/** Index of the first item of one of the blocks [keys] in list order, -1 = not there. Pages through the list without drawing in between. */
private suspend fun findBlock(st: LazyListState, keys: List<String>): Int {
    var from = 0
    while (from < st.layoutInfo.totalItemsCount) {
        st.scrollToItem(from)
        val seen = st.layoutInfo.visibleItemsInfo.filter { it.index >= from }
        if (seen.isEmpty()) return -1
        seen.firstOrNull { i -> keys.any { StudioLogic.isBlock(i.key, it) } }?.let { return it.index }
        from = seen.last().index + 1
    }
    return -1
}

/** How far the big picture is pushed up (for the parallax effect); 0 when it is no longer at the top. */
private fun heroScroll(st: LazyListState): Int = if (st.firstVisibleItemIndex == 0) st.firstVisibleItemScrollOffset else 0

@Composable
private fun Hero(
    featured: List<Item>, heroH: Dp, home: Boolean, onOpen: (Item) -> Unit, onPlay: (Item) -> Unit,
    header: @Composable (Modifier) -> Unit, scrollY: () -> Int = { 0 }, onFocusTop: () -> Unit
) {
    val ctx = LocalContext.current
    var idx by remember { mutableIntStateOf(0) }
    // T-318b: the slideshow starts 20 s after U1 and stops 2 minutes after the last key; a key runs it again (HeroSlideLogic)
    LaunchedEffect(featured.size, General.heroSec) {
        if (featured.size <= 1 || General.heroSec <= 0) return@LaunchedEffect
        var shownSince = android.os.SystemClock.uptimeMillis()
        var wasRunning = false
        while (true) {
            delay(HeroSlideLogic.TICK_MS)
            val now = android.os.SystemClock.uptimeMillis()
            // T-388: the preview of the studio stands still on a weak device
            val on = HeroSlideLogic.running(now, StartGate.homeShownAtMs, Calm.lastKeyUptime()) && !(ViewLive.active && DevicePerf.reduceVisuals)
            if (on && !wasRunning) shownSince = now
            wasRunning = on
            if (on && HeroSlideLogic.due(now, shownSince, General.heroSec) && !Billboard.active &&
                !HeroSlideLogic.pausedByKeys(now, Calm.lastKeyUptime(), BbSwitch.off(BillboardPerfLogic.HERO_CALM_KEYS))) {
                idx = (idx + 1) % featured.size
                shownSince = now
            }
        }
    }
    val fadeMs = if (BbSwitch.off(BillboardPerfLogic.HERO_CUT)) 0 else HeroSlideLogic.fadeMs(Mem.tier(ctx), Look.motion)
    val item = featured[idx.coerceIn(0, featured.lastIndex)]

    // Picture across the full width (also behind the header), faded into the background at the left and bottom.
    // Round 14: without arrows; the description has more width (up to about the middle of the picture) and is no longer cut off (max. 250 characters).
    // Round 17c: parallax while scrolling (the constant zoom was removed for performance)
    // Hidden while a home screen trailer plays under the page (it would cover the video)
    // T-318e: one baked picture with its gradients (the bit NO_HERO_BAKE of the measurement mask brings back the layers of the old drawing)
    val baked = !BbSwitch.off(BillboardPerfLogic.NO_HERO_BAKE)
    // T-320a (test builds): the bit NO_HERO_LAYER keeps the layer only while a trailer hole needs the alpha
    val heroLayer = !BbSwitch.off(BillboardPerfLogic.NO_HERO_LAYER) || TrailerHole.rect != null
    Box(Modifier.fillMaxWidth().height(heroH).then(if (heroLayer) Modifier.graphicsLayer { alpha = if (TrailerHole.rect != null) 0f else 1f } else Modifier).then(if (baked) Modifier else Modifier.background(Bg)).clipToBounds().onFocusChanged { if (it.hasFocus) Billboard.cardFocus = false }) {
        if (baked) HeroBakedPicture(item, fadeMs, scrollY) else {
            Crossfade(item, animationSpec = tween(fadeMs), label = "heroBg") { c ->
                val m = rememberMeta(c)
                // 17c: calm picture (no constant zoom any more, which made the Fire TV redraw constantly); only slight parallax while scrolling
                Box(Modifier.fillMaxSize().graphicsLayer {
                    translationY = if (Look.motion == 0) 0f else scrollY() * 0.4f
                }) {
                    m?.backdrop?.let { ArtImage(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopEnd) }
                }
            }
            // Gradients: left and bottom into the background, subtle at the top behind the header; plus a soft vignette
            Box(Modifier.fillMaxSize().background(sideGradient(0f to Bg, 0.28f to Bg.copy(alpha = .9f), 0.5f to Bg.copy(alpha = .45f), 0.72f to Color.Transparent)))
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Bg.copy(alpha = .55f), 0.22f to Color.Transparent, 0.62f to Color.Transparent, 0.88f to Bg.copy(alpha = .85f), 1f to Bg)))
            Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color.Transparent, Bg.copy(alpha = .35f)), radius = 2200f)))
        }
        header(Modifier.align(Alignment.TopStart))
        Column(
            // Key look on TV: the buttons reserve a line for their label below, so the block itself needs less room at the bottom
            Modifier.align(Alignment.BottomStart).padding(start = dpx(39), bottom = dpx((if (home) 34 else 26) - (if (!isTouch()) 24 else 0)), end = if (Design.narrow) dpx(39) else 0.dp).widthIn(max = dpx(780)),
            verticalArrangement = Arrangement.spacedBy(dpx(10))
        ) {
            if (!BbSwitch.off(BillboardPerfLogic.NO_HERO_TEXT)) Crossfade(item, animationSpec = tween(0), label = "heroText") { c ->
                // with IMDb and Rotten Tomatoes rating (fetched the first time, then remembered on the device)
                val m = rememberFullMeta(c, rememberMeta(c))
                Column(verticalArrangement = Arrangement.spacedBy(dpx(if (home) 10 else 8))) {
                    // Only the picture quality: the filter above already says movie or series
                    qualityOf(c)?.let { Kicker(it.uppercase()) }
                    // T-107: the home slideshow uses the size of the big preview (one line), Classic keeps 80
                    val big = home && !General.homeClassic
                    val hsz = if (big) BillboardLogic.titleSp(c.shownTitle.length) else if (home) 80 else 72
                    Text(
                        raw = true, text = c.shownTitle, color = Tok.TextHi, fontSize = spx(hsz), lineHeight = spx(if (big) BillboardLogic.titleLineSp(hsz) else hsz),
                        fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.5).sp, maxLines = if (big) 1 else 2, overflow = TextOverflow.Ellipsis
                    )
                    HeroMetaLine(c, m, dots = !home)
                    m?.overview?.takeIf { it.isNotBlank() }?.let {
                        Text(raw = true, text = TitleText.short(it, 250), color = Tok.TextMid, fontSize = spx(19), lineHeight = spx(27), maxLines = 3)
                    }
                }
            }
            KeyGroup { group ->
                Row(
                    group.padding(top = dpx(if (home) 12 else 8)).onFocusChanged { if (it.hasFocus) onFocusTop() },
                    horizontalArrangement = Arrangement.spacedBy(dpx(16))
                ) {
                    // Polish: 48 dp minimum touch height on the other screens (was 46 dp)
                    val h = if (home) 52 else 48
                    // T-534: a started movie goes on where it was left, and the button says so
                    val started = ResumeTextLogic.startEntry(item, WatchStore.entries) != null
                    HeroButton(if (started) "Fortsetzen" else "Jetzt ansehen", AIcon.Play, true, Modifier.focusRequester(ContentFocus.req), h) { onPlay(item) }
                    // Start page, Movies and Series: the same second button ("My list" is on the detail page)
                    HeroButton("Mehr Infos", AIcon.Info, false, Modifier.focusRequester(HeroFocus.second), h = h) { onOpen(item) }
                }
            }
        }
        if (featured.size > 1) Row(
            Modifier.align(Alignment.BottomEnd).padding(end = dpx(if (home) 33 else 42), bottom = dpx(if (home) 30 else 20)),
            horizontalArrangement = Arrangement.spacedBy(dpx(12)), verticalAlignment = Alignment.CenterVertically
        ) {
            // T-318b: plain dots, no fill and no animation (the filling bar kept Home redrawing without end)
            featured.indices.forEach { i ->
                if (i == idx) Box(Modifier.width(dpx(40)).height(dpx(7)).clip(RoundedCornerShape(DS.RadiusPillPercent)).background(AccentMark))
                else Box(Modifier.width(dpx(7)).height(dpx(7)).clip(RoundedCornerShape(DS.RadiusPillPercent)).background(Color.White.copy(alpha = .45f)))
            }
        }
    }
}

@Composable
private fun SkeletonHome() {
    // T-310: still with "Motion: off", in steps on a weak device
    val mode = LoopAnimLogic.mode(Look.motion, DevicePerf.profile.smallImages)
    val phase = rememberLoopPhase(900, reverse = true, easing = androidx.compose.animation.core.FastOutSlowInEasing)
    // T-096: the pulse is applied as layer opacity (draw phase only). Before, the color was read here and the skeleton
    // was recomposed on every frame while the first list loaded. The blocks do not overlap, so the look is the same.
    val col = Color.White
    Column(Modifier.fillMaxSize().padding(horizontal = DS.PageX).padding(top = 24.dp).graphicsLayer { alpha = if (mode == LoopAnimLogic.Mode.OFF) 0.09f else 0.05f + 0.09f * phase.value }, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Box(Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(DS.RadiusXl)).background(col))
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            repeat(5) { Box(Modifier.width(150.dp).height(225.dp).clip(RoundedCornerShape(DS.RadiusCard)).background(col)) }
        }
    }
}

/** Background and info of the selected title. Reads the fade value only here and in layer lambdas, so fading does not recompose the home screen. */
@Composable
private fun BillboardLayer(fade: () -> Float, calm: () -> Float, item: State<Item?>, hidden: Boolean, infoMod: Modifier) {
    val shown by remember { derivedStateOf { fade() > 0.01f } }
    if (!shown) return
    val bi = item.value
    // Trailer only while the picture is fully there (not while it fades in or out)
    val full by remember { derivedStateOf { fade() > 0.95f } }
    // T-104: the muted live preview only while the picture is fully there and the home screen is not hidden under a page
    // no trailer either while this screen is kept hidden under a detail or person page (it played on, with sound,
    // under the page; the home trailer is on by default)
    // T-342a (test builds, bb_mask2 LIGHT_BACKDROP): the light background modelled on IMD TV instead of the full-window one
    if (!BbSwitch.off(BillboardPerfLogic.NO_BB_BACKDROP) && BbSwitch.on2(BillboardBakeMask.LIGHT_BACKDROP)) LightBackdrop(bi, Modifier.fillMaxSize(), fade = fade, liveOn = full && !hidden && PlaybackPrefs.homePreview)
    else if (!BbSwitch.off(BillboardPerfLogic.NO_BB_BACKDROP)) BillboardBackdrop(bi, Modifier.fillMaxSize(), fade = fade, trailerOn = BillboardLogic.trailerOn(BillboardLogic.trailerSetting(General.trailerHome, Billboard.askedId, Billboard.focused?.id), full, Billboard.trailerStopped, hidden), liveOn = full && !hidden && PlaybackPrefs.homePreview, calmFade = calm, cinema = !General.homeClassic, readShade = true, onScreen = !hidden)
    if (!BbSwitch.off(BillboardPerfLogic.NO_BB_INFO)) bi?.let { BillboardInfo(it, infoMod.graphicsLayer { alpha = fade() * (1f - calm()); translationY = (1f - fade()) * 20.dp.toPx() }) }
}

/** Home rows without adult titles when Parental control > "never on the home pages" is on ([on]). */
private fun homeSafe(list: List<Item>, on: Boolean): List<Item> =
    PrivateCats.filter(if (!on) list else list.filterNot { ParentalLogic.isAdult(it) })
