package com.ipvio.stream

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-222: rules of the player optimisation (progress tick, preview buffers). */
class PlayerTuningLogicTest {
    private val mb = 1024 * 1024

    @Test
    fun tickSkipsTheSaveWhenNothingChanged() {
        assertFalse(ProgressSaveLogic.tickSaveNeeded("u", 5_000L, 60_000L, "u", 5_000L, 60_000L))
    }

    @Test
    fun tickSavesWhenThePositionMoved() {
        assertTrue(ProgressSaveLogic.tickSaveNeeded("u", 5_000L, 60_000L, "u", 10_000L, 60_000L))
    }

    @Test
    fun tickSavesWhenTheDurationBecomesKnown() {
        assertTrue(ProgressSaveLogic.tickSaveNeeded("u", 5_000L, 0L, "u", 5_000L, 60_000L))
    }

    @Test
    fun tickSavesForAnotherStream() {
        assertTrue(ProgressSaveLogic.tickSaveNeeded("a", 5_000L, 60_000L, "b", 5_000L, 60_000L))
    }

    @Test
    fun firstTickAlwaysSaves() {
        assertTrue(ProgressSaveLogic.tickSaveNeeded("", -1L, -1L, "u", 1_000L, 0L))
    }

    @Test
    fun homePreviewKeepsItsValuesOnMediumAndHighTiers() {
        val before = intArrayOf(2_500, 8_000, 1_000, 1_500, 6 * mb)
        assertArrayEquals(before, PreviewBufferLogic.homePreview(1))
        assertArrayEquals(before, PreviewBufferLogic.homePreview(2))
    }

    @Test
    fun homePreviewIsSmallerOnLowRam() {
        assertArrayEquals(intArrayOf(2_500, 8_000, 1_000, 1_500, 4 * mb), PreviewBufferLogic.homePreview(0))
    }

    @Test
    fun secondPictureKeepsItsValuesOnMediumAndHighTiers() {
        for (tier in 1..2) {
            assertArrayEquals(intArrayOf(4_000, 15_000, 1_000, 2_000, -1), PreviewBufferLogic.secondStream(tier, false))
            assertArrayEquals(intArrayOf(3_000, 12_000, 1_000, 2_000, 4 * mb), PreviewBufferLogic.secondStream(tier, true))
        }
    }

    @Test
    fun secondPictureGetsAByteLimitOnLowRam() {
        assertArrayEquals(intArrayOf(4_000, 15_000, 1_000, 2_000, 6 * mb), PreviewBufferLogic.secondStream(0, false))
        assertArrayEquals(intArrayOf(3_000, 12_000, 1_000, 2_000, 4 * mb), PreviewBufferLogic.secondStream(0, true))
    }
}

/** T-222: retry levels and the source switch rule of the playback settings. */
class PlaybackTuningLogicTest {
    @Test
    fun normalLevelKeepsTheOldLimits() {
        assertEquals(3, PlaybackTuningLogic.errorRetries(PlaybackTuningLogic.NORMAL, live = false))
        assertEquals(50, PlaybackTuningLogic.errorRetries(PlaybackTuningLogic.NORMAL, live = true))
        assertEquals(2, PlaybackTuningLogic.watchdogTries(PlaybackTuningLogic.NORMAL))
    }

    @Test
    fun fewerAndMoreChangeTheLimits() {
        assertEquals(1, PlaybackTuningLogic.errorRetries(PlaybackTuningLogic.FEWER, false))
        assertEquals(20, PlaybackTuningLogic.errorRetries(PlaybackTuningLogic.FEWER, true))
        assertEquals(1, PlaybackTuningLogic.watchdogTries(PlaybackTuningLogic.FEWER))
        assertEquals(6, PlaybackTuningLogic.errorRetries(PlaybackTuningLogic.MORE, false))
        assertEquals(100, PlaybackTuningLogic.errorRetries(PlaybackTuningLogic.MORE, true))
        assertEquals(4, PlaybackTuningLogic.watchdogTries(PlaybackTuningLogic.MORE))
    }

    @Test
    fun unknownStoredLevelCountsAsNormal() {
        assertEquals(PlaybackTuningLogic.NORMAL, PlaybackTuningLogic.clamp(-1))
        assertEquals(PlaybackTuningLogic.NORMAL, PlaybackTuningLogic.clamp(7))
        assertEquals(3, PlaybackTuningLogic.errorRetries(9, false))
    }

    @Test
    fun moviesSwitchSourceAsBefore() {
        assertTrue(PlaybackTuningLogic.mayFallback(autoFallback = true, liveFallback = false, live = false, archive = false))
        assertFalse(PlaybackTuningLogic.mayFallback(autoFallback = false, liveFallback = true, live = false, archive = false))
    }

    @Test
    fun liveSwitchesOnlyWhenBothSwitchesAreOn() {
        assertFalse(PlaybackTuningLogic.mayFallback(autoFallback = true, liveFallback = false, live = true, archive = false))
        assertFalse(PlaybackTuningLogic.mayFallback(autoFallback = false, liveFallback = true, live = true, archive = false))
        assertTrue(PlaybackTuningLogic.mayFallback(autoFallback = true, liveFallback = true, live = true, archive = false))
    }

    @Test
    fun archiveShowsOfALiveChannelNeverSwitchAsLive() {
        assertFalse(PlaybackTuningLogic.mayFallback(autoFallback = true, liveFallback = true, live = true, archive = true))
    }

    @Test
    fun secondPictureFillsItsMinimumFirstOnlyForPipOnLowRam() {
        assertTrue(PreviewBufferLogic.secondStreamTimeFirst(0, small = false))
        assertFalse(PreviewBufferLogic.secondStreamTimeFirst(0, small = true))
        assertFalse(PreviewBufferLogic.secondStreamTimeFirst(1, small = false))
        assertFalse(PreviewBufferLogic.secondStreamTimeFirst(2, small = false))
    }
}
