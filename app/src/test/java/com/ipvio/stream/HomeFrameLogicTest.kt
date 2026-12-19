package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeFrameLogicTest {
    @Test fun heroCacheIsSmallerOnAWeakDevice() {
        assertEquals(2, HomeFrameLogic.heroCacheSize(false))
        assertEquals(1, HomeFrameLogic.heroCacheSize(true))
    }

    @Test fun heroKeyChangesWithEveryPixelInput() {
        val k = HomeFrameLogic.heroKey("u", 1920, 600, 1)
        assertNotEquals(k, HomeFrameLogic.heroKey("v", 1920, 600, 1))
        assertNotEquals(k, HomeFrameLogic.heroKey("u", 1280, 600, 1))
        assertNotEquals(k, HomeFrameLogic.heroKey("u", 1920, 500, 1))
        assertNotEquals(k, HomeFrameLogic.heroKey("u", 1920, 600, 2))
        assertEquals(k, HomeFrameLogic.heroKey("u", 1920, 600, 1))
    }

    @Test fun heroKeyDiffersFromBillboardKey() {
        assertNotEquals(HomeFrameLogic.heroKey("u", 100, 50, 1), BillboardBakeLogic.cacheKey("u", 100, 50, false, true, 0f, 1))
    }

    @Test fun hardwareCopyNeedsApi26AndTheSwitch() {
        assertFalse(HomeFrameLogic.hardwareCopy(25, true))
        assertTrue(HomeFrameLogic.hardwareCopy(26, true))
        assertTrue(HomeFrameLogic.hardwareCopy(34, true))
        assertFalse(HomeFrameLogic.hardwareCopy(34, false))
    }

    @Test fun cardUnderlayGoesOnlyUnderALoadedPoster() {
        assertTrue(HomeFrameLogic.underlayVisible(live = false, loaded = false, lean = true))
        assertFalse(HomeFrameLogic.underlayVisible(live = false, loaded = true, lean = true))
        assertTrue(HomeFrameLogic.underlayVisible(live = false, loaded = true, lean = false))
    }

    @Test fun liveLogoKeepsItsUnderlay() {
        assertTrue(HomeFrameLogic.underlayVisible(live = true, loaded = true, lean = true))
    }

    @Test fun parallaxIsZeroWithoutMotionOrScroll() {
        assertEquals(0f, HomeFrameLogic.parallaxPx(500, true), 0f)
        assertEquals(0f, HomeFrameLogic.parallaxPx(0, false), 0f)
        assertEquals(0f, HomeFrameLogic.parallaxPx(-10, false), 0f)
        assertEquals(200f, HomeFrameLogic.parallaxPx(500, false), 0.001f)
    }

    @Test fun stripNeverExceedsTheHero() {
        assertEquals(0f, HomeFrameLogic.stripPx(-5f, 600f), 0f)
        assertEquals(120f, HomeFrameLogic.stripPx(120f, 600f), 0f)
        assertEquals(600f, HomeFrameLogic.stripPx(900f, 600f), 0f)
        assertEquals(0f, HomeFrameLogic.stripPx(10f, -1f), 0f)
    }
}
