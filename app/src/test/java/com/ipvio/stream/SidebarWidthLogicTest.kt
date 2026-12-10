package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Issue 283: the open sidebar width follows the longest entry. */
class SidebarWidthLogicTest {
    @Test fun widthGrowsWithLongestLabel() {
        val short = SidebarWidthLogic.openWidthDp(40f, 0.68f)
        val long = SidebarWidthLogic.openWidthDp(100f, 0.68f)
        assertEquals(long - short, 60f, 0.001f)
    }

    @Test fun chromeIsAddedToTheLabel() {
        // (2*16 + 17 + 26 + 18 + 10) design px = 103 design px = 70.04 dp at k 0.68
        val w = SidebarWidthLogic.openWidthDp(100f, 0.68f)
        assertEquals(170.04f, w, 0.01f)
    }

    @Test fun neverNarrowerThanMinimum() {
        val w = SidebarWidthLogic.openWidthDp(0f, 0.68f)
        assertEquals(SidebarWidthLogic.MIN_OPEN * 0.68f, w, 0.001f)
        assertTrue(w > 0f)
    }

    @Test fun scalesWithDesignScale() {
        val a = SidebarWidthLogic.openWidthDp(50f, 0.5f)
        val b = SidebarWidthLogic.openWidthDp(50f, 1.0f)
        assertTrue(b > a)
    }
}
