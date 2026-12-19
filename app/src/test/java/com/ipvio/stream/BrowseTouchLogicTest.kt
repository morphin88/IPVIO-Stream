package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-224f: Movies / Series list decisions on touch versus TV, and the paging from the visible range. */
class BrowseTouchLogicTest {
    @Test
    fun tvReadsFromTheFocusedCardOnly() {
        assertEquals(5..5, BrowseDbLogic.readRange(false, 5, 100, 140, 1000))
        assertEquals(0..0, BrowseDbLogic.readRange(false, 0, -1, -1, 1000))
    }

    @Test
    fun touchReadsFromTheVisibleRange() {
        assertEquals(300..340, BrowseDbLogic.readRange(true, 0, 300, 340, 1000))
        assertEquals(990..999, BrowseDbLogic.readRange(true, 0, 990, 1200, 1000))
    }

    @Test
    fun touchFallsBackToTheFocusBeforeTheListIsLaidOut() {
        assertEquals(7..7, BrowseDbLogic.readRange(true, 7, -1, -1, 1000))
        assertEquals(7..7, BrowseDbLogic.readRange(true, 7, 10, 5, 1000))
        assertEquals(0..0, BrowseDbLogic.readRange(true, 0, 3, 9, 0))
    }

    @Test
    fun pagesCoverTheWholeVisibleRangeAndReadAhead() {
        // PAGE = 60: visible 300..340 are pages 5 and 5; one before, two after
        val one = BrowseDbLogic.pagesFor(300, 1000, lastFocus = 340)
        assertEquals(4..7, one)
        // a fast fling: visible 100..400 (pages 1..6) are all wanted, plus read ahead
        val wide = BrowseDbLogic.pagesFor(100, 1000, lastFocus = 400)
        assertTrue((1..6).all { it in wide })
        assertEquals(0..8, wide)
        // the old call (no last index) is unchanged
        assertEquals(4..7, BrowseDbLogic.pagesFor(5 * 60 + 3, 1000))
        // a last index before the first never shrinks the range
        assertEquals(BrowseDbLogic.pagesFor(300, 1000), BrowseDbLogic.pagesFor(300, 1000, lastFocus = 10))
    }

    @Test
    fun aListScrolledToTheEndLoadsEveryCard() {
        val total = 5000
        var first = 0
        val loaded = HashSet<Int>()
        while (first < total) {
            val r = BrowseDbLogic.readRange(true, 0, first, minOf(first + 30, total - 1), total)
            loaded += BrowseDbLogic.pagesFor(r.first, total, lastFocus = r.last)
            val visiblePages = (r.first / BrowseDbLogic.PAGE)..(r.last / BrowseDbLogic.PAGE)
            assertTrue(visiblePages.all { it in loaded })
            first += 25
        }
        assertTrue(((total - 1) / BrowseDbLogic.PAGE) in loaded)
    }

    @Test
    fun stalkerLoadsMoreNearTheEnd() {
        assertFalse(BrowseDbLogic.nearEnd(10, 100, 30))
        assertTrue(BrowseDbLogic.nearEnd(70, 100, 30))
        assertTrue(BrowseDbLogic.nearEnd(99, 100, 30))
        assertFalse(BrowseDbLogic.nearEnd(0, 0, 30))
        // same as the old test "focused >= size - AHEAD" on TV
        for (f in 0..120) assertEquals(f >= 100 - 30, BrowseDbLogic.nearEnd(BrowseDbLogic.readRange(false, f, -1, -1, 100).last, 100, 30))
    }

    @Test
    fun backMovesTheFocusOnlyOnTv() {
        assertTrue(BrowseTouchLogic.backFocusesFilter(false, false, false))
        assertFalse(BrowseTouchLogic.backFocusesFilter(false, true, false))
        assertFalse(BrowseTouchLogic.backFocusesFilter(false, false, true))
        assertFalse(BrowseTouchLogic.backFocusesFilter(true, false, false))
    }

    @Test
    fun yearGridShowsBothRowsOnTouch() {
        assertEquals(64, BrowseTouchLogic.yearGridHeightDp(false, 48))
        assertEquals(100, BrowseTouchLogic.yearGridHeightDp(true, 48))
        assertEquals(144, BrowseTouchLogic.yearGridHeightDp(true, 70))
    }

    @Test
    fun cinemaHintOpensTheDetailOnlyOnTouchWithAShownTitle() {
        assertTrue(BrowseTouchLogic.hintOpensDetail(true, true, false))
        assertFalse(BrowseTouchLogic.hintOpensDetail(false, true, false))
        assertFalse(BrowseTouchLogic.hintOpensDetail(true, false, false))
        assertFalse(BrowseTouchLogic.hintOpensDetail(true, true, true))
    }
}
