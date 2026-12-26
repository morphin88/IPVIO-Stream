package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-379c: silent playback check, codec names and report lines. */
class AudioCheckLogicTest {
    private fun t(mime: String, supported: Boolean, selected: Boolean, ch: Int = 2, rate: Int = 48000) =
        AudioCheckLogic.Track(mime, ch, rate, supported, selected)

    @Test fun noAudioTracksIsNotAFinding() {
        assertEquals(AudioCheckLogic.Verdict.OK, AudioCheckLogic.check(emptyList(), false).verdict)
    }

    @Test fun aSelectedTrackIsOk() {
        val r = AudioCheckLogic.check(listOf(t("audio/ac3", true, true), t("audio/mp4a-latm", true, false)), false)
        assertEquals(AudioCheckLogic.Verdict.OK, r.verdict)
    }

    @Test fun audioSwitchedOffOnPurposeIsNeverAFinding() {
        assertEquals(AudioCheckLogic.Verdict.OK, AudioCheckLogic.check(listOf(t("audio/ac3", false, false)), true).verdict)
    }

    @Test fun noneSelectedButAnotherIsSupportedSwitchesToIt() {
        val r = AudioCheckLogic.check(listOf(t("audio/ac3", false, false), t("audio/mp4a-latm", true, false)), false)
        assertEquals(AudioCheckLogic.Verdict.SWITCH, r.verdict)
        assertEquals(1, r.index)
    }

    @Test fun noSupportedTrackIsUnplayable() {
        val r = AudioCheckLogic.check(listOf(t("audio/ac3", false, false, 6), t("audio/eac3", false, false)), false)
        assertEquals(AudioCheckLogic.Verdict.UNPLAYABLE, r.verdict)
        assertEquals(-1, r.index)
        assertEquals("AC-3", AudioCheckLogic.codec(r.track?.mime))
    }

    @Test fun codecNames() {
        assertEquals("AC-3", AudioCheckLogic.codec("audio/ac3"))
        assertEquals("E-AC-3", AudioCheckLogic.codec("audio/eac3"))
        assertEquals("E-AC-3", AudioCheckLogic.codec("audio/eac3-joc"))
        assertEquals("AAC (LATM)", AudioCheckLogic.codec("audio/mp4a-latm"))
        assertEquals("AAC", AudioCheckLogic.codec("audio/aac"))
        assertEquals("MP2", AudioCheckLogic.codec("audio/mpeg-L2"))
        assertEquals("MP3", AudioCheckLogic.codec("audio/mpeg"))
        assertEquals("DTS", AudioCheckLogic.codec("audio/vnd.dts.hd"))
        assertEquals("TrueHD", AudioCheckLogic.codec("audio/true-hd"))
        assertEquals("unknown", AudioCheckLogic.codec(null))
        assertEquals("custom", AudioCheckLogic.codec("audio/custom"))
    }

    @Test fun reportLineHasCodecChannelsAndRateButNoAddress() {
        val r = AudioCheckLogic.check(listOf(t("audio/ac3", false, false, 6, 48000)), false)
        assertEquals("Sound: no playable audio track (AC-3, 6 ch, 48000 Hz, 1 track(s))", AudioCheckLogic.line(r, 1))
        assertNull(AudioCheckLogic.line(AudioCheckLogic.Result(AudioCheckLogic.Verdict.OK), 0))
    }

    @Test fun unknownChannelsAndRateAreLeftOut() {
        val r = AudioCheckLogic.check(listOf(t("audio/ac3", false, false, 0, 0)), false)
        assertEquals("Sound: no playable audio track (AC-3, 1 track(s))", AudioCheckLogic.line(r, 1))
    }

    @Test fun noticeTextCarriesTheCodec() {
        assertEquals("Dieses Gerät kann den Ton dieses Senders nicht wiedergeben (AC-3)", AudioCheckLogic.notice("AC-3"))
    }

    @Test fun outputLineNamesPcmAndPassthrough() {
        assertEquals("Audio output: PCM 16 bit, 48000 Hz", AudioCheckLogic.outputLine(AudioCheckLogic.encodingName(2), 48000, false, false))
        assertEquals("Audio output: passthrough AC-3, 48000 Hz, tunneling", AudioCheckLogic.outputLine(AudioCheckLogic.encodingName(5), 48000, true, false))
        assertEquals("encoding 99", AudioCheckLogic.encodingName(99))
        assertEquals("passthrough E-AC-3", AudioCheckLogic.encodingName(6))
        assertEquals("PCM float", AudioCheckLogic.encodingName(4))
    }

    @Test fun decoderLineIsShortened() {
        assertEquals("Audio decoder: c2.android.aac.decoder", AudioCheckLogic.decoderLine("c2.android.aac.decoder"))
        assertTrue(AudioCheckLogic.decoderLine("x".repeat(200)).length <= "Audio decoder: ".length + 48)
    }

    @Test fun ffmpegLineCases() {
        assertEquals("FFmpeg audio: available, ffmpeg 6.0", AudioCheckLogic.ffmpegLine(true, null, true, "6.0"))
        assertEquals("FFmpeg audio: available (native library not loaded)", AudioCheckLogic.ffmpegLine(true, null, false, null))
        assertEquals("FFmpeg audio: available", AudioCheckLogic.ffmpegLine(true, null, null, null))
        assertEquals("FFmpeg audio: not available (ClassNotFoundException: x)", AudioCheckLogic.ffmpegLine(false, AudioCheckLogic.reasonOf("java.lang.ClassNotFoundException", "x"), null, null))
        assertEquals("FFmpeg audio: not available (unknown)", AudioCheckLogic.ffmpegLine(false, null, null, null))
    }
}
