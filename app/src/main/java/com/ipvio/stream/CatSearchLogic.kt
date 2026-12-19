package com.ipvio.stream

/**
 * T-330: matching of the category search of Movies and Series > Categories. Only group and subgroup names are searched,
 * never titles. No Android imports (JVM tests).
 */
object CatSearchLogic {
    /** True when [name] contains the trimmed [query], ignoring case. A blank query matches everything. */
    fun matches(name: String, query: String): Boolean {
        val q = query.trim()
        return q.isEmpty() || name.contains(q, ignoreCase = true)
    }

    /**
     * Names to show for [query]: a group stays when its own name matches or when one of its subgroup names
     * ([subNamesOf], empty for a plain category) matches. Order is kept.
     */
    fun filter(names: List<String>, query: String, subNamesOf: (String) -> List<String> = { emptyList() }): List<String> {
        if (query.isBlank()) return names
        return names.filter { n -> matches(n, query) || subNamesOf(n).any { matches(it, query) } }
    }
}
