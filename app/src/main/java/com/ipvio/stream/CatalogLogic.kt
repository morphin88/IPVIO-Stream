package com.ipvio.stream

import java.io.ByteArrayOutputStream

/**
 * T-108b: pure logic of the playlist database (`pl_<key>.db`, ADR 0007, schema in `docs/tasks/T-108-playlist-database.md`,
 * "Proposed final schema"). No Android imports, covered by JVM tests (`CatalogLogicTest`).
 *
 * Rules for every SQL text here: only what SQLite 3.9.2 understands (Android 7, API 24): no row values, no UPSERT, no window
 * functions, no `RETURNING`, no FTS5, no JSON functions (task file, R4). Partial indexes, `instr`, `char` and `substr` exist
 * in 3.9 and are used.
 */
object CatalogLogic {
    /** Raised whenever the schema or the meaning of a column changes; an older file is then rebuilt (it is a cache). */
    const val SCHEMA_VERSION = 4

    /** Titles per write transaction. */
    const val BATCH = 5_000

    /** Distinct address beginnings kept in the prefix table; later ones are stored as full addresses (memory stays small). */
    const val MAX_PREFIXES = 4_096

    /** Shorter beginnings ("http://a/") are not worth a prefix row. */
    const val MIN_PREFIX = 10

    /** The writer stops (and deletes its file) when less free storage than this is left. */
    const val MIN_FREE_BYTES = 256L * 1024 * 1024

    /** Kind codes in the `kind` column. Fixed numbers, independent of the order of [Kind]. */
    fun kindCode(k: Kind): Int = when (k) { Kind.LIVE -> 0; Kind.MOVIE -> 1; Kind.SERIES -> 2 }
    fun kindOf(code: Int): Kind? = when (code) { 0 -> Kind.LIVE; 1 -> Kind.MOVIE; 2 -> Kind.SERIES; else -> null }

    /** Movies and series are paged by the screens (they get rank columns); live channels stay in memory (ADR 0007). */
    fun paged(k: Kind): Boolean = k != Kind.LIVE

    // ------------------------------------------------------------------ schema

    val TABLES: List<String> = listOf(
        "CREATE TABLE meta(k TEXT PRIMARY KEY, v TEXT)",
        "CREATE TABLE prefix(id INTEGER PRIMARY KEY, text TEXT NOT NULL)",
        "CREATE TABLE grp(id INTEGER PRIMARY KEY, kind INTEGER NOT NULL, name TEXT NOT NULL, ord INTEGER NOT NULL)",
        "CREATE TABLE item(rowid INTEGER PRIMARY KEY, id TEXT NOT NULL, kind INTEGER NOT NULL, title TEXT NOT NULL, year INTEGER," +
            " url_pre INTEGER, url_suf TEXT, logo_pre INTEGER, logo_suf TEXT, grp INTEGER NOT NULL, ord INTEGER NOT NULL," +
            " quality TEXT, tvg_id TEXT, lang TEXT NOT NULL, src INTEGER NOT NULL, added INTEGER NOT NULL, tmdb INTEGER," +
            " merge_key TEXT, rank_title INTEGER, rank_new INTEGER, rank_year INTEGER," +
            // T-108e (schema 2): numbers for the Browse list (BrowseDbLogic): title group, merge group, language, duplicate
            " tgrp INTEGER, mkid INTEGER, lid INTEGER, dup INTEGER," +
            // T-108 (schema 3): hash of the title key the person pages, "Because you watched" and the trending row match on
            " lib INTEGER)",
        // T-108 (schema 3, F10): `n` = number of episodes, so the window can be chosen from the database without decoding them
        "CREATE TABLE episodes(series INTEGER PRIMARY KEY, pre INTEGER NOT NULL, data BLOB NOT NULL, n INTEGER NOT NULL)",
        // T-108 (schema 4, E30): finished Browse orders of a whole kind (row numbers in display order, in parts)
        "CREATE TABLE ord(kind INTEGER NOT NULL, o INTEGER NOT NULL, part INTEGER NOT NULL, data BLOB NOT NULL, PRIMARY KEY(kind, o, part))"
    )

    /** Created after all rows are written (faster than keeping them up to date row by row). */
    val INDEXES: List<String> = listOf(
        "CREATE INDEX item_id ON item(id)",   // not unique: the same address can be in several categories
        // T-108e (E3): covering, so the Browse id read of a category or a whole kind never touches the table
        "CREATE INDEX item_kgo ON item(kind, grp, ord, tgrp, rank_new, mkid, lid, dup)",
        "CREATE INDEX item_kl ON item(kind, lang)",
        "CREATE INDEX item_rt ON item(kind, rank_title) WHERE rank_title IS NOT NULL",
        "CREATE INDEX item_rn ON item(kind, rank_new) WHERE rank_new IS NOT NULL",
        "CREATE INDEX item_ry ON item(kind, rank_year) WHERE rank_year IS NOT NULL",
        "CREATE INDEX item_tmdb ON item(tmdb) WHERE tmdb IS NOT NULL",
        "CREATE INDEX item_mk ON item(merge_key) WHERE merge_key IS NOT NULL",
        "CREATE INDEX item_lib ON item(lib) WHERE lib IS NOT NULL"
    )

    val DROP: List<String> = listOf("meta", "prefix", "grp", "item", "episodes", "ord").map { "DROP TABLE IF EXISTS $it" }

    const val INSERT_ITEM = "INSERT INTO item(rowid, id, kind, title, year, url_pre, url_suf, logo_pre, logo_suf, grp, ord, quality," +
        " tvg_id, lang, src, added, tmdb, merge_key, rank_title, rank_new, rank_year, tgrp, mkid, lid, dup, lib)" +
        " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"
    const val INSERT_PREFIX = "INSERT INTO prefix(id, text) VALUES(?,?)"
    const val INSERT_GROUP = "INSERT INTO grp(id, kind, name, ord) VALUES(?,?,?,?)"
    const val INSERT_EPISODES = "INSERT INTO episodes(series, pre, data, n) VALUES(?,?,?,?)"
    const val INSERT_META = "INSERT OR REPLACE INTO meta(k, v) VALUES(?,?)"
    const val INSERT_ORD = "INSERT INTO ord(kind, o, part, data) VALUES(?,?,?,?)"
    const val ORD_SQL = "SELECT data FROM ord WHERE kind = CAST(? AS INTEGER) AND o = CAST(? AS INTEGER) ORDER BY part"   // numbers cast (C2)
    const val UPDATE_RANKS = "UPDATE item SET rank_title = ?, rank_new = ?, rank_year = ?, tgrp = ?, mkid = ?, lid = ?, dup = ? WHERE rowid = ?"

    // ------------------------------------------------------------------ sort orders (rank columns)

    enum class Order { TITLE, NEW, YEAR }

    /**
     * Rows of movies and series in the order of [o]; their position (1, 2, …) is the rank. Ranks are unique over the
     * whole table and kinds stay together, so a page is `WHERE kind = ? AND rank_x > ? ORDER BY rank_x LIMIT n` at any depth.
     * - TITLE: lower-case title (the part of `merge_key` before the separator), ties in playlist order. Same as the
     *   Browse sort "A–Z" (`title.lowercase()`), except that SQLite compares UTF-8 bytes: characters outside the basic
     *   plane (emoji) sort after U+E000–U+FFFF instead of before. Descending pages reverse the ties.
     * - NEW: provider's added date, newest first, ties and titles without a date in playlist order (as
     *   [RecentSortLogic.newestFirst] for lists with dates; for a list without any date the reader pages backwards).
     * - YEAR: playlist year, newest first, titles without a year last, ties in playlist order. The Browse year sort
     *   prefers the TMDB year when it is known; that part is not in the database (T-108e decides).
     */
    fun rankQuery(o: Order): String {
        val by = when (o) {
            Order.TITLE -> "substr(merge_key, 1, instr(merge_key, char(1)) - 1), rowid"
            Order.NEW -> "added DESC, rowid"
            Order.YEAR -> "CASE WHEN year > 0 THEN year ELSE 0 END DESC, rowid"   // unknown (NULL or 0) last, all equal
        }
        return "SELECT rowid FROM item WHERE kind IN (1, 2) ORDER BY kind, $by"
    }

    /**
     * T-108 (F32): the ranks of [Order.NEW] or [Order.YEAR] computed from one number per row instead of a sorted read of the
     * table: movies (kind 1) then series (kind 2), the larger [key] first, ties by row number, the same order as [rankQuery]
     * (NEW: `added DESC, rowid`; YEAR: `CASE WHEN year > 0 THEN year ELSE 0 END DESC, rowid`, give the year key as
     * [yearKey]). [kind] and [key] are indexed by row number (1..[rows]); live channels (kind 0) get no rank.
     */
    fun ranksDesc(kind: ByteArray, key: LongArray, rows: Int): IntArray {
        val r = IntArray(rows + 1)
        var n = 0
        for (k in 1..2) {
            val ids = ArrayList<Int>()
            for (rowid in 1..rows) if (kind[rowid].toInt() == k) ids.add(rowid)
            ids.sortWith { a, b -> val c = key[b].compareTo(key[a]); if (c != 0) c else a.compareTo(b) }
            for (rowid in ids) r[rowid] = ++n
        }
        return r
    }

    /**
     * T-134: Diagnostics line that splits the sort passes of the rank step (numbers only). "first row" = the time until the
     * first row of a sorted read (one whole run of the query), "all" = the whole read; "memory sorts" = the NEW and YEAR
     * orders sorted in the app.
     */
    fun sortPassLine(titleFirst: Long, titleAll: Long, memorySorts: Long, mergeFirst: Long, mergeAll: Long): String =
        "Database sort passes: title first row $titleFirst ms, title all $titleAll ms, memory sorts $memorySorts ms, " +
            "merge first row $mergeFirst ms, merge all $mergeAll ms"

    /** The YEAR sort key of a row: its year when above 0, else 0 (unknown years last, all equal). */
    fun yearKey(year: Int?): Long = if (year != null && year > 0) year.toLong() else 0L

    // ------------------------------------------------------------------ column values

    /** Separator inside `merge_key`; below every printable character, so a shorter title sorts first. */
    const val SEP = '\u0001'

    /** Stored key of one title across languages (T-099): lower-case title and year. */
    fun mergeKey(title: String, year: Int?): String = title.lowercase() + SEP + (year ?: 0)

    /** [Item.mk] of a stored row, so in-memory and stored keys match ("MOVIE|inception|2010"). */
    fun mkOf(kind: Kind, mergeKey: String): String {
        val i = mergeKey.lastIndexOf(SEP)
        if (i < 0) return kind.name + "|" + mergeKey + "|0"
        return kind.name + "|" + mergeKey.substring(0, i) + "|" + mergeKey.substring(i + 1)
    }

    /** Beginning of an address up to and including the last "/" (as [EpisodeTable.prefixOf]); "" when too short. */
    fun prefixOf(url: String): String {
        val i = url.lastIndexOf('/')
        return if (i + 1 >= MIN_PREFIX) url.substring(0, i + 1) else ""
    }

    /** Full address from a prefix (null = none) and the stored end. */
    fun join(prefix: String?, suffix: String?): String = (prefix ?: "") + (suffix ?: "")

    /**
     * Shared beginnings of stream and logo addresses (server, user and password once per playlist instead of once per title).
     * [onNew] is called once per new prefix with its id, so the writer can store it. Id 0 = no prefix.
     */
    class PrefixTable(private val cap: Int = MAX_PREFIXES, private val onNew: (Int, String) -> Unit = { _, _ -> }) {
        private val ids = HashMap<String, Int>()
        private val texts = ArrayList<String>()
        val size: Int get() = texts.size

        /** Id of the beginning of [url], 0 when it has none or the table is full and it is new. */
        fun idOf(url: String): Int = idOfPrefix(prefixOf(url))

        /** T-108 (F30): [idOf] for the beginning [p] of an address (up to and including its last "/") already known. */
        fun idOfPrefix(p: String): Int {
            if (p.length < MIN_PREFIX) return 0
            ids[p]?.let { return it }
            if (texts.size >= cap) return 0
            texts.add(p)
            val id = texts.size
            ids[p] = id
            onNew(id, p)
            return id
        }

        fun text(id: Int): String? = if (id in 1..texts.size) texts[id - 1] else null

        /** The part of [url] after the prefix [id]. */
        fun suffix(url: String, id: Int): String = if (id == 0) url else url.substring(texts[id - 1].length)
    }

    // ------------------------------------------------------------------ counts (meta)

    /** Titles per kind, per kind and language, per category, and how many of them carry an added date. Precomputed for the screens. */
    class Counts {
        private val kinds = IntArray(3)
        private val kindsDated = IntArray(3)
        private val langs = HashMap<String, Int>()
        private val groups = HashMap<Int, IntArray>()
        private val groupLangs = HashMap<Int, HashMap<String, Int>>()

        fun add(kind: Int, lang: String, grp: Int, dated: Boolean) {
            if (kind !in 0..2) return
            kinds[kind]++
            if (dated) kindsDated[kind]++
            val lk = "n.k$kind.$lang"
            langs[lk] = (langs[lk] ?: 0) + 1
            val g = groups.getOrPut(grp) { IntArray(2) }
            g[0]++
            if (dated) g[1]++
            // F10: titles per language of each category, so a category's count follows the language choice
            val gl = groupLangs.getOrPut(grp) { HashMap(2) }
            gl[lang] = (gl[lang] ?: 0) + 1
        }

        fun total(): Int = kinds.sum()

        /** T-108 (E30): titles and titles with a date of a kind code so far. */
        fun kind(code: Int): Int = kinds[code]
        fun dated(code: Int): Int = kindsDated[code]

        /** Meta rows: `n.k<kind>`, `dated.k<kind>`, `n.k<kind>.<lang>`, `n.g<grp>`, `dated.g<grp>`, `l.g<grp>` (per language). */
        fun meta(): List<Pair<String, String>> {
            val out = ArrayList<Pair<String, String>>(6 + langs.size + groups.size * 2)
            for (k in 0..2) { out.add("n.k$k" to kinds[k].toString()); out.add("dated.k$k" to kindsDated[k].toString()) }
            for ((k, v) in langs) out.add(k to v.toString())
            for ((g, v) in groups) { out.add("n.g$g" to v[0].toString()); out.add("dated.g$g" to v[1].toString()) }
            for ((g, m) in groupLangs) out.add("l.g$g" to encodeMap(m))
            return out
        }
    }

    /** F10: `meta` keys: every language written ("1"), and the language sets of series names ([CatalogModeLogic.encodeCross]). */
    const val K_ALL = "all"
    const val K_CROSS = "lang.cross"

    /**
     * T-108 (schema 3): `lib` column: hash of the title key the person pages, "Because you watched" and the trending row match
     * on ([LibMatch.norm] with the kind, as [LibMatch.Index]); null for live channels. A hit is always checked against the
     * real title ([libKeyOf]), so hash collisions never give a wrong title.
     */
    fun libKeyOf(series: Boolean, title: String): String = (if (series) "s|" else "m|") + LibMatch.norm(title)

    fun libHash(series: Boolean, title: String): Long = libKeyOf(series, title).hashCode().toLong()

    /** A map of numbers as one meta value ("DE\u0002120\u0001EN\u000260"); language codes never contain the separators. */
    fun encodeMap(m: Map<String, Number>): String =
        m.entries.sortedBy { it.key }.joinToString("\u0001") { it.key + "\u0002" + it.value }

    fun decodeMap(s: String?): Map<String, Long> {
        if (s.isNullOrEmpty()) return emptyMap()
        val out = LinkedHashMap<String, Long>()
        for (part in s.split('\u0001')) {
            val i = part.indexOf('\u0002')
            if (i <= 0) continue
            part.substring(i + 1).toLongOrNull()?.let { out[part.substring(0, i)] = it }
        }
        return out
    }

    fun encodeSet(s: Set<String>): String = s.sorted().joinToString("\u0001")
    fun decodeSet(s: String?): Set<String> = if (s.isNullOrEmpty()) emptySet() else s.split('\u0001').toSet()

    /** The writer goes on only while this much storage is free. */
    fun enoughSpace(freeBytes: Long): Boolean = freeBytes >= MIN_FREE_BYTES

    /** One numbers-only line for Settings > Diagnostics after a database was written. */
    fun reportLine(titles: Int, episodes: Int, bytes: Long, insertMs: Long, rankMs: Long, indexMs: Long): String =
        "Database test write: $titles titles, $episodes episodes, ${bytes / 1_000_000} MB, insert $insertMs ms, " +
            "ranks $rankMs ms, indexes $indexMs ms"

    // ------------------------------------------------------------------ T-108c: reading (rows, queries, paging)

    /**
     * Columns every title query reads, in this order (see [Row]). Only what a card or a lookup needs (design rule 6): no
     * episodes, no rank columns, no `merge_key`. A page query adds its key column as column [COLS_N].
     */
    const val COLS = "rowid, id, kind, title, year, url_pre, url_suf, logo_pre, logo_suf, grp, quality, tvg_id, lang, src, added, tmdb"
    const val COLS_N = 16

    /** Rows per page; a TV grid shows about 18–30 covers, so one page is two screens (design rule 3). */
    const val PAGE = 60

    /**
     * Most `?` in one statement. SQLite 3.9.2 allows 999 (SQLITE_MAX_VARIABLE_NUMBER); 500 leaves room and keeps one
     * statement text per chunk size small.
     */
    const val MAX_ARGS = 500

    /** One stored title as read from a cursor (plain values, no Android types), turned into an [Item] by [toItem]. */
    class Row(
        val rowid: Long, val id: String, val kind: Int, val title: String, val year: Int?,
        val urlPre: Int, val urlSuf: String?, val logoPre: Int, val logoSuf: String?, val grp: Int,
        val quality: String?, val tvgId: String?, val lang: String, val src: Int, val added: Long, val tmdb: Int
    )

    /**
     * The [Item] of a stored row, equal to the one the parser built (same id, so favorites, history and resume positions
     * match). [prefix] gives the text of a prefix id, [group] the name of a category id. Null when the row cannot be
     * rebuilt (unknown kind, prefix or category: a damaged file), so the caller skips it instead of showing a broken title.
     */
    fun toItem(r: Row, prefix: (Int) -> String?, group: (Int) -> String?, episodes: List<Episode> = emptyList()): Item? {
        val kind = kindOf(r.kind) ?: return null
        val g = group(r.grp) ?: return null
        val up = if (r.urlPre == 0) null else (prefix(r.urlPre) ?: return null)
        val lp = if (r.logoPre == 0) null else (prefix(r.logoPre) ?: return null)
        // the writer stores the end of a logo whenever the title has one ("" when the logo is exactly a prefix)
        val logo = if (r.logoSuf == null) null else join(lp, r.logoSuf)
        return Item(
            id = r.id, kind = kind, title = r.title, year = r.year, url = join(up, r.urlSuf), logo = logo, group = g,
            episodes = episodes, quality = r.quality, tvgId = r.tvgId, lang = r.lang, src = r.src, added = r.added, tmdb = r.tmdb
        )
    }

    /**
     * The stored form of [i] (writer side of [toItem]): address and logo split into prefix id and end. An empty address
     * stores no end; a logo stores its end whenever it exists ("" when the logo is exactly a prefix).
     */
    fun rowFor(i: Item, rowid: Long, grp: Int, prefixes: PrefixTable): Row {
        var up = 0; var us: String? = null
        if (i.url.isNotEmpty()) { up = prefixes.idOf(i.url); us = prefixes.suffix(i.url, up) }
        var lp = 0; var ls: String? = null
        i.logo?.let { logo -> lp = prefixes.idOf(logo); ls = prefixes.suffix(logo, lp) }
        return Row(rowid, i.id, kindCode(i.kind), i.title, i.year, up, us, lp, ls, grp, i.quality, i.tvgId, i.lang, i.src, i.added, i.tmdb)
    }

    /** Sort orders of a page. PROVIDER = the playlist's order; the others use the rank columns ([Order]). */
    enum class Sort { PROVIDER, TITLE, NEW, YEAR }

    /**
     * Key column of a page. In a category the provider order is `ord` (1, 2, … per category); over a whole kind it is the
     * playlist position (`rowid`).
     */
    fun keyColumn(s: Sort, inCategory: Boolean): String = when (s) {
        Sort.PROVIDER -> if (inCategory) "ord" else "rowid"
        Sort.TITLE -> "rank_title"
        Sort.NEW -> "rank_new"
        Sort.YEAR -> "rank_year"
    }

    /**
     * B7 (c): a list without any added date is shown in reverse playlist order by today's "newest" sort, so the reader
     * pages `rank_new` backwards when no title of the scope ([dated] = `dated.k<kind>` or `dated.g<category>`) has a date.
     */
    fun effectiveReverse(s: Sort, reverse: Boolean, dated: Int): Boolean = if (s == Sort.NEW && dated == 0) !reverse else reverse

    /**
     * Keyset page (design rule 2, no `OFFSET`): the next [limit] titles after the key `?` (before it when [reverse]).
     * Arguments in this order: kind, category (only when [inCategory]), key. Fetch `PAGE + 1` rows to know whether more
     * follow ([Page.of]). SQLite 3.9.2 rules (R4): no row values; every key is one unique column, so one comparison is
     * enough.
     * - Category in provider order: index `(kind, grp, ord)`.
     * - Category in a rank order: the unary `+` keeps SQLite off the `(kind, rank_*)` index (that would walk the whole
     *   kind to find one category's rows) and makes it use `(kind, grp, ord)` and sort the category (B12).
     * - Whole kind in a rank order: index `(kind, rank_*)`; the `IS NOT NULL` term matches the partial index on every
     *   SQLite version (3.9.2 does not know every implied term).
     * - Whole kind in provider order: `+kind` keeps SQLite on the `rowid` order (instead of sorting a whole kind).
     */
    fun pageSql(s: Sort, inCategory: Boolean, reverse: Boolean, limit: Int = PAGE + 1): String {
        val key = keyColumn(s, inCategory)
        val cmp = if (reverse) "<" else ">"
        val dir = if (reverse) " DESC" else ""
        val where = when {
            inCategory && s == Sort.PROVIDER -> "kind = $ARG AND grp = $ARG AND $key $cmp $ARG"
            inCategory -> "kind = $ARG AND grp = $ARG AND +$key $cmp $ARG"
            s == Sort.PROVIDER -> "+kind = $ARG AND rowid $cmp $ARG"
            else -> "kind = $ARG AND $key IS NOT NULL AND $key $cmp $ARG"
        }
        val order = if (inCategory && s != Sort.PROVIDER) "+$key$dir" else "$key$dir"
        return "SELECT $COLS, $key FROM item WHERE $where ORDER BY $order LIMIT $limit"
    }

    /**
     * A number argument. Android's `rawQuery` binds every argument as text. A plain column compares a text argument as a
     * number (column affinity), but `+column` has no affinity and an integer never equals or exceeds a text, so such a
     * page came back empty (found on the host before any device run). The cast makes every key comparison numeric and
     * still lets SQLite use the index.
     */
    const val ARG = "CAST(? AS INTEGER)"

    /** Key before the first page: every key is at least 1. */
    fun startKey(reverse: Boolean): Long = if (reverse) Long.MAX_VALUE else 0L

    /**
     * One page: [rows] in display order, [keys] their key values (the last one is the cursor of the next page), [more] =
     * further rows follow.
     */
    class Page<T>(val rows: List<T>, val keys: LongArray, val more: Boolean) {
        val last: Long? get() = if (keys.isEmpty()) null else keys[keys.size - 1]

        companion object {
            /** From `limit + 1` fetched rows: the extra row only says that more follow. */
            fun <T> of(fetched: List<T>, keyOf: (T) -> Long, limit: Int = PAGE): Page<T> {
                val more = fetched.size > limit
                val rows = if (more) fetched.subList(0, limit) else fetched
                return Page(rows, LongArray(rows.size) { keyOf(rows[it]) }, more)
            }
        }
    }

    /**
     * Position maths without counting rows. Keys are dense where they can be:
     * - `ord` is 1 … n inside a category (the writer counts per category);
     * - ranks are 1 … n over movies and series together, movies first, so a kind's ranks are `base … base + n - 1`
     *   ([rankBase]).
     * For these scopes the title at display position [index] (0 = first shown) is reached with one keyset query and its
     * position is known from its key (restoring the remembered title, B-001/B-002). Returns null where keys have gaps
     * (whole kind in provider order: `rowid` also counts the other kinds; a category in a rank order).
     */
    fun keyBefore(s: Sort, inCategory: Boolean, reverse: Boolean, index: Int, total: Int, base: Long): Long? {
        if (index < 0 || index > total) return null
        val dense = (inCategory && s == Sort.PROVIDER) || (!inCategory && s != Sort.PROVIDER)
        if (!dense) return null
        val first = if (inCategory) 1L else base   // smallest key of the scope
        return if (!reverse) first + index - 1 else first + total - index
    }

    /** Display position of the title with [key] in a dense scope (see [keyBefore]); null when keys have gaps. */
    fun indexOfKey(s: Sort, inCategory: Boolean, reverse: Boolean, key: Long, total: Int, base: Long): Int? {
        val dense = (inCategory && s == Sort.PROVIDER) || (!inCategory && s != Sort.PROVIDER)
        if (!dense) return null
        val first = if (inCategory) 1L else base
        val i = if (!reverse) key - first else first + total - 1 - key
        return if (i in 0 until total) i.toInt() else null
    }

    /** Smallest rank of [kind]: movies are ranked first, series after all movies (see [rankQuery]). */
    fun rankBase(kind: Kind, movies: Int): Long = if (kind == Kind.SERIES) movies + 1L else 1L

    /** Page number of display position [index]. */
    fun pageOf(index: Int, size: Int = PAGE): Int = if (index <= 0) 0 else index / size

    /**
     * Pages to hold in memory around the focused page (design rule 3: the visible page and [radius] neighbours on each
     * side), within `0 … last page`. Everything else may be dropped from the page cache.
     */
    fun window(page: Int, total: Int, size: Int = PAGE, radius: Int = 1): IntRange {
        if (total <= 0) return IntRange.EMPTY
        val last = (total - 1) / size
        val p = page.coerceIn(0, last)
        return maxOf(0, p - radius)..minOf(last, p + radius)
    }

    /** Statement text for [n] ids: `WHERE id IN (?, …)`, first row per id in playlist order. */
    fun byIdsSql(n: Int): String = "SELECT $COLS FROM item WHERE id IN (${marks(n)}) ORDER BY rowid"

    /** T-108 (R1): row number, id and language of the rows of [n] ids, in playlist order. */
    fun refRowsSql(n: Int): String = "SELECT rowid, id, lang FROM item WHERE id IN (${marks(n)}) ORDER BY rowid"

    /**
     * T-108 (R1): the row to use for each id: the first in playlist order whose language is not in [hidden] (a database with every
     * language holds a series id once per language partition, F14). Rows as (rowid, id, lang) in playlist order.
     */
    fun firstShownRows(rows: List<Triple<Long, String, String>>, hidden: Set<String>): Map<String, Long> {
        val out = LinkedHashMap<String, Long>()
        for ((rowid, id, lang) in rows) if (lang !in hidden && id !in out) out[id] = rowid
        return out
    }

    /** Statement text for [n] row numbers (search hits, pages kept by row number). */
    fun byRowidsSql(n: Int): String = "SELECT $COLS FROM item WHERE rowid IN (${marks(n)})"

    /** All language versions of one title (T-099): same `merge_key` and kind, playlist order. Partial index `item_mk`. */
    /** T-108e: the episode blocks of the series among [n] row numbers (Browse cards show seasons and episodes). */
    fun episodesInSql(n: Int): String = "SELECT series, pre, data FROM episodes WHERE series IN (${marks(n)})"

    const val VERSIONS_SQL = "SELECT $COLS FROM item WHERE merge_key IS NOT NULL AND merge_key = ? AND kind = ? ORDER BY rowid"

    /**
     * T-369 (issue #436): the entries of one kind with the same TMDB id, playlist order. Finds language versions that carry
     * a different title ("Movie X" and "Film X"). Partial index `item_tmdb`; the `IS NOT NULL` term lets the planner use it.
     */
    const val TMDB_VERSIONS_SQL = "SELECT $COLS FROM item WHERE tmdb IS NOT NULL AND tmdb = ? AND kind = ? ORDER BY rowid"

    /** T-108 (R6): the years of a kind or a category ([inCategory]) in the shown languages ([hidden] placeholders, as text). */
    fun yearsSql(inCategory: Boolean, hidden: Int): String =
        "SELECT DISTINCT year FROM item WHERE kind = $ARG" + (if (inCategory) " AND grp = $ARG" else "") + " AND year > 0" +
            (if (hidden > 0) " AND lang NOT IN (" + marks(hidden) + ")" else "")

    /** T-108 (schema 3): titles of one title key ([libHash]) and kind in playlist order (index `item_lib`). */
    const val BY_LIB_SQL = "SELECT $COLS FROM item WHERE lib = $ARG AND kind = $ARG ORDER BY rowid"

    /** T-108 (E19): every entry of these `merge_key`s ([n] placeholders) of one kind, with the row number for the order. */
    fun byMergeKeysSql(n: Int): String {
        require(n in 1..MAX_ARGS) { "keys" }
        return "SELECT $COLS FROM item WHERE merge_key IS NOT NULL AND merge_key IN (" + List(n) { "?" }.joinToString(",") +
            ") AND kind = $ARG"
    }

    /** T-276d: every entry of one kind with one of these TMDB ids ([n] placeholders). Partial index `item_tmdb`, as [TMDB_VERSIONS_SQL]. */
    fun byTmdbSql(n: Int): String {
        require(n in 1..MAX_ARGS) { "ids" }
        return "SELECT $COLS FROM item WHERE tmdb IS NOT NULL AND tmdb IN (" + List(n) { "?" }.joinToString(",") + ") AND kind = $ARG"
    }

    /** Episode block of a series by its row. */
    const val EPISODES_SQL = "SELECT pre, data FROM episodes WHERE series = ?"

    /** Episode block of a series by the title's id (detail page). */
    const val EPISODES_BY_ID_SQL = "SELECT e.pre, e.data FROM item i JOIN episodes e ON e.series = i.rowid WHERE i.id = ? AND i.kind = 2" +
        " ORDER BY i.rowid LIMIT 1"

    /** All `meta` rows except the catch-up rows `cu.*` (T-108d: they can be large and are read only by the live read). */
    const val META_SQL = "SELECT k, v FROM meta WHERE substr(k, 1, 3) <> 'cu.'"
    const val PREFIX_SQL = "SELECT id, text FROM prefix"
    const val GROUPS_SQL = "SELECT id, kind, name, ord FROM grp ORDER BY ord"
    const val COUNT_SQL = "SELECT count(*) FROM item"

    private fun marks(n: Int): String {
        require(n in 1..MAX_ARGS) { "ids" }
        val sb = StringBuilder(n * 2)
        for (i in 0 until n) { if (i > 0) sb.append(','); sb.append('?') }
        return sb.toString()
    }

    /** Ids in chunks of at most [MAX_ARGS]; duplicates removed, first occurrence kept. */
    fun <T> chunks(ids: Collection<T>, max: Int = MAX_ARGS): List<List<T>> = LinkedHashSet(ids).toList().chunked(max)

    /**
     * Results of an id lookup in the order the ids were asked for (favorites, history, My list keep their own order);
     * an id with several rows (the same address in several categories) gives its first row in playlist order, as
     * `firstOrNull { it.id == id }` does on the list today. Missing ids are left out.
     */
    fun <T> inRequestOrder(ids: List<String>, rows: List<T>, idOf: (T) -> String): List<T> {
        val first = HashMap<String, T>(rows.size * 2)
        for (r in rows) { val k = idOf(r); if (!first.containsKey(k)) first[k] = r }
        val out = ArrayList<T>(ids.size)
        val seen = HashSet<String>()
        for (id in ids) if (seen.add(id)) first[id]?.let { out.add(it) }
        return out
    }

    /** Rows by row number in the order asked for ([rowids], e.g. search hits). */
    fun <T> inRowidOrder(rowids: LongArray, rows: List<T>, rowidOf: (T) -> Long): List<T> {
        val m = HashMap<Long, T>(rows.size * 2)
        for (r in rows) m[rowidOf(r)] = r
        val out = ArrayList<T>(rowids.size)
        for (r in rowids) m[r]?.let { out.add(it) }
        return out
    }

    /** One entry per language, the first of each in playlist order, as [LangMergeLogic.versions] keeps them. */
    fun <T> firstPerLang(rows: List<T>, lang: (T) -> String): List<T> {
        val seen = HashSet<String>()
        return rows.filter { seen.add(lang(it)) }
    }

    /** The parts of an [Item.mk] (`KIND|title|year`) for the language-version query: `merge_key` and kind code. */
    fun mergeKeyOfMk(mk: String): Pair<String, Int>? {
        val a = mk.indexOf('|')
        val b = mk.lastIndexOf('|')
        if (a <= 0 || b <= a) return null
        val kind = Kind.values().firstOrNull { it.name == mk.substring(0, a) } ?: return null
        if (!paged(kind)) return null
        return (mk.substring(a + 1, b) + SEP + mk.substring(b + 1)) to kindCode(kind)
    }

    /** Episodes of a series as the app keeps them in memory ([EpisodeTable], compact) from a stored block. */
    fun episodeTable(pre: Int, data: ByteArray, prefix: (Int) -> String?): List<Episode> =
        EpisodeTable.of(decodeEpisodes(pre, data, prefix))

    // ------------------------------------------------------------------ T-108c: counts from meta

    /**
     * The numbers the writer stored in `meta` (B11), read once when the database is opened, so screens never count rows
     * (design rule 4). Counts per category are arrays indexed by category id (small even with 20,000 categories).
     */
    class MetaCounts(
        val schema: Int, val complete: Boolean, val titles: Int, val episodes: Int, val groups: Int, val keysStamp: Long,
        private val kinds: IntArray, private val kindsDated: IntArray,
        private val groupN: IntArray, private val groupDated: IntArray,
        private val langs: Map<Int, Map<String, Int>>,
        private val groupLangs: Map<Int, Map<String, Long>> = emptyMap(),
        /** F10: every language was written (`all`); [cross] = series names in several languages ([CatalogModeLogic.decodeCross]). */
        val all: Boolean = false,
        val cross: List<Set<String>>? = null,
        /** F10: language counts and bytes of the whole list (`lang.counts`, `lang.bytes`), as the parse gave them. */
        val langCounts: Map<String, Int> = emptyMap(),
        val langBytes: Map<String, Long> = emptyMap()
    ) {
        fun count(k: Kind): Int = kinds[kindCode(k)]

        /**
         * F10: titles of category [grp] in the languages not in [hidden] (a database with every language holds the hidden
         * ones too). Without per-language numbers (older file) or without hidden languages: [count].
         */
        fun count(grp: Int, hidden: Set<String>): Int {
            val all = count(grp)
            if (hidden.isEmpty()) return all
            val m = groupLangs[grp] ?: return all
            var n = all.toLong()
            for ((l, c) in m) if (l in hidden) n -= c
            return n.toInt().coerceAtLeast(0)
        }

        /** T-108 (R6): titles per language of category [grp] (empty in an older file). */
        fun groupLangs(grp: Int): Map<String, Long> = groupLangs[grp] ?: emptyMap()

        /** F10: titles of [k] in the languages not in [hidden]. */
        fun count(k: Kind, hidden: Set<String>): Int {
            if (hidden.isEmpty()) return count(k)
            var n = count(k)
            for ((l, c) in langs(k)) if (l in hidden) n -= c
            return n.coerceAtLeast(0)
        }
        fun dated(k: Kind): Int = kindsDated[kindCode(k)]
        fun count(grp: Int): Int = if (grp in groupN.indices) groupN[grp] else 0
        fun dated(grp: Int): Int = if (grp in groupDated.indices) groupDated[grp] else 0
        fun langs(k: Kind): Map<String, Int> = langs[kindCode(k)] ?: emptyMap()

        companion object {
            /** From the `meta` rows; unknown keys are ignored, numbers that do not parse count as 0. */
            fun parse(rows: Iterable<Pair<String, String>>): MetaCounts {
                var schema = 0; var complete = false; var titles = 0; var episodes = 0; var groups = 0; var stamp = 0L
                val kinds = IntArray(3); val dated = IntArray(3)
                val gn = HashMap<Int, Int>(); val gd = HashMap<Int, Int>()
                val langs = HashMap<Int, HashMap<String, Int>>()
                val gl = HashMap<Int, Map<String, Long>>()
                var all = false; var cross: List<Set<String>>? = null
                var lc: Map<String, Int> = emptyMap(); var lb: Map<String, Long> = emptyMap()
                for ((k, v) in rows) {
                    val n = v.toIntOrNull() ?: 0
                    when {
                        k == "schema" -> schema = n
                        k == "complete" -> complete = v == "1"
                        k == "titles" -> titles = n
                        k == "episodes" -> episodes = n
                        k == "groups" -> groups = n
                        k == "keys" -> stamp = v.toLongOrNull() ?: 0L
                        k.startsWith("n.k") -> {
                            val rest = k.substring(3)
                            val dot = rest.indexOf('.')
                            val kc = (if (dot < 0) rest else rest.substring(0, dot)).toIntOrNull()
                            if (kc != null && kc in 0..2) {
                                if (dot < 0) kinds[kc] = n else langs.getOrPut(kc) { HashMap() }[rest.substring(dot + 1)] = n
                            }
                        }
                        k.startsWith("dated.k") -> k.substring(7).toIntOrNull()?.let { if (it in 0..2) dated[it] = n }
                        k.startsWith("n.g") -> k.substring(3).toIntOrNull()?.let { gn[it] = n }
                        k.startsWith("dated.g") -> k.substring(7).toIntOrNull()?.let { gd[it] = n }
                        k.startsWith("l.g") -> k.substring(3).toIntOrNull()?.let { gl[it] = decodeMap(v) }
                        k == K_ALL -> all = v == "1"
                        k == K_CROSS -> cross = CatalogModeLogic.decodeCross(v)
                        k == "lang.counts" -> lc = decodeMap(v).mapValues { it.value.toInt() }
                        k == "lang.bytes" -> lb = decodeMap(v)
                    }
                }
                val size = (maxOf(gn.keys.maxOrNull() ?: 0, gd.keys.maxOrNull() ?: 0, groups)) + 1
                val gnA = IntArray(size); for ((g, n) in gn) if (g in 0 until size) gnA[g] = n
                val gdA = IntArray(size); for ((g, n) in gd) if (g in 0 until size) gdA[g] = n
                return MetaCounts(schema, complete, titles, episodes, groups, stamp, kinds, dated, gnA, gdA, langs, gl, all, cross, lc, lb)
            }
        }
    }

    /**
     * One numbers-only line for Settings > Diagnostics > Log about the stored database: file sizes, rows counted in the
     * file ([rows]) and what the writer recorded. No address, no title, no category name.
     */
    fun sizeLine(dbBytes: Long, keysBytes: Long, rows: Int, m: MetaCounts): String {
        val check = if (rows == m.titles) "" else ", expected ${m.titles}"
        return "Database: ${mb(dbBytes)} MB, search keys ${mb(keysBytes)} MB, $rows rows$check (live ${m.count(Kind.LIVE)}, " +
            "movies ${m.count(Kind.MOVIE)}, series ${m.count(Kind.SERIES)}), ${m.episodes} episodes, ${m.groups} categories"
    }

    /** Megabytes with one decimal ("0.4", "143.0"), so small test lists do not show as 0. */
    fun mb(bytes: Long): String {
        val tenths = (bytes + 50_000) / 100_000
        return "${tenths / 10}.${tenths % 10}"
    }

    // ------------------------------------------------------------------ episodes as one block per series

    private const val BLOCK_VERSION = 1
    private val QUALITIES = arrayOf(null, "HD", "FHD", "4K")
    private const val F_TITLE = 1
    private const val F_VARIANTS = 2
    private const val F_OWN_PRE = 4

    /** Encoded episodes of one series: [pre] is the prefix id most episodes share (stored in its own column). */
    class Block(val pre: Int, val data: ByteArray, val count: Int)

    /**
     * Episodes of a series as one compact block (as [EpisodeTable] does in memory): numbers as variable-length integers,
     * addresses as prefix id plus end, labels and languages once per block. Everything of an [Episode] is kept: season,
     * number, title, address, quality and all sources ([Variant]). [prefixes] gives the ids of address beginnings.
     */
    fun encodeEpisodes(eps: List<Episode>, prefixes: PrefixTable): Block {
        if (eps is EpisodeTable) return encodeTable(eps, prefixes)
        val n = eps.size
        val strings = LinkedHashMap<String, Int>()
        fun str(s: String): Int = strings.getOrPut(s) { strings.size }
        // most common prefix of the episode addresses = the block's own prefix
        val ids = IntArray(n)
        val freq = HashMap<Int, Int>()
        for (i in 0 until n) { ids[i] = prefixes.idOf(eps[i].url); freq[ids[i]] = (freq[ids[i]] ?: 0) + 1 }
        val pre = freq.maxByOrNull { it.value }?.key ?: 0
        val body = Bytes()
        body.varint(n)
        for (i in 0 until n) {
            val e = eps[i]
            val customTitle = e.title != EpTitles.of(e.num)
            var f = 0
            if (customTitle) f = f or F_TITLE
            if (e.variants.isNotEmpty()) f = f or F_VARIANTS
            if (ids[i] != pre) f = f or F_OWN_PRE
            body.varint(e.season); body.varint(e.num); body.varint(f)
            if (ids[i] != pre) body.varint(ids[i])
            body.text(prefixes.suffix(e.url, ids[i]))
            body.varint(qualityCode(e.quality, ::str))
            if (customTitle) body.varint(str(e.title))
            if (e.variants.isNotEmpty()) {
                body.varint(e.variants.size)
                for (v in e.variants) {
                    val vid = prefixes.idOf(v.url)
                    body.varint(vid)
                    body.text(prefixes.suffix(v.url, vid))
                    body.varint(str(v.label))
                    body.varint(qualityCode(v.quality, ::str))
                    body.varint(if (v.lang == null) 0 else str(v.lang) + 1)
                }
            }
        }
        val out = Bytes()
        out.varint(BLOCK_VERSION)
        out.varint(strings.size)
        for (s in strings.keys) out.text(s)
        out.raw(body)
        return Block(pre, out.toByteArray(), n)
    }

    /**
     * T-108 (F30): [encodeEpisodes] for the compact [EpisodeTable] (every series the parser builds): the same bytes, but the
     * addresses are taken as beginning and end as stored instead of being built and split again for every episode (the
     * writer's largest cost: about 0.6 s per 1.5 million episodes on a PC, many times that on a stick). Its titles are always
     * the default ones ([EpTitles.of]).
     */
    private fun encodeTable(t: EpisodeTable, prefixes: PrefixTable): Block {
        val n = t.size
        val strings = LinkedHashMap<String, Int>()
        fun str(s: String): Int = strings.getOrPut(s) { strings.size }
        val ids = IntArray(n)
        val freq = HashMap<Int, Int>()
        var lastPre: String? = null
        var lastId = 0
        for (i in 0 until n) {
            val p = t.prefixAt(i)
            val id = if (p === lastPre) lastId else prefixes.idOfPrefix(p).also { lastPre = p; lastId = it }
            ids[i] = id
            freq[id] = (freq[id] ?: 0) + 1
        }
        val pre = freq.maxByOrNull { it.value }?.key ?: 0
        val body = Bytes()
        body.varint(n)
        for (i in 0 until n) {
            val vs = t.variantsAt(i)
            var f = 0
            if (vs.isNotEmpty()) f = f or F_VARIANTS
            if (ids[i] != pre) f = f or F_OWN_PRE
            body.varint(t.seasonAt(i)); body.varint(t.numAt(i)); body.varint(f)
            if (ids[i] != pre) body.varint(ids[i])
            body.text(if (ids[i] == 0) t.prefixAt(i) + t.suffixAt(i) else t.suffixAt(i))
            body.varint(qualityCode(t.qualityAt(i), ::str))
            if (vs.isNotEmpty()) {
                body.varint(vs.size)
                for (v in vs) {
                    val vid = prefixes.idOf(v.url)
                    body.varint(vid)
                    body.text(prefixes.suffix(v.url, vid))
                    body.varint(str(v.label))
                    body.varint(qualityCode(v.quality, ::str))
                    body.varint(if (v.lang == null) 0 else str(v.lang) + 1)
                }
            }
        }
        val out = Bytes()
        out.varint(BLOCK_VERSION)
        out.varint(strings.size)
        for (s in strings.keys) out.text(s)
        out.raw(body)
        return Block(pre, out.toByteArray(), n)
    }

    /** Episodes back from a block; [prefix] gives the text of a prefix id (null = unknown). Throws on a damaged block. */
    fun decodeEpisodes(pre: Int, data: ByteArray, prefix: (Int) -> String?): List<Episode> {
        val r = Reader(data)
        require(r.varint() == BLOCK_VERSION) { "episode block version" }
        val strings = Array(r.varint()) { r.text() }
        val n = r.varint()
        val out = ArrayList<Episode>(n)
        for (i in 0 until n) {
            val season = r.varint(); val num = r.varint(); val f = r.varint()
            val pid = if (f and F_OWN_PRE != 0) r.varint() else pre
            val url = join(if (pid == 0) null else prefix(pid), r.text())
            val q = qualityOf(r.varint(), strings)
            val title = if (f and F_TITLE != 0) strings[r.varint()] else EpTitles.of(num)
            var vars = emptyList<Variant>()
            if (f and F_VARIANTS != 0) {
                val m = r.varint()
                vars = List(m) {
                    val vid = r.varint()
                    val vu = join(if (vid == 0) null else prefix(vid), r.text())
                    val label = strings[r.varint()]
                    val vq = qualityOf(r.varint(), strings)
                    val l = r.varint()
                    Variant(vu, label, vq, if (l == 0) null else strings[l - 1])
                }
            }
            out.add(Episode(season, num, title, url, vars, q))
        }
        return out
    }

    /** 0–3 = no quality, HD, FHD, 4K; 4 + i = string i of the block (any other text a provider uses). */
    private fun qualityCode(q: String?, str: (String) -> Int): Int {
        val i = QUALITIES.indexOf(q)
        return if (i >= 0) i else 4 + str(q!!)
    }

    private fun qualityOf(code: Int, strings: Array<String>): String? = if (code < 4) QUALITIES[code] else strings[code - 4]

    /** Growable byte buffer with variable-length integers (7 bits per byte) and length-prefixed UTF-8 texts. */
    private class Bytes : ByteArrayOutputStream(64) {
        fun varint(v: Int) {
            require(v >= 0) { "negative" }
            var x = v
            while (x >= 0x80) { write((x and 0x7F) or 0x80); x = x ushr 7 }
            write(x)
        }
        fun text(s: String) { val b = s.toByteArray(Charsets.UTF_8); varint(b.size); write(b, 0, b.size) }
        fun raw(o: Bytes) { write(o.buf, 0, o.count) }
    }

    private class Reader(private val b: ByteArray) {
        private var p = 0
        fun varint(): Int {
            var shift = 0
            var v = 0
            while (true) {
                val x = b[p++].toInt() and 0xFF
                v = v or ((x and 0x7F) shl shift)
                if (x < 0x80) return v
                shift += 7
                require(shift <= 28) { "varint" }
            }
        }
        fun text(): String { val n = varint(); val s = String(b, p, n, Charsets.UTF_8); p += n; return s }
    }
}
