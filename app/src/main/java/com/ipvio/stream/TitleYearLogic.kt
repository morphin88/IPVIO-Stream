package com.ipvio.stream

import java.util.IdentityHashMap

/**
 * T-243 follow-up (issue #220, maintainer decision 12 Dec): when two movie entries are the same title.
 *
 * A title is the same title when its normalized name and its year are equal. An entry without a year joins the only
 * known year of its title. When a title has several known years (remakes), a year-less entry keeps a key of its own
 * ("no year"), so it is not merged into one of the remakes. Remakes with two known, different years stay separate.
 *
 * Pure logic, no Android imports, covered by JVM tests (`TitleYearLogicTest`). Used as the merge key of the movie lists
 * in memory (HomeScreen.kt). `Item.mk`, the database `merge_key` and the stored formats are not changed.
 */
object TitleYearLogic {
    /** Normalized title: surrounding spaces removed, lower case, dashes and runs of spaces folded ([LangMergeLogic.normKey]). */
    fun titleOf(title: String): String = LangMergeLogic.normKey(title.trim().lowercase())

    /**
     * Key of every entry of [list] (same index), "normalized title|year". The year is resolved over the whole list, so an
     * entry without a year finds the year its title has in any other entry. A year of 0 or null means "no year".
     */
    fun <T> keys(list: List<T>, title: (T) -> String, year: (T) -> Int?): Array<String> {
        val n = list.size
        val titles = arrayOfNulls<String>(n)
        val years = IntArray(n)
        // title -> its only known year, or -1 when the title has several known years
        val onlyYear = HashMap<String, Int>(n)
        for (i in 0 until n) {
            val t = titleOf(title(list[i]))
            titles[i] = t
            val y = year(list[i])?.takeIf { it > 0 } ?: 0
            years[i] = y
            if (y > 0) onlyYear.merge(t, y) { a, b -> if (a == b) a else -1 }
        }
        return Array(n) { i ->
            val t = titles[i]!!
            val resolved = if (years[i] > 0) years[i] else onlyYear[t]?.takeIf { it > 0 } ?: 0
            "$t|$resolved"
        }
    }

    /**
     * Key function for the entries of [list]: the key of each entry of [list] (looked up by identity, so the same objects
     * must be passed in). T-552: an entry not in [list] gets the key of its own name and year ("title|0" without a year), so
     * two unknown entries are never taken for the same title just because neither is known.
     */
    fun <T> keyFn(list: List<T>, title: (T) -> String, year: (T) -> Int?): (T) -> String {
        val k = keys(list, title, year)
        val byEntry = IdentityHashMap<T, String>(list.size)
        for (i in list.indices) byEntry[list[i]] = k[i]
        return { byEntry[it] ?: "${titleOf(title(it))}|${year(it)?.takeIf { y -> y > 0 } ?: 0}" }
    }
}
