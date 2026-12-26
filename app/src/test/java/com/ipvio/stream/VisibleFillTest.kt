package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-396: accent surfaces stay visible on the page, also with a very dark colour of the user's own. */
class VisibleFillTest {
    @Test fun builtInThemesAreUnchanged() = Look.ACCENTS.forEach { a -> Look.BGS.forEach { b -> assertEquals(a.name + " on " + b.name, a.fill, ThemeMath.visibleFillRgb(a.fill, b.bg)) } }

    @Test fun darkColoursAreLifted() = listOf(0x1A1040, 0x000000, 0x0B0F19, 0x200000, 0x2E3440).forEach { c ->
        Look.BGS.forEach { b ->
            val f = ThemeMath.visibleFillRgb(c, b.bg)
            assertTrue("%06X on %s".format(c, b.name), ThemeMath.contrast(f, b.bg) >= ThemeMath.FILL_MIN)
            assertTrue("text on %06X".format(f), ThemeMath.contrast(ThemeMath.onAccent(f), f) >= 4.0)
        }
    }

    @Test fun hueStays() {
        val f = ThemeMath.visibleFillRgb(0x1A1040, 0x070B14)
        assertTrue("still a violet blue", (f and 0xFF) > ((f shr 16) and 0xFF) && ((f shr 16) and 0xFF) > ((f shr 8) and 0xFF))
    }
}
