package com.ipvio.stream

/**
 * S14-02 (T-598): the counts of the filter tabs (categories and "ignore" bundles). In the database mode memory holds only a
 * part of the movies and series, so these are counted from the database. No Android imports.
 */
object FilterCountLogic {
    /** Most bundles shown per kind. */
    const val MAX_BUNDLES = 40

    /** Categories as listed: by name, ignoring case; entries of one name added up; no empty name, nothing without a title. */
    fun byName(entries: List<Pair<String, Int>>): List<Pair<String, Int>> {
        val m = HashMap<String, Int>()
        for ((name, n) in entries) if (name.isNotBlank() && n > 0) m[name] = (m[name] ?: 0) + n
        return m.entries.sortedBy { it.key.lowercase() }.map { it.key to it.value }
    }

    /**
     * Titles per bundle tag, as [IgnoredGroups.tagOf] would count them: a category with a tag counts as a whole (its number),
     * only in a category without one are the titles read ([titles] hands over each title name).
     */
    fun <C> bundles(
        categories: List<C>, name: (C) -> String, count: (C) -> Int, tagIn: (String) -> String?, titles: (C, (String) -> Unit) -> Unit
    ): Map<String, Int> {
        val m = HashMap<String, Int>()
        for (c in categories) {
            val n = count(c)
            if (n <= 0) continue
            val tag = tagIn(name(c))
            if (tag != null) m[tag] = (m[tag] ?: 0) + n
            else titles(c) { t -> val x = tagIn(t) ?: ""; m[x] = (m[x] ?: 0) + 1 }
        }
        return m
    }

    /** The order of the bundle rows: the largest first, "no tag" at the end, at most [MAX_BUNDLES]. */
    fun ranked(m: Map<String, Int>): List<Pair<String, Int>> =
        m.entries.sortedWith(compareBy<Map.Entry<String, Int>>({ it.key.isEmpty() }, { -it.value })).take(MAX_BUNDLES).map { it.key to it.value }
}
