package com.ipvio.stream

import android.content.Context
import java.lang.ref.WeakReference

/**
 * T-108 (E19/E20): the features that used to see only the in-memory window in the database mode, now over the whole playlist
 * database. Each one gives exactly the result the in-memory code gives on the whole list (pure steps in [HomeDbLogic],
 * [LibMatch], [ListImportLogic], tested), or null outside the database mode (the callers then use the in-memory list as
 * before). Background threads only (every call reads the database).
 */
internal object DbMatch {
    /**
     * Candidates of one title key for [LibMatch.findWith]: titles of the kind whose [LibMatch.norm] title is [n], in playlist
     * order, filtered as the in-memory list (shown languages, parental control, broken titles, ignored categories). Read through
     * the `lib` column; the real title is compared, so a hash collision never gives a wrong title. Null outside the database mode.
     */
    fun lookup(): ((Boolean, String) -> List<Item>)? {
        if (PlaylistStore.dbKey == null) return null
        val cat = PlaylistStore.catalogNow() ?: return null
        val shown = PlaylistStore.shownFilter()
        val cache = HashMap<String, List<Item>>()
        return { tv, n ->
            cache.getOrPut((if (tv) "s|" else "m|") + n) {
                runCatching {
                    cat.byLib(CatalogLogic.libHash(tv, n), if (tv) Kind.SERIES else Kind.MOVIE).filter { LibMatch.norm(it.title) == n && shown(it) }
                }.getOrDefault(emptyList())
            }
        }
    }

    /** [LibMatch.matches] over the whole database ("Because you watched", similar titles), or null outside the database mode. */
    fun matches(refs: List<Ref>, limit: Int): List<Item>? = lookup()?.let { LibMatch.matchesWith(refs, limit, it) }

    /** A finder for [LibMatch.Index.find] over the whole database (person pages), or null outside the database mode. */
    fun finder(): ((Ref) -> Item?)? = lookup()?.let { l -> { r: Ref -> LibMatch.findWith(r, l) } }

    /**
     * The title with [id] from the database in a shown language (R1: a series id exists once per language partition), with its
     * episodes, filtered as the in-memory list; null outside the database mode or when missing.
     */
    fun byId(id: String, @Suppress("UNUSED_PARAMETER") withEpisodes: Boolean = true): Item? {
        if (PlaylistStore.dbKey == null) return null
        val cat = PlaylistStore.catalogNow() ?: return null
        return runCatching { cat.byIdsShown(listOf(id), PlaylistStore.hiddenNow) }.getOrNull()?.firstOrNull()?.takeIf(PlaylistStore.shownFilter())
    }

    /**
     * [ListImportLogic.hitsChunks] over the whole database (Trakt sync, list import): one pass over every title in parts, in
     * playlist order, filtered as the in-memory list. Null outside the database mode. S16-12: a private title is taken only
     * where no other one fits; the callers keep it out of sight.
     */
    fun hits(c: Context): ((List<ListImportLogic.Row>) -> Array<Item?>)? {
        if (PlaylistStore.dbKey == null) return null
        val cat = PlaylistStore.catalog(c) ?: return null
        val shown = PlaylistStore.shownFilter()
        val priv: ((Item) -> Boolean)? = if (PrivateCats.active) PrivateCats::isPrivate else null
        return { rows -> ListImportLogic.hitsChunks(rows, cat.allInParts().map { it.filter(shown) }, priv) }
    }
}

/**
 * T-498: what decides which titles may be shown at all. Rows computed under other values are never kept on screen, also not
 * while they are out of sight.
 */
internal object ViewFilters {
    fun now(noAdult: Boolean): List<Any?> = listOf(
        Profiles.active, PlaylistStore.dbKey, noAdult, Parental.hideAdult, PrivateCats.version, IgnoredGroups.version, HubHide.version,
        PlaylistStore.hiddenNow, LangVersions.pref(), DeadLinks.hide, DeadLinks.version,
        System.identityHashCode(PlaylistStore.channels)   // another or refreshed playlist
    )
}

/** T-108 (E19): the Top lists and the trending row of Home over the whole database (see [HomeDbLogic]). */
internal object HomeDb {
    /** [genM] / [genS]: T-291c automatic genre groups of a list above 60,000 titles; null when not asked for (or not computed). */
    class Lists(
        val topM: List<Item>, val topS: List<Item>, val trend: List<Item>, val newM: List<Item>, val newS: List<Item>,
        val genM: Map<String, List<Item>>? = null, val genS: Map<String, List<Item>>? = null
    ) {
        /** T-663: the cards of the genre rows, newest first ([RecentSortLogic.groupRows]); made once with the lists, in the background. */
        val genNewM: Map<String, List<Item>> = RecentSortLogic.groupRows(genM.orEmpty()) { it.added }
        val genNewS: Map<String, List<Item>> = RecentSortLogic.groupRows(genS.orEmpty()) { it.added }
    }

    /** Home row size of "Recently added" (HomeScreen). */
    const val NEW_ROW = 40

    /**
     * #219: the home row "Recently added" of [kind] over the whole database, in the order of the "Recently added" page
     * (the same database order as [BrowseDb.open] for a whole kind, sort 0). With dates: the first [NEW_ROW] shown titles
     * in that order. Without dates: spread over the provider categories ([RecentSortLogic.roundRobin]). Filters as the
     * in-memory row: shown languages, parental control ([noAdult]), private categories. Null without a database.
     * T-571: only the cards that can be in the row are read ([HomeNewestLogic]).
     */
    fun newest(kind: Kind, noAdult: Boolean): List<Item>? {
        if (PlaylistStore.dbKey == null) return null
        val cat = PlaylistStore.catalogNow() ?: return null
        val hidden = PlaylistStore.hiddenNow
        val pref = LangVersions.pref()
        val order = BrowseDbLogic.Order.NEW
        val ids = cat.storedOrder(kind, order, hidden, pref) ?: run {
            val rows = BrowseDbLogic.withoutLids(cat.browseIds(kind, null), cat.lidsOf(cat.hiddenLangs(hidden)))
            val prefLids = pref.mapNotNull { cat.langIds[it] }.toIntArray()
            val datedBelow = (CatalogLogic.rankBase(kind, cat.count(Kind.MOVIE)) + cat.counts.dated(kind)).toInt()
            BrowseDbLogic.select(rows, kind == Kind.MOVIE, prefLids, order, datedBelow)
        }
        val shown = PlaylistStore.shownFilter()
        val priv = PrivateCats.active
        val keep: (Item) -> Boolean = { i ->
            shown(i) && !HubHide.hides(i) && !(noAdult && ParentalLogic.isAdult(i.group, i.title)) && !(priv && PrivateCats.filter(listOf(i)).isEmpty())
        }
        // T-571: a category whose name alone hides all its titles (the same rules as above, asked without a title)
        val hiddenCat: (String) -> Boolean = { name ->
            val probe = listOf(CatPlaceholder.of(kind, name))
            ((noAdult || Parental.hideAdult) && ParentalLogic.isAdult(name, "")) || IgnoredGroups.filter(probe).isEmpty() || (priv && PrivateCats.filter(probe).isEmpty())
        }
        val lanes = {
            HomeNewestLogic.lanes(ids, cat.categories(kind), { it.name }, hiddenCat) { g -> cat.browseIds(kind, g.id).let { it.rowid.copyOf(it.size) } }
        }
        val read = { rows: IntArray ->
            val got = cat.cardsByRow(LongArray(rows.size) { rows[it].toLong() })
            rows.map { got[it.toLong()] }
        }
        return HomeNewestLogic.row(ids, NEW_ROW, lanes, read, keep) { it.added }
    }

    /**
     * [data]: the Home data the lists were made for, held weakly (T-578: it holds the whole list, also that of the playlist before);
     * [filters]: see [ViewFilters]; [inputs]: everything [lists] reads; [newFor]: what the two "Recently added" rows belong to (T-571).
     */
    private class Entry(val data: WeakReference<Any>, val filters: List<Any?>, val inputs: List<Any?>, val lists: Lists, val newFor: List<Any?>?)
    @Volatile private var last: Entry? = null
    private val builds = HomeWorkLogic.OneAtATime()

    /** The lists last computed for the Home data [key] (same object), so a recomposed Home shows them at once. */
    fun cached(key: Any): Lists? = last?.takeIf { it.data.get() === key }?.lists

    /** T-498: the lists computed last for this database, as long as nothing may be shown that could not be then. */
    fun latest(noAdult: Boolean): Lists? = last?.takeIf { it.filters == ViewFilters.now(noAdult) }?.lists

    /**
     * The lists for the current state: [trend] = trending titles ([Trending.titles]), [noAdult] = no adult titles on Home,
     * [top] = Home's Top list step (one entry per TMDB title, best rated first). Null outside the database mode.
     * T-578: one run at a time; a run for inputs that are no longer asked for ends between its parts.
     */
    suspend fun lists(key: Any, trend: Set<String>, noAdult: Boolean, genres: Boolean = false, top: (List<Item>) -> List<Item>): Lists? {
        if (PlaylistStore.dbKey == null) return null
        val cat = PlaylistStore.catalogNow() ?: return null
        return builds.runKept(listOf(cat, ViewFilters.now(noAdult), trend, genres, Classifier.version)) { step -> build(cat, key, trend, noAdult, genres, step, top) }
    }

    private suspend fun build(cat: Catalog, key: Any, trend: Set<String>, noAdult: Boolean, genres: Boolean, step: suspend () -> Unit, top: (List<Item>) -> List<Item>): Lists? {
        step()
        // T-498: the lists do not depend on the smart collections. A new Home data object with the same inputs keeps them.
        val keys = MetaRepo.knownKeys()
        val filters = ViewFilters.now(noAdult)
        val inputs = listOf(cat, filters, trend, genres, keys.size, Classifier.version)
        last?.takeIf { it.inputs == inputs }?.let {
            last = Entry(WeakReference(key), filters, inputs, it.lists, it.newFor)
            return it.lists
        }
        val newFor = HomeNewestLogic.keptFor(cat, filters, hubRule = HubHide.active, brokenHidden = DeadLinks.hide)
        val t0 = SpeedLog.now()
        val shown = PlaylistStore.shownFilter()
        val pref = LangVersions.pref()
        val priv: (List<Item>) -> List<Item> = { HubHide.filter(PrivateCats.filter(it)) }   // T-276i
        val adult: (Item) -> Boolean = { ParentalLogic.isAdult(it.group, it.title) }
        fun rows(l: List<Item>, kind: Kind) = HomeDbLogic.rows(l.filter { it.kind == kind }, kind == Kind.MOVIE, priv, pref, noAdult, adult)
        // Top lists: only titles with metadata can be in them; their whole groups are read
        val withMeta = cat.byMks(keys).filter(shown)
        step()
        // T-291c: the automatic genres of a list above 60,000 titles come from the same titles (one read for both)
        val genM = if (genres) genreGroups(withMeta, Kind.MOVIE, noAdult) else null
        val genS = if (genres) genreGroups(withMeta, Kind.SERIES, noAdult) else null
        val topM = top(rows(withMeta, Kind.MOVIE))
        val topS = top(rows(withMeta, Kind.SERIES))
        step()
        // Trending: the titles of the trending names (title key), then their whole groups
        val mks = HashSet<String>()
        for (n in trend) for (tv in listOf(false, true)) {
            cat.byLib(CatalogLogic.libHash(tv, n), if (tv) Kind.SERIES else Kind.MOVIE).forEach { if (LibMatch.norm(it.title) == n) mks.add(it.mk) }
        }
        val tg = if (mks.isEmpty()) emptyList() else cat.byMks(mks).filter(shown)
        val trendItems = HomeDbLogic.trendOf(rows(tg, Kind.MOVIE), rows(tg, Kind.SERIES), trend)
        Diag.note("Home (database): Top lists from ${keys.size} titles with metadata (${withMeta.size} entries), " +
            "${trendItems.size} trending titles in ${SpeedLog.now() - t0} ms")
        // #219: "Recently added" rows read the database like the "Recently added" page
        // T-571: they do not depend on found genres or the trending list, so the rows of the same database and filters stay
        step()
        val keptNew = newFor?.let { f -> last?.takeIf { it.newFor == f }?.lists }
        val newM = if (keptNew != null) keptNew.newM else newest(Kind.MOVIE, noAdult)
        step()
        val newS = if (keptNew != null) keptNew.newS else newest(Kind.SERIES, noAdult)
        return Lists(topM, topS, trendItems, newM ?: emptyList(), newS ?: emptyList(), genM, genS)
            .also { last = Entry(WeakReference(key), filters, inputs, it, newFor.takeIf { newM != null && newS != null }) }
    }

    /** T-291c: the genre groups of [kind] over the titles with metadata ([withMeta]), as the Home steps of the Top lists. */
    private fun genreGroups(withMeta: List<Item>, kind: Kind, noAdult: Boolean): Map<String, List<Item>> =
        HomeDbLogic.genreGroups(
            withMeta, kind, { HubHide.filter(PrivateCats.filter(it)) }, LangVersions.pref(), noAdult, { ParentalLogic.isAdult(it.group, it.title) }
        ) { item -> MetaRepo.cached(item)?.let { Genres.categoriesOf(it) } ?: emptyList() }

    /**
     * T-291c: the automatic genre groups of [kind] for the categories page of a list above 60,000 titles (titles without a genre
     * left out). Null outside the database mode. Background thread only (reads the database).
     */
    fun genres(kind: Kind, noAdult: Boolean): Map<String, List<Item>>? {
        if (PlaylistStore.dbKey == null) return null
        val cat = PlaylistStore.catalogNow() ?: return null
        val shown = PlaylistStore.shownFilter()
        return genreGroups(cat.byMks(MetaRepo.knownKeys()).filter(shown), kind, noAdult)
    }
}

/** T-108 (E16/E20): the provider categories of the database mode, shared by the categories page and the phone remote. */
internal object DbCats {
    /**
     * Categories of [kind] in the provider's order and the user's order ([PlaylistStore.catOrder]), without those the in-memory
     * list leaves out (ignored categories; adult categories with parental control; categories without a title in the shown
     * languages), each with its number of cards ([CatCounts], as the old path) or, until counted, of entries in the shown
     * languages. Background thread.
     */
    fun shown(c: Context, cat: Catalog, kind: Kind): List<Pair<Catalog.Category, Int>> {
        val order = PlaylistStore.catOrder
        val adult = Parental.hideAdult
        val hidden = PlaylistStore.hiddenNow
        val cards = CatCounts.get(cat, kind)
        if (cards == null) CatCounts.prefetch(c, 0L, afterHome = false)
        return cat.categories(kind).mapNotNull { g ->
            val n = if (cards != null) cards[g.id] ?: 0 else cat.count(g, hidden)
            val probe = CatPlaceholder.of(kind, g.name)
            if (n > 0 && !(adult && ParentalLogic.isAdult(g.name, "")) && (IgnoredGroups.isEmpty || IgnoredGroups.filter(listOf(probe)).isNotEmpty())) g to n else null
        }.let { l -> if (order.isEmpty()) l else l.sortedBy { order[it.first.name] ?: 1_000_000 } }
    }
}
