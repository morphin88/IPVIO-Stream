package com.ipvio.stream

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.offset
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.Locale
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

/** [genre]: set when the view was opened from an IPVIO genre category; the Genre pill then shows it (#27). */
/** [category]: set when the view was opened from a category tile (#27): the Genre pill shows it; the list already is that category. */
data class BrowseReq(val title: String, val items: List<Item>, val sort: Int = 0, val genre: String? = null, val category: String? = null,
    /** #27: the categories of the page the view was opened from; the "Category" pill switches between them (replaces the list). */
    val siblings: List<Pair<String, List<Item>>>? = null,
    /** T-108e: set when [items] is exactly a provider category or a whole kind; the test build then pages from the database. */
    val db: BrowseDbReq? = null,
    /** T-369 (#430): [sort] is the user's category sort choice and wins over the global "Default sort". */
    val sortFixed: Boolean = false,
    /** T-637: set with [siblings]: [CatSortLogic.scope] of the categories page, for the sort of the picked category. */
    val sortScope: String? = null,
    /** T-732: the category [items] are from, to read it again; null = the list stays as it was opened. */
    val from: BrowseFrom? = null)

/**
 * #27: the categories currently shown on the Categories page; read when a category is picked (set while that page is composed).
 * T-569: held weakly. The page itself remembers the list while it is open, and an opened category has it in its [BrowseReq].
 */
object BrowseSiblings {
    /** T-637: [CatSortLogic.scope] of the shown categories. */
    var scope: String? = null
    @Volatile private var shown = java.lang.ref.WeakReference<List<Pair<String, List<Item>>>>(null)
    var entries: List<Pair<String, List<Item>>>
        get() = shown.get() ?: emptyList()
        set(v) { shown = java.lang.ref.WeakReference(v) }
}

class BrowseState(req0: BrowseReq) {
    /** Titles of the view; grows when a Stalker category is loaded further on opening ([StalkerMore]). */
    var req by mutableStateOf(req0)
    var sort by mutableIntStateOf(defaultSort(req))
    var minRi by mutableIntStateOf(0)
    /** Year range: from/to, 0 = no limit ("Alle"). #27 UX: "Ab" and "Bis" pills; "2025 – 2025" = only 2025. */
    var yearFrom by mutableIntStateOf(0)
    var yearTo by mutableIntStateOf(0)
    var yearOpen by mutableStateOf(false)
    var genre by mutableStateOf<String?>(null)
    var country by mutableStateOf<String?>(null)
    /** Language filter (code from [LangTagLogic], "?" = untagged), null = all. Saved per type in [BrowseLangPrefs]. */
    var lang by mutableStateOf<String?>(null)
    internal var langInit = false
    internal var genreInit = false
    /** Source with several playlists: -1 = all, otherwise index into [PlaylistStore.sourceNames]. */
    var source by mutableIntStateOf(-1)
    var focused by mutableIntStateOf(0)
    /** State of the genre detection with which it was sorted. New info re-sorts only on request (no reordering under the cursor). */
    var ver by mutableIntStateOf(Classifier.version)
    // Last computed result: returning from the detail page shows the same list again immediately
    internal var lastKey: BrowseKey? = null
    internal var lastList: List<Item>? = null
    /** T-108: the request [lastList] was built for (the Category pill changes the request but not the key). */
    internal var lastReq: BrowseReq? = null
    internal var lastFacets: KeptFacets? = null
    /** T-069: language choices of [req]'s titles (counted in the background, kept for the return from the detail page) */
    internal var lastLangs: Pair<List<Item>, List<String>>? = null
    /** T-553: [lastLangs] was counted with the language index ([LangVersions.ready]); without it only the shown versions count. */
    internal var lastLangsFull = false
}

internal data class BrowseKey(val sort: Int, val minRi: Int, val year: String, val genre: String?, val country: String?, val ver: Int, val source: Int = -1, val lang: String? = null)

/** T-553: the last filter choices with the genre version and everything else they were made from. */
internal class KeptFacets(val ver: Int, val made: FacetsMade, val facets: Facets)

/** Choices for the filters (genres, countries, years) – from the titles of the list. */
internal class Facets(val genres: List<String>, val countries: List<Pair<String, String>>, val years: List<String>)

object BrowsePrefs {
    var detail by mutableStateOf(true)
    val cinema: Boolean get() = detail
    private var inited = false
    fun init(c: Context) {
        if (inited) return
        inited = true
        // Round 18: cinema is the default view (new key "detail2" so the old preset "Grid" does not stick)
        detail = Profiles.sp(c, "ipvio_browse").getBoolean("detail2", true)
    }
    fun set(c: Context, v: Boolean) {
        detail = v
        Profiles.sp(c, "ipvio_browse").edit().putBoolean("detail2", v).apply()
    }
}

internal val SORTS = listOf("Neu hinzugefügt", "Beliebtheit", "Rating: beste zuerst", "Rating: schwächste zuerst", "Jahr: neueste zuerst", "Jahr: älteste zuerst", "A–Z", "Z–A", "Playlist", "Zuletzt geändert")

/** Sort a list starts with: the fixed default from the settings, otherwise the one the tab brought along. */
internal fun defaultSort(tabSort: Int): Int =
    if (AppSettings.browseSort in SORTS.indices) AppSettings.browseSort else tabSort.coerceIn(0, SORTS.lastIndex)

/** T-369: a fixed category sort wins over the global default. */
internal fun defaultSort(req: BrowseReq): Int = if (req.sortFixed) req.sort.coerceIn(0, SORTS.lastIndex)
    else SeriesModLogic.sortFor(defaultSort(req.sort), hasDates = req.items.firstOrNull().let { it == null || it.kind == Kind.SERIES })

/** Index of "Zuletzt geändert" in [SORTS]: appended at the end so stored sort indexes (browse_sort, fixed indexes in Home and Search) keep their meaning. */
internal const val SORT_LAST_MODIFIED = SeriesModLogic.SORT_INDEX
private val RATING_LABELS = listOf("Alle", "≥ 5", "≥ 6", "≥ 7", "≥ 8", "≥ 9")
private val RATING_VALUES = listOf(0.0, 5.0, 6.0, 7.0, 8.0, 9.0)

/** Sorts by a key computed only ONCE per title (not on every comparison). */
private fun <K : Comparable<K>> List<Item>.sortedByCached(descending: Boolean, key: (Item) -> K): List<Item> {
    val keyed = map { it to key(it) }
    val sorted = if (descending) keyed.sortedByDescending { it.second } else keyed.sortedBy { it.second }
    return sorted.map { it.first }
}

private fun yearOf(i: Item): Int = MetaRepo.cached(i)?.year?.toIntOrNull() ?: i.year ?: 0

private fun countryName(code: String): String =
    Locale.Builder().setRegion(code).build().getDisplayCountry(Lang.locale()).ifBlank { code }

private fun facetsOf(items: List<Item>): Facets {
    val g = HashSet<String>(); val c = HashSet<String>(); val y = HashSet<Int>()
    for (i in items) {
        val m = MetaRepo.cached(i)
        if (m != null) { g.addAll(Genres.categoriesOf(m)); c.addAll(m.countries) }
        val yr = yearOf(i)
        if (yr > 0) y.add(yr)
    }
    c.remove("--")
    return Facets(
        g.sortedWith(String.CASE_INSENSITIVE_ORDER),
        c.map { it to countryName(it) }.sortedBy { it.second.lowercase() },
        y.sortedDescending().map { it.toString() }
    )
}

/** T-553: everything [facetsOf] and [BrowseFacetsDb] depend on. Read before the pass over the titles. Background thread only. */
private fun facetsMade(c: Context, req: BrowseReq, ver: Int): FacetsMade {
    val db = req.db != null && PlaylistStore.dbKey != null
    val seen = listOf(ver, MetaRepo.choiceChanges, Lang.code())
    return if (!db) FacetsMade(req, seen, null)
    else FacetsMade(req, seen + listOf(PlaylistStore.dbKey, PlaylistStore.hiddenNow, Parental.version, DeadLinks.hide, DeadLinks.version, IgnoredGroups.version), PlaylistStore.catalog(c))
}

/** Key of the year range for [BrowseKey]: "from-to", 0 = no limit. */
private fun yearKey(from: Int, to: Int): String = "$from-$to"

private fun yearText(from: Int, to: Int): String = FilterRangeLogic.label(from, to, Lang.tr("Von"), Lang.tr("Bis"))

/** Only titles of one source; duplicate movies are replaced by the version of this source. */
private fun ofSource(items: List<Item>, k: Int): List<Item> {
    if (k < 0) return items
    val seen = HashSet<String>()
    return items.mapNotNull { i -> (if (PlaylistStore.inSource(i, k)) i else PlaylistStore.twin(i, k))?.takeIf { seen.add(it.id) } }
}

/** T-099: each title in [lang] when it has a version in that language (others are dropped by the filter after). */
private fun inLanguage(items: List<Item>, lang: String?): List<Item> {
    if (lang == null) return items
    val seen = HashSet<String>()
    return items.mapNotNull { i -> (LangVersions.inLang(i, lang) ?: i).takeIf { seen.add(it.id) } }
}

/** T-108e: what the view filters, for [BrowseDb] (the database serves only lists the old path gives the same way). */
private fun browseWant(c: Context, req: BrowseReq, k: BrowseKey): BrowseDbLogic.Want {
    val db = req.db
    val stalker = StalkerMore.added.isNotEmpty() ||
        (db?.category != null && StalkerMore.total(c, db.category, setOf(db.kind)) != null)
    return BrowseDbLogic.Want(
        sort = k.sort, ratingFilter = k.minRi != 0, yearFilter = k.year != yearKey(0, 0), genre = k.genre != null,
        country = k.country != null, lang = k.lang != null, source = k.source >= 0,
        severalPlaylists = PlaylistStore.sourceNames.size > 1, sublist = PlaylistStore.sublistOn, stalker = stalker,
        hideAdult = Parental.hideAdult, hideBroken = DeadLinks.hide, ignored = !IgnoredGroups.isEmpty,
        privateWhole = (PrivateCats.active && db?.category == null) || HubHide.active   // T-276i: hidden hub titles need the pass
    )
}

/** The filter of a view (rating, year, genre, country, language); shared by the old path and the database mode (T-108e). */
private fun keepOf(k: BrowseKey): (Item) -> Boolean =
    BrowseFilterLogic.keep(RATING_VALUES[k.minRi], k.year, k.genre, k.country, k.lang) { MetaRepo.cached(it) }

private fun filterAndSort(items: List<Item>, k: BrowseKey, stop: () -> Unit = {}): List<Item> {
    val ticker = StopTicker(stop)
    // T-099: lists show one language version per title; a language filter takes the version in that language
    val keep = keepOf(k)
    // T-108e (E16): a category placeholder of the database mode is never a card
    val f = inLanguage(ofSource(items, k.source), k.lang).filter { ticker.tick(); !CatPlaceholder.isPlaceholder(it) && keep(it) }
    stop()   // T-610: not into the sort for a choice that is already replaced
    return when (k.sort) {
        0 -> RecentSortLogic.newestFirst(f) { it.added }   // #22: provider's added date, playlist order without dates
        1 -> f.sortedByCached(true) { ticker.tick(); MetaRepo.cached(it)?.votes ?: -1 }
        2 -> f.sortedByCached(true) { ticker.tick(); MetaRepo.cached(it)?.score() ?: -1.0 }
        3 -> f.sortedByCached(false) { ticker.tick(); MetaRepo.cached(it)?.score() ?: 99.0 }
        4 -> f.sortedByCached(true) { ticker.tick(); yearOf(it) }
        5 -> f.sortedByCached(false) { ticker.tick(); if (yearOf(it) == 0) 9999 else yearOf(it) }
        6 -> f.sortedByCached(false) { ticker.tick(); it.title.lowercase() }
        7 -> f.sortedByCached(true) { ticker.tick(); it.title.lowercase() }
        // Series with new episodes first (Xtream "last_modified"); titles without a value keep the "recently added" order
        SORT_LAST_MODIFIED -> SeriesModLogic.sortNewestFirst(f, { it.added }) { ticker.tick(); SeriesModLogic.sortDate(SeriesMod.of(it), it.added) }
        else -> f
    }
}

/**
 * T-108e (E14): the database-mode pass of a view: the same filter as [filterAndSort] plus the filters the in-memory list has
 * already applied ([PlaylistStore.channels]: parental control, broken titles, ignored categories; private categories for a
 * whole kind), and the TMDB sort keys of [filterAndSort] (sorts 1–5; the others come from the index).
 */
private fun passOf(k: BrowseKey, whole: Boolean, stop: () -> Unit = {}): BrowseDb.Pass {
    val keep = keepOf(k)
    val shown = PlaylistStore.shownFilter()
    val priv = whole && PrivateCats.active
    val privKeys = PrivateCats.keys
    val privParental = PrivateCats.parental
    // T-610: asked once per block of cards; the sort keys follow their card at once
    val ticker = StopTicker(stop)
    val all: (Item) -> Boolean = { i -> ticker.tick(); keep(i) && shown(i) && !HubHide.hides(i) && !(priv && PrivateLogic.isPrivate(i, privKeys, privParental)) }
    return when (k.sort) {
        1 -> BrowseDb.Pass(all, { (MetaRepo.cached(it)?.votes ?: -1).toDouble() }, true)
        2 -> BrowseDb.Pass(all, { MetaRepo.cached(it)?.score() ?: -1.0 }, true)
        3 -> BrowseDb.Pass(all, { MetaRepo.cached(it)?.score() ?: 99.0 }, false)
        4 -> BrowseDb.Pass(all, { yearOf(it).toDouble() }, true)
        5 -> BrowseDb.Pass(all, { (if (yearOf(it) == 0) 9999 else yearOf(it)).toDouble() }, false)
        // Series with new episodes first; the pass starts from the "recently added" order ([BrowseDbLogic.passBase])
        SORT_LAST_MODIFIED -> BrowseDb.Pass(all, { SeriesModLogic.sortDate(SeriesMod.of(it), it.added).toDouble() }, true)
        else -> BrowseDb.Pass(all, null, false)
    }
}

/**
 * T-507: the first posters of the category [name] in Browse sort [sort], beside the category list: the same functions as the
 * opened category, so both show the same order. [items] = its titles in memory (with the ones a portal loaded later, [more]);
 * [dbKind] = set in the database mode for a provider category; [unique] leaves out second entries of a film.
 */
internal suspend fun categoryPreview(
    c: Context, name: String, items: List<Item>, sort: Int, dbKind: Kind?, more: List<Item>, unique: (List<Item>) -> List<Item>
): List<Item> = withContext(Dispatchers.Default) {
    val max = CatPreviewLogic.MAX
    val key = BrowseKey(sort, 0, yearKey(0, 0), null, null, Classifier.version)
    var base = items
    if (dbKind != null) {
        val db = BrowseDbReq(dbKind, name)
        val paged = BrowseDb.open(c, db, sort, browseWant(c, BrowseReq(name, items, sort, category = name, db = db), key), 0,
            { emptyList() }, pass = { passOf(key, false) }, quiet = true)
        if (paged != null) return@withContext unique((0 until minOf(paged.size, max * 2)).mapNotNull { paged.at(it) }).take(max)
        // No database list (several playlists, portal): the titles in memory. A portal category that is not fully in the
        // database (T-358), or a category without a title in memory, takes the database preview with the ones loaded later.
        val portal = more.isNotEmpty() || StalkerMore.total(c, name, setOf(dbKind)) != null
        if (portal || items.all { CatPlaceholder.isPlaceholder(it) }) {
            val fromDb = runCatching { CatCounts.preview(c, dbKind, name) }.getOrNull()
            // The preview comes newest first; the sort expects the order of the list (oldest first)
            CatStalkerLogic.preview(fromDb, more, max) { it.id }?.let { base = it.asReversed() }
        }
    }
    unique(filterAndSort(base, key)).take(max)
}

/** T-732: [req] with the titles its category has in [fresh]; a category that is gone keeps its titles. The Category pill gets the new lists too. */
private fun rereadOf(req: BrowseReq, from: BrowseFrom, fresh: CatReq): BrowseReq {
    val titles = CatRebuildLogic.titles(from.auto, from.name, fresh.ipvio, fresh.provider) ?: return req.copy(from = from)
    return req.copy(
        items = if (from.auto) titles else StalkerMore.withAdded(from.name, titles), from = from,
        siblings = req.siblings?.map { (n, l) -> n to (if (isTopEntry(n)) l else CatRebuildLogic.titles(from.auto, n, fresh.ipvio, fresh.provider) ?: l) }
    )
}

@Composable
fun BrowseScreen(
    state: BrowseState, gridState: LazyGridState, tab: Int,
    onOpen: (Item) -> Unit, onBack: () -> Unit, onGoTab: (Int) -> Unit,
    all: List<Item> = emptyList(), onPlay: (Item, String, String, Long) -> Unit = { _, _, _, _ -> },
    onPerson: (PersonRef) -> Unit = {}
) {
    val ctx = LocalContext.current
    BrowsePrefs.init(ctx)
    val req = state.req
    val ver = state.ver
    // T-096: derived, so the whole screen is recomposed once when new info exists, not at every genre detection step
    // T-732: also when the playlist of an opened category was loaded again
    val newer by remember(ver, req.from) { derivedStateOf { Classifier.version != ver || (req.from != null && catContent().list.let { it != 0 && it != req.from.list }) } }
    var rereading by remember { mutableStateOf(false) }
    val sideFocus = remember { FocusRequester() }
    val filterFocus = remember { FocusRequester() }
    val restoreFocus = remember { FocusRequester() }
    val lastTitleFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
var restoreIdx by remember { mutableIntStateOf(state.focused) }
    // Round 18: "New info · refresh" reloads the list and puts the focus on the first title (instead of into the sidebar)
    var jumpFirst by remember { mutableStateOf(false) }
    var jumpTick by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    var inSidebar by remember { mutableStateOf(false) }
    var inFilters by remember { mutableStateOf(false) }

    BackHandler(enabled = inSidebar || inFilters || isTouch()) { onBack() }   // T-224f (M5): Back leaves at once on touch
    BackHandler(enabled = BrowseTouchLogic.backFocusesFilter(isTouch(), inFilters, inSidebar)) { runCatching { filterFocus.requestFocus() } }   // T-224f (M5): Back leaves at once on touch

    // Filter choices and result list are computed in the background ("All movies" can have 60,000 titles)
    val facets by produceState(state.lastFacets?.takeIf { it.ver == ver }?.facets, req, ver) {
        val kept = state.lastFacets
        val now = withContext(Dispatchers.Default) {
            // T-553: nothing they are made from has changed (return from a detail page): the same choices again
            val made = facetsMade(ctx, req, ver)
            if (kept != null && kept.made.sameAs(made)) return@withContext kept
            // T-108 (R6): database mode: the choices of the whole list, not only of the titles in memory
            val db = req.db?.let { d -> runCatching { BrowseFacetsDb.read(ctx, d) }.getOrNull() }
            val f = if (db != null) facetsOf(db.items).let { f -> Facets(f.genres, f.countries, (f.years.mapNotNull { it.toIntOrNull() } + db.years).distinct().sortedDescending().map { it.toString() }) }
            else facetsOf(req.items)
            KeptFacets(ver, made, f)
        }
        state.lastFacets = now
        value = now.facets
    }
    val genres = facets?.genres.orEmpty()
    // #27: opened from an IPVIO genre category: show it in the Genre pill. The list already is that genre, so it does not change.
    // Only a real genre of this list is taken over (not "Sonstige" or the name of an imported source).
    LaunchedEffect(genres) {
        if (!state.genreInit && genres.isNotEmpty()) {
            state.genreInit = true
            val g = req.genre
            if (g != null && state.genre == null && g in genres) state.genre = g
        }
    }
    val countries = facets?.countries.orEmpty()
    val browseKind = remember(req) { req.items.firstOrNull()?.kind }
    remember { SeriesMod.init(ctx); 0 }
    // Restore the saved language once, before the first list is computed
    remember(state) { if (!state.langInit) { state.langInit = true; state.lang = BrowseLangPrefs.get(ctx, browseKind) }; 0 }
    // T-069: counted in the background ("All movies" can have 60,000 titles), like the other filter choices; the pill appears with the result
    // T-553: counted once more when the language index arrives while the list is open (the database mode counts without it)
    val langIndex = LangVersions.ready && (req.db == null || PlaylistStore.dbKey == null)
    val langOptions by produceState(state.lastLangs?.takeIf { it.first === req.items }?.second ?: emptyList(), req, langIndex) {
        val items = req.items
        val kept = state.lastLangs?.takeIf { it.first === items }
        if (kept != null && BrowseLangLogic.keepChoices(state.lastLangsFull, langIndex)) { value = kept.second; return@produceState }
        // T-099: also the languages of the versions the list does not show
        val counted = withContext(Dispatchers.Default) {
            // T-108 (R6): database mode: every language of the whole list
            req.db?.let { d -> runCatching { BrowseFacetsDb.read(ctx, d) }.getOrNull()?.langs?.takeIf { it.isNotEmpty() } }
                ?: BrowseLangPrefs.availableOf(items.flatMap { LangVersions.langsOf(it) })
        }
        state.lastLangs = items to counted; state.lastLangsFull = langIndex
        // T-553: a second count never adds the pill while the cursor is in the filter row (the pills behind it would move)
        if (kept != null && counted != kept.second) snapshotFlow { inFilters }.first { !it }
        value = counted
    }
    val key = BrowseKey(state.sort, state.minRi, yearKey(state.yearFrom, state.yearTo), state.genre, state.country, ver, state.source, state.lang)
    // T-108e: a database page could not be read (playlist reloaded meanwhile): compute the list on the old path again
    var dbRetry by remember { mutableIntStateOf(0) }
    // T-400: the choice the shown list was computed for, as state: a new list equal to the old one changes nothing else
    var shownKey by remember { mutableStateOf<BrowseKey?>(null) }
    val listOrNull by produceState(state.lastList?.takeIf { state.lastKey == key && state.lastReq === req }, req, key, dbRetry) {
        // T-108e: the paged list of the return from the detail page is kept with its page cache (S6); only for the same request
        if (dbRetry == 0 && state.lastKey == key && state.lastReq === req && (state.lastList as? BrowsePaged)?.broken == false) { shownKey = key; return@produceState }
        value = withContext(Dispatchers.Default) {
            // T-610: a new choice ends this pass (before, it ran to its end beside the new one)
            val stop: () -> Unit = { ensureActive() }
            // T-108 (F46): the database mode opens the list from the (new) database again after a page failed
            val paged = if (BrowseDbLogic.openFromDb(dbRetry, PlaylistStore.dbKey != null)) BrowseDb.open(ctx, req.db, key.sort, browseWant(ctx, req, key), state.focused, {
                filterAndSort(req.items, key, stop).map { it.id }
            }, pass = { passOf(key, req.db?.category == null, stop) }, lang = key.lang) else null
            paged ?: run {
                if (key.lang != null) LangVersions.ensure()   // T-553: a language filter needs the other versions of the titles
                val t0 = SpeedLog.now()
                filterAndSort(req.items, key, stop).also { SpeedLog.since("S2", "category list filtered and sorted", t0, it.size) }   // T-108b
            }
        }.also { state.lastKey = key; state.lastList = it; state.lastReq = req }
        shownKey = key
    }
    val list = listOrNull.orEmpty()
    val ready = listOrNull != null
    // T-400: titles the open year window shows; null while the list for the new choice is still computed
    val hits = if (ready && shownKey == key) list.size else null
    val paged = list as? BrowsePaged
    ReadAhead(state, list, ready, gridState, listState)
    // T-108e: back to the old path when a page fails
    LaunchedEffect(paged?.broken) { if (paged?.broken == true) { state.lastKey = null; state.lastList = null; dbRetry++ } }

    // T-550: the list became shorter than the cursor position: without a card at the cursor no title could be reached again
    LaunchedEffect(ready, list.size) {
        if (!ready) return@LaunchedEffect
        restoreIdx = BrowseCursorLogic.inList(restoreIdx, list.size)
        val at = BrowseCursorLogic.inList(state.focused, list.size)
        if (at != state.focused) { state.focused = at; jumpTick++ }
    }

    LaunchedEffect(ready) {
        if (!ready) return@LaunchedEffect
        LastFocus.pending = null
        if (BrowsePrefs.cinema) {
            listState.scrollToItem(restoreIdx)
            withFrameNanos { }
            withFrameNanos { }
            runCatching { restoreFocus.requestFocus() }
        } else {
            // T-069d: as soon as the grid is laid out (before: always after 200 ms)
            focusSoon(200) { runCatching { restoreFocus.requestFocus() }.getOrDefault(false) }
        }
    }

    // T-079: a changed filter or sort starts the list at the first title again (the focus stays on the filters)
    // T-550: another category as well; by its name, because the portal's "load more" also replaces the request
    val filterSig = BrowseCursorLogic.signature(req.category, state.sort, state.minRi, state.yearFrom, state.yearTo, state.genre, state.country, state.source, state.lang)
    var sigSeen by remember { mutableStateOf(filterSig) }
    LaunchedEffect(filterSig) {
        if (sigSeen == filterSig) return@LaunchedEffect
        sigSeen = filterSig
        state.focused = 0; restoreIdx = 0; jumpTick++
        var w = 0
        while (state.lastKey != key && w < 5000) { delay(50); w += 50 }
        if (BrowsePrefs.cinema) { listState.scrollToItem(0) } else { runCatching { gridState.scrollToItem(0) } }
    }

    LaunchedEffect(jumpFirst) {
        if (!jumpFirst) return@LaunchedEffect
        // wait until the re-sorted list is ready (at most 5 s), then to the very top and highlight the first title
        var w = 0
        while (state.lastKey != key && w < 5000) { delay(50); w += 50 }
        if (BrowsePrefs.cinema) { listState.scrollToItem(0) } else { runCatching { gridState.scrollToItem(0) } }
        withFrameNanos { }
        withFrameNanos { }
        delay(150)
        runCatching { restoreFocus.requestFocus() }
        jumpFirst = false
    }

    Box(
        // T-400: the trailer of the cinema view plays under the page ([TrailerHole])
        Modifier.fillMaxSize().holeBackground(Bg)
            .onPreviewKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown && e.key == Key.Menu) { runCatching { filterFocus.requestFocus() }; true } else false
            }
    ) {
        Column(Modifier.fillMaxSize().sidebarPad().padding(horizontal = 32.dp, vertical = DS.PageY)) {
            // T-079: chips for the active filters (OK removes one), "Zurücksetzen" removes all; only shown while a filter is on
            val chips = buildList<Triple<String, String, () -> Unit>> {
                if (state.sort != req.sort) add(Triple("sort", SORTS[state.sort]) { state.sort = req.sort })
                if (state.minRi != 0) add(Triple("rating", RATING_LABELS[state.minRi]) { state.minRi = 0 })
                if (state.yearFrom != 0 || state.yearTo != 0) add(Triple("year", yearText(state.yearFrom, state.yearTo)) { state.yearFrom = 0; state.yearTo = 0 })
                state.genre?.let { g -> add(Triple("genre", g) { state.genre = null }) }
                countries.firstOrNull { it.first == state.country }?.let { c -> add(Triple("country", c.second) { state.country = null }) }
                if (state.lang != null) add(Triple("lang", if (state.lang == LangTagLogic.UNKNOWN) Lang.tr("Ohne Kennung") else LangTagLogic.name(state.lang!!))
                    { state.lang = null; BrowseLangPrefs.set(ctx, browseKind, null) })
                if (state.source >= 0) PlaylistStore.sourceNames.getOrNull(state.source)?.let { n -> add(Triple("source", n) { state.source = -1 }) }
            }
            // The focus moves to its new place BEFORE the chip is removed (otherwise Compose briefly picks the sidebar):
            // to the last other chip, or to the first filter tile when no other chip is left.
            val chipReq = remember { mutableMapOf<String, FocusRequester>() }
            // T-230 (audit B7): Up from the titles goes back to the last used filter, not to the nearest one. Direct requests
            // ("Back = Filter", Menu, a removed chip) still go to "Sort" (filterFocus), see FocusSwapLogic.rowEntersRemembered.
            val pillChoice = remember { FocusChoice() }
            val pillReq = remember { mutableMapOf<String, FocusRequester>() }
            fun pill(k: String): Modifier = Modifier.rememberFocusIn(pillChoice, pillReq.getOrPut(k) { FocusRequester() })
            // T-474: Up from the titles (and from an empty result) goes to the last used filter, else to the first one
            val toFilters: () -> Unit = {
                val last = pillChoice.target
                if (last == null || !runCatching { last.requestFocus() }.getOrDefault(false)) runCatching { filterFocus.requestFocus() }
            }
            // T-474: Down from the filters, their chips and the quick settings button goes back to the title the cursor was on
            val toTitle: () -> Unit = {
                val req1 = if (BrowsePrefs.cinema) restoreFocus else lastTitleFocus
                if (!runCatching { req1.requestFocus() }.getOrDefault(false)) scope.launch {
                    if (BrowsePrefs.cinema) listState.scrollToItem(state.focused) else runCatching { gridState.scrollToItem(state.focused) }
                    focusSoon(600) { runCatching { req1.requestFocus() }.getOrDefault(false) }
                }
            }
            fun downKey(toChip: Boolean): Modifier = Modifier.onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown || e.key != Key.DirectionDown) false
                else if (toChip && chips.isNotEmpty()) runCatching { chipReq.getOrPut(chips.first().first) { FocusRequester() }.requestFocus() }.getOrDefault(false)
                else if (ready && list.isNotEmpty()) { toTitle(); true }
                else false
            }
            // T-071: title, counter and filters in one card (title next to the filters, no extra title line above)
            // T-474: not clipped and above the list, so the name below the quick settings button is not cut off
            Column(
                Modifier.zIndex(1f).fillMaxWidth().background(Surf, RoundedCornerShape(DS.RadiusKey)).padding(start = 18.dp, end = 18.dp, top = 10.dp)
            ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                // Typeset: page title 38 sp, as on the categories screen and in Settings (was 26 sp)
                // Harden: a long category name is cut with an ellipsis instead of being clipped
                // Layout: the title takes the space it needs and is cut when the counter, hint and pills need the room
                Text(req.title, color = Color.White, fontSize = spx(38), fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false))
                Text(if (ready) "${list.size} Titel" else "Lade …", color = Muted, fontSize = 16.sp)
                // New info from the genre detection: re-sort only on request so nothing shifts under the cursor
                if ((newer || rereading) && ready) SmallPill(if (rereading) "Wird neu geladen …" else "Neue Infos · aktualisieren") {
                    val show = { v: Int -> state.ver = v; state.focused = 0; restoreIdx = 0; jumpTick++; jumpFirst = true }
                    val from = state.req.from
                    if (from == null || !CatRebuildLogic.reread(from, catContent().list)) show(Classifier.version)
                    // T-732: the category is read again, so titles recognised since then come in (before, the same titles were only sorted again)
                    else if (!rereading) {
                        rereading = true
                        scope.launch {
                            try {
                                val v = Classifier.version
                                val now = catContent().list
                                val fresh = try { catReqFor(ctx, from.tab) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { null }
                                if (fresh != null && state.req.from == from) state.req = rereadOf(state.req, from.copy(list = now), fresh)
                                if (state.req.from?.name == from.name) show(v)
                            } finally { rereading = false }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                // Position and hint now sit discreetly in the header instead of above the titles
                if (list.isNotEmpty()) {
                    if (!isTouch()) Text("Zurück = Filter", color = Muted, fontSize = 15.sp)
                    FocusCounter(state, list.size)
                }
                // Space for the genre display at the top right so it covers nothing
                if (Classifier.running) Spacer(Modifier.width(MetaBadgeWidth - 10.dp))
            }
            Spacer(Modifier.height(2.dp))
            // T-474: the filters and, as the last element of the same row, the quick settings button
            Row(Modifier.zIndex(1f).onFocusChanged { inFilters = it.hasFocus }, verticalAlignment = Alignment.CenterVertically) {
                // Padding: the enlarged selected button would otherwise be cut off at the left/right/top
                LazyRow(
                    // T-230 (B7): the outer group remembers the last pill; T-228 (A6): returnLevel() after it goes to the LazyRow's own
                    // focus target, as before the merge, so Right from the sidebar still finds the pill
                    // T-474: takes only what it needs, so the button follows the last filter; with more filters it stays at the right end
                    Modifier.weight(1f, fill = false).offset(x = (-14).dp).then(downKey(toChip = true)).enterRemembered(pillChoice).returnLevel(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    item {
                        // "Zuletzt geändert" only for series (movies have no such date from the provider)
                        val sortIds = remember(browseKind) { SORTS.indices.filter { it != SORT_LAST_MODIFIED || browseKind == Kind.SERIES } }
                        DropdownTile("Sortierung", SORTS[state.sort], sortIds.map { SORTS[it] }, sortIds.indexOf(state.sort).coerceAtLeast(0),
                            active = state.sort != req.sort, modifier = Modifier.focusRequester(filterFocus).rememberFocusIn(pillChoice, filterFocus, attach = false), icon = FIcon.Sort) { state.sort = sortIds[it] }
                    }
                    item {
                        DropdownTile("Rating", RATING_LABELS[state.minRi], RATING_LABELS, state.minRi, active = state.minRi != 0, modifier = pill("rating"), icon = FIcon.Rating) { state.minRi = it }
                    }
                    item {
                        FilterTile(yearText(state.yearFrom, state.yearTo), "Jahr", state.yearFrom != 0 || state.yearTo != 0, pill("year"), icon = FIcon.Year, caret = true) { state.yearOpen = true }
                        if (state.yearOpen) YearWindow(state.yearFrom, state.yearTo, hits,
                            onApply = { f, t -> state.yearFrom = f; state.yearTo = t }, onDismiss = { state.yearOpen = false })
                    }
                    // #27: opened from a category: this pill shows the category and picking another one replaces the list
                    req.siblings?.let { sibs -> item {
                        val names = sibs.map { it.first }
                        DropdownPill("Kategorie", req.category ?: "", names, names.indexOf(req.category).coerceAtLeast(0), active = true, modifier = pill("category"), icon = FIcon.Genre) { i ->
                            var next = req.copy(title = names[i], items = sibs[i].second, category = names[i], siblings = sibs, from = req.from?.copy(name = names[i]), db = req.db?.copy(category = names[i]))
                            // T-637: the picked category opens with its own sort, else the default
                            req.sortScope?.let { sc ->
                                next = next.copy(sort = CatPrefs.sortOf(sc, names[i]), sortFixed = true)
                                state.sort = CatSortLogic.afterSwitch(state.sort, defaultSort(req), next.sort)
                            }
                            state.req = next
                            state.genre = null
                        }
                    } }
                    if (genres.isNotEmpty()) item {
                        val go = listOf("Alle") + genres
                        DropdownTile("Genre", state.genre ?: "Alle", go, go.indexOf(state.genre).coerceAtLeast(0), active = state.genre != null, modifier = pill("genre"), icon = FIcon.Genre) {
                            state.genre = if (it == 0) null else go[it]
                        }
                    }
                    if (countries.isNotEmpty()) item {
                        val co = listOf("Alle") + countries.map { it.second }
                        val idx = countries.indexOfFirst { it.first == state.country } + 1
                        DropdownTile("Land", countries.firstOrNull { it.first == state.country }?.second ?: "Alle", co, idx, active = state.country != null, modifier = pill("country"), icon = FIcon.Country) {
                            state.country = if (it == 0) null else countries[it - 1].first
                        }
                    }
                    // Language of the titles (saved per type)
                    if (langOptions.size > 1) item {
                        val lo = listOf("Alle") + langOptions.map { if (it == LangTagLogic.UNKNOWN) Lang.tr("Ohne Kennung") else LangTagLogic.name(it) }
                        DropdownTile("Sprache", lo.getOrElse(langOptions.indexOf(state.lang) + 1) { "Alle" }, lo, langOptions.indexOf(state.lang) + 1,
                            active = state.lang != null, modifier = pill("lang"), icon = FIcon.Language) {
                            state.lang = if (it == 0) null else langOptions[it - 1]
                            BrowseLangPrefs.set(ctx, browseKind, state.lang)
                        }
                    }
                    // Several playlists at once: filter by source
                    val srcNames = PlaylistStore.sourceNames
                    if (srcNames.size > 1) item {
                        val so = listOf("Alle") + srcNames
                        DropdownTile("Quelle", if (state.source < 0) "Alle" else srcNames.getOrElse(state.source) { "Alle" }, so, state.source + 1,
                            active = state.source >= 0, modifier = pill("source"), icon = FIcon.Grid) { state.source = it - 1 }
                    }
                    item {
                        FilterTile("Zurücksetzen", null, false, pill("reset"), icon = FIcon.Reset) {
                            state.minRi = 0; state.yearFrom = 0; state.yearTo = 0; state.genre = null; state.country = null; state.lang = null; BrowseLangPrefs.set(ctx, browseKind, null); state.source = -1; state.sort = defaultSort(req)
                        }
                    }
                }
                Box(Modifier.offset(x = (-14).dp).then(downKey(toChip = false))) {
                    QuickSettings { close, leave ->
                        TitleListQuickSettings(series = browseKind == Kind.SERIES, onClose = close,
                            onAll = { leave(); SettingsNav.openPage = QuickPanelLogic.PAGE_VIEW; onGoTab(MenuLogic.SETTINGS) })
                    }
                }
            }
            if (chips.isNotEmpty()) {
                LazyRow(
                    Modifier.then(downKey(toChip = false)).returnLevel().fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
                    contentPadding = PaddingValues(bottom = 10.dp, top = 2.dp, start = 2.dp, end = 2.dp)
                ) {
                    items(chips.size, key = { chips[it].first }) { i ->
                        val (id, text, remove) = chips[i]
                        ActiveChip(text, modifier = Modifier.focusRequester(chipReq.getOrPut(id) { FocusRequester() })) {
                            val other = chips.lastOrNull { it.first != id }
                            runCatching { if (other == null) filterFocus.requestFocus() else chipReq.getOrPut(other.first) { FocusRequester() }.requestFocus() }
                            remove()
                        }
                    }
                    item(key = "reset-all") {
                        ActiveChip("Zurücksetzen", close = false) {
                            runCatching { filterFocus.requestFocus() }
                            state.minRi = 0; state.yearFrom = 0; state.yearTo = 0; state.genre = null; state.country = null; state.lang = null; BrowseLangPrefs.set(ctx, browseKind, null); state.source = -1; state.sort = defaultSort(req)
                        }
                    }
                }
            }
            }
            Spacer(Modifier.height(2.dp))
            BoxWithConstraints(Modifier.fillMaxSize()) {
                if (ready && list.isEmpty()) Box(Modifier.fillMaxSize().onPreviewKeyEvent { e ->
                    if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionUp) { toFilters(); true } else false
                }, contentAlignment = Alignment.Center) {
                    EmptyState(AIcon.Sliders, "Keine Treffer", "Mit diesen Filtern gibt es hier keine Titel.", action = "Filter zurücksetzen") {
                        runCatching { filterFocus.requestFocus() }
                        state.minRi = 0; state.yearFrom = 0; state.yearTo = 0; state.genre = null; state.country = null; state.lang = null; BrowseLangPrefs.set(ctx, browseKind, null); state.source = -1; state.sort = defaultSort(req)
                    }
                }
                if (!ready) {
                    // Loading skeleton in the shape of the grid until the list is computed in the background
                    val gap = 14.dp
                    // T-430: the placeholders follow the real grid (the former two settings for them are gone)
                    val cols = if (General.cardArt != 1 && General.perRow > 0) cardCols(General.perRow)
                        else CardSizeLogic.perRow(if (General.cardArt == 1) CardSizeLogic.Card.LAND else CardSizeLogic.Card.POSTER, General.cardSize, Design.narrow)
                    val rows = 3
                    val w = (maxWidth - gap * (cols - 1)) / cols
                    val h = ((maxHeight - 12.dp - gap * (rows - 1)) / rows - 42.dp).coerceAtLeast(60.dp)
                    val sk = shimmerColor()
                    Column(verticalArrangement = Arrangement.spacedBy(gap), modifier = Modifier.padding(vertical = 6.dp)) {
                        repeat(rows) {
                            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                                repeat(cols) { SkeletonBox(Modifier.width(w).height(h), sk, RoundedCornerShape(DS.RadiusCard)) }
                            }
                        }
                    }
                } else if (BrowsePrefs.cinema) {
                    // T-474: with no hit the empty state above is all there is (the last title's detail covered it)
                    if (list.isNotEmpty()) CinemaView(list, state, listState, restoreIdx, restoreFocus, all, onPlay, onPerson, onOpen, toFilters, jumpTick,
                        // T-079: poster size is always computed as if the chip row were shown, so a new chip does not change the cover size
                        sizeSubtract = if (chips.isEmpty()) dpx(32) + 12.dp else 0.dp)
                } else {
                    // Round 15: big covers as on the home screen, on longer highlight the card expands into a scene image with
                    // info (over the neighbors; in the right columns to the left). Column count follows "View" above.
                    val g = cardGrid(maxWidth, perRow = General.perRow)
                    val land = General.cardArt == 1
                    val ncols = if (!land && General.perRow > 0) cardCols(General.perRow) else CardSizeLogic.perRow(if (land) CardSizeLogic.Card.LAND else CardSizeLogic.Card.POSTER, General.cardSize, Design.narrow)
                    val gap = if (land) g.gap else g.posterGap
                    val cardW = (maxWidth - gap * (ncols - 1)) / ncols
                    Column(Modifier.fillMaxSize()) {
                    // T-665: details of the highlighted title above the grid
                    if (GridInfoLogic.shows(isTouch(), browseKind) && list.isNotEmpty()) GridInfo(state, list)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(ncols),
                        state = gridState,
                        horizontalArrangement = Arrangement.spacedBy(gap),
                        verticalArrangement = Arrangement.spacedBy(dpx(18)),
                        contentPadding = PaddingValues(top = dpx(14), bottom = dpx(60)),
                        modifier = Modifier.weight(1f).returnLevel().fillMaxSize()   // T-228: Right from the sidebar back to the card
                    ) {
                        itemsIndexed(list, contentType = { _, x -> if (x.kind == Kind.LIVE) 0 else if (land) 1 else 2 }) { idx, item ->
                            val isLast by remember(idx) { derivedStateOf { idx == state.focused } }
                            val mod = Modifier
                                // T-474: Up from the first row goes to the filters
                                .onPreviewKeyEvent { e ->
                                    if (idx < ncols && e.type == KeyEventType.KeyDown && e.key == Key.DirectionUp) { toFilters(); true } else false
                                }
                                .then(if (isLast) Modifier.focusRequester(lastTitleFocus) else Modifier)
                                .onFocusChanged { st -> if (st.hasFocus) state.focused = idx }
                                .then(if (idx == restoreIdx) Modifier.focusRequester(restoreFocus) else Modifier)
                            // T-108e: card of a database page not read yet: a focusable skeleton of the same size (keys keep moving)
                            if (paged != null && paged.at(idx) == null) {
                                SkeletonBox(mod.width(cardW).height(if (land) cardW * 0.5625f else cardW * 1.5f).focusable(), rememberItemShimmerAlpha(), RoundedCornerShape(DS.RadiusM))
                                return@itemsIndexed
                            }
                            when {
                                item.kind == Kind.LIVE -> PosterCard(item, { onOpen(item) }, Modifier.width(cardW).then(mod), fixedPosterHeight = cardW * 1.5f - 42.dp)
                                land -> LandscapeCard(item, Modifier.width(cardW).then(mod), quick = true) { onOpen(item) }   // T-366: long OK / Menu = quick menu
                                else -> RowPosterCard(item, cardW, mod, overlay = if (idx % ncols >= ncols / 2) 2 else 1, quick = true) { onOpen(item) }
                            }
                        }
                    }
                    }
                }
            }
        }
        Sidebar(tab, onGoTab, Modifier.align(SidebarPrefs.align()), sideFocus) { inSidebar = it }
    }
}

/**
 * Pages and portal titles that are loaded ahead of the cursor. Own composable (T-553), like [FocusCounter]: the focused index
 * changes on every step, and read in the body of [BrowseScreen] it recomposed the whole screen on every step.
 */
@Composable
private fun ReadAhead(state: BrowseState, list: List<Item>, ready: Boolean, gridState: LazyGridState, listState: androidx.compose.foundation.lazy.LazyListState) {
    val paged = list as? BrowsePaged
    // T-108e: read ahead around the focus (pages of the database list)
    // T-224f (M1): on touch nothing is focused while the finger scrolls, so the pages and the Stalker "load more" follow the visible range
    val touch = isTouch()
    val seen by remember(touch) {
        derivedStateOf {
            if (!touch) -1 to -1
            else if (BrowsePrefs.cinema) listState.layoutInfo.visibleItemsInfo.let { (it.firstOrNull()?.index ?: -1) to (it.lastOrNull()?.index ?: -1) }
            else gridState.layoutInfo.visibleItemsInfo.let { (it.firstOrNull()?.index ?: -1) to (it.lastOrNull()?.index ?: -1) }
        }
    }
    val readRange = BrowseDbLogic.readRange(touch, state.focused, seen.first, seen.second, list.size)
    LaunchedEffect(paged, readRange) { paged?.want(readRange.first, readRange.last) }

    // Stalker portal: near the end of the list fetch the next titles of the category (like IPTVnator when scrolling)
    LaunchedEffect(readRange.last, list.size) {
        if (ready && list.isNotEmpty() && BrowseDbLogic.nearEnd(readRange.last, list.size, StalkerMore.AHEAD)) StalkerMore.wantMore(state)
    }
}

/**
 * Position "12 / 3400" in the header. Own composable: the focused index changes on every step, and read in the header it
 * recomposed the whole screen including the grid on every step.
 */
@Composable
private fun FocusCounter(state: BrowseState, size: Int) {
    Text("${minOf(state.focused + 1, size)} / $size", color = Color.White, fontSize = 15.sp,
        fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(DS.RadiusField)).background(Surf2).padding(horizontal = 14.dp, vertical = 5.dp))
}

/**
 * Cinema view (round 16): filters on top (header), below ONE row of big covers as on the home screen.
 * The highlight stays in the middle, the row slides through; if a cover stays selected, it expands into a scene image with info.
 */
@Composable
private fun CinemaView(
    list: List<Item>, state: BrowseState, rowState: androidx.compose.foundation.lazy.LazyListState,
    restoreIdx: Int, restoreFocus: FocusRequester,
    all: List<Item>, onPlay: (Item, String, String, Long) -> Unit, onPerson: (PersonRef) -> Unit, onOpen: (Item) -> Unit,
    onFilters: () -> Unit, jumpTick: Int = 0, sizeSubtract: Dp = 0.dp
) {
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        // Title row on top, below it the detail screen (the same as on the title page). Down pushes it up,
        // the titles disappear upward; Up at the header pushes them back.
        // Covers always fully visible (2:3, never cropped): the width comes from "Titles per row (cinema)", the height is
        // capped (40 % of the screen) so there is plenty of room under the row for title, ratings and description.
        val n = if (General.kinoPerRow > 0) General.kinoPerRow else 8
        val byWidth = (maxWidth - RowPadX * 2 - dpx(20) * (n - 1)) / n
        val posterH = minOf(byWidth * 1.5f, (maxHeight - sizeSubtract) * 0.34f).coerceAtLeast(dpx(160))
        val baseW = posterH / 1.5f
        val aspect = 1.5f
        val rowH = posterH + dpx(56)
        val peekY = rowH - dpx(24)                       // the detail screen reaches this far under the row
        val viewH = maxHeight
        var cur by remember(jumpTick) { mutableIntStateOf(state.focused.coerceIn(0, maxOf(list.lastIndex, 0))) }
        var open by remember { mutableStateOf(false) }
        val t by animateFloatAsState(
            if (open) 1f else 0f,
            if (Look.motion == 0) snap() else tween(if (Look.motion == 1) 300 else 480, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            label = "cin"
        )
        val scope = rememberCoroutineScope()
        // Load the detail only after a short dwell (nothing is loaded while paging quickly)
        var shown by remember { mutableStateOf<Item?>(null) }
        LaunchedEffect(cur, list) {
            if (!open) { delay(380); (if (list is BrowsePaged) list.at(cur) else list.getOrNull(cur))?.let { shown = it } }
        }
        val posterReq = restoreFocus
        // T-717: with another layout of the series page a series opens as a page of its own
        val touch = isTouch()
        val unfold: (Item) -> Unit = {
            if (SeriesLayoutLogic.ownPage(AppSettings.seriesPage, it.kind == Kind.SERIES, touch)) onOpen(it) else { shown = it; open = true }
        }
        // T-225: the title row gets the focus BEFORE the detail closes. Closing first removed the focused button; for the 60 ms
        // until the delayed request the focus fell back to the sidebar (its icon lit up for a moment). The delayed request
        // stays only as a fallback when the card cannot take the focus at once.
        val close: () -> Unit = {
            val moved = runCatching { posterReq.requestFocus() }.getOrDefault(false)
            open = false
            if (!moved) scope.launch { delay(60); runCatching { posterReq.requestFocus() } }
        }
        BackHandler(enabled = open) { close() }
        shown?.let { it0 ->
            key(it0.id) {
                Box(Modifier.fillMaxSize().offset { androidx.compose.ui.unit.IntOffset(0, (peekY.toPx() * (1f - t)).toInt()) }
                    .onFocusChanged { if (it.hasFocus && !open) open = true }
                    .then(if (it0.kind == Kind.SERIES && !isTouch()) Modifier.returnLevel().focusGroup() else Modifier)) {
                    // T-356: the version shown (a series may switch to its version in a preferred language) is played
                    val shownV = rememberShownVersion(it0)
                    // the page keeps its state per id, which the language versions of a series share: rebuild it per language
                    key(shownV.lang) { DetailScreen(
                        shownV, all, onPlay = { url, ti, pos -> onPlay(shownV, ti, url, pos) },
                        onPerson = onPerson, onOpenItem = onOpen, onBack = {},
                        embedded = true, autoFocus = open, showActions = open,
                        onTopUp = close,
                        // T-225: back from a director's page: open the detail, so its chip can take the focus again
                        onRestoreOpen = { open = true },
                        // T-496: the series page fits itself to the height under the filter row
                        viewHeight = viewH
                    ) }
                }
            }
        }
        // Hint: Down continues here
        val touchHint = isTouch()
        if (t < 0.99f) Row(
            Modifier.align(Alignment.BottomEnd).padding(end = dpx(28), bottom = dpx(18)).graphicsLayer { alpha = 1f - t }
                .clip(RoundedCornerShape(DS.RadiusKey)).background(Surf)
                // T-224f (M2): on touch the hint is a button that opens the detail of the shown title
                .then(if (touchHint) Modifier.heightIn(min = touchMin()).clickable { if (BrowseTouchLogic.hintOpensDetail(true, shown != null, open)) open = true } else Modifier)
                .padding(horizontal = dpx(16), vertical = dpx(6)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(8))
        ) {
            // polish P4: readable hint (was muted 14 sp on a translucent pill)
            IconLabel(AIcon.Down, if (touchHint) "Tippen für Details und Abspielen" else "Runter für Details und Abspielen", Tok.TextMid, 15.sp, iconSize = 16.dp, maxLines = 1)
        }
        // Title row (lies above the detail header), pushes itself up out of the picture when opened
        Box(Modifier.fillMaxWidth().height(rowH).offset { androidx.compose.ui.unit.IntOffset(0, -(rowH.toPx() * t).toInt()) }.background(Bg)
            // T-474: Up from the title row goes to the filters (the focus search used to land on the quick settings button)
            .onPreviewKeyEvent { e -> if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionUp) { onFilters(); true } else false }) {
            CenterFollow(rowState, cur)
            Box(Modifier.fillMaxSize()) {
            androidx.compose.foundation.lazy.LazyRow(
                state = rowState,
                horizontalArrangement = Arrangement.spacedBy(dpx(20)),
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(horizontal = RowPadX, vertical = dpx(20)),
                modifier = Modifier.returnLevel().fillMaxSize()   // T-228: Right from the sidebar back to the title
            ) {
                itemsIndexed(list, contentType = { _, _ -> "poster" }) { idx, item ->
                    // Only the card that gains or loses "current" recomposes (before every visible card did on every step)
                    // T-550: [jumpTick] makes a new [cur]; a card that stayed on the screen must follow the new one, or none takes the focus
                    val isCur by remember(idx, jumpTick) { androidx.compose.runtime.derivedStateOf { idx == cur } }
                    // T-108e: card of a database page not read yet (see the grid)
                    if (list is BrowsePaged && list.at(idx) == null) {
                        SkeletonBox(Modifier.onFocusChanged { st -> if (st.hasFocus) { cur = idx; state.focused = idx } }
                            .then(if (isCur) Modifier.focusRequester(posterReq) else Modifier)
                            .width(baseW).height(baseW * aspect).focusable(), rememberItemShimmerAlpha(), RoundedCornerShape(DS.RadiusM))
                        return@itemsIndexed
                    }
                    val mod = Modifier
                        .onPreviewKeyEvent { ev ->
                            if (ev.type == androidx.compose.ui.input.key.KeyEventType.KeyDown && ev.key == androidx.compose.ui.input.key.Key.DirectionDown) {
                                if (ev.nativeKeyEvent.repeatCount == 0) unfold(item); true
                            } else false
                        }
                        .onFocusChanged { st -> if (st.hasFocus) { cur = idx; state.focused = idx; if (open) open = false } }
                        .then(if (isCur) Modifier.focusRequester(posterReq) else Modifier)
                    RowPosterCard(item, baseW, mod, overlay = 0, aspect = aspect, expand = false, quick = true) {
                        // OK: push the detail up, focus on "Play" (another OK starts)
                        unfold(item)
                    }
                }
            }
            }
        }
    }
}
