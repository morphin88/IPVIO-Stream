package com.ipvio.stream

/** T-168 (issue #221): "Jetzt" in the TV guide also leads back to the channel that plays. No Android imports. */
object GuideNowLogic {
    /**
     * The category to show so that the playing channel [curId] is in the list: the current one [catIdx] if it holds the channel,
     * else the first category that does, else [catIdx] unchanged. [catIds] = the channel ids of every category.
     */
    fun categoryFor(catIds: List<List<String>>, catIdx: Int, curId: String): Int {
        if (catIds.getOrNull(catIdx)?.contains(curId) == true) return catIdx
        val i = catIds.indexOfFirst { curId in it }
        return if (i >= 0) i else catIdx
    }
}
