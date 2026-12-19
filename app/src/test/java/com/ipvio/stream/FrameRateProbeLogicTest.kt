package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-270: frame rate from the timestamps of the first frames. */
class FrameRateProbeLogicTest {
    private fun frames(n: Int, gapUs: (Int) -> Long, start: Long = 1_000_000L): LongArray {
        val t = LongArray(n)
        t[0] = start
        for (i in 1 until n) t[i] = t[i - 1] + gapUs(i)
        return t
    }

    private fun feed(s: FrameRateProbeState, t: LongArray): Boolean {
        var produced = false
        for (x in t) if (s.onFrame(x)) produced = true
        return produced
    }

    @Test fun twentyFiveFramesPerSecond() {
        assertEquals(25f, FrameRateProbeLogic.estimate(frames(16, { 40_000L })), 0f)
    }

    @Test fun fiftyFramesPerSecond() {
        assertEquals(50f, FrameRateProbeLogic.estimate(frames(16, { 20_000L })), 0f)
    }

    @Test fun sixtyAndTwentyFourAndThirty() {
        assertEquals(60f, FrameRateProbeLogic.estimate(frames(16, { if (it % 3 == 0) 16_667L else 16_666L })), 0f)
        assertEquals(24f, FrameRateProbeLogic.estimate(frames(16, { 41_667L })), 0f)
        assertEquals(30f, FrameRateProbeLogic.estimate(frames(16, { if (it % 3 == 0) 33_334L else 33_333L })), 0f)
    }

    @Test fun twentyNineNineSevenIsNotThirty() {
        // 90 kHz clock: 3003 ticks = 33366.7 us
        assertEquals(29.97f, FrameRateProbeLogic.estimate(frames(16, { if (it % 3 == 0) 33_367L else 33_366L })), 0f)
    }

    @Test fun fiftyNineNineFourIsNotSixty() {
        assertEquals(59.94f, FrameRateProbeLogic.estimate(frames(16, { if (it % 3 == 0) 16_684L else 16_683L })), 0f)
    }

    @Test fun twentyThreeNineSevenSix() {
        assertEquals(23.976f, FrameRateProbeLogic.estimate(frames(16, { if (it % 2 == 0) 41_708L else 41_709L })), 0f)
    }

    @Test fun alternatingGapsOfAFiftyFpsChannelStillGiveFifty() {
        // The case Media3's estimator (1 ms limit) cannot match: 17 ms and 23 ms in turn, average 20 ms.
        val t = frames(16, { if (it % 2 == 0) 17_000L else 23_000L })
        // 8 gaps of 17 ms and 7 of 23 ms: 49.5 fps raw, within 1.5 % of 50
        assertEquals(49.5, FrameRateProbeLogic.fromTimes(t), 0.1)
        assertEquals(50f, FrameRateProbeLogic.snap(FrameRateProbeLogic.fromTimes(t)), 0f)
    }

    @Test fun jitterOfAFewMillisecondsKeepsTheRate() {
        val jitter = longArrayOf(1_500, -1_200, 800, -1_700, 1_000, -600, 1_400, -1_300, 500, -900, 1_100, -1_000, 700, -400, 900)
        val t = frames(16, { 40_000L + jitter[it - 1] })
        assertEquals(25f, FrameRateProbeLogic.estimate(t), 0f)
    }

    @Test fun oneDroppedFrameIsLeftOut() {
        // gap 6 is twice the others (a lost frame): leaving it out keeps 25 fps instead of about 23.6
        val t = frames(16, { if (it == 6) 80_000L else 40_000L })
        assertEquals(25f, FrameRateProbeLogic.estimate(t), 0f)
    }

    @Test fun tooFewFramesGiveNothing() {
        assertEquals(-1.0, FrameRateProbeLogic.fromTimes(frames(2, { 40_000L })), 0.0)
        assertEquals(0f, FrameRateProbeLogic.estimate(LongArray(0)), 0f)
        val s = FrameRateProbeState()
        for (x in frames(15, { 40_000L })) assertFalse(s.onFrame(x))
        assertFalse(s.done)
        assertEquals(0f, s.fps, 0f)
    }

    @Test fun irregularTimestampsAreNotTrusted() {
        // gaps 10, 70, 15, 90, ... : fewer than two thirds are near the median, so no rate (no wrong display mode)
        val t = frames(16, { if (it % 2 == 0) 10_000L else 70_000L + it * 1_000L })
        assertEquals(0f, FrameRateProbeLogic.estimate(t), 0f)
    }

    @Test fun nonRisingTimestampsGiveNothing() {
        assertEquals(-1.0, FrameRateProbeLogic.fromTimes(longArrayOf(0, 40_000, 40_000, 80_000)), 0.0)
    }

    @Test fun ratesOutsideTheStandardListAreNotSnapped() {
        assertEquals(0f, FrameRateProbeLogic.snap(15.0), 0f)
        assertEquals(0f, FrameRateProbeLogic.snap(27.0), 0f)
        assertEquals(0f, FrameRateProbeLogic.snap(-1.0), 0f)
        assertEquals(0f, FrameRateProbeLogic.snap(Double.NaN), 0f)
        // within 1.5 % is snapped
        assertEquals(25f, FrameRateProbeLogic.snap(25.2), 0f)
        assertEquals(60f, FrameRateProbeLogic.snap(60.4), 0f)
        assertEquals(59.94f, FrameRateProbeLogic.snap(59.7), 0f)
    }

    @Test fun twentyFourIsNotSnappedToTwentyFive() {
        assertEquals(24f, FrameRateProbeLogic.snap(24.2), 0f)
        assertEquals(25f, FrameRateProbeLogic.snap(24.9), 0f)
    }

    @Test fun stateGivesTheRateAfterSixteenFrames() {
        val s = FrameRateProbeState()
        val t = frames(16, { 20_000L })
        for (i in 0 until 15) assertFalse(s.onFrame(t[i]))
        assertTrue(s.onFrame(t[15]))
        assertEquals(50f, s.fps, 0f)
        assertTrue(s.done)
        // later frames change nothing
        assertFalse(s.onFrame(t[15] + 20_000L))
        assertEquals(50f, s.fps, 0f)
    }

    @Test fun aSeekBackStartsTheCollectionOver() {
        val s = FrameRateProbeState()
        val first = frames(10, { 40_000L }, start = 5_000_000L)
        feed(s, first)
        // jump back in time: the ten old frames must not count
        val after = frames(15, { 20_000L }, start = 1_000L)
        assertFalse(feed(s, after))
        assertFalse(s.done)
        assertTrue(s.onFrame(after.last() + 20_000L))
        assertEquals(50f, s.fps, 0f)
    }

    @Test fun repeatedTimestampStartsOver() {
        val s = FrameRateProbeState()
        s.onFrame(1_000_000L)
        s.onFrame(1_040_000L)
        s.onFrame(1_040_000L)   // same time again: restart with this frame
        val t = frames(15, { 40_000L }, start = 1_080_000L)
        var produced = false
        for (x in t) if (s.onFrame(x)) produced = true
        assertTrue(produced)
        assertEquals(25f, s.fps, 0f)
    }

    @Test fun irregularStreamGivesUpAfterTheLastWindow() {
        val s = FrameRateProbeState()
        var t = 0L
        var n = 0
        var produced = false
        // endless irregular timestamps
        while (!s.done && n < 1000) {
            t += if (n % 2 == 0) 10_000L else 70_000L + n * 100L
            produced = s.onFrame(t) || produced
            n++
        }
        assertTrue(s.gaveUp)
        assertTrue(produced)
        assertEquals(0f, s.fps, 0f)
        assertEquals(FrameRateProbeLogic.FRAMES * FrameRateProbeLogic.MAX_WINDOWS, n)
    }

    @Test fun aLaterWindowCanStillSucceed() {
        val s = FrameRateProbeState()
        // first window irregular, second clean 50 fps
        var t = 0L
        for (i in 0 until FrameRateProbeLogic.FRAMES) { t += if (i % 2 == 0) 10_000L else 90_000L; s.onFrame(t) }
        assertFalse(s.done)
        var produced = false
        for (i in 0 until FrameRateProbeLogic.FRAMES) { t += 20_000L; produced = s.onFrame(t) || produced }
        assertTrue(produced)
        assertEquals(50f, s.fps, 0f)
    }

    @Test fun resetForgetsTheAnswer() {
        val s = FrameRateProbeState()
        feed(s, frames(16, { 40_000L }))
        assertEquals(25f, s.fps, 0f)
        s.reset()
        assertFalse(s.done)
        assertEquals(0f, s.fps, 0f)
        feed(s, frames(16, { 20_000L }, start = 5L))
        assertEquals(50f, s.fps, 0f)
    }

    @Test fun gapsTextListsMilliseconds() {
        assertEquals("17.0 23.0", FrameRateProbeLogic.gapsText(longArrayOf(0, 17_000, 40_000)))
    }

    @Test fun reapply_onlyWithARateAndTheSettingAndAndroid11() {
        assertTrue(FrameRateProbeLogic.reapply(25f, autoFps = true, sdk = 30))
        assertTrue(FrameRateProbeLogic.reapply(59.94f, autoFps = true, sdk = 34))
        assertFalse(FrameRateProbeLogic.reapply(0f, autoFps = true, sdk = 34))
        assertFalse(FrameRateProbeLogic.reapply(25f, autoFps = false, sdk = 34))
        assertFalse(FrameRateProbeLogic.reapply(25f, autoFps = true, sdk = 29))
    }

    @Test fun probeAllowed_onlyForUndeclaredRateAtNormalSpeed() {
        assertTrue(FrameRateProbeLogic.probeAllowed(0f, 1f))
        assertTrue(FrameRateProbeLogic.probeAllowed(-1f, 1f))
        assertFalse(FrameRateProbeLogic.probeAllowed(25f, 1f))
        assertFalse(FrameRateProbeLogic.probeAllowed(0f, 1.25f))
        assertFalse(FrameRateProbeLogic.probeAllowed(0f, 2f))
        assertFalse(FrameRateProbeLogic.probeAllowed(0f, 0.5f))
    }
}
