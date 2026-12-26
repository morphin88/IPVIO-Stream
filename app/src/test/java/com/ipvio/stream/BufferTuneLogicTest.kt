package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-379e: byte limit raise for high bitrate streams and the live edge offset. */
class BufferTuneLogicTest {
    private val MB = 1024L * 1024L
    private val heap = 256L * MB

    @Test fun heapCapIsAFifthOfTheHeapAndAtMost64Mb() {
        assertEquals(heap / 100 * 20, BufferTuneLogic.heapCap(heap))
        assertEquals(64L * MB, BufferTuneLogic.heapCap(1024L * MB))
        assertEquals(0L, BufferTuneLogic.heapCap(0L))
    }

    @Test fun announcedBitrateSumsVideoAndAudioAndIgnoresUnknown() {
        assertEquals(25_128_000L, BufferTuneLogic.announcedBps(listOf(25_000_000, 128_000)))
        assertEquals(0L, BufferTuneLogic.announcedBps(listOf(-1, 0)))
        assertEquals(BufferTuneLogic.MAX_BITRATE_BPS, BufferTuneLogic.announcedBps(listOf(Int.MAX_VALUE, Int.MAX_VALUE)))
    }

    @Test fun measuredBitrateNeedsTwoSecondsBuffered() {
        assertEquals(0L, BufferTuneLogic.measuredBps(10L * MB, 1_999_999L))
        assertEquals(0L, BufferTuneLogic.measuredBps(0L, 5_000_000L))
        // 14 MiB over 4.5 s = about 26.1 Mbit/s
        val m = BufferTuneLogic.measuredBps(14L * MB, 4_500_000L)
        assertTrue(m.toString(), m in 26_000_000L..26_500_000L)
    }

    @Test fun bitrateIsTheLargerValue() {
        assertEquals(30_000_000L, BufferTuneLogic.bitrateBps(10_000_000L, 30_000_000L))
        assertEquals(10_000_000L, BufferTuneLogic.bitrateBps(10_000_000L, 0L))
        assertEquals(0L, BufferTuneLogic.bitrateBps(-1L, -5L))
    }

    @Test fun fourKStreamOnTierZeroKeepsItsMinimumSeconds() {
        // tier 0: 10 s minimum, 14 MB plan, 256 MB heap; 25 Mbit/s needs 31.25 MB for 10 s, 37.5 MB with headroom
        val limit = BufferTuneLogic.limit(14 * 1024 * 1024, 10_000_000L, 25_000_000L, heap)
        assertEquals(BufferTuneLogic.wantedBytes(10_000_000L, 25_000_000L), limit)
        assertTrue(limit > 14L * MB && limit <= BufferTuneLogic.heapCap(heap))
    }

    @Test fun veryHighBitrateIsCappedByTheHeap() {
        val limit = BufferTuneLogic.limit(14 * 1024 * 1024, 10_000_000L, 80_000_000L, heap)
        assertEquals(BufferTuneLogic.heapCap(heap), limit)
    }

    @Test fun smallHeapNeverGoesBelowThePlan() {
        // 64 MB heap: cap 12.8 MB, plan 14 MB -> the plan stays
        assertEquals(14L * MB, BufferTuneLogic.limit(14 * 1024 * 1024, 10_000_000L, 25_000_000L, 64L * MB))
    }

    @Test fun lowBitrateStreamIsUnchanged() {
        // 4 Mbit/s for 10 s = 6 MB < plan: the limit is the plan (no raise)
        assertEquals(14L * MB, BufferTuneLogic.limit(14 * 1024 * 1024, 10_000_000L, 4_000_000L, heap))
    }

    @Test fun noRaiseWithoutPlanLimitOrBitrate() {
        assertEquals(0L, BufferTuneLogic.limit(-1, 10_000_000L, 25_000_000L, heap))
        assertEquals(0L, BufferTuneLogic.limit(14 * 1024 * 1024, 10_000_000L, 0L, heap))
        assertEquals(0L, BufferTuneLogic.limit(14 * 1024 * 1024, 0L, 25_000_000L, heap))
    }

    @Test fun loadingGoesOnPastTheByteLimitOnlyBelowTheMinimumAndBelowTheRaisedLimit() {
        val min = 10_000_000L
        val limit = 37L * MB
        assertTrue(BufferTuneLogic.keepLoading(false, 4_000_000L, min, 14L * MB, limit))
        assertFalse(BufferTuneLogic.keepLoading(false, 10_000_000L, min, 14L * MB, limit))   // minimum reached
        assertFalse(BufferTuneLogic.keepLoading(false, 8_000_000L, min, 37L * MB, limit))    // raised limit reached
        assertFalse(BufferTuneLogic.keepLoading(false, 4_000_000L, min, 14L * MB, 0L))       // no raise
        assertTrue(BufferTuneLogic.keepLoading(true, 40_000_000L, min, 99L * MB, 0L))         // the delegate wants more: unchanged
    }

    @Test fun lineText() {
        assertEquals("Buffer: byte limit raised to 37 MB for 25.0 Mbit/s", BufferTuneLogic.line(37L * MB, 25_000_000L))
    }

    // ---- live edge ----

    @Test fun nearEdgeUsesTheTargetOrAGuess() {
        assertTrue(LiveEdgeLogic.nearEdge(5_000L, -1L))
        assertTrue(LiveEdgeLogic.nearEdge(12_000L, -1L))
        assertFalse(LiveEdgeLogic.nearEdge(12_001L, -1L))
        assertTrue(LiveEdgeLogic.nearEdge(20_000L, 18_000L))
        assertFalse(LiveEdgeLogic.nearEdge(-1L, 18_000L))
    }

    @Test fun oneStallChangesNothingTwoRaiseTheOffset() {
        assertEquals(-1L, LiveEdgeLogic.offsetFor(0, 0L))
        assertEquals(-1L, LiveEdgeLogic.offsetFor(1, 8_000L))
        assertEquals(15_000L, LiveEdgeLogic.offsetFor(2, 4_000L))       // floor
        assertEquals(20_000L, LiveEdgeLogic.offsetFor(2, 14_000L))      // observed + 6 s
        assertEquals(26_000L, LiveEdgeLogic.offsetFor(4, 14_000L))      // two steps
        assertEquals(LiveEdgeLogic.MAX_MS, LiveEdgeLogic.offsetFor(40, 30_000L))
    }

    @Test fun memoryIsPerChannelAndSessionOnly() {
        val m = LiveEdgeLogic.Memory()
        m.note("a", 6_000L)
        assertEquals(-1L, m.offsetFor("a"))
        m.note("a", 9_000L)
        assertEquals(15_000L, m.offsetFor("a"))
        assertEquals(-1L, m.offsetFor("b"))
        m.clear()
        assertEquals(-1L, m.offsetFor("a"))
    }

    @Test fun memoryKeepsAtMost200Channels() {
        val m = LiveEdgeLogic.Memory()
        for (i in 0 until 250) { m.note("c$i", 5_000L); m.note("c$i", 5_000L) }
        assertEquals(-1L, m.offsetFor("c0"))
        assertEquals(15_000L, m.offsetFor("c249"))
    }

    @Test fun liveEdgeLineText() {
        assertEquals("Live: target offset 20 s for this channel (repeated stalls near the live edge)", LiveEdgeLogic.line(20_000L))
    }
}
