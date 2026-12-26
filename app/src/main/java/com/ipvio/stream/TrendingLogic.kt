package com.ipvio.stream

/**
 * T-285e: the stored trending list (TMDB, the week's trending movies and series as normalised titles). Kept on the device so the
 * big picture and the trending row have it at the start instead of waiting for six network requests at every start. Pure
 * logic without Android imports (JVM tests).
 */
object TrendingLogic {
    /** First line of the file; another value (older or newer app) means the file is not used. */
    const val HEADER = "trending-v1"
    /** Older than this the stored list is not used any more (TMDB's trending list is for one week; the row says "Top 10 today"). */
    const val MAX_AGE_MS = 7L * 24 * 60 * 60 * 1000
    /** Older than this it is fetched again in the background, for the next start. */
    const val REFRESH_MS = 6L * 60 * 60 * 1000
    /** Wait after the start before that background fetch (the first screens get the network and CPU first). */
    const val REFRESH_DELAY_MS = 15_000L

    /** Languages the titles are asked in; TMDB adds the original title to each answer. T-644: English, as many providers name films in it. */
    private val LANGUAGES = listOf("de-DE", "en-US")
    private const val PAGES = 3

    /** Path and query of every request for one list: movies and series, [PAGES] pages in each of [LANGUAGES]. */
    fun requests(): List<String> =
        listOf("movie", "tv").flatMap { type -> (1..PAGES).flatMap { page -> LANGUAGES.map { "$type/week?language=$it&page=$page" } } }
    /** T-645: wait after the list is there before the title index is searched for trending titles. */
    const val INDEX_DELAY_MS = 8_000L

    fun encode(savedAt: Long, titles: Set<String>): String =
        buildString {
            append(HEADER).append('\t').append(savedAt).append('\n')
            titles.sorted().forEach { if (it.isNotBlank() && '\n' !in it) append(it).append('\n') }
        }

    /** The time it was saved and the titles, or null when the text is not a stored list of this version. */
    fun decode(text: String): Pair<Long, Set<String>>? {
        val lines = text.split('\n')
        val head = lines.firstOrNull()?.split('\t') ?: return null
        if (head.size != 2 || head[0] != HEADER) return null
        val at = head[1].toLongOrNull() ?: return null
        val titles = lines.drop(1).filter { it.isNotBlank() }.toSet()
        return if (titles.isEmpty()) null else at to titles
    }

    /** A stored list is used when it is younger than [MAX_AGE_MS]. A time in the future (clock set back) is used too. */
    fun usable(savedAt: Long, now: Long): Boolean = savedAt > 0 && now - savedAt <= MAX_AGE_MS

    /** True when the stored list should be fetched again (older than [REFRESH_MS], or saved "in the future"). */
    fun needsRefresh(savedAt: Long, now: Long): Boolean = now - savedAt !in 0..REFRESH_MS

    /** Number of titles in the big picture's slideshow. */
    const val HERO_MAX = 6

    /**
     * The titles of the big picture that stay when its candidate list changes (the full list replaces the cached rows, the
     * trending list arrives): all [shown] ones, in their order, when every one of them is still a candidate and they were shown
     * on the same tab ([sameTab]); otherwise none. Fewer than [HERO_MAX] kept: the caller looks up more and appends them. Before,
     * the picture was cleared and looked up again, so it vanished or switched to another title a moment after it appeared.
     */
    fun keepHero(shown: List<String>, candidates: List<String>, sameTab: Boolean = true): List<String> =
        if (!sameTab || shown.isEmpty() || !candidates.toHashSet().containsAll(shown)) emptyList() else shown.take(HERO_MAX)

    /**
     * T-285f: the first titles of the big picture, picked while the home rows are composed: the first [max] candidates (in
     * their order) for which [hasPicture] is true. The caller passes a memory-only check (the stored index), so the pick costs
     * no file read and no network and the picture is drawn in the same frame as the rows. The lookup afterwards takes the same
     * titles first, so the picture does not change when it ends.
     */
    fun <T> quickPick(candidates: List<T>, max: Int = HERO_MAX, hasPicture: (T) -> Boolean): List<T> {
        val out = ArrayList<T>(max)
        for (c in candidates) {
            if (out.size >= max) break
            if (hasPicture(c)) out.add(c)
        }
        return out
    }
}
