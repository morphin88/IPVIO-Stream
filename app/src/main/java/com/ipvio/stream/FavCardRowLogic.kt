package com.ipvio.stream

/**
 * T-601: where the row of a favorite movie or series is on the Favorites page, so that "Move to top" of a far card can scroll there
 * before the card takes the cursor (as [FavRowsLogic] does for channels). Pure logic, covered by JVM tests.
 */
object FavCardRowLogic {
    /**
     * The page: its header, then for each section that has entries a title and its rows (channels, movies, series).
     * Null when [id] is no movie or series of these, or its row is in [visible] already.
     */
    fun scrollTo(channelRows: Int, movies: List<String>, series: List<String>, perRow: Int, id: String?, visible: Collection<Int>): Int? {
        if (id == null) return null
        val per = perRow.coerceAtLeast(1)
        var entry = 1 + if (channelRows > 0) 1 + channelRows else 0
        for (ids in listOf(movies, series)) {
            if (ids.isEmpty()) continue
            entry++
            val i = ids.indexOf(id)
            if (i >= 0) return (entry + i / per).takeIf { it !in visible }
            entry += FavRowsLogic.rows(ids.size, per)
        }
        return null
    }
}
