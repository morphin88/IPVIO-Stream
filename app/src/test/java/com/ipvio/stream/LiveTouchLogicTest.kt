package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-224e: Live TV decisions on touch versus TV. */
class LiveTouchLogicTest {
    @Test
    fun tvKeepsEveryMenuEntry() {
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6, 7, 8), LiveTouchLogic.menuIndices(9, 3, touch = false))
    }

    @Test
    fun touchDropsOnlyTheMoveWithKeysEntry() {
        assertEquals(listOf(0, 1, 2, 4, 5, 6, 7, 8), LiveTouchLogic.menuIndices(9, 3, touch = true))
        assertEquals(listOf(0, 2, 3, 4, 5), LiveTouchLogic.menuIndices(6, 1, touch = true))
    }

    @Test
    fun noSuchEntryKeepsEverythingOnTouch() {
        assertEquals(listOf(0, 1, 2), LiveTouchLogic.menuIndices(3, -1, touch = true))
    }

    @Test
    fun backMovesFocusOnlyOnTvInTheChannelList() {
        assertTrue(LiveTouchLogic.backToCategory(touch = false, inChannels = true, adding = false))
        assertFalse(LiveTouchLogic.backToCategory(touch = true, inChannels = true, adding = false))
        assertFalse(LiveTouchLogic.backToCategory(touch = false, inChannels = false, adding = false))
        assertFalse(LiveTouchLogic.backToCategory(touch = false, inChannels = true, adding = true))
    }

    @Test
    fun deviceKeyboardAlwaysOnTouch() {
        assertTrue(LiveTouchLogic.deviceKeyboard(setting = false, touch = true))
        assertTrue(LiveTouchLogic.deviceKeyboard(setting = true, touch = false))
        assertFalse(LiveTouchLogic.deviceKeyboard(setting = false, touch = false))
    }
}
