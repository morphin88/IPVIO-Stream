package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-379d: quality line, verdict thresholds, summary and context matching. */
class PlaybackSummaryLogicTest {
    private fun stat(
        live: Boolean = true, host: Boolean? = true, play: Long = 120_000, join: Long = 1_800, rb: Int = 0, rbMs: Long = 0,
        dropped: Int = 0, bitrate: Int = 4_500_000, fps: Float = 25f, vd: String? = "c2.qti.avc.decoder", ad: String? = "c2.android.aac.decoder", fatal: Int = 0
    ) = PlaybackSummaryLogic.Stat(live, host, play, join, rb, rbMs, dropped, bitrate, fps, vd, ad, fatal)

    @Test fun shortPlaybackIsNotRecordedButAFailedOneIs() {
        assertFalse(PlaybackSummaryLogic.recordable(stat(play = 9_999)))
        assertTrue(PlaybackSummaryLogic.recordable(stat(play = 10_000)))
        assertTrue(PlaybackSummaryLogic.recordable(stat(play = 500, fatal = 1)))
    }

    @Test fun smoothStutterAndFailedThresholds() {
        assertEquals(PlaybackSummaryLogic.Verdict.SMOOTH, PlaybackSummaryLogic.verdict(stat()))
        assertEquals(PlaybackSummaryLogic.Verdict.SMOOTH, PlaybackSummaryLogic.verdict(stat(rb = 1, rbMs = 2_000)))
        assertEquals(PlaybackSummaryLogic.Verdict.STUTTER, PlaybackSummaryLogic.verdict(stat(rb = 2, rbMs = 500)))
        // 5 % of the time buffering: 120 s play, 6.3 s buffering -> 5.0 %
        assertEquals(PlaybackSummaryLogic.Verdict.STUTTER, PlaybackSummaryLogic.verdict(stat(rb = 1, rbMs = 6_400)))
        // 60 dropped frames a minute over 2 minutes = 120 frames
        assertEquals(PlaybackSummaryLogic.Verdict.SMOOTH, PlaybackSummaryLogic.verdict(stat(dropped = 119)))
        assertEquals(PlaybackSummaryLogic.Verdict.STUTTER, PlaybackSummaryLogic.verdict(stat(dropped = 120)))
        assertEquals(PlaybackSummaryLogic.Verdict.FAILED, PlaybackSummaryLogic.verdict(stat(fatal = 1, rb = 5)))
    }

    @Test fun lineHasNumbersAndNoAddress() {
        val l = PlaybackSummaryLogic.line(stat(rb = 2, rbMs = 4_100, dropped = 24))
        assertEquals("Playback live 120 s: join 1.8 s, rebuffer 2x/4.1 s, dropped 12/min, 4.5 Mbit/s, 25 fps, v c2.qti.avc.decoder, a c2.android.aac.decoder, list host yes, stutter", l)
        assertTrue(l.length <= 160)
    }

    @Test fun unknownValuesAreLeftOutOrMarked() {
        val l = PlaybackSummaryLogic.line(stat(live = false, host = null, join = -1, bitrate = 0, fps = 0f, vd = null, ad = null))
        assertEquals("Playback on demand 120 s: join ?, rebuffer 0x/0.0 s, dropped 0/min, v ?, a ?, list host ?, smooth", l)
    }

    @Test fun lineIsCutAtTheDiagnosticsLimit() {
        val l = PlaybackSummaryLogic.line(stat(vd = "v".repeat(100), ad = "a".repeat(100)))
        assertTrue(l.length <= 160)
    }

    @Test fun summaryKeepsTheLastTwentyAndCountsVerdicts() {
        var list = emptyList<PlaybackSummaryLogic.Stat>()
        assertEquals("none yet", PlaybackSummaryLogic.summary(list))
        repeat(25) { list = PlaybackSummaryLogic.push(list, stat(rb = if (it % 5 == 0) 3 else 0, live = it % 2 == 0)) }
        assertEquals(20, list.size)
        list = PlaybackSummaryLogic.push(list, stat(fatal = 1))
        val s = PlaybackSummaryLogic.summary(list)
        assertEquals(20, list.size)
        assertTrue(s, s.startsWith("Last 20 playbacks: "))
        assertTrue(s, s.contains("1 failed"))
    }

    @Test fun summaryExactCounts() {
        val list = listOf(stat(), stat(), stat(rb = 2), stat(fatal = 1, live = false))
        assertEquals("Last 4 playbacks: 2 smooth, 1 stutter, 1 failed (live 3, on demand 1)", PlaybackSummaryLogic.summary(list))
    }

    @Test fun settingsLine() {
        assertEquals(
            "buffer auto (level 1), tunneling off, frame rate matching only seamless, retries normal, sound automatic, FFmpeg audio available",
            PlaybackSummaryLogic.settingsLine(0, 1, false, "only seamless", 1, 0, true)
        )
        assertEquals(
            "buffer large, tunneling on, frame rate matching off, retries more, sound always decode, FFmpeg audio not checked",
            PlaybackSummaryLogic.settingsLine(2, 1, true, "off", 2, 1, null)
        )
    }

    private fun ctx(tag: String, kind: PlaybackSummaryLogic.Kind, at: Long) = PlaybackSummaryLogic.Ctx(tag, kind, at, true, true)

    @Test fun contextOfAPlaybackIsTheNewestOneThatBeganBeforeIt() {
        val a = ctx("a", PlaybackSummaryLogic.Kind.MAIN, 1_000)
        val b = ctx("b", PlaybackSummaryLogic.Kind.MAIN, 200_000)
        val list = PlaybackSummaryLogic.begin(PlaybackSummaryLogic.begin(emptyList(), a), b)
        // playback a started at 1.5 s and ran until b began: a
        assertSame(a, PlaybackSummaryLogic.pick(list, 1_500))
        assertSame(b, PlaybackSummaryLogic.pick(list, 200_500))
        // a context that began up to 3 s after the playback's start still counts
        assertSame(b, PlaybackSummaryLogic.pick(list, 198_000))
        assertNull(PlaybackSummaryLogic.pick(list, -5_000))
    }

    @Test fun aTakenOverPreviewBecomesTheMainPlaybackWithItsStartTime() {
        val p = ctx("x", PlaybackSummaryLogic.Kind.PREVIEW, 1_000).also { it.videoDecoder = "dec" }
        val m = ctx("x", PlaybackSummaryLogic.Kind.MAIN, 9_000)
        val list = PlaybackSummaryLogic.begin(PlaybackSummaryLogic.begin(emptyList(), p), m)
        assertEquals(1, list.size)
        assertEquals(PlaybackSummaryLogic.Kind.MAIN, list[0].kind)
        assertEquals(1_000L, list[0].startedAt)
        assertEquals("dec", list[0].videoDecoder)
    }

    @Test fun aPreviewOfAnotherChannelStaysSeparate() {
        val p = ctx("x", PlaybackSummaryLogic.Kind.PREVIEW, 1_000)
        val m = ctx("y", PlaybackSummaryLogic.Kind.MAIN, 9_000)
        assertEquals(2, PlaybackSummaryLogic.begin(PlaybackSummaryLogic.begin(emptyList(), p), m).size)
    }

    @Test fun contextListIsLimited() {
        var l = emptyList<PlaybackSummaryLogic.Ctx>()
        repeat(30) { l = PlaybackSummaryLogic.begin(l, ctx("t$it", PlaybackSummaryLogic.Kind.MAIN, it * 1000L)) }
        assertEquals(12, l.size)
    }

    @Test fun tagIsStable() {
        assertEquals(PlaybackSummaryLogic.tagOf("abc"), PlaybackSummaryLogic.tagOf("abc"))
    }
}
