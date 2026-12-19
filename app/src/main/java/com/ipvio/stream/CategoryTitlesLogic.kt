package com.ipvio.stream

/**
 * T-243 (issue #220): which entries of one provider category count as titles of that category.
 *
 * Pure logic, no Android imports, covered by JVM tests (`CategoryTitlesLogicTest`).
 *
 * The movie lists drop a second entry of the same title and language (HD and 4K copies). Today the drop runs over the
 * whole playlist ([PlaylistLogic.firstPerKey]), so a title that already appeared in an earlier category is missing from
 * the later category. [firstPerKeyInGroup] applies the same rule inside each category only.
 */
object CategoryTitlesLogic {
    /**
     * Keeps the first element of every ([group], [key]) pair in list order; elements with another group are never dropped
     * because of an element of a different group.
     */
    fun <T> firstPerKeyInGroup(list: List<T>, group: (T) -> String, key: (T) -> String): List<T> {
        val seen = HashSet<Pair<String, String>>(list.size * 2)
        val out = ArrayList<T>(list.size)
        for (x in list) if (seen.add(group(x) to key(x))) out.add(x)
        return out
    }

    /**
     * Database rows (T-243, option B): which rows count, the same rule as [firstPerKeyInGroup] on the numbers of the database.
     * A row is kept when it has the lowest row number of its (category, merge group, language). [grp] = category of each row,
     * null when all rows are one category. [rowid] is the row number, [mkid] the merge group, [lid] the language number.
     * Only the first [n] entries are read.
     */
    fun keepFirstPerLanguage(rowid: IntArray, grp: IntArray?, mkid: IntArray, lid: IntArray, n: Int): BooleanArray {
        val first = HashMap<Triple<Int, Int, Int>, Int>(n * 2)
        fun key(i: Int) = Triple(grp?.get(i) ?: 0, mkid[i], lid[i])
        for (i in 0 until n) {
            val k = key(i)
            val f = first[k]
            if (f == null || rowid[i] < rowid[f]) first[k] = i
        }
        return BooleanArray(n) { first[key(it)] == it }
    }
}
