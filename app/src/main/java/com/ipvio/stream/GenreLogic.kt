package com.ipvio.stream

/**
 * T-291a: how the automatic genres group a list of titles. Pure logic, no Android imports, covered by `GenreLogicTest`.
 * `ipvioGroups` in `HomeScreen.kt` calls [groups]; the database path of T-291c calls [groupsOfDetected] on the complete groups
 * of the titles that have metadata. The category of a title ([categoriesOf]) is `Genres.categoriesOf(MetaRepo.cached(item))`.
 */
object GenreLogic {
    /** Name of the group of titles without a detected genre. */
    const val OTHER = "Sonstige"

    /** Genres that come first, in this order. */
    private val FIRST = listOf("Anime", "Animation")

    /**
     * One group per genre (a title is in each of its genres), the titles in the order of [list]; a title without a genre is in
     * [OTHER]. Order of the groups: [FIRST], then by size (largest first), [OTHER] last.
     */
    fun <T> groups(list: List<T>, categoriesOf: (T) -> List<String>): Map<String, List<T>> {
        val map = LinkedHashMap<String, ArrayList<T>>()
        for (item in list) {
            val cats = categoriesOf(item)
            if (cats.isEmpty()) map.getOrPut(OTHER) { ArrayList() }.add(item)
            else for (c in cats) map.getOrPut(c) { ArrayList() }.add(item)
        }
        val sorted = map.entries.sortedWith(
            compareBy<Map.Entry<String, ArrayList<T>>>(
                { if (it.key in FIRST) FIRST.indexOf(it.key) else if (it.key == OTHER) 1000 else 10 },
                { -it.value.size }
            )
        )
        return sorted.associate { it.key to it.value }
    }

    /**
     * T-291: the groups of a list that was only partly detected (a very large list in the database mode): titles without a genre
     * are left out, so there is no [OTHER] group over titles that were never asked about. For a list in which every title has a
     * genre the result equals [groups].
     */
    fun <T> groupsOfDetected(list: List<T>, categoriesOf: (T) -> List<String>): Map<String, List<T>> =
        groups(list.filter { categoriesOf(it).isNotEmpty() }, categoriesOf)
}
