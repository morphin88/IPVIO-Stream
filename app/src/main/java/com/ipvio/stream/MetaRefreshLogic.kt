package com.ipvio.stream

/**
 * T-511: rolling refresh of the stored TMDB data (plan `docs/tasks/T-226-genre-cache-rolling-refresh.md`). Nothing
 * expires for display; an old entry is only due, and each day a slice of the due entries is fetched again, oldest first.
 * Pure logic, no Android imports.
 */
object MetaRefreshLogic {
    private const val DAY_MS = 24L * 3600 * 1000
    /** A stored title is due this long after it came from TMDB. */
    const val AGE_MS = 30 * DAY_MS
    /** A "not found" title is searched again this long after the last search. */
    const val MISS_AGE_MS = 90 * DAY_MS
    /** The daily slice is the list divided by this: the whole list in 20 days, so a month with days off still covers it. */
    const val DAYS = 20

    /** A stored title that is not in the playlist is forgotten this long after it last came from TMDB. */
    const val DROP_MS = 180 * DAY_MS

    /** Clean up only when the list in hand is the whole library ([dbTotal] null = it always is), never from a part of it. */
    fun wholeList(titles: Int, dbTotal: Int?): Boolean = titles > 0 && (dbTotal == null || titles >= dbTotal)

    /**
     * The stored titles to forget: not in the playlist ([present]) and not fetched for 180 days. The age keeps the data
     * of another playlist, or of a hidden language, for half a year.
     */
    fun gone(stamps: Map<String, Long>, present: Set<String>, now: Long): List<String> =
        stamps.filter { (key, ts) -> key !in present && now - ts > DROP_MS }.keys.toList()

    /** Titles that may still be fetched today: the daily slice minus what was fetched in the last 24 hours. */
    fun budget(total: Int, fetchedToday: Int): Int = maxOf(0, (total + DAYS - 1) / DAYS - fetchedToday)

    /**
     * The titles to fetch now. [stamp] = when the title last came from TMDB (null = never: the detection's job),
     * [missed] = it is stored as "not found".
     */
    fun <T> plan(titles: List<T>, now: Long, stamp: (T) -> Long?, missed: (T) -> Boolean): List<T> {
        val stamped = titles.mapNotNull { t -> stamp(t)?.let { t to it } }
        val today = stamped.count { now - it.second < DAY_MS }
        return stamped.filter { (t, ts) -> now - ts > if (missed(t)) MISS_AGE_MS else AGE_MS }
            .sortedBy { it.second }.take(budget(titles.size, today)).map { it.first }
    }
}
