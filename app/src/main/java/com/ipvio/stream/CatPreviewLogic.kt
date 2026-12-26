package com.ipvio.stream

/**
 * T-507: the posters beside the category list are sorted like the opened category. No Android imports, covered by
 * `CatPreviewLogicTest`.
 */
object CatPreviewLogic {
    /** Posters shown beside the list. */
    const val MAX = 40

    /** Wait before a category that has no stored result is sorted, so holding Up or Down does not sort every category passed. */
    const val WAIT_MS = 120L

    /** Sorts that read the fetched film info (popularity, rating, year): their result can change while the app runs. */
    fun needsInfo(sort: Int): Boolean = sort in 1..5

    /**
     * A stored result made at info state [storedVer] can be shown at state [nowVer]. On the way back from a title ([restoring])
     * it is always kept, so the cursor finds the same poster at the same place.
     */
    fun usable(storedVer: Int, nowVer: Int, sort: Int, restoring: Boolean): Boolean =
        restoring || !needsInfo(sort) || storedVer == nowVer
}
