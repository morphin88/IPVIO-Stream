package com.ipvio.stream

import android.content.Context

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
     * playlist order, filtered as the in-memory list. Null outside the database mode.
     */
    fun hits(c: Context): ((List<ListImportLogic.Row>) -> Array<Item?>)? {
        if (PlaylistStore.dbKey == null) return null
        val cat = PlaylistStore.catalog(c) ?: return null
        val shown = PlaylistStore.shownFilter()
        return { rows -> ListImportLogic.hitsChunks(rows, cat.allInParts().map { it.filter(shown) }) }
    }
}

/** T-108 (E19): the Top lists and the trending row of Home over the whole database (see [HomeDbLogic]). */
internal object HomeDb {
    /** [genM] / [genS]: T-291c automatic genre groups of a list above 60,000 titles; null when not asked for (or not computed). */
    class Lists(
        val topM: List<Item>, val topS: List<Item>, val trend: List<Item>, val newM: List<Item>, val newS: List<Item>,
        val genM: Map<String, List<Item>>? = null, val genS: Map<String, List<Item>>? = null
    )

    /** Home row size of "Recently added" (HomeScreen). */
    const val NEW_ROW = 40

    /**
     * #219: the home row "Recently added" of [kind] over the whole database, in the order of the "Recently added" page
     * (the same database order as [BrowseDb.open] for a whole kind, sort 0). With dates: the first [NEW_ROW] shown titles
     * in that order. Without dates: spread over the provider categories ([RecentSortLogic.roundRobin]). Filters as the
     * in-memory row: shown languages, parental control ([noAdult]), private categories. Null without a database.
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
            shown(i) && !(noAdult && ParentalLogic.isAdult(i.group, i.title)) && !(priv && PrivateCats.filter(listOf(i)).isEmpty())
        }
        // Display order: dated titles first. The first kept title tells which case this list is.
        val out = ArrayList<Item>(NEW_ROW)
        val undated = ArrayList<Item>()
        var dated: Boolean? = null
        var from = 0
        while (from < ids.size) {
            val to = minOf(from + 500, ids.size)
            val part = LongArray(to - from) { ids[from + it].toLong() }
            val got = cat.cardsByRow(part)
            for (r in part) {
                val x = got[r] ?: continue
                if (!keep(x)) continue
                if (dated == null) dated = x.added > 0L
                if (dated == true) {
                    out.add(x)
                    if (out.size >= NEW_ROW) return out
                } else undated.add(x)
            }
            from = to
        }
        if (dated == true) return out
        return RecentSortLogic.roundRobin(undated, NEW_ROW) { it.group }
    }

    @Volatile private var last: Pair<Any, Lists>? = null

    /** The lists last computed for the Home data [key] (same object), so a recomposed Home shows them at once. */
    fun cached(key: Any): Lists? = last?.takeIf { it.first === key }?.second

    /**
     * The lists for the current state: [trend] = trending titles ([Trending.titles]), [noAdult] = no adult titles on Home,
     * [top] = Home's Top list step (one entry per TMDB title, best rated first). Null outside the database mode.
     */
    fun lists(key: Any, trend: Set<String>, noAdult: Boolean, genres: Boolean = false, top: (List<Item>) -> List<Item>): Lists? {
        if (PlaylistStore.dbKey == null) return null
        val cat = PlaylistStore.catalogNow() ?: return null
        val t0 = SpeedLog.now()
        val shown = PlaylistStore.shownFilter()
        val pref = LangVersions.pref()
        val priv: (List<Item>) -> List<Item> = { PrivateCats.filter(it) }
        val adult: (Item) -> Boolean = { ParentalLogic.isAdult(it.group, it.title) }
        fun rows(l: List<Item>, kind: Kind) = HomeDbLogic.rows(l.filter { it.kind == kind }, kind == Kind.MOVIE, priv, pref, noAdult, adult)
        // Top lists: only titles with metadata can be in them; their whole groups are read
        val keys = MetaRepo.knownKeys()
        val withMeta = cat.byMks(keys).filter(shown)
        // T-291c: the automatic genres of a list above 60,000 titles come from the same titles (one read for both)
        val genM = if (genres) genreGroups(withMeta, Kind.MOVIE, noAdult) else null
        val genS = if (genres) genreGroups(withMeta, Kind.SERIES, noAdult) else null
        val topM = top(rows(withMeta, Kind.MOVIE))
        val topS = top(rows(withMeta, Kind.SERIES))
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
        val newM = newest(Kind.MOVIE, noAdult) ?: emptyList()
        val newS = newest(Kind.SERIES, noAdult) ?: emptyList()
        return Lists(topM, topS, trendItems, newM, newS, genM, genS).also { last = key to it }
    }

    /** T-291c: the genre groups of [kind] over the titles with metadata ([withMeta]), as the Home steps of the Top lists. */
    private fun genreGroups(withMeta: List<Item>, kind: Kind, noAdult: Boolean): Map<String, List<Item>> =
        HomeDbLogic.genreGroups(
            withMeta, kind, { PrivateCats.filter(it) }, LangVersions.pref(), noAdult, { ParentalLogic.isAdult(it.group, it.title) }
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
