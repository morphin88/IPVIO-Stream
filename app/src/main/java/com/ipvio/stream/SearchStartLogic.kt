package com.ipvio.stream

/**
 * T-290: when the Search tab opens and when its first hits can be computed right after a cold start. Pure, no Android imports.
 * Over the stored list of the in-memory path nothing changes; in the database mode movies and series are searched in the
 * playlist database, which is readable before the stored list is shown (T-287), so only the live channels wait for the list.
 */
object SearchStartLogic {
    /** The Search tab opens when the list is there or (database mode) the playlist database is already readable. */
    fun openAllowed(hasChannels: Boolean, dbReady: Boolean): Boolean = hasChannels || dbReady

    /** Hits can be computed: the in-memory index is ready, or the database serves movies and series (the live channels follow with the index). */
    fun canSearch(indexReady: Boolean, dbReady: Boolean): Boolean = indexReady || dbReady

    /**
     * Pause before a search starts. No pause when the hits shown belong to this very query (the index arrived after the
     * database hits were shown): the same query is only completed with the live channels.
     */
    fun pauseMs(shownFor: String, query: String, pause: Long): Long = if (shownFor == query) 0L else pause

    /** Without the index and without database hits there is nothing to show yet: keep "Searching" instead of "No hits". */
    fun waitsForIndex(indexReady: Boolean, dbHitsRead: Boolean): Boolean = !indexReady && !dbHitsRead
}
