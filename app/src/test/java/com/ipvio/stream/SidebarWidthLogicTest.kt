package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Issue 283: the open sidebar width follows the longest entry. */
class SidebarWidthLogicTest {
    @Test fun widthGrowsWithLongestLabel() {
        val short = SidebarWidthLogic.openWidthDp(60f, 0.68f)
        val long = SidebarWidthLogic.openWidthDp(120f, 0.68f)
        assertEquals(long - short, 60f, 0.001f)
    }

    @Test fun chromeIsAddedToTheLabel() {
        // (2*16 + 17 + 26 + 18 + 10) design px = 103 design px = 70.04 dp at k 0.68
        val w = SidebarWidthLogic.openWidthDp(100f, 0.68f)
        assertEquals(157.8f, w, 0.01f)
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

    // Issue #331: Arabic is laid out right to left and shows translated labels; those must be measured.
    @Test fun arabicAndHebrewAreRtl() {
        assertTrue(SidebarWidthLogic.isRtl("ar"))
        assertTrue(SidebarWidthLogic.isRtl("he"))
        assertFalse(SidebarWidthLogic.isRtl("en"))
        assertFalse(SidebarWidthLogic.isRtl("de"))
    }

    @Test fun rtlMeasuresTheTranslatedLabels() {
        val out = SidebarWidthLogic.labelsToMeasure(listOf("Home", "Filme"), "ar") { "ar:$it" }
        assertEquals(listOf("ar:Home", "ar:Filme"), out)
    }

    @Test fun otherLanguagesKeepMeasuringTheKeys() {
        val out = SidebarWidthLogic.labelsToMeasure(listOf("Home", "Filme"), "en") { "translated:$it" }
        assertEquals(listOf("Home", "Filme"), out)
    }

    @Test fun barAtStartEdgeIsOnTheRightInRtl() {
        // Left position (the start edge) is the physical right edge in Arabic and Hebrew, and the left edge elsewhere
        assertEquals(true, SidebarWidthLogic.sideOnRight(barRight = false, rtl = true))
        assertEquals(false, SidebarWidthLogic.sideOnRight(barRight = false, rtl = false))
        assertEquals(false, SidebarWidthLogic.sideOnRight(barRight = true, rtl = true))
        assertEquals(true, SidebarWidthLogic.sideOnRight(barRight = true, rtl = false))
    }

    /** T-396: the shade behind a text starts at the side of the text. */
    @Test fun shadeStartsAtTheText() {
        val stops = listOf(0f to "dark", 0.75f to "light")
        assertEquals(stops, SidebarWidthLogic.sideStops(stops, rtl = false))
        assertEquals(listOf(0.25f to "light", 1f to "dark"), SidebarWidthLogic.sideStops(stops, rtl = true))
    }
}
