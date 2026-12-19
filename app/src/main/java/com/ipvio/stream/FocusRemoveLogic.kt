package com.ipvio.stream

/**
 * T-227 (focus audit A5, B4): where the cursor goes when a button or card removes its own row. Compose drops the focus of a
 * removed element and Android then puts it into the sidebar, so the cursor has to move to a neighbour first. Pure, no
 * Android or Compose imports, so the JVM tests cover it.
 */
object FocusRemoveLogic {

    /**
     * Rows to try, in order, before row [index] of [count] rows disappears. The values are indexes in the list as it is
     * before the removal. An empty list means: no neighbour, use the caller's fallback. Null means: leave the focus where it is.
     *
     * [slotKeeps] is true for lists without keys (a lazy row with `items(list)`, a plain `forEach`): there the next item moves
     * into the focused slot, so the cursor already lands on the next row; only the last row loses its slot and needs the
     * previous one. With keys (`key(id)`, `items(list, key = …)`) the focused element leaves with its row: next row, else the
     * previous row.
     *
     * An unknown row ([index] outside the list) changes nothing (null), as before T-227.
     */
    fun targets(index: Int, count: Int, slotKeeps: Boolean): List<Int>? {
        if (index < 0 || index >= count) return null
        val hasNext = index + 1 < count
        if (slotKeeps && hasNext) return null
        val out = ArrayList<Int>(2)
        if (hasNext) out.add(index + 1)
        if (index > 0) out.add(index - 1)
        return out
    }

    /** [targets] by key: the keys of the rows to try, in order (see there for null and empty). */
    fun <K> targetKeys(keys: List<K>, removed: K, slotKeeps: Boolean): List<K>? =
        targets(keys.indexOf(removed), keys.size, slotKeeps)?.map { keys[it] }
}
