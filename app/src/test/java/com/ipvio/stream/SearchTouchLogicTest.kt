package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-224i: search decisions on touch versus TV. */
class SearchTouchLogicTest {
    @Test
    fun tvFollowsTheKeyboardSetting() {
        assertFalse(SearchTouchLogic.deviceKeyboard(setting = false, touch = false))
        assertTrue(SearchTouchLogic.deviceKeyboard(setting = true, touch = false))
    }

    @Test
    fun touchAlwaysUsesTheDeviceKeyboard() {
        assertTrue(SearchTouchLogic.deviceKeyboard(setting = false, touch = true))
        assertTrue(SearchTouchLogic.deviceKeyboard(setting = true, touch = true))
    }

    @Test
    fun backLeavesAtOnceOnlyOnTouch() {
        assertTrue(SearchTouchLogic.backLeavesAtOnce(true))
        assertFalse(SearchTouchLogic.backLeavesAtOnce(false))
    }

    @Test
    fun tvKeepsFixedPanelAndFixedDialog() {
        assertFalse(SearchTouchLogic.panelAreaScrolls(false))
        assertFalse(SearchTouchLogic.guideDialogFillsScreen(false))
        assertEquals(true, SearchTouchLogic.panelAreaScrolls(true) && SearchTouchLogic.guideDialogFillsScreen(true))
    }
}
