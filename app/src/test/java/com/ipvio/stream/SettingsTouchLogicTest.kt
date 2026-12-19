package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-224j: what the settings pages do differently on a phone or tablet. TV must keep today's behaviour. */
class SettingsTouchLogicTest {
    @Test
    fun edgeCalibrationIsShownOnTvOnly() {
        assertTrue(SettingsTouchLogic.showEdgeCalibration(false))
        assertFalse(SettingsTouchLogic.showEdgeCalibration(true))
    }

    @Test
    fun pillRowsWrapOnTouchOnly() {
        assertTrue(SettingsTouchLogic.wrapPillRows(true))
        assertFalse(SettingsTouchLogic.wrapPillRows(false))
        assertTrue(SettingsTouchLogic.titleFillsRow(true))
        assertFalse(SettingsTouchLogic.titleFillsRow(false))
        assertTrue(SettingsTouchLogic.cardScrolls(true))
        assertFalse(SettingsTouchLogic.cardScrolls(false))
    }

    @Test
    fun tvKeepsEveryHintText() {
        SettingsTouchLogic.TOUCH_HINTS.keys.forEach { assertEquals(it, SettingsTouchLogic.hint(false, it)) }
    }

    @Test
    fun touchHintsDoNotNameKeys() {
        SettingsTouchLogic.TOUCH_HINTS.forEach { (tv, touch) ->
            assertEquals(touch, SettingsTouchLogic.hint(true, tv))
            assertNotEquals(tv, touch)
            assertFalse("key wording in: $touch", Regex("OK gedrückt|OK halten|Menütaste|Menü-Taste").containsMatchIn(touch))
            assertTrue("no touch wording in: $touch", touch.contains("berühr"))
        }
    }

    @Test
    fun aHintWithoutTouchTwinStaysAsItIs() {
        assertEquals("Anderer Text", SettingsTouchLogic.hint(true, "Anderer Text"))
    }

    @Test
    fun liveControlHeightIsTheOldTvHeight() {
        assertEquals(32, SettingsTouchLogic.LIVE_CONTROL_DP)
    }
}
