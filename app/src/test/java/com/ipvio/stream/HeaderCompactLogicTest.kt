package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-375: the header shrinks step by step and never needs more room than it has at the level it picks. */
class HeaderCompactLogicTest {
    private val tabs = listOf(8, 9, 14, 10)

    @Test fun plentyOfRoomKeepsTheDesign() {
        assertEquals(0, HeaderCompactLogic.level(2000f, tabs, true, true, true, false))
    }

    @Test fun lessRoomShrinksTheSearchFirst() {
        val l0 = HeaderCompactLogic.need(0, tabs, true, true, true, false)
        assertEquals(1, HeaderCompactLogic.level((l0 - 1).toFloat(), tabs, true, true, true, false))
    }

    @Test fun everyStepNeedsLessRoom() {
        val n = (0..3).map { HeaderCompactLogic.need(it, tabs, true, true, true, false) }
        assertTrue(n.zipWithNext().all { (a, b) -> b < a })
    }

    @Test fun noRoomAtAllGivesTheHighestLevel() {
        assertEquals(3, HeaderCompactLogic.level(100f, tabs, true, true, true, false))
    }

    @Test fun noPlaylistPillNeedsLessRoom() {
        assertTrue(HeaderCompactLogic.need(0, tabs, true, false, true, false) < HeaderCompactLogic.need(0, tabs, true, true, true, false))
    }

    @Test
    fun tabsKeepTheirNameOnTouch() {
        for (l in 0..3) org.junit.Assert.assertFalse(HeaderCompactLogic.tabIcons(l, touch = true))
        org.junit.Assert.assertTrue(HeaderCompactLogic.tabIcons(3, touch = false))
        org.junit.Assert.assertFalse(HeaderCompactLogic.tabIcons(2, touch = false))
    }
}
