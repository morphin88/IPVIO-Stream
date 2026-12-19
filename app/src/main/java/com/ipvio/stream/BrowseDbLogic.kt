package com.ipvio.stream

/**
 * T-108e (first part): the Browse screen ("All movies", "Newly added", a provider category) from the playlist database.
 * Pure logic, no Android imports, covered by JVM tests (`BrowseDbLogicTest`).
 *
 * How a Browse list is built from the database (decisions E1–E12 in `docs/tasks/T-108-playlist-database.md`):
 * 1. **Id read** ([idsSql]): one query per opened list and per sort, only small numbers from the covering index
 *    `item_kgo` (row number, title group, newest rank, merge group, language, duplicate flag). No title text is read.
 * 2. **Selection** ([select]): the same steps the old path does on the in-memory list, on these numbers:
 *    movies keep the first entry per title and language in playlist order (`PlaylistLogic.firstPerKey`, flag `dup`),
 *    then one card per title across languages (T-099, `LangMergeLogic.merge`), then the sort.
 * 3. **Pages** of [PAGE] cards are read by row number when the focus comes near them ([pagesFor]) and kept in a small cache
 *    ([evict]); the cards are the same [Item]s as on the old path (episodes included, so series cards show their seasons).
 */
object BrowseDbLogic {
    /** Cards per page read at once (two screens of the largest grid). */
    const val PAGE = 60

    /** Pages kept in memory per list (720 cards, well under 1 MB without episodes). */
    const val MAX_PAGES = 12

    /** Orders the database serves. The others need TMDB data, which is not in the database (E5). */
    enum class Order { PROVIDER, TITLE, TITLE_DESC, NEW }

    /** Browse sort index ([SORTS] in `BrowseScreen.kt`) → database order, or null (old path). */
    fun orderOf(browseSort: Int): Order? = when (browseSort) {
        0 -> Order.NEW
        6 -> Order.TITLE
        7 -> Order.TITLE_DESC
        8 -> Order.PROVIDER
        else -> null
    }

    /**
     * Database mode, a sort [orderOf] does not serve: the order the pass starts from. "Zuletzt geändert"
     * ([SeriesModLogic.SORT_INDEX]) starts from the newest titles, so titles without a date keep the "recently added"
     * order behind the dated ones (as on the old path); the others from the provider's order.
     */
    fun passBase(browseSort: Int): Order = if (browseSort == SeriesModLogic.SORT_INDEX) Order.NEW else Order.PROVIDER

    // ------------------------------------------------------------------ id read

    /**
     * The id read of a category ([inCategory]) or of a whole kind. Arguments: kind, then category. `INDEXED BY` keeps SQLite
     * on the covering index (every column is in it, so the table is never read); every number argument is cast (C2).
     * SQLite 3.9.2 knows `INDEXED BY`; a file without the index fails the query and Browse keeps the old path.
     */
    fun idsSql(inCategory: Boolean): String =
        "SELECT rowid, tgrp, rank_new, mkid, lid, dup FROM item INDEXED BY item_kgo WHERE kind = ${CatalogLogic.ARG}" +
            (if (inCategory) " AND grp = ${CatalogLogic.ARG}" else "")

    /** Rows of the id read as plain arrays (about 21 bytes per title, no objects). */
    class Rows(capacity: Int) {
        var size = 0
            private set
        var rowid = IntArray(capacity.coerceAtLeast(16)); private set
        var tgrp = IntArray(rowid.size); private set
        var rankNew = IntArray(rowid.size); private set
        var mkid = IntArray(rowid.size); private set
        var lid = IntArray(rowid.size); private set
        var dup = BooleanArray(rowid.size); private set

        fun add(rowid: Int, tgrp: Int, rankNew: Int, mkid: Int, lid: Int, dup: Boolean) {
            if (size == this.rowid.size) grow()
            this.rowid[size] = rowid; this.tgrp[size] = tgrp; this.rankNew[size] = rankNew
            this.mkid[size] = mkid; this.lid[size] = lid; this.dup[size] = dup
            size++
        }

        private fun grow() {
            val n = rowid.size * 2
            rowid = rowid.copyOf(n); tgrp = tgrp.copyOf(n); rankNew = rankNew.copyOf(n)
            mkid = mkid.copyOf(n); lid = lid.copyOf(n); dup = dup.copyOf(n)
        }
    }

    /** F10: [r] without the rows of the language numbers in [lids] (hidden languages of a database with every language). */
    fun withoutLids(r: Rows, lids: Set<Int>): Rows {
        if (lids.isEmpty()) return r
        val out = Rows(r.size)
        for (i in 0 until r.size) if (r.lid[i] !in lids) out.add(r.rowid[i], r.tgrp[i], r.rankNew[i], r.mkid[i], r.lid[i], r.dup[i])
        return out
    }

    /**
     * The row numbers of the list in display order.
     * - [movies]: drop later entries of the same title and language (`dup`), as the old path does for movies only.
     * - One card per title across languages: for a title with versions in several languages the first language of
     *   [prefLids] that has a version, otherwise the language of the version first in playlist order (lowest row number);
     *   every entry in that language stays, the other languages are dropped (`LangMergeLogic.merge`).
     * - [order]: PROVIDER = playlist order; TITLE / TITLE_DESC = lower-case title, ties in playlist order in both
     *   directions (as `sortedBy` / `sortedByDescending`, which are stable); NEW = newest first when at least one shown
     *   title has a date (a row is dated when its newest rank is below [datedBelow]), otherwise reverse playlist order
     *   (`RecentSortLogic.newestFirst`).
     */
    fun select(r: Rows, movies: Boolean, prefLids: IntArray, order: Order, datedBelow: Int, categoryOnly: Boolean = false): IntArray {
        val n = r.size
        // T-243 (option B): a provider category keeps the first entry per title and language inside that category only
        val keep = if (movies && categoryOnly) CategoryTitlesLogic.keepFirstPerLanguage(r.rowid, null, r.mkid, r.lid, n)
            else BooleanArray(n) { !(movies && r.dup[it]) }
        // merge groups: number of the lowest row, its language, more than one language, best preferred language
        var maxMk = 0
        for (i in 0 until n) if (r.mkid[i] > maxMk) maxMk = r.mkid[i]
        val minRow = IntArray(maxMk + 1) { Int.MAX_VALUE }
        val minLid = IntArray(maxMk + 1)
        val anyLid = IntArray(maxMk + 1)
        val multi = BooleanArray(maxMk + 1)
        val pref = IntArray(maxMk + 1) { Int.MAX_VALUE }
        for (i in 0 until n) {
            if (!keep[i]) continue
            val m = r.mkid[i].coerceAtLeast(0)
            val l = r.lid[i]
            if (anyLid[m] == 0) anyLid[m] = l else if (anyLid[m] != l) multi[m] = true
            if (r.rowid[i] < minRow[m]) { minRow[m] = r.rowid[i]; minLid[m] = l }
            val p = prefLids.indexOf(l)
            if (p >= 0 && p < pref[m]) pref[m] = p
        }
        var kept = 0
        for (i in 0 until n) {
            if (!keep[i]) continue
            val m = r.mkid[i].coerceAtLeast(0)
            if (multi[m] && m > 0) {
                val chosen = if (pref[m] != Int.MAX_VALUE) prefLids[pref[m]] else minLid[m]
                if (r.lid[i] != chosen) { keep[i] = false; continue }
            }
            kept++
        }
        val newest = order == Order.NEW && (0 until n).any { keep[it] && r.rankNew[it] < datedBelow }
        val keys = LongArray(kept)
        var k = 0
        for (i in 0 until n) {
            if (!keep[i]) continue
            val row = r.rowid[i]
            val major: Long = when (order) {
                Order.PROVIDER -> 0L
                Order.TITLE -> r.tgrp[i].toLong()
                Order.TITLE_DESC -> Int.MAX_VALUE.toLong() - r.tgrp[i]
                Order.NEW -> if (newest) r.rankNew[i].toLong() else Int.MAX_VALUE.toLong() - row
            }
            keys[k++] = (major shl 32) or row.toLong()
        }
        keys.sort()
        return IntArray(kept) { (keys[it] and 0xFFFFFFFFL).toInt() }
    }

    // ------------------------------------------------------------------ T-108 (E16): card counts per category

    /** One query per kind: category, row number and the selection numbers of every movie or series (covering index). */
    fun countSql(): String =
        "SELECT grp, rowid, tgrp, rank_new, mkid, lid, dup FROM item INDEXED BY item_kgo WHERE kind = ${CatalogLogic.ARG}"

    /**
     * E16: the number of cards each category shows, the same as `select(rows of the category).size` (old path: the
     * category's list after "one entry per title and language" for movies and "one card per title across languages"):
     * [grp] = category of each row of [r]. Rows of hidden languages must already be left out ([withoutLids]). Null when the
     * numbers do not fit the packed sort key (more than 524,287 categories or 4,194,303 rows or merge groups).
     */
    fun cardCounts(r: Rows, grp: IntArray, movies: Boolean, prefLids: IntArray): Map<Int, Int>? {
        val n = r.size
        if (n == 0) return emptyMap()
        val keys = LongArray(n)
        for (i in 0 until n) {
            val g = grp[i].toLong(); val m = r.mkid[i].coerceAtLeast(0).toLong()
            if (g >= (1L shl 19) || m >= (1L shl 22) || i >= (1 shl 22)) return null
            keys[i] = (g shl 44) or (m shl 22) or i.toLong()
        }
        keys.sort()
        // T-243 (option B): per category, the first entry per title and language (same rule as the list, see select)
        val keepRow = if (movies) CategoryTitlesLogic.keepFirstPerLanguage(r.rowid, grp, r.mkid, r.lid, n) else BooleanArray(n) { true }
        val out = HashMap<Int, Int>()
        var a = 0
        while (a < n) {
            val gm = keys[a] ushr 22
            var b = a + 1
            while (b < n && keys[b] ushr 22 == gm) b++
            // one merge group of one category: rows a until b (row order inside: index order = row order of the read)
            var kept = 0; var firstLid = 0; var minRow = Int.MAX_VALUE; var multi = false; var pref = Int.MAX_VALUE
            val mk = ((gm and ((1L shl 22) - 1))).toInt()
            for (k in a until b) {
                val i = (keys[k] and ((1L shl 22) - 1)).toInt()
                if (!keepRow[i]) continue
                val l = r.lid[i]
                if (kept == 0) firstLid = l else if (l != firstLid) multi = true
                kept++
                if (r.rowid[i] < minRow) minRow = r.rowid[i]
                val p = prefLids.indexOf(l)
                if (p in 0 until pref) pref = p
            }
            if (kept > 0) {
                val cards = if (multi && mk > 0) {
                    var chosen = if (pref != Int.MAX_VALUE) prefLids[pref] else 0
                    if (chosen == 0) for (k in a until b) {
                        val i = (keys[k] and ((1L shl 22) - 1)).toInt()
                        if (keepRow[i] && r.rowid[i] == minRow) chosen = r.lid[i]
                    }
                    var c = 0
                    for (k in a until b) {
                        val i = (keys[k] and ((1L shl 22) - 1)).toInt()
                        if (keepRow[i] && r.lid[i] == chosen) c++
                    }
                    c
                } else kept
                val g = (gm ushr 22).toInt()
                out[g] = (out[g] ?: 0) + cards
            }
            a = b
        }
        return out
    }

    // ------------------------------------------------------------------ T-108 (E30): finished orders of a whole kind

    /** Row numbers per stored part (400 KB, well below the 2 MB cursor window of Android). */
    const val ORD_PART = 100_000

    /** `meta` keys: the preferred languages and the hidden languages the stored orders were made for. */
    const val K_ORD_PREF = "ord.pref"
    const val K_ORD_HIDDEN = "ord.hidden"

    /** Row numbers [ids] from [from] until [to] as bytes (4 per number, big-endian). */
    fun encodeIds(ids: IntArray, from: Int, to: Int): ByteArray {
        val b = ByteArray((to - from) * 4)
        var p = 0
        for (i in from until to) {
            val v = ids[i]
            b[p++] = (v ushr 24).toByte(); b[p++] = (v ushr 16).toByte(); b[p++] = (v ushr 8).toByte(); b[p++] = v.toByte()
        }
        return b
    }

    /** The parts of [encodeIds] back into one array. */
    fun decodeIds(parts: List<ByteArray>): IntArray {
        val out = IntArray(parts.sumOf { it.size } / 4)
        var k = 0
        for (b in parts) {
            var p = 0
            while (p + 3 < b.size) {
                out[k++] = ((b[p].toInt() and 0xFF) shl 24) or ((b[p + 1].toInt() and 0xFF) shl 16) or
                    ((b[p + 2].toInt() and 0xFF) shl 8) or (b[p + 3].toInt() and 0xFF)
                p += 4
            }
        }
        return out
    }

    /**
     * A stored order can stand for [select] when it was made for the same preferred languages and the same hidden languages
     * (both decide which language version of a title is shown), and the view has no language filter.
     */
    fun storedUsable(storedPref: String?, storedHidden: String?, pref: List<String>, hidden: Set<String>, langFilter: Boolean): Boolean =
        !langFilter && storedPref != null && storedHidden != null && storedPref == encodePref(pref) && storedHidden == CatalogLogic.encodeSet(hidden)

    fun encodePref(pref: List<String>): String = pref.joinToString("\u0001")

    // ------------------------------------------------------------------ write side (schema 2 columns)

    /**
     * Writer pass for `mkid`, `lid` and `dup`, fed with the movies and series ordered by kind, `merge_key`, row number
     * ([MERGE_PASS_SQL]). Same `merge_key` and kind = same merge group (`Item.mk`); a movie whose language already
     * appeared earlier in its group is a duplicate (`PlaylistLogic.firstPerKey` with `mk + "|" + lang`).
     * Language numbers start at 1 in the order first seen ([langs]).
     */
    class MergePass(rows: Int) {
        val mkid = IntArray(rows + 1)
        val lid = IntArray(rows + 1)
        val dup = BooleanArray(rows + 1)
        val langs = LinkedHashMap<String, Int>()
        private var groups = 0
        private var lastKind = -1
        private var lastKey: String? = null
        private val seen = HashSet<Int>()

        fun add(rowid: Int, kind: Int, mergeKey: String?, lang: String) {
            val l = langs.getOrPut(lang) { langs.size + 1 }
            if (kind != lastKind || mergeKey != lastKey) { groups++; lastKind = kind; lastKey = mergeKey; seen.clear() }
            mkid[rowid] = groups
            lid[rowid] = l
            if (!seen.add(l) && kind == CatalogLogic.kindCode(Kind.MOVIE)) dup[rowid] = true
        }
    }

    /** Movies and series in merge-group order for [MergePass]. */
    const val MERGE_PASS_SQL = "SELECT rowid, kind, merge_key, lang FROM item WHERE kind IN (1, 2) ORDER BY kind, merge_key, rowid"

    /**
     * Title groups: movies and series in title order (the same order as the TITLE rank), with the lower-case title.
     * Equal titles get the same number ([TitlePass]), so a descending title sort can keep ties in playlist order.
     */
    const val TITLE_PASS_SQL = "SELECT rowid, substr(merge_key, 1, instr(merge_key, char(1)) - 1) FROM item" +
        " WHERE kind IN (1, 2) ORDER BY kind, 2, rowid"

    /**
     * T-135: a sorted pass is sorted once into this temporary table (row number `n` in the sort order: rows inserted by an
     * `INSERT … SELECT … ORDER BY` get ascending row numbers in that order), then read in blocks of [PASS_BLOCK] rows by
     * row number. Each block fits one cursor window, so Android never runs the sorted query again for a further window
     * (it did that about ten times per pass: 53 s on the Fire TV Stick 4K for two passes of 240,000 rows).
     */
    const val PASS_TABLE = "temp.rank_pass"

    /** Rows per block of a [PASS_TABLE] read (about 1 MB of a 2 MB cursor window for the widest pass). */
    const val PASS_BLOCK = 10_000

    fun passDrop(): String = "DROP TABLE IF EXISTS $PASS_TABLE"

    fun passCreate(cols: Int): String = "CREATE TABLE $PASS_TABLE(n INTEGER PRIMARY KEY, " + (1..cols).joinToString(", ") { "c$it" } + ")"

    /** Fills [PASS_TABLE] from [select] (a sorted query of [cols] columns), in its order. */
    fun passFill(cols: Int, select: String): String = "INSERT INTO $PASS_TABLE(" + (1..cols).joinToString(", ") { "c$it" } + ") " + select

    /** The next block after row number [after]: the [cols] columns, then `n` (column index [cols]). */
    fun passRead(cols: Int, after: Long): String =
        "SELECT " + (1..cols).joinToString(", ") { "c$it" } + ", n FROM $PASS_TABLE WHERE n > $after ORDER BY n LIMIT $PASS_BLOCK"

    class TitlePass(rows: Int) {
        val tgrp = IntArray(rows + 1)
        private var n = 0
        private var last: String? = null
        private var started = false

        fun add(rowid: Int, title: String?) {
            if (!started || title != last) { n++; last = title; started = true }
            tgrp[rowid] = n
        }
    }

    /** `meta` value of the language numbers (in number order) and back. */
    fun encodeLangs(langs: Map<String, Int>): String = langs.entries.sortedBy { it.value }.joinToString("\u0001") { it.key }

    fun decodeLangs(s: String?): Map<String, Int> =
        if (s.isNullOrEmpty()) emptyMap() else s.split('\u0001').withIndex().associate { (i, l) -> l to i + 1 }

    const val K_LANGS = "lids"

    // ------------------------------------------------------------------ pages and cache

    /** Pages to have in memory for the focus at [focus]: its page, the one before and the next two (read ahead). */
    fun pagesFor(focus: Int, total: Int, page: Int = PAGE, lastFocus: Int = focus): IntRange {
        if (total <= 0) return IntRange.EMPTY
        val last = (total - 1) / page
        val p = (focus.coerceIn(0, total - 1)) / page
        // T-224f: [lastFocus] is the last visible index on touch (the visible range is read, not one focused card)
        val q = maxOf(lastFocus, focus).coerceIn(0, total - 1) / page
        return (p - 1).coerceAtLeast(0)..(q + 2).coerceAtMost(last)
    }

    /**
     * T-224f: the index range the list reads ahead from. TV: the focused card only (`focused..focused`, as before).
     * Touch has no focused card while the finger scrolls, so the range is the visible one ([firstVisible]..[lastVisible]);
     * without a laid-out list (-1) the focused card is used.
     */
    fun readRange(touch: Boolean, focused: Int, firstVisible: Int, lastVisible: Int, total: Int): IntRange {
        if (!touch || total <= 0 || firstVisible < 0 || lastVisible < firstVisible) return focused..focused
        val f = firstVisible.coerceAtMost(total - 1)
        return f..lastVisible.coerceIn(f, total - 1)
    }

    /** T-224f: true when the end of the shown range is within [ahead] titles of the list end (Stalker "load more"). */
    fun nearEnd(lastIndex: Int, size: Int, ahead: Int): Boolean = size > 0 && lastIndex >= size - ahead

    /** Pages to drop when more than [max] are kept: the farthest from the focus page first; wanted pages never. */
    fun evict(kept: Collection<Int>, focus: Int, wanted: IntRange, max: Int = MAX_PAGES, page: Int = PAGE): List<Int> {
        if (kept.size <= max) return emptyList()
        val p = focus.coerceAtLeast(0) / page
        return kept.filter { it !in wanted }.sortedByDescending { kotlin.math.abs(it - p) }.take(kept.size - max)
    }

    // ------------------------------------------------------------------ when the old path is kept

    /** What the Browse view shows and how; the reason when the database cannot give the same list (E5–E7). */
    class Want(
        val sort: Int, val ratingFilter: Boolean, val yearFilter: Boolean, val genre: Boolean, val country: Boolean,
        val lang: Boolean, val source: Boolean, val severalPlaylists: Boolean, val sublist: Boolean, val stalker: Boolean,
        val hideAdult: Boolean, val hideBroken: Boolean, val ignored: Boolean, val privateWhole: Boolean
    )

    fun oldPathReason(w: Want): String? = when {
        orderOf(w.sort) == null -> "sort"
        w.ratingFilter || w.yearFilter || w.genre || w.country -> "filter"
        w.lang -> "language filter"
        w.source || w.severalPlaylists -> "several playlists"
        w.sublist -> "sublist"
        w.stalker -> "portal"
        w.hideAdult -> "parental control"
        w.hideBroken -> "broken titles hidden"
        w.ignored -> "ignored categories"
        w.privateWhole -> "private categories"
        else -> null
    }

    // ------------------------------------------------------------------ T-108e rest: the database mode (E13–E16)

    /**
     * E13: in the database mode the database is the only complete source, so every Browse view of a provider category or a
     * whole kind reads it. Only these cases keep the in-memory window: several playlists or a source filter, a sublist, a
     * portal with categories loaded on demand (the database mode is never used for them, see F7).
     */
    fun dbModeReason(w: Want): String? = when {
        w.source || w.severalPlaylists -> "several playlists"
        w.sublist -> "sublist"
        w.stalker -> "portal"
        else -> null
    }

    /**
     * E14 (E5, E7 solved): filters and sorts the index cannot give are done in one pass over the cards of the list in the
     * database mode ([needsPass]): rating, year, genre, country, parental control, broken titles, ignored and private
     * categories, and the sorts by popularity, rating and year (TMDB data). The pass keeps only row numbers and one sort
     * key per title.
     */
    /**
     * T-108 (F46): a Browse list whose page could not be read (a reload replaced the database meanwhile) is opened again from
     * the database in the database mode, where the window in memory is not the whole list (before: the screen fell back to
     * the window, or to an empty category, for every later sort and filter). [retry] = pages failed so far on this screen;
     * after [MAX_REOPEN] the window is used. The memory mode keeps its old path after the first failure.
     */
    fun openFromDb(retry: Int, dbMode: Boolean): Boolean = retry == 0 || (dbMode && retry <= MAX_REOPEN)

    const val MAX_REOPEN = 3

    fun needsPass(w: Want): Boolean =
        orderOf(w.sort) == null || w.ratingFilter || w.yearFilter || w.genre || w.country ||
            w.hideAdult || w.hideBroken || w.ignored || w.privateWhole

    /**
     * E15: the language filter: [ids] (selected with the language first in [select]'s preferred languages, so a title with a
     * version in that language shows that version) reduced to the rows of language number [lid], order kept.
     */
    fun onlyLang(r: Rows, ids: IntArray, lid: Int): IntArray {
        var max = 0
        for (i in 0 until r.size) if (r.rowid[i] > max) max = r.rowid[i]
        val l = IntArray(max + 1)
        for (i in 0 until r.size) l[r.rowid[i]] = r.lid[i]
        return ids.filter { it in 1..max && l[it] == lid }.toIntArray()
    }

    /**
     * E14: [ids] ordered by [keys] (same index), ties in the given order, as `sortedBy` / `sortedByDescending` on the old
     * path ([desc] = largest first). Stable.
     */
    fun sortByKeys(ids: IntArray, keys: DoubleArray, desc: Boolean): IntArray {
        val idx = (ids.indices).sortedWith { a, b ->
            val c = if (desc) keys[b].compareTo(keys[a]) else keys[a].compareTo(keys[b])
            if (c != 0) c else a.compareTo(b)
        }
        return IntArray(ids.size) { ids[idx[it]] }
    }

    /** Diagnostics line of a database-mode pass (numbers only). */
    fun passLine(read: Int, kept: Int, ms: Long): String = "Browse database pass: $read titles read, $kept kept in $ms ms"

    // ------------------------------------------------------------------ test build check and Diagnostics lines

    /** Position of the first difference between the old list's ids and the database list's ids, -1 when equal. */
    fun firstDifference(old: List<String>, db: List<String>): Int {
        val n = minOf(old.size, db.size)
        for (i in 0 until n) if (old[i] != db[i]) return i
        return if (old.size == db.size) -1 else n
    }

    /** Lists up to this size are compared in full in the test build; longer ones by count and the first [CHECK_HEAD]. */
    const val CHECK_FULL = 50_000
    const val CHECK_HEAD = 2_000

    /** "Speed S2" line of the new path; numbers only. */
    fun speedLine(ms: Long, titles: Int, idsMs: Long, rows: Int, firstPageMs: Long, scope: String): String =
        "Speed S2: database list $ms ms, $titles titles ($scope, ids $idsMs ms for $rows rows, first page $firstPageMs ms)"

    fun checkLine(titles: Int, diff: Int, full: Boolean): String =
        "Browse database check: $titles titles, " + (if (full) "all compared" else "count and first $CHECK_HEAD compared") +
            ", same as list: " + (if (diff < 0) "yes" else "no (position ${diff + 1}), old path used")

    /**
     * T-108 (F54): a filter that lets the first title of every [key] through, and every title without a key, as
     * [TopRatedLogic.collapse] does for one list, but across the pages a category preview reads one after the other.
     */
    fun <T> firstPerKey(key: (T) -> String?): (T) -> Boolean {
        val seen = HashSet<String>()
        return { t -> key(t)?.let { seen.add(it) } ?: true }
    }
}
