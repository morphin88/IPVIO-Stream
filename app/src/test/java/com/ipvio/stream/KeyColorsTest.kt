package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Key look: the colour rules the shared parts follow. */
class KeyColorsTest {
    private val white = androidx.compose.ui.graphics.Color.White

    /** Runs [check] with the given focus look and puts the default back. */
    private fun withLook(style: Int, check: () -> Unit) {
        Look.focusStyle = style
        try { check() } finally { Look.focusStyle = FocusLogic.WHITE }
    }

    @Test
    fun whiteLookTurnsEveryButtonWhiteWithDarkInk() = withLook(FocusLogic.WHITE) {
        listOf(false, true).forEach { primary ->
            val focus = keyButtonColors(focused = true, primary = primary)
            assertEquals(white, focus.bg)
            assertEquals(DS.FocusInk, focus.text)
            assertNotEquals(keyButtonColors(focused = false, primary = primary).bg, focus.bg)
        }
    }

    @Test
    fun accentLookKeepsLightText() = withLook(FocusLogic.ACCENT) {
        assertEquals(white, keyButtonColors(focused = true, primary = false).text)
        assertNotEquals(keyButtonColors(focused = false, primary = false).bg, keyButtonColors(focused = true, primary = false).bg)
    }

    @Test
    fun mainButtonAlwaysDiffersFromRest() = listOf(FocusLogic.ACCENT, FocusLogic.OUTLINE).forEach { style ->
        withLook(style) {
            val rest = keyButtonColors(focused = false, primary = true)
            val focus = keyButtonColors(focused = true, primary = true)
            assertEquals(rest.bg, focus.bg)
            assertEquals(white, focus.line)
            assertNotEquals(rest.line, focus.line)
        }
    }

    @Test
    fun chosenCategoryDiffersFromTheOthersAtRest() =
        assertNotEquals(keyCategoryInk(focused = false, selected = false), keyCategoryInk(focused = false, selected = true))

    @Test
    fun onlyTheOtherCardsOfTheFocusedRowStepBack() {
        assertFalse(dimsRow(rowFocused = false, focused = false))
        assertFalse(dimsRow(rowFocused = true, focused = true))
        assertTrue(dimsRow(rowFocused = true, focused = false))
    }
}
