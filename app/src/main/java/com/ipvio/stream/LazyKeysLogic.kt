package com.ipvio.stream

/**
 * T-266 (R5): stable, unique keys for lazy lists. A lazy list throws when two items share a key, and playlists can hold the
 * same id twice, so a plain `key = { it.id }` is not safe. [unique] gives the first occurrence of a value its plain key and
 * every later one the key plus an occurrence suffix. The key of an item depends only on the values before it, so it stays the
 * same when the list is built again from the same data (stable across recompositions) and when items are appended.
 * Pure, no Android or Compose imports, so the JVM tests cover it.
 */
object LazyKeysLogic {

    /** Separator between a value and its occurrence number; a value that already contains it is still safe (see [unique]). */
    private const val SEP = "~#"

    /**
     * One key per element of [values], same order. First occurrence: the value itself. n-th later occurrence (n >= 1):
     * `value + "~#" + n`. A generated key that collides with another real value is skipped and numbered further, so all keys
     * are unique whatever the input is.
     */
    fun unique(values: List<String>): List<String> {
        val taken = HashSet<String>(values.size * 2)
        val seen = HashMap<String, Int>()
        val out = ArrayList<String>(values.size)
        // Plain first occurrences are reserved up front: a generated key must not take the place of a real value further down.
        for (v in values) taken.add(v)
        val used = HashSet<String>(values.size * 2)
        for (v in values) {
            if (used.add(v)) { out.add(v); continue }
            var n = (seen[v] ?: 0) + 1
            var k = v + SEP + n
            while (k in taken || !used.add(k)) { n++; k = v + SEP + n }
            seen[v] = n
            out.add(k)
        }
        return out
    }

    /** [unique] for a list of items given a way to read their id. */
    fun <T> uniqueBy(list: List<T>, id: (T) -> String): List<String> = unique(list.map(id))

    /**
     * R-16: the favourite categories shown as rows of the Favourites page: those of [stored] that exist ([known]), each once, in
     * stored order. The stored text is read as it is (the live sync can hand over a name twice), and a row key of the same name
     * twice makes a lazy list throw.
     */
    fun favouriteCategoryRows(stored: List<String>, known: Set<String>): List<String> = stored.filter { it in known }.distinct()
}
