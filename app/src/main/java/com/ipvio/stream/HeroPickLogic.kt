package com.ipvio.stream

/**
 * T-734: which titles the big picture (Home, Movies, Series, hubs) may show on a day. The trending list has no order of its own
 * (its titles come in playlist order), so "the first ones" were the same titles for as long as they were trending. Pure logic,
 * no Android imports, covered by `HeroPickLogicTest`.
 */
object HeroPickLogic {
    /** Trending titles among the candidates; they come first. */
    const val TREND_MAX = 8
    /** The home snapshot also holds the trending titles of this many following days, so the next start shows its final titles at once. */
    const val DAYS_AHEAD = 3
    /** How often the page looks whether a new day has begun (the app can run for weeks on a TV). */
    const val DAY_CHECK_MS = 10 * 60_000L

    /** Number of the local day; [offsetMs] = offset of the time zone from UTC. */
    fun day(nowMs: Long, offsetMs: Int): Long = Math.floorDiv(nowMs + offsetMs, 86_400_000L)

    /**
     * [list] in the order of [day]. The place of a title depends only on its id and the day, so a part of the list (home
     * snapshot) has its titles in the same order as the whole list.
     */
    fun <T> daily(list: List<T>, day: Long, id: (T) -> String): List<T> =
        list.map { rank(id(it), day) to it }.sortedBy { it.first }.map { it.second }

    /** The trending titles of [day] (at most [TREND_MAX]). */
    fun <T> trending(trend: List<T>, day: Long, id: (T) -> String): List<T> = daily(trend, day, id).take(TREND_MAX)

    /** The candidates of [day]: its trending titles, then the [newest] titles in the order of the day; every title once. */
    fun <T> candidates(trend: List<T>, newest: List<T>, day: Long, id: (T) -> String): List<T> =
        (trending(trend, day, id) + daily(newest, day, id)).distinctBy(id)

    /** Well mixed number of id and day (the last step of MurmurHash3), so neighbouring days give unrelated orders. */
    private fun rank(id: String, day: Long): Long {
        var h = id.hashCode().toLong() * 0x9E3779B1L + day * 0x632BE59BD9B4E019L
        h = (h xor (h ushr 33)) * -0xae502812aa7333L
        h = (h xor (h ushr 33)) * -0x3b314601e57a13adL
        return h xor (h ushr 33)
    }
}
