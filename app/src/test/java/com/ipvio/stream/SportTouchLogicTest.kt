package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-224k: touch decisions of the sports hub; TV keeps today's behaviour. */
class SportTouchLogicTest {
    @Test fun tapJumpsOnlyOnTouchWithAChannel() {
        assertTrue(SportTouchLogic.alertTapJumps(touch = true, hasTarget = true))
        assertFalse(SportTouchLogic.alertTapJumps(touch = true, hasTarget = false))
        assertFalse(SportTouchLogic.alertTapJumps(touch = false, hasTarget = true))
    }

    @Test fun hintKeepsTheTvTextAndUsesTapOnTouch() {
        assertEquals("OK: Zum Spiel", SportTouchLogic.alertHint(false))
        assertEquals("Tippen: zum Spiel", SportTouchLogic.alertHint(true))
    }

    @Test fun actionRowAndNewsScrollOnTouchOnly() {
        assertTrue(SportTouchLogic.actionRowScrolls(true)); assertFalse(SportTouchLogic.actionRowScrolls(false))
        assertTrue(SportTouchLogic.newsScrolls(true)); assertFalse(SportTouchLogic.newsScrolls(false))
    }

    // T-390
    @Test fun onlyAPhoneHeldUprightIsNarrow() {
        assertFalse(SportTouchLogic.narrow(960, 1f))       // TV
        assertFalse(SportTouchLogic.narrow(850, 0.72f))    // phone in landscape
        assertTrue(SportTouchLogic.narrow(392, 0.72f))
        assertFalse(SportTouchLogic.narrow(392, 0f))
    }

    @Test fun narrowScreensShowHalfAsManyCardsButAtLeastTwo() {
        assertEquals(4, SportTouchLogic.columns(4, narrow = false))
        assertEquals(listOf(2, 3, 2), listOf(4, 6, 2).map { SportTouchLogic.columns(it, narrow = true) })
    }

    @Test
    fun gameOpensNextToTheListOnlyOnATabletHeldSideways() {
        val f = ThemeMath.uiFactor(0, 1280, 800)
        org.junit.Assert.assertTrue(SportTouchLogic.split(SizeClass.TABLET, 1280 / f - 90, 800 / f))
        org.junit.Assert.assertFalse("upright", SportTouchLogic.split(SizeClass.TABLET, 870f, 1450f))
        org.junit.Assert.assertFalse("split screen", SportTouchLogic.split(SizeClass.TABLET, 640f, 600f))
        org.junit.Assert.assertFalse(SportTouchLogic.split(SizeClass.PHONE, 1180f, 540f))
        org.junit.Assert.assertFalse(SportTouchLogic.split(SizeClass.TV, 960f, 540f))
    }
}
