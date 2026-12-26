package com.ipvio.stream

/** T-583: the result rows of the search: where Down from the category tiles goes, and which card is which when hits are added. No Android imports. */
internal object SearchRowLogic {
    /** Cards a row shows; the rest is behind "Show all". */
    const val MAX = 60

    /** Cards after the one under the cursor when added hits moved it behind [MAX], so Right still goes on. */
    private const val AHEAD = 10

    /** The result rows from top to bottom when no row has the best hit. */
    private val ROWS = listOf("rm", "rs", "rl", "sp", "pe")

    /**
     * T-615: the order of the result rows. The row of the best hit of the current text comes first: the first movie, else the first series,
     * else the first live channel (its sport row, when the channel is a sport hit too: [liveInSport]), else sport. Only the hits decide, never
     * the card under the cursor: rows that move with the cursor made Down swap the same two rows again and again.
     */
    fun order(movies: Boolean, series: Boolean, live: Boolean, liveInSport: Boolean, sport: Boolean): List<String> {
        val best = when {
            movies -> "rm"
            series -> "rs"
            live -> if (liveInSport) "sp" else "rl"
            sport -> "sp"
            else -> "rm"
        }
        return listOf(best) + ROWS.filter { it != best }
    }

    /** T-615: the top row with hits, "" without one: Down on the category tiles goes there. */
    fun firstRow(order: List<String>, filled: Set<String>): String = order.firstOrNull { it in filled }.orEmpty()

    /**
     * Places of the result list to look for the target row when it is not on screen: the start, then the row itself. [order] = the rows from top to
     * bottom, [filled] = those with hits, [target] = the row the cursor goes to, [above] = other entries above the rows.
     */
    fun places(order: List<String>, filled: Set<String>, target: String, above: Int): List<Int> {
        val at = order.filter { it in filled }.indexOf(target)
        return if (at <= 0) listOf(0) else listOf(0, above + at)
    }

    /** [next], or [old] when both hold the same entries: what was made for [old] stays usable (the caches compare the list object). */
    fun <T> keepSame(old: List<T>, next: List<T>): List<T> = if (old == next) old else next

    /** The card under the cursor: its row key, the id of its title and its place in the row. */
    class Held(val key: String, val id: String, val index: Int)

    /** Cards of a row with their keys; [held] = the card under the cursor in this list, null = the cursor is elsewhere. */
    class Cards<T>(val items: List<T>, val keys: List<String>, val held: Held?)

    /**
     * The first [MAX] entries of [list] with a key each. The card under the cursor ([held]) keeps its key, so the cursor stays on its title when hits
     * are added in front of it, also beyond [MAX]. Is the title gone (another language version took its place), the card in the same place takes the
     * key, so the cursor is not lost.
     */
    fun <T> cards(list: List<T>, held: Held?, idOf: (T) -> String): Cards<T> {
        if (held == null || list.isEmpty()) return list.take(MAX).let { l -> Cards(l, FocusSwapLogic.uniqueKeys(l.map(idOf)), null) }
        // A repeated id (a channel with two shows): the nearest one, so an unchanged list never moves the cursor
        val same = if (held.index < list.size && idOf(list[held.index]) == held.id) held.index else list.indexOfFirst { idOf(it) == held.id }
        val at = if (same >= 0) same else held.index.coerceIn(0, minOf(list.size, MAX) - 1)
        val shown = list.take(maxOf(MAX, at + 1 + AHEAD))
        val keys = FocusSwapLogic.uniqueKeys(shown.map(idOf)).toMutableList()
        val other = keys.indexOf(held.key)
        if (other >= 0) keys[other] = keys[at]
        keys[at] = held.key
        return Cards(shown, keys, Held(held.key, idOf(shown[at]), at))
    }
}
