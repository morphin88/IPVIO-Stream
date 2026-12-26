package com.ipvio.stream

/**
 * T-579: the rows of "Favorites > Channels" as rows of the page's list. Only the rows near the screen are built, so a card that was moved
 * to a far place has to be scrolled to before it can take the cursor. Pure logic, no Android imports, covered by JVM tests.
 */
object FavRowsLogic {
    /** Entries of the page before the first row of cards: the header and the row title. */
    const val BEFORE = 2

    fun rows(count: Int, perRow: Int): Int = if (count <= 0) 0 else (count + perRow.coerceAtLeast(1) - 1) / perRow.coerceAtLeast(1)

    /** Entry of the page that has to be scrolled to for the card [id]; null when it is not in [ids] or its row is in [visible] already. */
    fun scrollTo(ids: List<String>, id: String?, perRow: Int, visible: Collection<Int>): Int? {
        val i = if (id == null) -1 else ids.indexOf(id)
        if (i < 0) return null
        return (BEFORE + i / perRow.coerceAtLeast(1)).takeIf { it !in visible }
    }
}
