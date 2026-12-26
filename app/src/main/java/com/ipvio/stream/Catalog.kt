package com.ipvio.stream

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.os.Looper
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

/**
 * T-108c: read API of the playlist database (`pl_<key>.db`, ADR 0007). The queries the screens will need from T-108e on:
 * categories per kind, a page of a category or a whole kind in the provider's or a rank order (keyset paging, no
 * `OFFSET`), counts from `meta`, titles by id or by a set of ids, language versions (`merge_key`), episodes of a series
 * (back into [EpisodeTable]) and the search over the packed keys ([SearchKeysLogic]). SQL and row conversion are in
 * [CatalogLogic] (JVM tests).
 *
 * T-108f: screens read it while the shown playlist is in the database mode ([PlaylistStore.dbKey]); the test build also
 * uses it for the Diagnostics lines ([report]).
 *
 * Rules:
 * - Never on the main thread (design rule 1): every read checks the thread. The test build stops with an error, so a slip
 *   shows at once; a release build writes one line to Diagnostics and goes on.
 * - One read-only connection per database (design rule 9). The file is never written after it was put in place; a new
 *   load replaces it, then [drop] closes the old connection.
 * - A file without `complete` in `meta` or of another schema version is not used (it is a cache, the next load rebuilds it).
 */
class Catalog private constructor(
    private val db: SQLiteDatabase,
    val file: File,
    private val stamp: Long,
    private val prefixes: Array<String?>,
    private val groups: Array<Category?>,
    val counts: CatalogLogic.MetaCounts,
    /** T-108d: live range, EPG addresses and hidden languages from `meta` ([CatalogLiveLogic.Meta]). */
    val liveMeta: CatalogLiveLogic.Meta,
    /** T-108e: language → number of the `lid` column ([BrowseDbLogic.MergePass]). */
    val langIds: Map<String, Int> = emptyMap(),
    /** T-108 (E30): what the stored whole-kind orders were made for (`meta`), null in an older file. */
    private val ordPref: String? = null,
    private val ordHidden: String? = null
) {
    /** A category of the database: [id] for page queries, [name] as in [Item.group], [count] titles. */
    class Category(val id: Int, val kind: Kind, val name: String, val ord: Int, val count: Int, val dated: Int)

    private val lock = ReentrantReadWriteLock()
    private var closed = false
    private val pool = StringPool()
    @Volatile private var keys: SearchKeysLogic.Keys? = null
    /** T-570: when the last rebuild of the key file failed (null = none), see [KeysRebuildLogic.mayTry]. */
    private var rebuildFailed: Long? = null

    private fun prefix(id: Int): String? = prefixes.getOrNull(id)
    private fun groupName(id: Int): String? = groups.getOrNull(id)?.name

    /** T-286: long background reads running now ([cardCounts], [storedOrder]); a slow read of a screen while one runs is logged. */
    private val bgReads = java.util.concurrent.atomic.AtomicInteger()
    private val slowLines = java.util.concurrent.atomic.AtomicInteger()

    private inline fun <T> background(block: () -> T): T {
        bgReads.incrementAndGet()
        try { return block() } finally { bgReads.decrementAndGet() }
    }

    private fun <T> query(sql: String, args: Array<String>?, row: (Cursor) -> T, fg: Boolean): List<T> {
        return queryRows(sql, args, fg, row)
    }

    private fun <T> query(sql: String, args: Array<String>?, row: (Cursor) -> T): List<T> = queryRows(sql, args, true, row)

    private fun <T> queryRows(sql: String, args: Array<String>?, fg: Boolean, row: (Cursor) -> T): List<T> {
        offMain()
        val t0 = android.os.SystemClock.elapsedRealtime()
        val bgAtStart = bgReads.get() > 0
        val out = lock.read {
            check(!closed) { "closed" }
            db.rawQuery(sql, args).use { c ->
                val out = ArrayList<T>(c.count.coerceAtLeast(0))
                while (c.moveToNext()) out.add(row(c))
                out
            }
        }
        // T-286: how long a read of a screen takes while a long background read runs (the wait for the one connection is part of it)
        if (fg) {
            val ms = android.os.SystemClock.elapsedRealtime() - t0
            if (SpeedLogic.slowRead(ms, bgAtStart || bgReads.get() > 0) && slowLines.incrementAndGet() <= SpeedLogic.SLOW_READ_MAX_LINES)
                Diag.note(SpeedLogic.slowReadLine(ms, out.size))
        }
        return out
    }

    private fun rowOf(c: Cursor): CatalogLogic.Row = CatalogLogic.Row(
        rowid = c.getLong(0), id = c.getString(1), kind = c.getInt(2), title = c.getString(3),
        year = if (c.isNull(4)) null else c.getInt(4),
        urlPre = if (c.isNull(5)) 0 else c.getInt(5), urlSuf = c.getString(6),
        logoPre = if (c.isNull(7)) 0 else c.getInt(7), logoSuf = c.getString(8),
        grp = c.getInt(9), quality = c.getString(10)?.let { pooled(it) }, tvgId = c.getString(11), lang = pooled(c.getString(12)),
        src = c.getInt(13), added = c.getLong(14), tmdb = if (c.isNull(15)) 0 else c.getInt(15)
    )

    /** Languages and qualities repeat on every row: one string each. */
    private fun pooled(s: String): String = synchronized(pool) { pool.of(s) }

    private fun item(r: CatalogLogic.Row, eps: List<Episode> = emptyList()): Item? = CatalogLogic.toItem(r, ::prefix, ::groupName, eps)

    // ------------------------------------------------------------------ categories and counts (memory, no query)

    /** Categories of [kind] in the provider's order. */
    fun categories(kind: Kind): List<Category> = groups.filterNotNull().filter { it.kind == kind }

    fun count(kind: Kind): Int = counts.count(kind)

    // ------------------------------------------------------------------ pages

    /**
     * One page of [kind] ([category] = null: the whole kind) in order [sort] ([reverse] = the other direction), after
     * the key [after] (null = from the start; the key of the next page is [CatalogLogic.Page.last]).
     */
    fun page(kind: Kind, category: Int?, sort: CatalogLogic.Sort, reverse: Boolean, after: Long?): CatalogLogic.Page<Item> {
        val dated = if (category != null) counts.dated(category) else counts.dated(kind)
        return pageRaw(kind, category, sort, CatalogLogic.effectiveReverse(sort, reverse, dated), after)
    }

    /** [page] with the direction already decided ([rev] = keys descending). */
    private fun pageRaw(kind: Kind, category: Int?, sort: CatalogLogic.Sort, rev: Boolean, after: Long?): CatalogLogic.Page<Item> {
        val inCat = category != null
        val key = after ?: CatalogLogic.startKey(rev)
        val args = if (inCat) arrayOf(CatalogLogic.kindCode(kind).toString(), category.toString(), key.toString())
        else arrayOf(CatalogLogic.kindCode(kind).toString(), key.toString())
        val rows = query(CatalogLogic.pageSql(sort, inCat, rev), args) { c -> rowOf(c) to c.getLong(CatalogLogic.COLS_N) }
        val items = rows.mapNotNull { (r, k) -> item(r)?.let { it to k } }
        return CatalogLogic.Page.of(items, { it.second }).let { p -> CatalogLogic.Page(p.rows.map { it.first }, p.keys, p.more) }
    }

    /**
     * The page that starts at display position [index] (restoring a remembered position), or null where positions are not
     * known without counting (whole kind in provider order, category in a rank order: page forward with [page] there).
     */
    fun pageAt(kind: Kind, category: Int?, sort: CatalogLogic.Sort, reverse: Boolean, index: Int): CatalogLogic.Page<Item>? {
        val inCat = category != null
        val dated = if (inCat) counts.dated(category!!) else counts.dated(kind)
        val rev = CatalogLogic.effectiveReverse(sort, reverse, dated)
        val total = if (inCat) counts.count(category!!) else counts.count(kind)
        val key = CatalogLogic.keyBefore(sort, inCat, rev, index, total, CatalogLogic.rankBase(kind, counts.count(Kind.MOVIE))) ?: return null
        return pageRaw(kind, category, sort, rev, key)
    }

    // ------------------------------------------------------------------ lookups

    /** The title with [id] (first in playlist order when the same address is in several categories), or null. */
    fun byId(id: String, withEpisodes: Boolean = false): Item? {
        val r = query(CatalogLogic.byIdsSql(1), arrayOf(id), ::rowOf).firstOrNull() ?: return null
        val eps = if (withEpisodes && r.kind == 2) episodesOfRow(r.rowid) else emptyList()
        return item(r, eps)
    }

    /**
     * T-108 (R1): the titles of [ids] in a shown language (not in [hidden], see [CatalogLogic.firstShownRows]), with their
     * episodes, in the order asked; missing ids are left out. For titles that must work like in-memory ones (references the
     * window keeps, a series opened from a database list). Background thread only.
     */
    fun byIdsShown(ids: Collection<String>, hidden: Set<String>): List<Item> {
        val langs = hiddenLangs(hidden)
        val rows = ArrayList<Triple<Long, String, String>>()
        for (chunk in CatalogLogic.chunks(ids)) {
            rows.addAll(query(CatalogLogic.refRowsSql(chunk.size), chunk.toTypedArray()) { c -> Triple(c.getLong(0), c.getString(1), c.getString(2)) })
        }
        rows.sortBy { it.first }
        val first = CatalogLogic.firstShownRows(rows, langs)
        val rowids = ids.mapNotNull { first[it] }.distinct()
        if (rowids.isEmpty()) return emptyList()
        val out = ArrayList<Item>(rowids.size)
        for (chunk in rowids.chunked(CatalogLogic.MAX_ARGS)) out.addAll(cards(IntArray(chunk.size) { chunk[it].toInt() }))
        return out
    }

    /** Titles for [ids] in the order asked (favorites, history, My list); missing ids are left out. Without episodes. */
    fun byIds(ids: List<String>): List<Item> {
        val rows = ArrayList<CatalogLogic.Row>()
        for (chunk in CatalogLogic.chunks(ids)) rows.addAll(query(CatalogLogic.byIdsSql(chunk.size), chunk.toTypedArray(), ::rowOf))
        return CatalogLogic.inRequestOrder(ids, rows) { it.id }.mapNotNull { item(it) }
    }

    /** Titles by row number in the order given (search hits). Without episodes. */
    fun byRowids(rowids: LongArray): List<Item> {
        val rows = ArrayList<CatalogLogic.Row>()
        for (chunk in CatalogLogic.chunks(rowids.toList())) {
            rows.addAll(query(CatalogLogic.byRowidsSql(chunk.size), Array(chunk.size) { chunk[it].toString() }, ::rowOf))
        }
        return CatalogLogic.inRowidOrder(rowids, rows) { it.rowid }.mapNotNull { item(it) }
    }

    /** Every language version of [mk] ([Item.mk], T-099), the first per language in playlist order. */
    fun versions(mk: String): List<Item> {
        val (key, kind) = CatalogLogic.mergeKeyOfMk(mk) ?: return emptyList()
        val rows = query(CatalogLogic.VERSIONS_SQL, arrayOf(key, kind.toString()), ::rowOf)
        return CatalogLogic.firstPerLang(rows) { it.lang }.mapNotNull { item(it) }
    }

    /** T-108e (E17): every entry of [mk]'s kind and `merge_key` (all languages and qualities) in playlist order, no episodes. */
    fun sameTitle(mk: String): List<Item> {
        val (key, kind) = CatalogLogic.mergeKeyOfMk(mk) ?: return emptyList()
        return query(CatalogLogic.VERSIONS_SQL, arrayOf(key, kind.toString()), ::rowOf).mapNotNull { item(it) }
    }

    /** T-369: every entry of [kind] with the provider's TMDB id [tmdb] (all languages and qualities) in playlist order, no episodes. */
    fun sameTmdb(tmdb: Int, kind: Kind): List<Item> {
        if (tmdb <= 0 || !CatalogLogic.paged(kind)) return emptyList()
        return query(CatalogLogic.TMDB_VERSIONS_SQL, arrayOf(tmdb.toString(), CatalogLogic.kindCode(kind).toString()), ::rowOf).mapNotNull { item(it) }
    }

    /** T-276d: title keys ([Item.mk]) of the entries of [kind] whose provider TMDB id is in [ids]. */
    fun mksByTmdb(ids: Collection<Int>, kind: Kind): Set<String> {
        val out = HashSet<String>()
        for (chunk in CatalogLogic.chunks(ids.map { it.toString() }))
            query(CatalogLogic.byTmdbSql(chunk.size), (chunk + CatalogLogic.kindCode(kind).toString()).toTypedArray(), ::rowOf).forEach { r -> item(r)?.let { out.add(it.mk) } }
        return out
    }

    /** T-108 (E20): titles with the title key [hash] ([CatalogLogic.libHash]) of [kind] in playlist order, no episodes. */
    fun byLib(hash: Long, kind: Kind): List<Item> =
        query(CatalogLogic.BY_LIB_SQL, arrayOf(hash.toString(), CatalogLogic.kindCode(kind).toString()), ::rowOf).mapNotNull { item(it) }

    /**
     * T-108 (E19): every entry of the titles [mks] ([Item.mk]) in playlist order, no episodes (complete groups of one title
     * across languages and qualities, so the in-memory steps give the same result on them as on the whole list).
     */
    fun byMks(mks: Collection<String>): List<Item> {
        val byKind = HashMap<Int, ArrayList<String>>()
        for (mk in mks) CatalogLogic.mergeKeyOfMk(mk)?.let { (key, kind) -> byKind.getOrPut(kind) { ArrayList() }.add(key) }
        val rows = ArrayList<CatalogLogic.Row>()
        for ((kind, keys) in byKind) for (chunk in CatalogLogic.chunks(keys)) {
            rows.addAll(query(CatalogLogic.byMergeKeysSql(chunk.size), (chunk + kind.toString()).toTypedArray(), ::rowOf))
        }
        rows.sortBy { it.rowid }
        return rows.mapNotNull { item(it) }
    }

    /** Episodes of the series with [id] as [EpisodeTable]; empty when it has none. */
    fun episodes(id: String): List<Episode> =
        query(CatalogLogic.EPISODES_BY_ID_SQL, arrayOf(id)) { c -> c.getInt(0) to c.getBlob(1) }.firstOrNull()
            ?.let { (pre, data) -> CatalogLogic.episodeTable(pre, data, ::prefix) } ?: emptyList()

    private fun episodesOfRow(rowid: Long): List<Episode> =
        query(CatalogLogic.EPISODES_SQL, arrayOf(rowid.toString())) { c -> c.getInt(0) to c.getBlob(1) }.firstOrNull()
            ?.let { (pre, data) -> CatalogLogic.episodeTable(pre, data, ::prefix) } ?: emptyList()

    /** Rows really stored in the file (Diagnostics check against `meta`). Walks an index: background only. */
    /** T-108d: the live channels of this database, ready for the in-memory list ([live]). */
    class LiveSet(val items: List<Item>, val epg: List<String>, val catchup: Map<String, CatchupInfo>, val range: Boolean, val ms: Long)

    /** T-108d (D4): the read stopped because the heap got tight. */
    private class NoRoom : RuntimeException()

    /**
     * T-108d: all live channels in playlist order, with the EPG addresses and catch-up details of the list, for the
     * in-memory `List<Item>` the live features use (EPG matching, zapping, player guide, Sports Hub, live stills, Live TV
     * genres). Null when the database was written for another language choice ([hidden]), when the channels would not
     * fit into memory (D4, the caller then keeps the old path) or when the heap gets tight while reading.
     * Background thread only (one query, design rule 1).
     */
    fun live(hidden: Set<String>, rt: Runtime = Runtime.getRuntime()): LiveSet? {
        if (liveMeta.hidden != hidden) return null
        val langs = hiddenLangs(hidden)
        val n = counts.count(Kind.LIVE)
        fun used() = rt.totalMemory() - rt.freeMemory()
        if (!CatalogLiveLogic.fits(n, rt.maxMemory(), used())) return null
        val t0 = SystemClock.elapsedRealtime()
        val q = CatalogLiveLogic.liveQuery(CatalogLogic.COLS, liveMeta.first, liveMeta.last, n)
        var seen = 0
        val items = try {
            query(q.sql, q.args) { c ->
                if (++seen % CatalogLiveLogic.CHECK_EVERY == 0 && !CatalogLiveLogic.enoughHeap(rt.maxMemory(), used())) throw NoRoom()
                item(rowOf(c))
            }.filterNotNull().let { l -> if (langs.isEmpty()) l else l.filter { it.lang !in langs } }   // F10
        } catch (e: NoRoom) {
            return null
        }
        val cu = CatalogLiveLogic.decodeCatchup(query(CatalogLiveLogic.CU_SQL, null) { it.getString(0) ?: "" })
        return LiveSet(items, liveMeta.epg, cu, q.range, SystemClock.elapsedRealtime() - t0)
    }

    // ------------------------------------------------------------------ T-108 (F10): every language in the file

    /** Can this file serve the language choice [hidden] exactly ([CatalogModeLogic.servesChoice])? */
    fun serves(hidden: Set<String>): Boolean = CatalogModeLogic.servesChoice(liveMeta.hidden, counts.all, counts.cross, hidden)

    /** Languages a reader has to leave out for the choice [hidden]: none when the file holds only the shown ones. */
    fun hiddenLangs(hidden: Set<String>): Set<String> =
        if (!counts.all) emptySet() else hidden.filterTo(HashSet()) { !LangTagLogic.isPseudo(it) }

    /** F10: language numbers (`lid`) of the languages in [langs]. */
    fun lidsOf(langs: Set<String>): Set<Int> = langs.mapNotNullTo(HashSet()) { langIds[it] }

    /** F10: titles of category [grp] in the shown languages. */
    fun count(grp: Category, hidden: Set<String>): Int = counts.count(grp.id, hiddenLangs(hidden))

    /** F10: the in-memory window for the language choice [hidden], chosen from the database (no parse). */
    class WindowSet(val items: List<Item>, val total: IntArray, val dropped: Int, val bytes: Long, val read: Int)

    /**
     * F10 (S8): the window a parse with the choice [hidden] would keep ([CatalogModeLogic.Window], same sizes, rows in parse
     * order), read from the database: one pass over the row numbers, dates and episode counts of the shown languages, then
     * the kept rows as cards with episodes. Null when this file cannot serve [hidden] or the heap gets tight. Background only.
     */
    fun window(
        hidden: Set<String>, refs: Set<String>, budget: Long, reuse: Map<String, Item> = emptyMap(), stop: () -> Boolean = { false }
    ): WindowSet? {
        if (!serves(hidden)) return null
        // T-108 (F53): the rows are chosen in their own step, so the window's per-title objects are garbage before the cards
        // are read (a debug build keeps every local of a function alive until it returns)
        val pick = windowRows(hidden, refs, budget, stop) ?: return null
        val rows = pick.rows
        val items = ArrayList<Item>(rows.size)
        var from = 0
        while (from < rows.size) {
            val to = minOf(from + CatalogLogic.MAX_ARGS, rows.size)
            // T-108 (F41): an equal item of the shown list is taken instead of the new card (the new one is garbage at once)
            val got = cards(IntArray(to - from) { rows[from + it].toInt() })
            if (reuse.isEmpty()) items.addAll(got) else for (n in got) items.add(reuse[n.id]?.takeIf { it == n } ?: n)
            from = to
            if (Mem.heapTight(0.85)) { Runtime.getRuntime().gc(); if (Mem.heapTight(0.85)) return null }
            if (stop()) return null   // F53: a load started (the background read of the whole window gives way)
        }
        return WindowSet(items, pick.total, pick.dropped, pick.bytes, pick.read)
    }

    /**
     * F10/F53: the rows of the window for [hidden] ([CatalogModeLogic.Window.picked]), or null when the heap gets tight or
     * [stop] says so (checked every 20,000 rows).
     */
    private fun windowRows(hidden: Set<String>, refs: Set<String>, budget: Long, stop: () -> Boolean): CatalogModeLogic.Picked? {
        val langs = hiddenLangs(hidden).toList()
        val refRows = HashSet<Long>()
        for (chunk in CatalogLogic.chunks(refs)) {
            query(CatalogModeLogic.refRowsSql(chunk.size), chunk.toTypedArray()) { it.getLong(0) }.forEach { refRows.add(it) }
        }
        val w = CatalogModeLogic.Window(budget, emptySet())
        var read = 0
        offMain()
        lock.read {
            check(!closed) { "closed" }
            db.rawQuery(CatalogModeLogic.windowSql(langs.size), langs.toTypedArray()).use { c ->
                while (c.moveToNext()) {
                    val kind = CatalogLogic.kindOf(c.getInt(1)) ?: continue
                    val row = c.getLong(0)
                    w.offerRow(row, kind, c.getLong(2), if (c.isNull(3)) 0 else c.getInt(3), row in refRows)
                    // F34: decide on the live heap (System.gc() does not collect on Android, the use includes garbage)
                    if (++read % 20_000 == 0 && (stop() || Mem.heapTight(0.80) && run { Runtime.getRuntime().gc(); Mem.heapTight(0.80) })) return null
                }
            }
        }
        return w.picked(read)
    }

    // ------------------------------------------------------------------ T-108e: Browse

    /**
     * The id read of a Browse list: the numbers of every movie or series of [category] (null = the whole [kind]) from the
     * covering index, no title text ([BrowseDbLogic.idsSql]). Background thread only.
     */
    fun browseIds(kind: Kind, category: Int?): BrowseDbLogic.Rows {
        offMain()
        val args = if (category != null) arrayOf(CatalogLogic.kindCode(kind).toString(), category.toString())
        else arrayOf(CatalogLogic.kindCode(kind).toString())
        val n = if (category != null) counts.count(category) else counts.count(kind)
        val rows = BrowseDbLogic.Rows(n)
        lock.read {
            check(!closed) { "closed" }
            db.rawQuery(BrowseDbLogic.idsSql(category != null), args).use { c ->
                while (c.moveToNext()) {
                    rows.add(c.getInt(0), c.getInt(1), c.getInt(2), c.getInt(3), c.getInt(4), !c.isNull(5) && c.getInt(5) != 0)
                }
            }
        }
        return rows
    }

    /**
     * E16: cards per category of [kind] (category id → count) for the languages not in [hiddenLangs] and the preferred
     * languages [prefLangs] ([BrowseDbLogic.cardCounts]); one read of the covering index. Null when the numbers do not fit.
     * Background thread only.
     */
    fun cardCounts(kind: Kind, hiddenLangs: Set<String>, prefLangs: List<String>): Map<Int, Int>? {
        offMain()
        val n = counts.count(kind)
        val rows = BrowseDbLogic.Rows(n)
        var grp = IntArray(maxOf(16, n))
        val hide = lidsOf(hiddenLangs)
        background { lock.read {
            check(!closed) { "closed" }
            db.rawQuery(BrowseDbLogic.countSql(), arrayOf(CatalogLogic.kindCode(kind).toString())).use { c ->
                while (c.moveToNext()) {
                    val lid = c.getInt(5)
                    if (lid in hide) continue
                    if (rows.size == grp.size) grp = grp.copyOf(grp.size * 2)
                    grp[rows.size] = c.getInt(0)
                    rows.add(c.getInt(1), c.getInt(2), c.getInt(3), c.getInt(4), lid, !c.isNull(6) && c.getInt(6) != 0)
                }
            }
        } }
        return BrowseDbLogic.cardCounts(rows, grp, kind == Kind.MOVIE, prefLangs.mapNotNull { langIds[it] }.toIntArray())
    }

    /**
     * T-108 (E30): the stored Browse order [o] of the whole [kind] (row numbers in display order), or null when it was made
     * for other languages ([BrowseDbLogic.storedUsable]) or the file has none. Background thread only.
     */
    fun storedOrder(kind: Kind, o: BrowseDbLogic.Order, hidden: Set<String>, pref: List<String>): IntArray? {
        if (!BrowseDbLogic.storedUsable(ordPref, ordHidden, pref, hiddenLangs(hidden), langFilter = false)) return null
        val parts = background { query(CatalogLogic.ORD_SQL, arrayOf(CatalogLogic.kindCode(kind).toString(), o.ordinal.toString()), { it.getBlob(0) }, fg = false) }
        return if (parts.isEmpty()) null else BrowseDbLogic.decodeIds(parts)
    }

    /** T-108 (R6): the years of the titles of [kind] (or of category [grp]) in the languages not in [hidden]. Background only. */
    fun years(kind: Kind, grp: Int?, hidden: Set<String>): List<Int> {
        val langs = hiddenLangs(hidden).toList()
        val args = listOf(CatalogLogic.kindCode(kind).toString()) + listOfNotNull(grp?.toString()) + langs
        return query(CatalogLogic.yearsSql(grp != null, langs.size), args.toTypedArray()) { it.getInt(0) }
    }

    /** T-108 (R6): titles per language of [kind] (or of category [grp]) in the languages not in [hidden], from `meta`. */
    fun langCounts(kind: Kind, grp: Int?, hidden: Set<String>): Map<String, Int> {
        val langs = hiddenLangs(hidden)
        val m: Map<String, Number> = if (grp != null) counts.groupLangs(grp) else counts.langs(kind)
        return m.filterKeys { it !in langs }.mapValues { it.value.toInt() }
    }

    /** Category of [kind] named [name] (as in [Item.group]), or null. */
    fun category(kind: Kind, name: String): Category? = groups.firstOrNull { it != null && it.kind == kind && it.name == name }

    /**
     * Cards of one Browse page: the titles with these row numbers in this order, series with their episodes (the cards show
     * seasons and episodes, the detail page plays them), so every card is the same [Item] as on the old path.
     */
    fun cards(rowids: IntArray): List<Item> {
        val ids = LongArray(rowids.size) { rowids[it].toLong() }
        val rows = ArrayList<CatalogLogic.Row>(rowids.size)
        for (chunk in CatalogLogic.chunks(ids.toList())) {
            rows.addAll(query(CatalogLogic.byRowidsSql(chunk.size), Array(chunk.size) { chunk[it].toString() }, ::rowOf))
        }
        val series = rows.filter { it.kind == 2 }.map { it.rowid }
        val eps = HashMap<Long, List<Episode>>()
        for (chunk in CatalogLogic.chunks(series)) {
            query(CatalogLogic.episodesInSql(chunk.size), Array(chunk.size) { chunk[it].toString() }) { c ->
                Triple(c.getLong(0), c.getInt(1), c.getBlob(2))
            }.forEach { (rid, pre, data) -> eps[rid] = CatalogLogic.episodeTable(pre, data, ::prefix) }
        }
        return CatalogLogic.inRowidOrder(ids, rows) { it.rowid }.mapNotNull { item(it, eps[it.rowid] ?: emptyList()) }
    }

    /** T-108e (E14): the cards of these row numbers (no episodes) by row number; missing rows are left out. */
    fun cardsByRow(rowids: LongArray): Map<Long, Item> {
        val out = HashMap<Long, Item>(rowids.size * 2)
        for (chunk in CatalogLogic.chunks(rowids.toList())) {
            for (r in query(CatalogLogic.byRowidsSql(chunk.size), Array(chunk.size) { chunk[it].toString() }, ::rowOf)) {
                item(r)?.let { out[r.rowid] = it }
            }
        }
        return out
    }

    /** Test build check (E9): ids of these row numbers, in this order. */
    fun idsOf(rowids: IntArray): List<String> {
        val ids = LongArray(rowids.size) { rowids[it].toLong() }
        val got = HashMap<Long, String>(rowids.size * 2)
        for (chunk in CatalogLogic.chunks(ids.toList())) {
            query("SELECT rowid, id FROM item WHERE rowid IN (" + chunk.joinToString(",") { "?" } + ")", Array(chunk.size) { chunk[it].toString() }) { c ->
                c.getLong(0) to c.getString(1)
            }.forEach { got[it.first] = it.second }
        }
        return ids.map { got[it] ?: "" }
    }

    /** T-108e (E20): every title in playlist order, [size] at a time (no episodes), for one-off passes. Background thread. */
    fun allInParts(size: Int = CatalogLogic.MAX_ARGS): Sequence<List<Item>> {
        val n = rowCount()
        return (1..n step size).asSequence().map { from -> byRowids(LongArray(minOf(size, n - from + 1)) { from + it.toLong() }) }
    }

    fun rowCount(): Int = query(CatalogLogic.COUNT_SQL, null) { it.getInt(0) }.firstOrNull() ?: 0

    // ------------------------------------------------------------------ search (packed keys)

    /** File of the packed search keys next to the database. */
    val keysFile: File get() = File(file.path.removeSuffix(".db") + ".keys")

    /**
     * Hits of [q] among movies and series (row numbers; titles with [byRowids]), the same as [SearchIndex.find]. The keys
     * are opened on the first search (decision C3: memory-mapped, read into arrays only when mapping fails). Empty when the
     * key file is missing or belongs to another database.
     */
    fun search(q: String): SearchKeysLogic.Hits {
        offMain()
        if (stamp == 0L) return SearchKeysLogic.Hits(LongArray(0), LongArray(0))
        val k = keys ?: synchronized(this) { keys ?: openKeys()?.also { keys = it } } ?: return SearchKeysLogic.Hits(LongArray(0), LongArray(0))
        return k.find(q)
    }

    private fun readKeys(): SearchKeysLogic.Keys? = SearchKeysLogic.open(keysFile, stamp, MAPPED_KEYS) ?: SearchKeysLogic.open(keysFile, stamp, false)

    /**
     * The key file, made again when it cannot be used (T-368: a file of an older version has another folding). T-570: after a
     * failed rebuild the searches of the next minutes do not try again. Called under the lock of [search].
     */
    private fun openKeys(): SearchKeysLogic.Keys? {
        if (!KeysRebuildLogic.mayTry(rebuildFailed, SystemClock.elapsedRealtime())) return null
        val k = readKeys() ?: if (rebuildKeys()) readKeys() else null
        rebuildFailed = if (k == null) SystemClock.elapsedRealtime() else null
        return k
    }

    /**
     * T-368: writes the key file again from the movie and series titles of this database (the folding of the keys changed, so a
     * file of an older version cannot be used). Row order, folding and stamp as [CatalogWriter]; made in its own temporary files
     * and renamed into place ([KeysRebuildLogic], T-570). Streams the rows (no list of titles in memory). false = not made (the
     * search then finds nothing, as with a missing key file, until a later try or the next full load).
     */
    private fun rebuildKeys(): Boolean {
        return KeysRebuildLogic.rebuild(
            keysFile, stamp,
            titles = { add ->
                lock.read {
                    check(!closed) { "closed" }
                    db.rawQuery("SELECT rowid, kind, title FROM item WHERE kind IN (1, 2) ORDER BY rowid", null).use { c ->
                        while (c.moveToNext()) add(c.getInt(1), c.getInt(0), c.getString(2))
                    }
                }
            },
            whileOpen = { put -> lock.read { !closed && put() } },
            failed = { e -> Diag.note("Search keys not made again: " + e.javaClass.simpleName) }
        )
    }

    private fun close() {
        lock.write {
            if (closed) return
            closed = true
            keys = null
            runCatching { db.close() }
        }
    }

    companion object {
        /**
         * C3 (T-108c): the search keys are memory-mapped (0.1 MB Java heap instead of about 11 MB at 500,000 titles, the
         * same speed on the host). Set to false to read them into arrays if the device test line shows mapping slower.
         */
        const val MAPPED_KEYS = true

        private val open = HashMap<String, Entry>()
        private val scope = CoroutineScope(SupervisorJob() + BgWork.io + BgWork.guard)
        private val reported = HashSet<Int>()
        private val damaged = DamagedDbLogic.Files()

        /**
         * T-581 (S5-03): SQLite found [f] damaged. Any thread, and it can hold locks of a read: this only notes it and lets
         * [PlaylistStore.repairDb] build the file again in the background. The damaged file stays until then ([clearDamaged]).
         */
        private fun noteDamaged(c: Context, key: Int, f: File) {
            if (!damaged.note(f)) return
            Diag.note("Playlist database is damaged")
            PlaylistStore.repairDb(c, key)
        }

        /** T-581: deletes the database of [key] when it is still the damaged one (no new one took its place). Under the load lock. */
        fun clearDamaged(c: Context, key: Int) {
            val f = CatalogDb.file(c, key)
            synchronized(open) {
                if (!damaged.has(f)) return
                open.remove(f.path)?.catalog?.close()
                for (x in CatalogDb.filesOf(f)) x.delete()
            }
        }

        /** Database file of the playlist with [key] and its packed search keys. */
        fun keysFile(c: Context, key: Int): File = File(c.filesDir, "pl_$key.keys")

        private fun offMain() {
            if (Looper.myLooper() != Looper.getMainLooper()) return
            if (BuildConfig.DEBUG) throw IllegalStateException("Playlist database read on the main thread")
            Diag.report("Playlist database read on the main thread")
        }

        /**
         * The database of the playlist with [key], or null when there is none (yet), it is incomplete or of another schema.
         * Opens it on first use; a replaced file (new load) is opened again. Background thread only.
         */
        fun get(c: Context, key: Int): Catalog? {
            offMain()
            val f = CatalogDb.file(c, key)
            synchronized(open) {
                // T-581: closed by the error handler, every further read of it would fail; a new file in its place is opened
                if (damaged.has(f)) { open.remove(f.path)?.catalog?.close(); return null }
                open[f.path]?.let { cur ->
                    if (f.exists() && f.lastModified() == cur.opened) return cur.catalog
                    open.remove(f.path); cur.catalog.close()
                }
                val cat = openFile(c.applicationContext, key, f) ?: return null
                open[f.path] = Entry(cat, f.lastModified())
                return cat
            }
        }

        /** An open database and the modification time of its file when it was opened. */
        private class Entry(val catalog: Catalog, val opened: Long)

        /** Closes the connection to [f] (the file is about to be replaced or deleted). */
        fun drop(f: File) {
            synchronized(open) { open.remove(f.path) }?.catalog?.close()
        }

        private fun openFile(c: Context, key: Int, f: File): Catalog? {
            if (!f.isFile) return null
            val db = try {
                SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS) { db ->
                    // T-581: called for damage found while opening and by every later read. Android's own handler closes the
                    // database and deletes the file at once; here the file goes when the new one is complete, or in [clearDamaged]
                    noteDamaged(c, key, f)
                    if (db.isOpen) runCatching { db.close() }
                }
            } catch (e: Exception) {
                Diag.note("Database not opened: " + e.javaClass.simpleName)
                return null
            }
            return try {
                if (db.version != CatalogLogic.SCHEMA_VERSION) { db.close(); return null }
                val meta = ArrayList<Pair<String, String>>()
                db.rawQuery(CatalogLogic.META_SQL, null).use { cur -> while (cur.moveToNext()) meta.add(cur.getString(0) to (cur.getString(1) ?: "")) }
                val counts = CatalogLogic.MetaCounts.parse(meta)
                if (!counts.complete || counts.schema != CatalogLogic.SCHEMA_VERSION) { db.close(); return null }
                val pre = ArrayList<Pair<Int, String>>()
                db.rawQuery(CatalogLogic.PREFIX_SQL, null).use { cur -> while (cur.moveToNext()) pre.add(cur.getInt(0) to cur.getString(1)) }
                val prefixes = arrayOfNulls<String>((pre.maxOfOrNull { it.first } ?: 0) + 1)
                for ((id, t) in pre) if (id > 0) prefixes[id] = t
                val gl = ArrayList<Category>()
                db.rawQuery(CatalogLogic.GROUPS_SQL, null).use { cur ->
                    while (cur.moveToNext()) {
                        val id = cur.getInt(0)
                        val kind = CatalogLogic.kindOf(cur.getInt(1)) ?: continue
                        gl.add(Category(id, kind, cur.getString(2), cur.getInt(3), counts.count(id), counts.dated(id)))
                    }
                }
                val groups = arrayOfNulls<Category>((gl.maxOfOrNull { it.id } ?: 0) + 1)
                for (g in gl) groups[g.id] = g
                Catalog(db, f, counts.keysStamp, prefixes, groups, counts, CatalogLiveLogic.Meta.parse(meta),
                    BrowseDbLogic.decodeLangs(meta.firstOrNull { it.first == BrowseDbLogic.K_LANGS }?.second),
                    meta.firstOrNull { it.first == BrowseDbLogic.K_ORD_PREF }?.second,
                    meta.firstOrNull { it.first == BrowseDbLogic.K_ORD_HIDDEN }?.second)
            } catch (e: Exception) {
                runCatching { db.close() }
                Diag.note("Database not opened: " + e.javaClass.simpleName)
                if (e is SQLiteDatabaseCorruptException) noteDamaged(c, key, f)   // preparing a query does not call the handler
                null
            }
        }

        /**
         * Test build only (the only build that writes the database): one Diagnostics line with size and rows ("Database:
         * …"), and with [probe] the read test with timings ([CatalogProbe]). Runs in the background; once per app start
         * unless [force] (after a new database was written).
         */
        internal fun report(c: Context, key: Int, force: Boolean, live: CatalogProbe.LiveRef? = null) {
            if (!CatalogSwitch.write) return
            synchronized(reported) { if (!reported.add(key) && !force) return }
            val app = c.applicationContext
            scope.launch {
                runCatching {
                    // T-108 (F57): the read test waits until the load (or another holder of the load lock) has ended and the
                    // remote is quiet. It started right after the database was written, next to the window read of a reload:
                    // on a weak device it read every live channel again and took memory and CPU from that read, and it timed
                    // the competition ("first page 434–506 ms" after a reload). Test build only.
                    var waited = 0L
                    while (CatalogModeLogic.probeWaits(PlaylistStore.loadRunning, waited)) { kotlinx.coroutines.delay(1_000L); waited += 1_000L }
                    // T-312: not during an automatic test phase (the tests took CPU, memory and time from the numbers it measures)
                    var waitedTest = 0L
                    while (AutoTestLogic.readTestsWait(AutoTest.running, waitedTest)) { kotlinx.coroutines.delay(5_000L); waitedTest += 5_000L }
                    Calm.await()
                    val cat = get(app, key) ?: return@launch
                    val t0 = SystemClock.elapsedRealtime()
                    val rows = cat.rowCount()
                    val countMs = SystemClock.elapsedRealtime() - t0
                    Diag.note(CatalogLogic.sizeLine(cat.file.length(), cat.keysFile.length(), rows, cat.counts) + ", counted in $countMs ms")
                    if (force) CatalogProbe.run(cat)
                    CatalogProbe.live(cat, if (waitedTest > 0) null else live)   // T-312: after a wait the list may have changed, so no comparison; T-108d: live channels read and timed (R3); compared after a load
                }.onFailure { Diag.note("Database not read: " + it.javaClass.simpleName) }
            }
        }
    }
}

/**
 * T-108c, test build only: times the read API on the device right after a database was written, so the speed of the new
 * path can be compared with the "Speed" lines of the old path before any screen uses it. Numbers only; the two search
 * texts are fixed ("the" = many hits, "xqzv" = no hit, typo pass), never a user's search.
 */
internal object CatalogProbe {
    private inline fun <T> timed(block: () -> T): Pair<T, Long> {
        val t = System.nanoTime()
        val r = block()
        return r to (System.nanoTime() - t) / 1_000_000
    }

    fun run(cat: Catalog) {
        runCatching {
            val big = cat.categories(Kind.MOVIE).maxByOrNull { it.count }
            val (first, firstMs) = timed { if (big != null) cat.page(Kind.MOVIE, big.id, CatalogLogic.Sort.PROVIDER, false, null) else null }
            val (_, catTitleMs) = timed { if (big != null) cat.page(Kind.MOVIE, big.id, CatalogLogic.Sort.TITLE, false, null) else null }
            val movies = cat.count(Kind.MOVIE)
            val (_, deepMs) = timed { cat.pageAt(Kind.MOVIE, null, CatalogLogic.Sort.TITLE, false, movies * 3 / 4) }
            val (_, newMs) = timed { cat.page(Kind.MOVIE, null, CatalogLogic.Sort.NEW, false, null) }
            // 300 ids from the first pages of the whole list (not timed), then one lookup of all of them
            val ids = ArrayList<String>()
            var after: Long? = null
            while (ids.size < 300) {
                val p = cat.page(Kind.MOVIE, null, CatalogLogic.Sort.PROVIDER, false, after)
                ids.addAll(p.rows.map { it.id }); after = p.last
                if (!p.more) break
            }
            val (found, idsMs) = timed { cat.byIds(ids.take(300)) }
            val (_, versionsMs) = timed { first?.rows?.firstOrNull()?.let { cat.versions(it.mk) } }
            val series = cat.page(Kind.SERIES, null, CatalogLogic.Sort.PROVIDER, false, null).rows.firstOrNull()
            val (eps, epsMs) = timed { series?.let { cat.episodes(it.id) } ?: emptyList() }
            Diag.note(
                "Database read test: first page $firstMs ms, category A-Z $catTitleMs ms, deep A-Z page $deepMs ms, " +
                    "newest $newMs ms, ${found.size} by id $idsMs ms, versions $versionsMs ms, ${eps.size} episodes $epsMs ms"
            )
            keys(cat)
        }.onFailure { Diag.note("Database read test stopped: " + it.javaClass.simpleName) }
    }

    /** T-108d: the live channels, EPG addresses and catch-up details of the list just parsed (compared with the database). */
    class LiveRef(val items: List<Item>, val epg: List<String>, val catchup: Map<String, CatchupInfo>)

    /**
     * T-108d (R3): reads all live channels from the database as the start would, and times it. With [ref] (right after a
     * load) the result is compared with the in-memory list: same channels in the same order, same EPG addresses, same
     * catch-up details. Without (once per app start) only the time is written. Numbers only.
     */
    fun live(cat: Catalog, ref: LiveRef?) {
        runCatching {
            val rt = Runtime.getRuntime()
            val n = cat.count(Kind.LIVE)
            val set = cat.live(cat.liveMeta.hidden, rt)
            if (set == null) {
                Diag.note("Database live test: $n channels not read (memory check, about ${CatalogLogic.mb(CatalogLiveLogic.liveBytes(n))} MB)")
                return
            }
            val diff = ref?.let { CatalogLiveLogic.firstDifference(it.items, set.items) }
            Diag.note(
                CatalogLiveLogic.testLine(
                    set.items.size, set.ms, set.range, diff, ref?.let { it.epg == set.epg }, set.epg.size,
                    ref?.let { it.catchup == set.catchup }, set.catchup.size, rt.maxMemory()
                )
            )
        }.onFailure { Diag.note("Database live test stopped: " + it.javaClass.simpleName) }
    }

    /** R5: the packed search keys read into arrays and memory-mapped, the same two searches on both (decision C3). */
    private fun keys(cat: Catalog) {
        val f = cat.keysFile
        val (arr, loadArr) = timed { SearchKeysLogic.open(f, cat.counts.keysStamp, mapped = false) }
        val (map, loadMap) = timed { SearchKeysLogic.open(f, cat.counts.keysStamp, mapped = true) }
        if (arr == null || map == null) { Diag.note("Search keys test: no key file"); return }
        fun ms(k: SearchKeysLogic.Keys, q: String): Pair<Int, Long> {
            k.find(q)   // first run warms the code and the file pages
            val runs = (1..3).map { timed { k.find(q).size } }
            return runs[0].first to runs.map { it.second }.sorted()[1]
        }
        val (manyA, manyArrMs) = ms(arr, "the")
        val (_, manyMapMs) = ms(map, "the")
        val (_, noneArrMs) = ms(arr, "xqzv")
        val (_, noneMapMs) = ms(map, "xqzv")
        Diag.note(
            "Search keys test: ${arr.titles} titles, ${CatalogLogic.mb(f.length())} MB, load arrays $loadArr ms, " +
                "load mapped $loadMap ms; many hits ($manyA) arrays $manyArrMs ms, mapped $manyMapMs ms; " +
                "no hit arrays $noneArrMs ms, mapped $noneMapMs ms"
        )
    }
}
