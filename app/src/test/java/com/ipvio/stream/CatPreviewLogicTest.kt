package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatPreviewLogicTest {
    @Test fun onlyPopularityRatingAndYearNeedFilmInfo() {
        assertEquals(listOf(1, 2, 3, 4, 5), (0..9).filter { CatPreviewLogic.needsInfo(it) })
    }

    @Test fun storedPostersAreKeptWhenNothingNewIsKnown() {
        assertTrue(CatPreviewLogic.usable(7, 7, 2, restoring = false))
    }

    @Test fun newFilmInfoSortsRatingListsAgain() {
        assertFalse(CatPreviewLogic.usable(7, 8, 2, restoring = false))
        assertTrue(CatPreviewLogic.usable(7, 8, 0, restoring = false))
    }

    @Test fun theWayBackFromATitleKeepsTheOrder() {
        assertTrue(CatPreviewLogic.usable(7, 8, 2, restoring = true))
    }

    @Test fun putReplacesTheStoredResult() {
        val cache = LastResults<Int>(max = 2)
        val list = listOf("a")
        cache.put(list, "k", 1)
        cache.put(list, "k", 2)
        assertEquals(2, cache.peek(list, "k"))
        cache.put(listOf("b"), "k", 3)
        assertEquals(2, cache.peek(list, "k"))
    }
}
