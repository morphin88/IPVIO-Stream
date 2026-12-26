package com.ipvio.stream

/**
 * T-359 (#432): which channel row gets the focus when the channel list is entered again from the category column.
 * Live TV remembers the channel that was focused last in each category (in memory, for the session), so Left and then
 * Right lands on the same channel instead of the first row. No Android imports, so a JVM test covers it.
 */
object LiveChanReturnLogic {
    /**
     * Row index to focus in category [cat] with the channel ids [ids]: the channel last focused there while it is still in
     * the list, otherwise the first row. -1 for an empty list.
     */
    fun target(lastByCat: Map<String, String>, cat: String, ids: List<String>): Int {
        if (ids.isEmpty()) return -1
        val id = lastByCat[cat] ?: return 0
        val i = ids.indexOf(id)
        return if (i < 0) 0 else i
    }
}
