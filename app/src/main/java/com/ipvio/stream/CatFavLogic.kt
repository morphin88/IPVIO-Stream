package com.ipvio.stream

/** Favorite categories of the Movies and Series category pages: which rows go to the top. Pure logic (no Android). */
object CatFavLogic {
    /** Storage key of a favorite: the area ([CatOrder.MOVIE] / [CatOrder.SERIES]) and the category name. */
    fun key(area: String, name: String) = "$area|$name"

    /**
     * Splits [names] into the favorites (in the order they were marked, newest first, only those present) and the rest
     * (in their own order). [favOrder] = marked category names of this area, newest first.
     */
    fun split(names: List<String>, favOrder: List<String>): Pair<List<String>, List<String>> {
        if (favOrder.isEmpty()) return emptyList<String>() to names
        val present = names.toHashSet()
        val favs = favOrder.filter { it in present }.distinct()
        val fav = favs.toHashSet()
        return favs to names.filter { it !in fav }
    }
}
