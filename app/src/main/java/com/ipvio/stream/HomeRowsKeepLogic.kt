package com.ipvio.stream

/**
 * T-574: a rebuild of the Home data that did not change a row map keeps the map object of the build before. The screen then
 * sees "the same" at once instead of comparing every title, and the rows are not built again.
 *
 * Titles are compared by identity (a rebuild of the same list has the same title objects), so one pass is cheap; it runs in
 * the background. Pure logic, no Android imports, covered by JVM tests (`HomeRowsKeepLogicTest`).
 */
object HomeRowsKeepLogic {
    /** The Home rows ([rows]) and the provider categories ([provider]) of one kind. */
    class Groups<T>(val rows: Map<String, List<T>>, val provider: Map<String, List<T>>)

    /** The same objects in the same order. */
    fun <T> sameEntries(a: List<T>, b: List<T>?): Boolean {
        if (a === b) return true   // T-264: the same list object (the index of an unchanged list), no pass
        if (b == null || a.size != b.size) return false
        for (i in a.indices) if (a[i] !== b[i]) return false
        return true
    }

    /** The same groups in the same order, each with the same objects. */
    fun <T> sameGroups(a: Map<String, List<T>>, b: Map<String, List<T>>): Boolean {
        if (a === b) return true
        if (a.size != b.size) return false
        val other = b.entries.iterator()
        for ((k, l) in a) {
            val o = other.next()
            if (k != o.key || !sameEntries(l, o.value)) return false
        }
        return true
    }

    /**
     * [new] with the maps of [old] where they hold the same. Whether the rows *are* the provider categories (the same object)
     * decides if they follow the user's category order (`orderedGroups` in HomeScreen.kt), so that stays as in [new].
     */
    fun <T> keep(new: Groups<T>, old: Groups<T>): Groups<T> {
        val provider = if (sameGroups(new.provider, old.provider)) old.provider else new.provider
        if (new.rows === new.provider) return Groups(provider, provider)
        val rows = if (old.rows !== old.provider && sameGroups(new.rows, old.rows)) old.rows else new.rows
        return Groups(rows, provider)
    }
}
