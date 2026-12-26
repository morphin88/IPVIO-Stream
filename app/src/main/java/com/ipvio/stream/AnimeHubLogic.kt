package com.ipvio.stream

/**
 * T-276f: rules of the Anime hub: which title belongs to it, what the switch "All / Movies / Series" shows and which categories
 * it has. Pure logic, no Android imports, covered by `AnimeHubLogicTest`. Titles are matched in `SmartCatTitles.kt`, the page is
 * `vodPage` in `HomeScreen.kt`.
 */
object AnimeHubLogic {
    /** The switch at the top of the hub. The index is the position in [VIEW_NAMES] (German dictionary keys). */
    const val ALL = 0
    const val MOVIES = 1
    const val SERIES = 2
    val VIEW_NAMES = listOf("Alle", "Filme", "Serien")

    /**
     * [SmartCatLogic.isAnime], and for a title without stored genres: only TMDB's anime list counts (that list is filtered by the
     * Animation genre when it is loaded).
     */
    fun isAnime(genres: Collection<Int>, lang: String?, countries: Collection<String>, inAnimeList: Boolean): Boolean =
        if (genres.isEmpty()) inAnimeList else SmartCatLogic.isAnime(genres, lang, countries, inAnimeList)

    /** Does the switch at [view] show a title that is a series ([isSeries])? */
    fun shows(view: Int, isSeries: Boolean): Boolean = view == ALL || (view == SERIES) == isSeries

    /** The titles of the hub at [view]; "All" takes movies and series in turns. */
    fun <T> pick(view: Int, movies: List<T>, series: List<T>): List<T> = when (view) {
        MOVIES -> movies
        SERIES -> series
        else -> SmartCatLogic.mix(movies, series)
    }

    /**
     * The hub's categories at [view], in the order of [colls] (the Kids hub passes [CollectionRules.KIDS], T-276g). A category appears with at least
     * [SmartCatLogic.MIN_TITLES] titles in what is shown.
     */
    fun <T> categories(
        view: Int, movies: Map<String, List<T>>, series: Map<String, List<T>>, colls: List<CollectionRules.Coll> = CollectionRules.ANIME
    ): Map<String, List<T>> {
        val out = LinkedHashMap<String, List<T>>()
        for (c in colls) {
            val l = pick(view, movies[c.key].orEmpty(), series[c.key].orEmpty())
            if (SmartCatLogic.shown(l.size)) out[c.key] = l
        }
        return out
    }

    /** The visible menu ids without the entry of a hub while that hub is not switched on. */
    fun gate(visible: List<Int>, shown: Boolean, id: Int = MenuLogic.ANIME): List<Int> = if (shown) visible else visible.filter { it != id }
}
