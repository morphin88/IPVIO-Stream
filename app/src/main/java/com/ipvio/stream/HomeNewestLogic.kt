package com.ipvio.stream

/**
 * T-571: the Home row "Recently added" from the playlist database without reading every card. The result is the one of
 * [RecentSortLogic.homeRowN] on the whole list in display order: with added dates the first titles, without them one title
 * of each provider category in turn ([RecentSortLogic.roundRobin]). Only row numbers are held for the whole list; cards are
 * read for the titles that can be in the row. Pure logic, no Android imports, covered by `HomeNewestLogicTest`.
 */
object HomeNewestLogic {
    /** Most cards read (and held) at once. */
    const val READ = 500

    /** Most cards of one category read in one step (a category whose titles are filtered out one by one). */
    private const val BLOCK_MAX = 250

    /**
     * What a kept row belongs to: the database and [filters] (`ViewFilters`). Null = never keep it: the hub rule reads the
     * metadata of each title and the broken links grow while playing, both without a new version in [filters].
     */
    fun keptFor(db: Any, filters: List<Any?>, hubRule: Boolean, brokenHidden: Boolean): List<Any?>? =
        if (hubRule || brokenHidden) null else listOf(db, filters)

    /**
     * Category number by row number for the rows [ids]; categories with one [name] share a number. -1 = not shown: the
     * category is [hidden] as a whole (its rows are not read) or unknown (its titles have no card).
     */
    fun <C> lanes(ids: IntArray, categories: List<C>, name: (C) -> String, hidden: (String) -> Boolean, rowsOf: (C) -> IntArray): IntArray {
        val out = IntArray((ids.maxOrNull() ?: 0) + 1) { -1 }
        val numbers = HashMap<String, Int>()
        for (c in categories) {
            val t = name(c)
            if (hidden(t)) continue
            val lane = numbers.getOrPut(t) { numbers.size }
            for (row in rowsOf(c)) if (row in out.indices) out[row] = lane
        }
        return out
    }

    /**
     * The first [n] titles of the row. [ids] = row numbers in display order; [lanes] = [lanes], asked for only when needed;
     * [read] = the cards of some rows in that order (null = no card); [keep] = the filters of the row. The first kept title
     * tells whether the list has dates (dated titles come first in the display order).
     */
    fun <T : Any> row(ids: IntArray, n: Int, lanes: () -> IntArray, read: (IntArray) -> List<T?>, keep: (T) -> Boolean, added: (T) -> Long): List<T> {
        if (n <= 0) return emptyList()
        val laneOf by lazy(LazyThreadSafetyMode.NONE, lanes)
        val out = ArrayList<T>(n)
        var from = 0
        var size = minOf(n * 2, READ)
        while (from < ids.size) {
            val to = minOf(from + size, ids.size)
            var part = ids.copyOfRange(from, to)
            // nothing shown so far: leave out the categories that are hidden as a whole
            if (from > 0 && out.isEmpty()) part = part.filter { laneOf[it] >= 0 }.toIntArray()
            if (part.isNotEmpty()) for (x in read(part)) {
                if (x == null || !keep(x)) continue
                if (out.isEmpty() && added(x) <= 0L) return Spread(ids, from, laneOf, n, read, keep).row()
                out.add(x)
                if (out.size >= n) return out
            }
            from = to
            size = minOf(size * 2, READ)
        }
        return out
    }

    /** One category: its places in the display order ([at] from [next] until [end]) and the titles found so far. */
    private class Lane<T>(val at: IntArray, var next: Int, val end: Int) {
        val kept = ArrayList<T>(2)
        /** Place of the first kept title, -1 = none yet. */
        var first = -1
        var block = 2
        val done: Boolean get() = next >= end
    }

    /** [RecentSortLogic.roundRobin] over the rows [ids] from place [from] on, reading as few cards as possible. */
    private class Spread<T : Any>(
        private val ids: IntArray, from: Int, laneOf: IntArray, private val n: Int,
        private val read: (IntArray) -> List<T?>, private val keep: (T) -> Boolean
    ) {
        private val lanes: List<Lane<T>>

        init {
            // places sorted by category, display order inside a category
            val start = IntArray((laneOf.maxOrNull() ?: -1) + 2)
            for (p in from until ids.size) { val l = laneOf[ids[p]]; if (l >= 0) start[l + 1]++ }
            for (l in 1 until start.size) start[l] += start[l - 1]
            val at = IntArray(start.last())
            val fill = start.copyOf()
            for (p in from until ids.size) { val l = laneOf[ids[p]]; if (l >= 0) at[fill[l]++] = p }
            lanes = (0 until start.size - 1).filter { start[it] < start[it + 1] }.map { Lane(at, start[it], start[it + 1]) }
        }

        fun row(): List<T> {
            val shown = firstLanes()
            // how many titles of each category are needed: more where other categories have too few
            var depth = 1
            while (true) {
                while (true) {
                    val short = shown.filter { it.kept.size < depth && !it.done }
                    if (short.isEmpty()) break
                    for (l in short) l.block = maxOf(l.block, depth - l.kept.size)
                    readMore(short)
                }
                val have = shown.sumOf { minOf(it.kept.size, depth) }
                val open = shown.count { !it.done || it.kept.size > depth }
                if (have >= n || open == 0) break
                depth += (n - have + open - 1) / open
            }
            val out = ArrayList<T>(n)
            for (r in 0 until depth) for (l in shown) if (out.size < n) l.kept.getOrNull(r)?.let { out.add(it) }
            return out
        }

        /** The categories of the row (at most [n]) in the order of their first kept title. */
        private fun firstLanes(): List<Lane<T>> {
            while (true) {
                val known = lanes.filter { it.first >= 0 }.sortedBy { it.first }
                val limit = if (known.size >= n) known[n - 1].first else Int.MAX_VALUE
                // a category without a kept title so far can still come before the last one of the row
                val open = lanes.filter { it.first < 0 && !it.done && it.at[it.next] < limit }.sortedBy { it.at[it.next] }
                if (open.isEmpty()) return known.take(n)
                readMore(open.take(n))
            }
        }

        /** Reads the next titles of [from]; a category that gives none is read in larger steps. */
        private fun readMore(from: List<Lane<T>>) {
            val places = ArrayList<Pair<Lane<T>, Int>>()
            for (l in from) {
                val to = minOf(l.next + l.block, l.end)
                for (i in l.next until to) places.add(l to l.at[i])
                l.next = to
            }
            val before = from.map { it.kept.size }
            for (part in places.chunked(READ)) {
                val cards = read(IntArray(part.size) { ids[part[it].second] })
                for ((i, x) in cards.withIndex()) {
                    val (l, place) = part[i]
                    if (x == null || l.kept.size >= n || !keep(x)) continue
                    if (l.first < 0) l.first = place
                    l.kept.add(x)
                }
            }
            for ((i, l) in from.withIndex()) l.block = if (l.kept.size == before[i]) minOf(l.block * 2, BLOCK_MAX) else 2
        }
    }
}
