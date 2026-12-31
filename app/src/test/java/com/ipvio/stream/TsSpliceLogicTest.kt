package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-268: sample times of a live MPEG-TS stay continuous when the provider's clock jumps; healthy streams are not touched. */
class TsSpliceLogicTest {
    private val s = 1_000_000L

    private fun live() = TsSpliceLogic.Timeline().also { it.active = true }

    /** Feeds [n] video samples (40 ms) and the matching audio (24 ms) from raw time [fromUs]; returns the written (video, audio) times. */
    private fun feed(
        tl: TsSpliceLogic.Timeline, video: TsSpliceLogic.Track, audio: TsSpliceLogic.Track, fromUs: Long, seconds: Int,
    ): Pair<List<Long>, List<Long>> {
        val v = ArrayList<Long>()
        val a = ArrayList<Long>()
        var t = 0L
        while (t < seconds * s) {
            if (t % 40_000L == 0L) v += tl.map(video, fromUs + t)
            if (t % 24_000L == 0L) a += tl.map(audio, fromUs + t)
            t += 8_000L
        }
        return v to a
    }

    private fun steadyBy(times: List<Long>, maxStepUs: Long) {
        for (i in 1 until times.size) assertTrue("step ${times[i] - times[i - 1]} at $i", times[i] - times[i - 1] in 0..maxStepUs)
    }

    @Test fun healthyStream_timesPassThroughUnchanged() {
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        val a = tl.addTrack(audio = true, video = false)
        val (vs, as_) = feed(tl, v, a, 100 * s, 30)
        assertEquals(100 * s, vs.first())
        assertEquals(100 * s + 29_960_000L, vs.last())
        assertEquals(100 * s, as_.first())
        assertEquals(0, tl.jumps)
        assertNull(tl.takeJump())
    }

    @Test fun inactive_filePassesThroughEvenWithAJump() {
        val tl = TsSpliceLogic.Timeline()
        val v = tl.addTrack(audio = false, video = true)
        assertEquals(1_000L, tl.map(v, 1_000L))
        assertEquals(5L, tl.map(v, 5L))
        assertEquals(0, tl.jumps)
    }

    @Test fun jumpBack_continuesRightAfterTheNewestSample_picturesAndSoundTogether() {
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        val a = tl.addTrack(audio = true, video = false)
        val (v1, a1) = feed(tl, v, a, 100 * s, 10)
        // the provider's encoder restarts 14 s further back
        val (v2, a2) = feed(tl, v, a, 86 * s, 10)
        val newest = maxOf(v1.last(), a1.last())
        assertTrue("video continues after the newest", v2.first() > newest && v2.first() <= newest + 100_000L)
        assertTrue("audio continues after the newest", a2.first() > newest - 100_000L && a2.first() <= newest + 100_000L)
        // both tracks moved by the same offset: the raw gap between audio and video stays
        assertEquals(0L, (v2.first() - a2.first()))
        steadyBy(v1 + v2, 100_000L)
        steadyBy(a1 + a2, 100_000L)
        assertEquals(1, tl.jumps)
        assertNotNull(tl.takeJump())
    }

    @Test fun jumpBack_reportsTheDeltaAndTheTrack() {
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        for (i in 0 until 10) tl.map(v, 50 * s + i * 40_000L)
        tl.map(v, 30 * s)
        val j = tl.takeJump()!!
        assertFalse(j.audio)
        assertTrue(j.deltaUs < -19 * s && j.deltaUs > -21 * s)
        assertEquals("Live TS: timestamps jumped -20.4 s on video, continued", j.note())
        assertNull("a jump is reported once", tl.takeJump())
    }

    @Test fun jumpForward_isPulledBackToTheNewestSample() {
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        val a = tl.addTrack(audio = true, video = false)
        val (v1, _) = feed(tl, v, a, 100 * s, 10)
        // the provider switches to a source whose clock is 3 hours ahead
        val (v2, a2) = feed(tl, v, a, 100 * s + 10_800 * s, 10)
        assertTrue(v2.first() <= v1.last() + 100_000L)
        assertTrue(a2.first() <= v1.last() + 100_000L)
        assertEquals(1, tl.jumps)
        steadyBy(v1 + v2, 100_000L)
    }

    @Test fun smallForwardStep_isNoJump() {
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        tl.map(v, 10 * s)
        assertEquals(13 * s, tl.map(v, 13 * s))
        assertEquals(0, tl.jumps)
    }

    @Test fun unwrappedWrapOf33Bit_isSmoothedLikeAnyJump() {
        // Media3 unwraps the counter itself; if one wrap is not unwrapped, the time falls by one cycle (26.5 h)
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        val before = TsSpliceLogic.WRAP_US - 80_000L
        tl.map(v, before)
        tl.map(v, before + 40_000L)
        val next = tl.map(v, 0L)
        assertTrue(next in before + 40_000L..before + 200_000L)
        assertEquals(1, tl.jumps)
        assertEquals(next + 40_000L, tl.map(v, 40_000L))
    }

    @Test fun continuousTimeAcrossTheWrap_isNoJump() {
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        val start = TsSpliceLogic.WRAP_US - 200_000L
        var t = start
        for (i in 0 until 20) { assertEquals(t, tl.map(v, t)); t += 40_000L }
        assertEquals(0, tl.jumps)
    }

    @Test fun wrapConstant_is2Pow33At90kHz() = assertEquals(((1L shl 33) * 1_000_000L) / 90_000L, TsSpliceLogic.WRAP_US)

    @Test fun decodeOrderPictures_goingBackAFewFramesAreNoJump() {
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        // I P B B in decode order: the B pictures come out of presentation order, up to 4 frames back
        val times = listOf(0L, 160_000L, 40_000L, 80_000L, 120_000L, 320_000L, 200_000L, 240_000L, 280_000L)
        for (t in times) assertEquals(10 * s + t, tl.map(v, 10 * s + t))
        assertEquals(0, tl.jumps)
    }

    @Test fun audioGoingBackBeyondOneSecond_isAJump_withinOneSecondNot() {
        val tl = live()
        val a = tl.addTrack(audio = true, video = false)
        tl.map(a, 10 * s)
        assertEquals(10 * s - 900_000L, tl.map(a, 10 * s - 900_000L))
        assertEquals(0, tl.jumps)
        tl.map(a, 10 * s + 2 * s)
        val out = tl.map(a, 10 * s - 1_500_000L)
        assertTrue(out > 12 * s)
        assertEquals(1, tl.jumps)
    }

    @Test fun oneTrackSilent_isNoJumpForTheOther() {
        // a radio-like gap: audio goes on while video is missing for 4 s; video resumes at the right time
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        val a = tl.addTrack(audio = true, video = false)
        var t = 0L
        while (t < 2 * s) { tl.map(v, 100 * s + t); tl.map(a, 100 * s + t); t += 40_000L }
        while (t < 6 * s) { tl.map(a, 100 * s + t); t += 24_000L }
        assertEquals(100 * s + t, tl.map(v, 100 * s + t))
        assertEquals(0, tl.jumps)
    }

    @Test fun severalAudioTracks_shareOneOffset() {
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        val a1 = tl.addTrack(audio = true, video = false)
        val a2 = tl.addTrack(audio = true, video = false)
        for (i in 0 until 50) {
            val t = 100 * s + i * 40_000L
            tl.map(v, t); tl.map(a1, t); tl.map(a2, t)
        }
        // the jump is met first by the video track
        val outV = tl.map(v, 60 * s)
        val outA1 = tl.map(a1, 60 * s)
        val outA2 = tl.map(a2, 60 * s)
        assertEquals(outV, outA1)
        assertEquals(outV, outA2)
        assertEquals(1, tl.jumps)
    }

    @Test fun trackThatHasNotCaughtUp_keepsTheOldOffsetForSamplesThatStillContinueIt() {
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        val a = tl.addTrack(audio = true, video = false)
        for (i in 0 until 50) { tl.map(v, 100 * s + i * 40_000L); tl.map(a, 100 * s + i * 40_000L) }
        tl.map(v, 60 * s)                       // video meets the jump first
        val late = tl.map(a, 100 * s + 50 * 40_000L)  // an audio sample of the old clock, still continuing the old times
        assertTrue("old audio sample stays near the old end", late in 101 * s..103 * s)
        assertEquals(1, tl.jumps)
    }

    @Test fun textAndMetadata_followTheOffset() {
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        val text = tl.addTrack(audio = false, video = false)
        for (i in 0 until 50) tl.map(v, 100 * s + i * 40_000L)
        assertEquals(100 * s, tl.map(text, 100 * s))
        val out = tl.map(v, 50 * s)
        val shift = out - 50 * s
        assertEquals(50 * s + shift, tl.map(text, 50 * s))
    }

    @Test fun unsetTime_isLeftAlone() {
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        assertEquals(TsSpliceLogic.UNSET, tl.map(v, TsSpliceLogic.UNSET))
    }

    @Test fun reload_firstLoadResetChangesNothing() {
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        tl.reset()                    // the first load also calls seek() on the extractor
        assertEquals(-80_000L, tl.map(v, -80_000L))   // a first picture slightly below 0 is not moved
        assertEquals(0, tl.jumps)
    }

    @Test fun reload_clockStartedOverBelowZero_startsAtZero() {
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        val a = tl.addTrack(audio = true, video = false)
        for (i in 0 until 10) tl.map(v, 100 * s + i * 40_000L)
        tl.reset()                    // a new connection from the start
        assertEquals(0L, tl.map(v, -151 * s))
        assertEquals(40_000L, tl.map(v, -151 * s + 40_000L))
        assertEquals(0L, tl.map(a, -151 * s))   // the same offset for the audio track
        assertEquals(0, tl.jumps)
    }

    @Test fun reload_clockAboveZero_isKept() {
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        for (i in 0 until 10) tl.map(v, 100 * s + i * 40_000L)
        tl.reset()
        assertEquals(500_000L, tl.map(v, 500_000L))
        assertEquals(0, tl.jumps)
    }

    @Test fun reload_doesNotCarryTheOldNewestSample() {
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        for (i in 0 until 10) tl.map(v, 1_000 * s + i * 40_000L)
        tl.reset()
        assertEquals(10 * s, tl.map(v, 10 * s))   // far below the old time, but the base started over: no jump
        assertEquals(0, tl.jumps)
    }

    @Test fun repeatedJumps_eachContinuesAfterTheNewest() {
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        val a = tl.addTrack(audio = true, video = false)
        val all = ArrayList<Long>()
        all += feed(tl, v, a, 500 * s, 5).first
        all += feed(tl, v, a, 100 * s, 5).first
        all += feed(tl, v, a, 900 * s, 5).first
        all += feed(tl, v, a, 20 * s, 5).first
        assertEquals(3, tl.jumps)
        steadyBy(all, 100_000L)
        assertTrue("ends ${all.last()}", all.last() in 519 * s..521 * s)
    }

    @Test fun stepIsLearnedFromTheTrack() {
        val tl = live()
        val v = tl.addTrack(audio = false, video = true)
        // 50 fields per second video: 20 ms steps
        for (i in 0 until 50) tl.map(v, 100 * s + i * 20_000L)
        val newest = 100 * s + 49 * 20_000L
        assertEquals(newest + 20_000L, tl.map(v, 10 * s))
    }

    @Test fun unsetConstant_isTheSameAsMedia3() = assertEquals(Long.MIN_VALUE + 1, TsSpliceLogic.UNSET)

    @Test fun jumpNotes_onlyTheFirstFewGetALine() {
        val n = TsSpliceLogic.JumpNotes(limit = 3)
        val j = TsSpliceLogic.Jump(-12_000_000L, false)
        val lines = (1..10).mapNotNull { n.onJump(j) }
        assertEquals(3, lines.size)
        assertTrue(lines[0].startsWith("Live TS: timestamps jumped -12.0 s on video"))
    }

    @Test fun jumpNotes_summaryCountsTheRestOnce() {
        val n = TsSpliceLogic.JumpNotes(limit = 3)
        val j = TsSpliceLogic.Jump(1_000_000L, true)
        repeat(10) { n.onJump(j) }
        assertEquals("Live TS: 7 more timestamp jumps smoothed over, not listed", n.summary())
        assertNull(n.summary())
    }

    @Test fun jumpNotes_noSummaryWithinTheLimit() {
        val n = TsSpliceLogic.JumpNotes(limit = 3)
        repeat(3) { n.onJump(TsSpliceLogic.Jump(-2_000_000L, true)) }
        assertNull(n.summary())
    }

    @Test fun jumpNotes_countStartsAgainAfterTheSummary() {
        val n = TsSpliceLogic.JumpNotes(limit = 2)
        val j = TsSpliceLogic.Jump(-2_000_000L, true)
        repeat(5) { n.onJump(j) }
        n.summary()
        assertEquals(j.note(), n.onJump(j))
    }

    /** T-729 (#555): subtitles with a clock of their own. */
    @Test fun subtitlesFarFromThePictureAreMovedToIt() {
        val c = TsSpliceLogic.TextClock(); val s = 1_000_000L
        assertEquals("near: untouched", 102 * s, c.map(102 * s, 100 * s))
        assertEquals("far ahead: at the picture", 110 * s, c.map(5_000 * s, 110 * s))
        assertEquals("the next keeps its distance", 113 * s, c.map(5_003 * s, 112 * s))
        assertEquals(1, c.corrections)
        assertEquals("right by itself again", 121 * s, c.map(121 * s, 120 * s))
        assertEquals("behind works the same", 130 * s, c.map(1 * s, 130 * s))
    }

    @Test fun onlySubtitleTracksOfALiveStreamAreCorrected() {
        val s = 1_000_000L
        val line = TsSpliceLogic.Timeline().apply { active = true }
        val video = line.addTrack(audio = false, video = true); val text = line.addTrack(false, false, text = true); val meta = line.addTrack(false, false)
        assertEquals("before the first picture nothing is known", 900 * s, line.map(text, 900 * s))
        line.map(video, 10 * s)
        assertEquals(10 * s, line.map(text, 900 * s)); assertEquals(900 * s, line.map(meta, 900 * s))
        line.active = false
        assertEquals(900 * s, line.map(text, 900 * s))
    }
}
