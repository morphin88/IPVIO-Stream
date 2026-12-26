package com.ipvio.stream

/** T-587: when OMDb (IMDb and Rotten Tomatoes ratings, 1,000 requests a day with the free key) is asked. No Android imports. */
object OmdbLogic {
    /**
     * No requests for this long after OMDb refused the key or the daily limit was reached (both 401; 429 = too many). Short on
     * purpose: a title opened in the pause is stored without ratings, as one with a refused request is.
     */
    const val PAUSE_MS = 10 * 60_000L

    /** An answer this young is not asked for again when the same title is opened. */
    const val RECENT_MS = 24 * 3600_000L

    fun refused(code: Int): Boolean = code == 401 || code == 429

    /**
     * Whether the details of a title need OMDb. Not when its rating came a moment ago (browsed first, then opened):
     * [hasRating] = there is an IMDb rating, [answeredAgoMs] = time since OMDb answered for this title in this app run
     * (null = not yet). [needAge] without [hasAge]: TMDB has no age rating, OMDb may have one.
     */
    fun needed(hasRating: Boolean, answeredAgoMs: Long?, needAge: Boolean, hasAge: Boolean): Boolean =
        !hasRating || answeredAgoMs == null || answeredAgoMs !in 0 until RECENT_MS || (needAge && !hasAge)
}

/** The pause after a refused request. It belongs to the key: a new key is asked at once. */
class OmdbPause {
    private class Stop(val key: String, val at: Long)
    @Volatile private var stop: Stop? = null

    /** A clock that was set back ends the pause. */
    fun active(key: String, nowMs: Long): Boolean = stop?.let { it.key == key && nowMs - it.at in 0 until OmdbLogic.PAUSE_MS } == true

    fun answered(key: String, code: Int, nowMs: Long) { if (OmdbLogic.refused(code)) stop = Stop(key, nowMs) }
}
