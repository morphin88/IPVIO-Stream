package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-394: shared sizes on phone and tablet; the TV keeps its values. */
class TouchLayoutLogicTest {
    @Test
    fun theSidebarNeverOpensOnTouch() {
        // Issue #591: opening replaces the entry with the cursor there, and the cursor fell back to the search field
        assertFalse(TouchLayoutLogic.barOpens(focusIn = true, keyPressed = true, preview = false, demo = false, touch = true))
    }

    @Test
    fun theSidebarOpensOnTvAsBefore() {
        assertTrue(TouchLayoutLogic.barOpens(focusIn = true, keyPressed = true, preview = false, demo = false, touch = false))
        assertFalse(TouchLayoutLogic.barOpens(focusIn = false, keyPressed = true, preview = false, demo = false, touch = false))
        assertFalse(TouchLayoutLogic.barOpens(focusIn = true, keyPressed = false, preview = false, demo = false, touch = false))
        assertFalse(TouchLayoutLogic.barOpens(focusIn = true, keyPressed = true, preview = true, demo = false, touch = false))
    }

    @Test
    fun theMenuPageOfTheStudioShowsTheBarOpen() {
        for (touch in listOf(false, true))
            assertTrue(TouchLayoutLogic.barOpens(focusIn = false, keyPressed = false, preview = true, demo = true, touch = touch))
    }

    private val T = TouchLayoutLogic

    @Test fun tvKeepsItsScaleTextAndColumns() {
        assertEquals(960f / Design.WIDTH, T.scale(960f, 540f, touch = false), 0.0001f)
        assertEquals(540f / Design.WIDTH, T.scale(540f, 960f, touch = false), 0.0001f)
        assertFalse(T.narrow(540f, touch = false))
        assertEquals(0f, T.minText(false, 0.72f), 0f)
        for (v in listOf(11f, 16f, 38f)) assertEquals(9.3f, T.textFloor(9.3f, v, 0f), 0f)
        assertEquals(TouchLayoutLogic.RAIL_TV, T.railWidth(500f, touch = false), 0f)
        for (n in 2..10) assertEquals(n, T.columns(n, narrow = false))
    }

    @Test fun phoneKeepsItsSizesWhenItIsTurned() {
        val f = ThemeMath.uiFactor(0, 850, 392)
        assertEquals(f, ThemeMath.uiFactor(0, 392, 850), 0.01f)
        assertEquals(T.scale(850 / f, 392 / f, true), T.scale(392 / f, 850 / f, true), 0.0001f)
        assertTrue(T.narrow(392 / f, true))
        assertFalse(T.narrow(850 / f, true))
    }

    @Test fun uprightTabletHasRoomForColumns() = assertFalse(T.narrow(800 / ThemeMath.uiFactor(0, 800, 1280), true))

    @Test fun textIsNeverBelowElevenRealSp() {
        for (f in listOf(0.72f, 1f, 1.33f)) assertEquals(11f, T.textFloor(5f, 40f, T.minText(true, f)) * f, 0.01f)
        assertEquals("a small mark keeps its design size", 12f, T.textFloor(8f, 12f, T.minText(true, 0.72f)), 0f)
        assertEquals("large text is not touched", 30f, T.textFloor(30f, 40f, T.minText(true, 0.72f)), 0f)
        assertEquals(0f, T.minText(true, 0f), 0f)
    }

    @Test fun uprightCardsStayReadable() {
        assertEquals(listOf(4, 3, 2, 2, 2), listOf(10, 8, 6, 5, 1).map { T.columns(it, narrow = true) })
    }

    @Test fun railFollowsTheLongestNameWithinLimits() {
        assertEquals(TouchLayoutLogic.RAIL_TOUCH_MIN, T.railWidth(20f, true), 0f)
        assertEquals(100f + TouchLayoutLogic.RAIL_PAD, T.railWidth(100f, true), 0f)
        assertEquals(TouchLayoutLogic.RAIL_TOUCH_MAX, T.railWidth(400f, true), 0f)
    }

    @Test fun railIsMeasuredByTheLongestWord() {
        assertEquals(listOf("Zuletzt", "gesehen"), TouchLayoutLogic.words("Zuletzt gesehen"))
        assertEquals(listOf("TV-Guide"), TouchLayoutLogic.words(" TV-Guide "))
    }

    @Test fun closedBarOnTvCentresTheIcon() {
        val item = TouchLayoutLogic.RAIL_TV - 2 * SidebarWidthLogic.BAR_PAD
        assertEquals(item, 2 * SidebarWidthLogic.ITEM_PAD + SidebarWidthLogic.ICON, 0f)
    }
}
