package com.ipvio.stream

/**
 * T-276e: which rows the page of an area (Movies, Series, later the Anime and Kids hub) shows. Pure logic, no Android imports,
 * covered by `VodPageLogicTest`; the values are the ones the page always had. Drawn by `vodPage` in `HomeScreen.kt`.
 */
object VodPageLogic {
    /** "Popular" shows the trending titles from this many on, otherwise the top rated ones. */
    const val TREND_MIN = 5
    const val POPULAR_MIN = 3
    const val TOP_MIN = 8
    /** Category rows on the page; the others are behind the "Categories" button. */
    const val GROUPS_MAX = 12

    /** T-276d: rows of smart collections below the category rows; another set every day. */
    const val COLLS_MAX = 10

    fun <T> popular(trend: List<T>, top: List<T>): List<T> = if (trend.size >= TREND_MIN) trend else top
    fun showsPopular(popular: Int): Boolean = popular >= POPULAR_MIN
    fun showsTop(top: Int): Boolean = top >= TOP_MIN
    fun showsMoreHint(groups: Int, colls: Int = 0): Boolean = groups > GROUPS_MAX || colls > COLLS_MAX

    /** The pointer to the buttons at the top: only while the page has neither a big picture nor a popular row. */
    fun showsHint(empty: Boolean, hero: Boolean, popular: Int): Boolean = !empty && !hero && !showsPopular(popular)
}
