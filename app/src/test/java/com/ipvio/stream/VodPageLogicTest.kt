package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-276e: which rows Movies and Series show. The limits are the ones from before the move out of `HomeScreen`. */
class VodPageLogicTest {
    @Test
    fun popularShowsTrendingFromFiveTitlesOn() {
        val top = listOf(9)
        assertEquals(top, VodPageLogic.popular(listOf(1, 2, 3, 4), top))
        assertEquals(listOf(1, 2, 3, 4, 5), VodPageLogic.popular(listOf(1, 2, 3, 4, 5), top))
        assertEquals(top, VodPageLogic.popular(emptyList(), top))
    }

    @Test
    fun shortRowsStayAway() {
        assertFalse(VodPageLogic.showsPopular(2))
        assertTrue(VodPageLogic.showsPopular(3))
        assertFalse(VodPageLogic.showsTop(7))
        assertTrue(VodPageLogic.showsTop(8))
    }

    @Test
    fun moreCategoriesAreMentionedOnlyWhenRowsAreCutOff() {
        assertFalse(VodPageLogic.showsMoreHint(12))
        assertTrue(VodPageLogic.showsMoreHint(13))
    }

    @Test
    fun hintOnlyWithoutPictureAndPopularRow() {
        assertTrue(VodPageLogic.showsHint(empty = false, hero = false, popular = 2))
        assertFalse(VodPageLogic.showsHint(empty = false, hero = false, popular = 3))
        assertFalse(VodPageLogic.showsHint(empty = false, hero = true, popular = 0))
        assertFalse(VodPageLogic.showsHint(empty = true, hero = false, popular = 0))
    }

    @Test
    fun moreHintAlsoForMoreCollectionsThanRows() {
        assertTrue(VodPageLogic.showsMoreHint(3, VodPageLogic.COLLS_MAX + 1))
        assertFalse(VodPageLogic.showsMoreHint(3, VodPageLogic.COLLS_MAX))
    }
}
