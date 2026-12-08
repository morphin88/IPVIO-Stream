package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SizeClassLogicTest {
    @Test fun tvStaysTvWhateverTheWidth() {
        // Fire TV 1080p reports about 960 to 1280 dp, a 4K TV more: never a tablet
        for (sw in listOf(540, 600, 720, 960, 1280, 1920, 2160))
            assertEquals(SizeClass.TV, SizeClassLogic.of(false, sw))
    }

    @Test fun touchDeviceBelow600IsPhone() {
        assertEquals(SizeClass.PHONE, SizeClassLogic.of(true, 360))
        assertEquals(SizeClass.PHONE, SizeClassLogic.of(true, 411))
        assertEquals(SizeClass.PHONE, SizeClassLogic.of(true, 599))
    }

    @Test fun touchDeviceFrom600IsTablet() {
        assertEquals(SizeClass.TABLET, SizeClassLogic.of(true, 600))
        assertEquals(SizeClass.TABLET, SizeClassLogic.of(true, 800))
        assertEquals(SizeClass.TABLET, SizeClassLogic.of(true, 1280))
    }

    @Test fun touchMinimumOnlyOnTouchClasses() {
        assertEquals(0, SizeClassLogic.touchMinDp(SizeClass.TV))
        assertEquals(48, SizeClassLogic.touchMinDp(SizeClass.TABLET))
        assertEquals(48, SizeClassLogic.touchMinDp(SizeClass.PHONE))
    }

    @Test fun isTouchMatchesClass() {
        assertFalse(SizeClassLogic.isTouch(SizeClass.TV))
        assertTrue(SizeClassLogic.isTouch(SizeClass.TABLET))
        assertTrue(SizeClassLogic.isTouch(SizeClass.PHONE))
    }
}
