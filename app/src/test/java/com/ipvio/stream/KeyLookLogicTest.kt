package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Redesign key look: the focus fill must carry white text in every colour theme, and icon-only keys need a cursor. */
class KeyLookLogicTest {
    private val accents = Look.ACCENTS.map { it.name to it.fill } + listOf("white" to 0xFFFFFF, "black" to 0x000000, "neon" to 0x39FF13, "blue" to 0x0000FF)

    @Test
    fun whiteTextReadsOnTheFocusFillOfEveryAccent() = accents.forEach { (name, rgb) ->
        val c = ThemeMath.contrast(0xFFFFFF, ThemeMath.focusFillRgb(rgb))
        assertTrue("$name: $c", c >= ThemeMath.FOCUS_FILL_MIN - 0.01)
    }

    @Test
    fun focusFillIsEquallyStrongInEveryTheme() = accents.forEach { (name, rgb) ->
        // not darker than needed: a very dark fill would hardly differ from the page
        val c = ThemeMath.contrast(0xFFFFFF, ThemeMath.focusFillRgb(rgb))
        assertTrue("$name: $c", c <= ThemeMath.FOCUS_FILL_MIN + 0.4)
    }

    @Test
    fun focusFillKeepsTheHue() = Look.ACCENTS.forEach { a ->
        val before = ThemeMath.rgbToHsv(a.fill)[0]
        val after = ThemeMath.rgbToHsv(ThemeMath.focusFillRgb(a.fill))[0]
        assertEquals(a.name, before, after, 3f)
    }

    @Test
    fun namesOnFocusNeedACursor() {
        assertTrue(DetailTouchLogic.iconOnly(touch = false))
        assertFalse(DetailTouchLogic.iconOnly(touch = true))
    }
}
