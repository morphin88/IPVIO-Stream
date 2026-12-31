package com.ipvio.stream

/**
 * "Neu hinzugefügt" (#22): newest first by the provider's added date. Without any date (older caches, M3U lists)
 * the list keeps the old order (last entry of the playlist first), so nothing changes for those playlists.
 * Pure logic, no Android, testable.
 */
object RecentSortLogic {
    fun <T> newestFirst(items: List<T>, added: (T) -> Long): List<T> =
        if (items.any { added(it) > 0L }) items.sortedByDescending(added) else items.asReversed()

    /**
     * The [n] newest items, in the same order as [newestFirst] (#125: the home row must show the titles that the
     * "Neu hinzugefügt" page lists first). One pass with a small heap, because the list can hold tens of thousands of titles.
     * Without any date: the last [n] entries, last first (as before).
     */
    fun <T> newestN(items: List<T>, n: Int, added: (T) -> Long): List<T> {
        if (n <= 0) return emptyList()
        if (items.none { added(it) > 0L }) return items.takeLast(n).asReversed()
        // The head of the queue is the weakest candidate: the oldest one, and among equal dates the later one in the list
        val heap = java.util.PriorityQueue<Int>(n + 1) { a, b ->
            val c = added(items[a]).compareTo(added(items[b]))
            if (c != 0) c else b.compareTo(a)
        }
        for (i in items.indices) { heap.add(i); if (heap.size > n) heap.poll() }
        return heap.sortedWith { a, b ->
            val c = added(items[b]).compareTo(added(items[a]))
            if (c != 0) c else a.compareTo(b)
        }.map { items[it] }
    }

    /** Cards a row shows at most; the rest is behind "Show all" ([CardRow]). */
    const val ROW_CARDS = 60

    /**
     * T-663: what the row of each group shows: its first [n] titles in the order of the group's "Show all" page ([newestFirst]).
     * The groups themselves stay in playlist order: the page sorts them itself, and for a list without dates it reads them
     * from the end, so a sorted list would come out the wrong way round there.
     */
    fun <T> groupRows(groups: Map<String, List<T>>, n: Int = ROW_CARDS, added: (T) -> Long): Map<String, List<T>> =
        groups.mapValues { (_, l) -> newestN(l, n, added) }

    // T-246 (#219): undated lists spread over the provider categories (round robin)
    /**
     * The home row "Recently added" (#219). Same as [newestN] when the list has dates. Without any date the list is
     * spread over the provider categories ([group]) instead of taking the last playlist entries, which are always the
     * last category block: [items] is in playlist order, the newest-first view is its reverse.
     */
    fun <T> homeRowN(items: List<T>, n: Int, added: (T) -> Long, group: (T) -> String): List<T> {
        if (n <= 0) return emptyList()
        if (items.any { added(it) > 0L }) return newestN(items, n, added)
        return roundRobin(items.asReversed(), n, group)
    }

    /**
     * The first [n] items of [ordered] (already in display order), taking one item of each category in turn. Categories
     * are in the order they first appear; inside a category the display order is kept. Pure, no Android.
     */
    fun <T> roundRobin(ordered: List<T>, n: Int, group: (T) -> String): List<T> {
        if (n <= 0) return emptyList()
        val queues = LinkedHashMap<String, ArrayDeque<T>>()
        for (x in ordered) queues.getOrPut(group(x)) { ArrayDeque() }.addLast(x)
        val lanes = queues.values.toList()
        val out = ArrayList<T>(minOf(n, ordered.size))
        while (out.size < n) {
            var took = false
            for (lane in lanes) {
                if (out.size >= n) break
                val x = lane.removeFirstOrNull() ?: continue
                out.add(x); took = true
            }
            if (!took) break
        }
        return out
    }
}
