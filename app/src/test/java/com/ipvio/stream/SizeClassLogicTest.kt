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

    @Test fun touchMinInAppDpIsZeroOnTv() {
        assertEquals(0, SizeClassLogic.touchMinAppDp(SizeClass.TV, 0.72f))
        assertEquals(0, SizeClassLogic.touchMinAppDp(SizeClass.TV, 1f))
        assertEquals(0, SizeClassLogic.touchMinAppDp(SizeClass.TV, 2f))
    }

    @Test fun touchMinInAppDpGivesFortyEightRealDpOnPhone() {
        // Phone in landscape: the UI is drawn at 0.72, so 67 app dp are drawn as about 48 real dp
        val app = SizeClassLogic.touchMinAppDp(SizeClass.PHONE, 0.72f)
        assertEquals(67, app)
        assertTrue(app * 0.72f >= 48f)
    }

    @Test fun touchMinInAppDpFollowsTheFactor() {
        assertEquals(48, SizeClassLogic.touchMinAppDp(SizeClass.TABLET, 1f))
        assertEquals(57, SizeClassLogic.touchMinAppDp(SizeClass.PHONE, 0.85f))
        // A large tablet scaled up (factor above 1) needs fewer app dp for the same real size
        assertEquals(37, SizeClassLogic.touchMinAppDp(SizeClass.TABLET, 1.3f))
        for (f in listOf(0.72f, 0.8f, 0.85f, 0.9f, 1f, 1.15f, 1.3f, 2f))
            assertTrue(SizeClassLogic.touchMinAppDp(SizeClass.PHONE, f) * f >= 47.99f)
    }

    @Test fun touchMinInAppDpGuardsABadFactor() {
        assertEquals(48, SizeClassLogic.touchMinAppDp(SizeClass.PHONE, 0f))
        assertEquals(48, SizeClassLogic.touchMinAppDp(SizeClass.PHONE, -1f))
    }
}
