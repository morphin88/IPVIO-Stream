package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Issue 10: picture area for fit / crop / stretch on a 1920 × 1080 screen. */
class AspectLogicTest {
    @Test fun fourThree_fitHasSideBars_cropFillsWidth() {
        assertEquals(1440 to 1080, AspectLogic.box(0, 4f / 3f, 1920, 1080))
        assertEquals(1920 to 1440, AspectLogic.box(1, 4f / 3f, 1920, 1080))
        assertEquals(1920 to 1080, AspectLogic.box(2, 4f / 3f, 1920, 1080))
    }

    @Test fun cinema_fitHasTopBars_cropFillsHeight() {
        assertEquals(1920 to 800, AspectLogic.box(0, 2.4f, 1920, 1080))
        assertEquals(2592 to 1080, AspectLogic.box(1, 2.4f, 1920, 1080))
    }

    @Test fun unknownRatio_fillsScreen() = assertEquals(1920 to 1080, AspectLogic.box(1, 0f, 1920, 1080))

    @Test fun sameShape() {
        assertTrue(AspectLogic.sameShape(16f / 9f, 16f / 9f))
        assertFalse(AspectLogic.sameShape(4f / 3f, 16f / 9f))
        assertFalse(AspectLogic.sameShape(0f, 16f / 9f))
    }

    @Test fun box169_isTheLargestSixteenByNineAreaOnAnyScreen() {
        assertEquals(1920 to 1080, AspectLogic.box169(1920, 1080))
        assertEquals(1440 to 810, AspectLogic.box169(2560, 810))   // wider screen: bars at the sides
        assertEquals(1600 to 900, AspectLogic.box169(1600, 1000))  // taller screen (16:10): bars above and below
    }

    @Test fun original_keepsTheOwnPixelSize_neverEnlargesAndShrinksToFit() {
        assertEquals(720 to 576, AspectLogic.original(720, 576, 1f, 1920, 1080))
        assertEquals(1024 to 576, AspectLogic.original(720, 576, 1.4222f, 1920, 1080))   // 4:3 pixel shape
        assertEquals(1920 to 1080, AspectLogic.original(3840, 2160, 1f, 1920, 1080))
        assertEquals(1920 to 1080, AspectLogic.original(0, 0, 1f, 1920, 1080))
    }
}
