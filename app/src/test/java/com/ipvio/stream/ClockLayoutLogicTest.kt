package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-208: clock and end time in the picture, placement only. */
class ClockLayoutLogicTest {
    @Test fun rightSide_isTopRightAndBottomRight() {
        assertTrue(ClockLayoutLogic.rightSide(0))
        assertFalse(ClockLayoutLogic.rightSide(1))
        assertTrue(ClockLayoutLogic.rightSide(2))
        assertFalse(ClockLayoutLogic.rightSide(3))
    }

    @Test fun stacked_onlyWhenBothOnAndSameCorner() {
        assertTrue(ClockLayoutLogic.stacked(true, 2, true, 2))
        assertFalse(ClockLayoutLogic.stacked(true, 0, true, 2))
        assertFalse(ClockLayoutLogic.stacked(false, 2, true, 2))
        assertFalse(ClockLayoutLogic.stacked(true, 2, false, 2))
        assertFalse(ClockLayoutLogic.stacked(false, 2, false, 2))
    }

    @Test fun endTimeText_withLabelOrTimeOnly() {
        assertEquals("Endet um 21:45", ClockLayoutLogic.endTimeText(true, "21:45", "Endet um {0}"))
        assertEquals("Ends at 21:45", ClockLayoutLogic.endTimeText(true, "21:45", "Ends at {0}"))
        assertEquals("21:45", ClockLayoutLogic.endTimeText(false, "21:45", "Endet um {0}"))
    }
}
