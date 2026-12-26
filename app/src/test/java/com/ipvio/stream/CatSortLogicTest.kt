package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-369 (#430): sort of the titles inside categories. */
class CatSortLogicTest {
    private val n = 10

    @Test fun notStoredAndNoGlobalIsNewestFirst() = assertEquals(0, CatSortLogic.effective(CatSortLogic.NOT_SET, -1, n, true))
    @Test fun notStoredKeepsTheGlobalSort() = assertEquals(4, CatSortLogic.effective(CatSortLogic.NOT_SET, 4, n, true))
    @Test fun explicitChoiceBeatsTheGlobalSort() = assertEquals(2, CatSortLogic.effective(2, 4, n, true))
    @Test fun followUsesTheGlobalSort() = assertEquals(4, CatSortLogic.effective(CatSortLogic.FOLLOW, 4, n, true))
    @Test fun followWithoutGlobalIsNewestFirst() = assertEquals(0, CatSortLogic.effective(CatSortLogic.FOLLOW, -1, n, true))
    @Test fun outOfRangeValuesFallBack() {
        assertEquals(0, CatSortLogic.effective(99, -1, n, true))
        assertEquals(5, CatSortLogic.effective(5, 99, n, true))
        assertEquals(0, CatSortLogic.effective(CatSortLogic.NOT_SET, 99, n, true))
    }
    @Test fun lastModifiedIsForSeriesOnly() {
        assertEquals(9, CatSortLogic.effective(9, -1, n, true))
        assertEquals(0, CatSortLogic.effective(9, -1, n, false))
        assertEquals(0, CatSortLogic.effective(CatSortLogic.NOT_SET, 9, n, false))
    }
    @Test fun panelPositionsRoundTrip() {
        assertEquals(0, CatSortLogic.positionOf(CatSortLogic.FOLLOW, 4, n, true))
        assertEquals(1, CatSortLogic.positionOf(CatSortLogic.NOT_SET, -1, n, true))
        assertEquals(3, CatSortLogic.positionOf(2, -1, n, true))
        for (p in 0..n) assertEquals(p, CatSortLogic.positionOf(CatSortLogic.storedOf(p), -1, n, true))
    }
}
