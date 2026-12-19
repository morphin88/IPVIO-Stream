package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-269: buffer reserve after a seek or a rebuffer of on-demand playback. */
class VodBufferLogicTest {
    private val mb = 1024L * 1024
    private val maxUs = 25_000_000L

    @Test fun reserve_afterSeek_isFiveSeconds() {
        assertEquals(5_000_000L, VodBufferLogic.reserveUs(onDemand = true, started = true, playWhenReady = true, rebuffering = false, maxBufferUs = maxUs))
    }

    @Test fun reserve_afterRebuffer_isTenSeconds() {
        assertEquals(10_000_000L, VodBufferLogic.reserveUs(onDemand = true, started = true, playWhenReady = true, rebuffering = true, maxBufferUs = maxUs))
    }

    @Test fun reserve_live_isZero() {
        assertEquals(0L, VodBufferLogic.reserveUs(onDemand = false, started = true, playWhenReady = true, rebuffering = false, maxBufferUs = maxUs))
        assertEquals(0L, VodBufferLogic.reserveUs(onDemand = false, started = true, playWhenReady = true, rebuffering = true, maxBufferUs = maxUs))
    }

    @Test fun reserve_firstStart_isZero() {
        assertEquals(0L, VodBufferLogic.reserveUs(onDemand = true, started = false, playWhenReady = true, rebuffering = false, maxBufferUs = maxUs))
        assertEquals(0L, VodBufferLogic.reserveUs(onDemand = true, started = false, playWhenReady = true, rebuffering = true, maxBufferUs = maxUs))
    }

    @Test fun reserve_paused_isZero() {
        assertEquals(0L, VodBufferLogic.reserveUs(onDemand = true, started = true, playWhenReady = false, rebuffering = false, maxBufferUs = maxUs))
        assertEquals(0L, VodBufferLogic.reserveUs(onDemand = true, started = true, playWhenReady = false, rebuffering = true, maxBufferUs = maxUs))
    }

    @Test fun reserve_neverAboveMaxBuffer() {
        assertEquals(8_000_000L, VodBufferLogic.reserveUs(true, true, true, true, 8_000_000L))
        assertEquals(5_000_000L, VodBufferLogic.reserveUs(true, true, true, false, 8_000_000L))
        // unknown maximum: the wanted value stays
        assertEquals(10_000_000L, VodBufferLogic.reserveUs(true, true, true, true, 0L))
    }

    @Test fun byteCap_ownLimitOrDefault() {
        assertEquals(14 * mb, VodBufferLogic.byteCap((14 * mb).toInt()))
        assertEquals(VodBufferLogic.UNLIMITED_BYTE_CAP, VodBufferLogic.byteCap(-1))
        assertEquals(VodBufferLogic.UNLIMITED_BYTE_CAP, VodBufferLogic.byteCap(0))
    }

    @Test fun met_noReserveAlwaysMet() {
        assertTrue(VodBufferLogic.reserveMet(0L, 0L, 1f, 0L, 14 * mb))
    }

    @Test fun met_waitsForFiveSeconds() {
        assertFalse(VodBufferLogic.reserveMet(5_000_000L, 4_900_000L, 1f, 1 * mb, 14 * mb))
        assertTrue(VodBufferLogic.reserveMet(5_000_000L, 5_000_000L, 1f, 1 * mb, 14 * mb))
    }

    @Test fun met_scaledByPlaybackSpeed() {
        // at 2x, 5 s of playout are 10 s of media
        assertFalse(VodBufferLogic.reserveMet(5_000_000L, 9_000_000L, 2f, 1 * mb, 14 * mb))
        assertTrue(VodBufferLogic.reserveMet(5_000_000L, 10_000_000L, 2f, 1 * mb, 14 * mb))
        // at 0.5x, 5 s of playout are 2.5 s of media
        assertTrue(VodBufferLogic.reserveMet(5_000_000L, 2_500_000L, 0.5f, 1 * mb, 14 * mb))
        assertFalse(VodBufferLogic.reserveMet(5_000_000L, 2_000_000L, 0.5f, 1 * mb, 14 * mb))
    }

    @Test fun met_byteBudgetEndsTheWait() {
        // 100 Mbit/s remux on a 14 MB buffer: about 1 s fits, the 5 s reserve cannot be reached
        assertTrue(VodBufferLogic.reserveMet(5_000_000L, 1_000_000L, 1f, 14 * mb, 14 * mb))
        assertTrue(VodBufferLogic.reserveMet(10_000_000L, 0L, 1f, 15 * mb, 14 * mb))
        assertFalse(VodBufferLogic.reserveMet(5_000_000L, 1_000_000L, 1f, 14 * mb - 1, 14 * mb))
    }

    @Test fun met_invalidSpeedCountsAsNormal() {
        assertFalse(VodBufferLogic.reserveMet(5_000_000L, 4_000_000L, 0f, 0L, 14 * mb))
        assertTrue(VodBufferLogic.reserveMet(5_000_000L, 5_000_000L, 0f, 0L, 14 * mb))
    }

    @Test fun capWithoutLimit_usesDefaultBudget() {
        val cap = VodBufferLogic.byteCap(-1)
        assertFalse(VodBufferLogic.reserveMet(5_000_000L, 1_000_000L, 1f, cap - 1, cap))
        assertTrue(VodBufferLogic.reserveMet(5_000_000L, 1_000_000L, 1f, cap, cap))
    }

    @Test fun startedFor_newPeriodIsNotStarted() {
        val first = Any()
        assertFalse(VodBufferLogic.startedFor(null, first))
        assertTrue(VodBufferLogic.startedFor(first, first))
        // next episode on a player that was not idle: another period id, first start keeps the short threshold
        assertFalse(VodBufferLogic.startedFor(first, Any()))
        assertEquals(0L, VodBufferLogic.reserveUs(true, VodBufferLogic.startedFor(first, Any()), true, false, 20_000_000L))
        assertEquals(5_000_000L, VodBufferLogic.reserveUs(true, VodBufferLogic.startedFor(first, first), true, false, 20_000_000L))
    }

    @Test fun startedFor_equalIdsCount() {
        assertTrue(VodBufferLogic.startedFor("p1", "p1"))
        assertFalse(VodBufferLogic.startedFor("p1", null))
    }
}
