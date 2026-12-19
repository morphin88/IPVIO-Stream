package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HeroSlideLogicTest {
    private val u1 = 10_000L

    @Test fun waits_for_u1_and_20_seconds() {
        assertFalse(HeroSlideLogic.running(50_000, 0, 0))
        assertFalse(HeroSlideLogic.running(29_999, u1, 0))
        assertTrue(HeroSlideLogic.running(30_000, u1, 0))
    }

    @Test fun stops_two_minutes_after_its_start_without_a_key() {
        assertTrue(HeroSlideLogic.running(30_000 + 119_999, u1, 0))
        assertFalse(HeroSlideLogic.running(30_000 + 120_000, u1, 0))
    }

    @Test fun stops_two_minutes_after_the_last_key() {
        assertTrue(HeroSlideLogic.running(200_000 + 119_999, u1, 200_000))
        assertFalse(HeroSlideLogic.running(200_000 + 120_000, u1, 200_000))
    }

    @Test fun a_key_before_the_start_does_not_shorten_the_run() {
        assertFalse(HeroSlideLogic.running(20_000, u1, 15_000))
        assertTrue(HeroSlideLogic.running(30_000 + 119_999, u1, 15_000))
    }

    @Test fun a_key_after_a_stop_runs_it_again() {
        assertFalse(HeroSlideLogic.running(300_000, u1, 0))
        assertTrue(HeroSlideLogic.running(300_000, u1, 299_000))
    }

    @Test fun due_follows_seconds_per_slide_and_zero_is_off() {
        assertFalse(HeroSlideLogic.due(8_999, 0, 9))
        assertTrue(HeroSlideLogic.due(9_000, 0, 9))
        assertFalse(HeroSlideLogic.due(1_000_000, 0, 0))
    }

    @Test fun picture_is_cut_below_tier_2_and_with_motion_off() {
        assertEquals(0, HeroSlideLogic.fadeMs(0, 1))
        assertEquals(0, HeroSlideLogic.fadeMs(1, 2))
        assertEquals(0, HeroSlideLogic.fadeMs(2, 0))
        assertEquals(300, HeroSlideLogic.fadeMs(2, 1))
        assertTrue(HeroSlideLogic.FADE_MS <= 300)
    }

    @Test fun t320aSlideChangeWaitsAfterAKeyOnlyWhenTheBitIsOn() {
        assertTrue(HeroSlideLogic.pausedByKeys(10_000L, 8_000L, true))
        assertFalse(HeroSlideLogic.pausedByKeys(10_000L, 8_000L, false))
        assertFalse(HeroSlideLogic.pausedByKeys(20_000L, 8_000L, true))
        assertFalse(HeroSlideLogic.pausedByKeys(10_000L, 0L, true))
        assertFalse(HeroSlideLogic.pausedByKeys(8_000L + HeroSlideLogic.KEY_PAUSE_MS, 8_000L, true))
    }
}
