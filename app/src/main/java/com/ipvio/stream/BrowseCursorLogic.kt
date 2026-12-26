package com.ipvio.stream

/** T-550: where the cursor of a title list (Movies, Series) goes when the list changes. No Android imports. */
object BrowseCursorLogic {
    /**
     * What the list was chosen with; the list starts at its first title again when this changes (T-079). The [category] is part
     * of it, the titles are not: a list that only grows (portal categories load more titles) keeps the cursor.
     */
    fun signature(category: String?, vararg filters: Any?): List<Any?> = listOf(category, *filters)

    /** The cursor position [index] inside a list of [size] titles; an empty list keeps it for the next one. */
    fun inList(index: Int, size: Int): Int = if (size <= 0) index else index.coerceIn(0, size - 1)
}
