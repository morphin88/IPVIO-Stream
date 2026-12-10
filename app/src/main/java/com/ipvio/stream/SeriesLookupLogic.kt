package com.ipvio.stream

/**
 * T-153: which series the player gets its episode list from. No Android imports, covered by JVM tests.
 *
 * In the database mode the in-memory list holds only a window of the playlist. A series opened from a database list (search,
 * Top lists, categories) is not in it. Without that series the player has no episode list: it cannot offer the next episode,
 * and a finished episode removes the "Continue watching" entry instead of replacing it with the next episode.
 */
object SeriesLookupLogic {
    /**
     * True when the series must be read from the playlist database: the player starts an episode (season or episode
     * number set, not live, not catch-up), and the title is not in the in-memory list.
     */
    fun needsDatabaseLookup(foundInMemory: Boolean, live: Boolean, archive: Boolean, season: Int, episode: Int): Boolean =
        !foundInMemory && !live && !archive && (season > 0 || episode > 0)
}
