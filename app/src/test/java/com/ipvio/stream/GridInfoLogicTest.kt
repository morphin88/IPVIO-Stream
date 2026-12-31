package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-665: where the details strip above the grid is shown. */
class GridInfoLogicTest {
    @Test fun moviesAndSeriesOnTv() {
        assertTrue(GridInfoLogic.shows(touch = false, kind = Kind.MOVIE))
        assertTrue(GridInfoLogic.shows(touch = false, kind = Kind.SERIES))
    }

    @Test fun notOnTouchNotForChannelsNotWithoutTitles() {
        assertFalse(GridInfoLogic.shows(touch = true, kind = Kind.MOVIE))
        assertFalse(GridInfoLogic.shows(touch = false, kind = Kind.LIVE))
        assertFalse(GridInfoLogic.shows(touch = false, kind = null))
    }
}
