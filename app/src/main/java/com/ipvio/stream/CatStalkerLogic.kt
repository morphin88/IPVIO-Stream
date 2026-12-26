package com.ipvio.stream

/**
 * T-358: count and preview of a category on the Categories page when a Stalker portal loads titles on demand.
 *
 * In database mode the database holds only what the first load wrote (the first portal page per category). Titles
 * loaded later ([StalkerMore]) stay in memory, so the database alone shows "14" and a preview that never grows.
 */
object CatStalkerLogic {
    /**
     * Number shown next to a category.
     * [db]: count from the database (null outside database mode); [portalTotal]: the portal's total while the category is
     * not fully loaded; [added]: titles loaded later; [loaded]: titles of the category in memory (old path).
     */
    fun count(db: Int?, portalTotal: Int?, added: Int, loaded: Int): Int =
        if (db == null) portalTotal ?: loaded
        else maxOf(db, portalTotal ?: 0, db + added)

    /**
     * Preview cards: the database preview (newest first) followed by the titles loaded later, in the order the in-memory
     * path showed them. [added] is kept newest portion first (as in [StalkerMore.added]). Null when there is no database
     * preview, so the caller keeps its in-memory preview.
     */
    fun <T> preview(fromDb: List<T>?, added: List<T>, max: Int, id: (T) -> String): List<T>? {
        if (fromDb == null) return null
        if (added.isEmpty()) return fromDb.take(max)
        val seen = fromDb.mapTo(HashSet()) { id(it) }
        return (fromDb + added.asReversed().filter { seen.add(id(it)) }).take(max)
    }
}
