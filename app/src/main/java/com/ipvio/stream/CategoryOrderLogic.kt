package com.ipvio.stream

/** T-549: the provider's order of the categories (name to place). Pure logic, no Android imports, covered by JVM tests. */
object CategoryOrderLogic {
    /**
     * Not every category request was answered: [fresh] holds only a part, or nothing. The names it lacks keep their place from
     * [stored]. Before, the part, or nothing at all, was stored over the last good order.
     */
    fun keep(fresh: Map<String, Int>, stored: Map<String, Int>?): Map<String, Int> {
        if (stored.isNullOrEmpty()) return fresh
        if (fresh.isEmpty()) return stored
        val out = LinkedHashMap(fresh)
        for ((name, at) in stored) out.putIfAbsent(name, at)
        return out
    }
}
