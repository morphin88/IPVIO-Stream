package com.ipvio.stream

/**
 * T-276g: rules of the Kids hub that do not need Android: which age ratings are still to be asked, which title the hub shows and
 * how many requests that takes. The hub uses the switch and the rows of [AnimeHubLogic]; the basic rule is
 * [SmartCatLogic.isKids]. Covered by `KidsHubLogicTest`.
 */
object KidsHubLogic {
    /** A title that needs an age rating: TMDB numbers movies and series separately. */
    data class Ref(val isTv: Boolean, val tmdbId: Int)

    /**
     * The order in which the ratings are asked: best known first ([votes] = TMDB votes per title), so the hub is useful after a
     * few minutes. Movies and series take turns, because series have far fewer votes and would all come last.
     */
    fun bestKnownFirst(votes: Map<Ref, Int>): List<Ref> {
        val (series, movies) = votes.entries.sortedByDescending { it.value }.map { it.key }.partition { it.isTv }
        return SmartCatLogic.mix(movies, series)
    }

    /**
     * The ratings to ask for, each title once and in the order of [candidates]: first the ones never asked, then the stored ones that are due
     * ([SmartCatDbLogic.Age.due]). [stored]: by movies and series of the user's country.
     */
    fun due(candidates: Collection<Ref>, stored: (isTv: Boolean) -> Map<Int, SmartCatDbLogic.Age>, now: Long): List<Ref> {
        val movies by lazy { stored(false) }
        val series by lazy { stored(true) }
        val never = ArrayList<Ref>()
        val old = ArrayList<Ref>()
        for (r in candidates.toSet()) {
            if (r.tmdbId <= 0) continue
            val s = (if (r.isTv) series else movies)[r.tmdbId]
            if (s == null) never += r else if (s.due(now)) old += r
        }
        return never + old
    }

    /**
     * Does the hub show this title? [stored]: its rating entry, null = not asked yet (then it is out, also with [showUnrated],
     * because the rating may be too high). [adultListLoaded]: TMDB's "adult animation" list is there; without it no title
     * without a rating is shown.
     */
    fun allows(
        genres: Collection<Int>, stored: SmartCatDbLogic.Age?, limit: Int, showUnrated: Boolean, blocked: Boolean, adultListLoaded: Boolean
    ): Boolean = stored != null && SmartCatLogic.isKids(genres, stored.age, limit, showUnrated && adultListLoaded, blocked)
}
