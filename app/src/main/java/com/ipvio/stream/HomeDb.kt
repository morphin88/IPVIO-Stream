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
    class Lists(val topM: List<Item>, val topS: List<Item>, val trend: List<Item>)

    @Volatile private var last: Pair<Any, Lists>? = null

    /** The lists last computed for the Home data [key] (same object), so a recomposed Home shows them at once. */
    fun cached(key: Any): Lists? = last?.takeIf { it.first === key }?.second

    /**
     * The lists for the current state: [trend] = trending titles ([Trending.titles]), [noAdult] = no adult titles on Home,
     * [top] = Home's Top list step (one entry per TMDB title, best rated first). Null outside the database mode.
     */
    fun lists(key: Any, trend: Set<String>, noAdult: Boolean, top: (List<Item>) -> List<Item>): Lists? {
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
        return Lists(topM, topS, trendItems).also { last = key to it }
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
        if (cards == null) CatCounts.prefetch(c, 0L)
        return cat.categories(kind).mapNotNull { g ->
            val n = if (cards != null) cards[g.id] ?: 0 else cat.count(g, hidden)
            val probe = CatPlaceholder.of(kind, g.name)
            if (n > 0 && !(adult && ParentalLogic.isAdult(g.name, "")) && (IgnoredGroups.isEmpty || IgnoredGroups.filter(listOf(probe)).isNotEmpty())) g to n else null
        }.let { l -> if (order.isEmpty()) l else l.sortedBy { order[it.first.name] ?: 1_000_000 } }
    }
}
