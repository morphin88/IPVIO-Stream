package com.ipvio.stream

/**
 * T-108d: pure logic for the live channels of the playlist database (`pl_<key>.db`, ADR 0007). Live channels stay in
 * memory (one `List<Item>` as today); at start they are read from the database in one query. No Android imports, covered
 * by JVM tests (`CatalogLiveLogicTest`). SQL only as SQLite 3.9.2 understands it (R4); number arguments as
 * `CAST(? AS INTEGER)` (C2).
 *
 * Decisions D1–D8 in `docs/tasks/T-108-playlist-database.md`, section "T-108d".
 */
object CatalogLiveLogic {
    /** Meta keys written by the writer (D2, D3). */
    const val K_FIRST = "live.first"
    const val K_LAST = "live.last"
    const val K_EPG = "epg"
    const val K_HIDDEN = "hidden"
    const val CU_PREFIX = "cu."

    /**
     * D4 (R1): heap per live channel on Android 7 (T-108a: 569 B with the cached `mk`), rounded up. Used for the memory
     * check before the live channels are read.
     */
    const val LIVE_BYTES = 600L

    /** D4: the live channels may use at most this share of the heap (256 MB heap: 64 MB, about 111,000 channels). */
    const val HEAP_SHARE = 4

    /** D4: the read stops when less than this is free on the heap (checked every [CHECK_EVERY] rows). */
    const val RESERVE_BYTES = 24L * 1024 * 1024
    const val CHECK_EVERY = 5_000

    /** D3: catch-up details per meta row (characters); a row stays far below Android's 2 MB cursor window. */
    const val CU_CHUNK = 100_000

    /** D1: a rowid range scan is used when the live rows are packed this closely (span at most this many times the count). */
    const val RANGE_FACTOR = 4

    // ------------------------------------------------------------------ writer side

    /** First and last rowid of the live rows, and how many there are (D1). */
    class Range {
        var first = 0L; private set
        var last = 0L; private set
        var n = 0; private set

        fun add(rowid: Long) {
            if (n == 0) first = rowid
            last = rowid
            n++
        }

        fun meta(): List<Pair<String, String>> =
            if (n == 0) emptyList() else listOf(K_FIRST to first.toString(), K_LAST to last.toString())
    }

    /** EPG addresses in their order as one meta value; an address with a separator cannot be stored and is left out. */
    fun encodeEpg(urls: List<String>): String = urls.filter { '\u0001' !in it }.joinToString("\u0001")

    fun decodeEpg(s: String?): List<String> = if (s.isNullOrEmpty()) emptyList() else s.split('\u0001')

    /**
     * Catch-up details (channel id → mode, days, source) as meta rows `cu.0000`, `cu.0001`, … of at most [chunk]
     * characters each; one channel never spans two rows. Entries whose id or source contains a separator are left out
     * (control characters; never seen in a playlist). Sorted by id, so the same map always gives the same rows.
     */
    fun encodeCatchup(m: Map<String, CatchupInfo>, chunk: Int = CU_CHUNK): List<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>()
        val sb = StringBuilder()
        fun flush() {
            if (sb.isEmpty()) return
            out.add(CU_PREFIX + out.size.toString().padStart(4, '0') to sb.toString())
            sb.setLength(0)
        }
        for (id in m.keys.sorted()) {
            val v = m.getValue(id)
            if (bad(id) || bad(v.source)) continue
            val e = id + "\u0002" + v.mode + "\u0002" + v.days + "\u0002" + v.source
            if (sb.isNotEmpty() && sb.length + 1 + e.length > chunk) flush()
            if (sb.isNotEmpty()) sb.append('\u0001')
            sb.append(e)
        }
        flush()
        return out
    }

    private fun bad(s: String) = '\u0001' in s || '\u0002' in s

    /** Reverse of [encodeCatchup] from the row values in key order; broken entries are skipped. */
    fun decodeCatchup(values: List<String>): Map<String, CatchupInfo> {
        val out = HashMap<String, CatchupInfo>()
        for (v in values) {
            if (v.isEmpty()) continue
            for (e in v.split('\u0001')) {
                val p = e.split('\u0002')
                if (p.size != 4 || p[0].isEmpty()) continue
                val mode = p[1].toIntOrNull() ?: continue
                val days = p[2].toIntOrNull() ?: continue
                out[p[0]] = CatchupInfo(mode, days, p[3])
            }
        }
        return out
    }

    /** True for the meta rows of catch-up details (they are read only by the live read, never at open). */
    fun isCatchupKey(k: String): Boolean = k.startsWith(CU_PREFIX)

    // ------------------------------------------------------------------ reader side

    /** What the live read needs from `meta` (read once when the database is opened). */
    class Meta(val first: Long, val last: Long, val epg: List<String>, val hidden: Set<String>) {
        companion object {
            fun parse(rows: Iterable<Pair<String, String>>): Meta {
                var first = 0L; var last = 0L; var epg: String? = null; var hidden: String? = null
                for ((k, v) in rows) when (k) {
                    K_FIRST -> first = v.toLongOrNull() ?: 0L
                    K_LAST -> last = v.toLongOrNull() ?: 0L
                    K_EPG -> epg = v
                    K_HIDDEN -> hidden = v
                }
                return Meta(first, last, decodeEpg(epg), CatalogLogic.decodeSet(hidden))
            }
        }
    }

    /** Catch-up rows in key order (left out of [CatalogLogic.META_SQL], which is read at every open). */
    const val CU_SQL = "SELECT v FROM meta WHERE substr(k, 1, 3) = 'cu.' ORDER BY k"

    /** A statement with its arguments (all passed as text, numbers cast in the SQL, C2). */
    class Query(val sql: String, val args: Array<String>, val range: Boolean)

    /**
     * D1: all live channels in playlist order (rowid order = the order the parser handed them over = the order of the
     * in-memory list). When the writer recorded the range of live rows and they lie close together (Xtream lists: live
     * first), one rowid range scan reads them without a sort (host: 50 ms instead of 73 ms at 30,000 channels). Otherwise
     * (M3U lists that mix live and films, or a file without the range) the `(kind, …)` index is used and the rows are
     * sorted by rowid, so a stick never reads the whole file for a few channels.
     */
    fun liveQuery(cols: String, first: Long, last: Long, n: Int): Query {
        val live = CatalogLogic.kindCode(Kind.LIVE).toString()
        val span = last - first + 1
        return if (n > 0 && first > 0 && last >= first && span <= n.toLong() * RANGE_FACTOR) {
            Query(
                "SELECT $cols FROM item WHERE rowid BETWEEN CAST(? AS INTEGER) AND CAST(? AS INTEGER) AND +kind = CAST(? AS INTEGER)",
                arrayOf(first.toString(), last.toString(), live), true
            )
        } else {
            Query("SELECT $cols FROM item WHERE kind = CAST(? AS INTEGER) ORDER BY rowid", arrayOf(live), false)
        }
    }

    /** D4: estimated heap of [n] live channels in memory. */
    fun liveBytes(n: Int): Long = n * LIVE_BYTES

    /**
     * D4 (R1): may [n] live channels be read into memory? At most a quarter of the heap ([maxHeap]) and at most half of
     * what is free now ([maxHeap] − [usedHeap]), so the read never pushes a weak device into an out-of-memory error.
     */
    fun fits(n: Int, maxHeap: Long, usedHeap: Long): Boolean {
        if (n <= 0) return true
        val need = liveBytes(n)
        return need <= maxHeap / HEAP_SHARE && need <= (maxHeap - usedHeap) / 2
    }

    /** D4: go on reading while this much heap is free. */
    fun enoughHeap(maxHeap: Long, usedHeap: Long): Boolean = maxHeap - usedHeap >= RESERVE_BYTES

    /**
     * D5: position of the first difference between the live channels of the in-memory list ([expected]) and those read
     * from the database ([read]); -1 when they are equal (same order, every field equal, so EPG matching, zapping and
     * channel numbers see the same list).
     */
    fun firstDifference(expected: List<Item>, read: List<Item>): Int {
        val n = minOf(expected.size, read.size)
        for (i in 0 until n) if (expected[i] != read[i]) return i
        return if (expected.size == read.size) -1 else n
    }

    /** One numbers-only line for Settings > Diagnostics > Log (test build). No address, no channel name. */
    fun testLine(
        n: Int, ms: Long, range: Boolean, diff: Int?, epgSame: Boolean?, epgN: Int, cuSame: Boolean?, cuN: Int, maxHeap: Long
    ): String {
        val same = when (diff) { null -> ""; -1 -> ", same as list: yes"; else -> ", same as list: no (first difference at $diff)" }
        fun yn(b: Boolean?) = when (b) { null -> ""; true -> " (same)"; false -> " (differ)" }
        val per = if (n > 0) ms * 1000 / n else 0
        return "Database live test: $n channels in $ms ms ($per ms per 1,000, ${if (range) "range" else "index"})$same, " +
            "EPG addresses $epgN${yn(epgSame)}, catch-up $cuN${yn(cuSame)}, about ${CatalogLogic.mb(liveBytes(n))} MB, " +
            "fits: ${if (fits(n, maxHeap, 0)) "yes" else "no"}"
    }
}
