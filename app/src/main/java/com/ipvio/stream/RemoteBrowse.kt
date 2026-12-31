package com.ipvio.stream

import android.content.Context
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * T-160d: browsing movies and series on the phone (api names `browse` and `info`): categories, pages of titles with
 * poster and rating, and the detail of one title. Runs on the server thread of [PhoneImport]. The same filters as on the
 * TV apply: private categories, ignored categories, adult titles with parental control on, hidden languages. Poster
 * and rating come from what the TV already has (no network per title); only [info] may load the description.
 */
internal object RemoteBrowse {
    private const val MEMORY_PAGE = 48
    private const val DB_MIN_ROWS = 24
    private const val INFO_TIMEOUT_MS = 8_000L

    fun kindOf(k: String?): Kind? = when (k) { "m" -> Kind.MOVIE; "s" -> Kind.SERIES; else -> null }

    /** Shown to the phone: not private, not ignored, not adult while adult content is hidden, language shown. */
    fun visible(i: Item): Boolean =
        !PrivateCats.isPrivate(i.kind, i.group) &&
            !IgnoredGroups.has(IgnoredGroups.groupKey(i.kind, i.group)) &&
            !(Parental.hideAdult && ParentalLogic.isAdult(i)) &&
            i.lang !in PlaylistStore.hiddenNow

    /**
     * Poster address: the stored TMDB or provider cover, else the playlist's picture. The metadata cache is filled by
     * other threads, so a failed read only means "no cover" here instead of failing the whole answer.
     */
    fun poster(i: Item): String? =
        (if (i.kind == Kind.LIVE) null else runCatching { MetaRepo.cached(i)?.poster }.getOrNull())?.takeIf { it.isNotBlank() }
            ?: i.logo?.takeIf { it.isNotBlank() }

    /** Genres of a title from the cached metadata, as the Genre filter on the TV lists them (none for live channels or without metadata). */
    fun genres(i: Item): List<String> =
        if (i.kind == Kind.LIVE) emptyList() else runCatching { MetaRepo.cached(i)?.let { Genres.categoriesOf(it) } }.getOrNull().orEmpty().toList()

    /** Country codes of a title from the cached metadata, as the Country filter on the TV. */
    fun countries(i: Item): List<String> =
        if (i.kind == Kind.LIVE) emptyList() else runCatching { MetaRepo.cached(i)?.countries }.getOrNull().orEmpty().filter { it.isNotBlank() && it != "--" }

    /** Name of the language tag of a title ("" when unknown), as the Language filter on the TV. */
    fun langName(i: Item): String = if (i.kind == Kind.LIVE || i.lang.isBlank() || i.lang == LangTagLogic.UNKNOWN) "" else LangTagLogic.name(i.lang)

    fun rating(i: Item): Double? = if (i.kind == Kind.LIVE) null else runCatching { MetaRepo.cached(i)?.score() }.getOrNull()

    /** A random movie for "Surprise me" (colour key), from the titles in memory, with the same filters. */
    fun surprise(all: List<Item>): Item? = all.filter { it.kind == Kind.MOVIE && visible(it) }.randomOrNull()

    /** Categories of movies or series with their number of titles, in the order shown on the TV. */
    fun categories(c: Context, kind: Kind): String = RemoteLogic.arr(categoryRows(c, kind).map { RemoteLogic.cat(it.first, it.second) })

    /** The categories of an area with their number of titles; also for the keys of the TV remote (T-715, with Live TV). */
    fun categoryRows(c: Context, kind: Kind): List<Pair<String, Int>> {
        IgnoredGroups.init(c); CatOrder.init(c)
        val area = when (kind) { Kind.SERIES -> CatOrder.SERIES; Kind.LIVE -> CatOrder.LIVE; else -> CatOrder.MOVIE }
        val cat = if (PlaylistStore.dbKey != null && kind != Kind.LIVE) PlaylistStore.catalog(c) else null
        val rows: List<Pair<String, Int>> = if (cat != null) {
            runCatching { DbCats.shown(c, cat, kind) }.getOrDefault(emptyList())
                .filter { !PrivateCats.isPrivate(kind, it.first.name) }.map { it.first.name to it.second }
        } else {
            val counts = LinkedHashMap<String, Int>()
            for (i in PlaylistStore.channels) if (i.kind == kind && visible(i)) counts[i.group] = (counts[i.group] ?: 0) + 1
            val order = PlaylistStore.catOrder
            val names = if (order.isEmpty()) counts.keys.toList() else counts.keys.sortedBy { order[it] ?: 1_000_000 }
            CatOrder.sorted(area, names).mapNotNull { g -> counts[g]?.let { g to it } }
        }
        return rows
    }

    /** One page of a category; [cursor] = where the last page ended ("" = start). Answer: titles and the next cursor. */
    fun page(c: Context, kind: Kind, group: String, cursor: String, item: (Item) -> String): String {
        IgnoredGroups.init(c)
        val cat = if (PlaylistStore.dbKey != null) PlaylistStore.catalog(c) else null
        if (cat != null) {
            val g = cat.categories(kind).firstOrNull { it.name == group } ?: return RemoteLogic.page(emptyList(), null)
            val out = ArrayList<Item>()
            var after = cursor.toLongOrNull()
            var more = true
            var rounds = 0
            // A page can lose rows to the filters (hidden languages); read on until enough rows or the end
            while (more && out.size < DB_MIN_ROWS && rounds++ < 5) {
                val p = runCatching { cat.page(kind, g.id, CatalogLogic.Sort.PROVIDER, false, after) }.getOrNull() ?: break
                out.addAll(p.rows.filter(::visible))
                more = p.more
                after = p.last ?: break
            }
            return RemoteLogic.page(out.map(item), if (more) after?.toString() else null)
        }
        val all = PlaylistStore.channels.filter { it.kind == kind && it.group == group && visible(it) }
        val from = (cursor.toIntOrNull() ?: 0).coerceIn(0, all.size)
        val to = minOf(all.size, from + MEMORY_PAGE)
        return RemoteLogic.page(all.subList(from, to).map(item), if (to < all.size) to.toString() else null)
    }

    /** Detail of one title: description, backdrop, genres, runtime and where to continue. Null = unknown title. */
    fun info(c: Context, id: String): String? {
        val i = PlaylistStore.channels.firstOrNull { it.id == id && it.kind != Kind.LIVE }
            ?: DbMatch.byId(id)?.takeIf { it.kind != Kind.LIVE } ?: return null
        if (!visible(i)) return null
        var m = runCatching { MetaRepo.cached(i) }.getOrNull()
        if (m?.overview.isNullOrBlank()) {
            val full = runCatching {
                runBlocking { withTimeoutOrNull(INFO_TIMEOUT_MS) { MetaRepo.basic(c, i) ?: MetaRepo.providerMeta(c, i) } }
            }.getOrNull()
            if (full != null) m = full
        }
        val w = WatchStore.entries.firstOrNull { it.itemId == i.id }
        var s = w?.season ?: 0; var e = w?.ep ?: 0
        if (w != null && i.kind == Kind.SERIES && s == 0 && e == 0) ResumeLogic.seasonEp(w.title)?.let { s = it.first; e = it.second }
        val pct = if (w != null && w.dur > 0 && !w.next) (w.pos * 100 / w.dur).toInt() else 0
        return RemoteLogic.info(
            i.id, i.title, if (i.kind == Kind.SERIES) "s" else "m", i.year ?: m?.year?.take(4)?.toIntOrNull() ?: 0,
            m?.poster ?: i.logo, m?.backdrop, m?.overview, m?.score(), m?.genres.orEmpty(), m?.runtime ?: 0,
            pct, if (w != null) s else 0, if (w != null) e else 0
        )
    }
}
