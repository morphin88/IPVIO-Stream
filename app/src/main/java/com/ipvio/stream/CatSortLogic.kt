package com.ipvio.stream

/**
 * T-369 (#430): the sort of the titles inside the categories of Movies and Series. No Android imports, so JVM tests cover it.
 * Stored value (key `cat_sort` in `ipvio_cat`): [NOT_SET] = never chosen, [FOLLOW] = "Same as default sort", 0 until the number of sorts = index in `SORTS`.
 * T-637: `cat_sort` is the default of all categories. A category can have an own sort (key `cat_sort_own`, see [decodeOwn]).
 */
object CatSortLogic {
    /** Key not stored yet. */
    const val NOT_SET = -2
    /** The user chose "Same as default sort". */
    const val FOLLOW = -1
    /** Index of "Neu hinzugefügt" in `SORTS`: the default of the categories. */
    const val NEWEST = 0
    /** Index of "Zuletzt geändert" in `SORTS` (series only). */
    const val LAST_MODIFIED = 9

    /**
     * The sort index a category list opens with. [stored] is the stored value, [global] the global "Default sort" (-1 = not set),
     * [sortCount] the number of sorts, [series] false for movies (they have no "last modified" date).
     * Not stored or [FOLLOW]: the global sort when it is set, otherwise newest first. So users who set a global sort see no change.
     */
    fun effective(stored: Int, global: Int, sortCount: Int, series: Boolean): Int {
        val fallback = if (global in 0 until sortCount) global else NEWEST
        val pick = if (stored in 0 until sortCount) stored else fallback
        return if (pick == LAST_MODIFIED && !series) NEWEST else pick
    }

    /**
     * T-637: the sort of one category. [own] is its own choice (null or out of range = none, then the default: [effective]).
     */
    fun forCategory(own: Int?, stored: Int, global: Int, sortCount: Int, series: Boolean): Int =
        effective(if (own != null && own in 0 until sortCount) own else stored, global, sortCount, series)

    /**
     * T-637: the group of categories a name belongs to, so equal names do not share a choice: movies and series
     * ([area]), provider and automatic categories ([auto]), and each hub ([hub] = its page title; it has no [area]).
     */
    fun scope(area: String?, auto: Boolean, hub: String): String = when {
        area == null -> "hub:$hub"
        auto -> "${area}_auto"
        else -> area
    }

    fun ownKey(scope: String, name: String) = "$scope\t$name"

    /** The choices as stored: one line "sort TAB scope TAB name" per category. */
    fun encodeOwn(own: Map<String, Int>): String = own.entries
        .filter { '\n' !in it.key }
        .sortedBy { it.key }
        .joinToString("\n") { "${it.value}\t${it.key}" }

    /** Reads [encodeOwn]; a damaged line is left out. The keys are [ownKey]. */
    fun decodeOwn(s: String?): Map<String, Int> {
        val out = HashMap<String, Int>()
        s.orEmpty().split('\n').forEach { line ->
            val p = line.split('\t', limit = 3)
            val sort = p[0].toIntOrNull()
            if (p.size == 3 && sort != null && sort >= 0) out[ownKey(p[1], p[2])] = sort
        }
        return out
    }

    /**
     * T-637: the "Category" button of an opened list picks another category. [shown] is the sort on screen, [opened] the one
     * the previous category opens with, [next] the one of the picked category. A sort chosen by hand on the page stays.
     */
    fun afterSwitch(shown: Int, opened: Int, next: Int): Int = if (shown == opened) next else shown

    /** Stored value for an option position of the panel: position 0 = "Same as default sort", position n = sort n - 1. */
    fun storedOf(position: Int): Int = position - 1

    /** Option position of the panel for a stored value; a value that is not stored shows as the sort that applies. */
    fun positionOf(stored: Int, global: Int, sortCount: Int, series: Boolean): Int =
        if (stored == FOLLOW) 0 else effective(stored, global, sortCount, series) + 1
}
