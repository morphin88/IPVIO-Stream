package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirstStartTouchLogicTest {
    private val touch = listOf(SizeClass.PHONE, SizeClass.TABLET)

    @Test fun addPlaylistKeepsTheDensityOnEveryClass() {
        for (c in SizeClass.values()) for (compact in listOf(true, false))
            assertEquals(1f, FirstStartTouchLogic.addPlaylistDensity(c, compact), 0f)
    }

    @Test fun backButtonOnlyOnTouch() {
        assertFalse(FirstStartTouchLogic.showBackButton(SizeClass.TV))
        for (c in touch) assertTrue(FirstStartTouchLogic.showBackButton(c))
    }

    @Test fun headerScrollsOnlyOnTouch() {
        assertFalse(FirstStartTouchLogic.headerScrollsWithList(SizeClass.TV))
        for (c in touch) assertTrue(FirstStartTouchLogic.headerScrollsWithList(c))
    }

    @Test fun loadingColumnScrollsOnlyOnTouch() {
        assertFalse(FirstStartTouchLogic.loadingColumnScrolls(SizeClass.TV))
        for (c in touch) assertTrue(FirstStartTouchLogic.loadingColumnScrolls(c))
    }
}
