package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-379c: the "Sound output" setting. */
class SoundModeLogicTest {
    @Test fun automaticKeepsTheOldRendererMode() {
        assertEquals(SoundModeLogic.Ext.ON, SoundModeLogic.extension(SoundModeLogic.AUTO, true))
        assertEquals(SoundModeLogic.Ext.OFF, SoundModeLogic.extension(SoundModeLogic.AUTO, false))
        assertFalse(SoundModeLogic.blockPassthrough(SoundModeLogic.AUTO))
    }

    @Test fun decodeAlwaysPrefersTheAppDecoderAndBlocksPassthrough() {
        assertEquals(SoundModeLogic.Ext.PREFER, SoundModeLogic.extension(SoundModeLogic.DECODE, true))
        assertTrue(SoundModeLogic.blockPassthrough(SoundModeLogic.DECODE))
    }

    @Test fun withoutFfmpegNothingIsPreferred() {
        assertEquals(SoundModeLogic.Ext.OFF, SoundModeLogic.extension(SoundModeLogic.DECODE, false))
        assertTrue(SoundModeLogic.blockPassthrough(SoundModeLogic.DECODE))
    }

    @Test fun storedGarbageFallsBackToAutomatic() {
        assertEquals(SoundModeLogic.AUTO, SoundModeLogic.clamp(-3))
        assertEquals(SoundModeLogic.AUTO, SoundModeLogic.clamp(7))
        assertEquals(SoundModeLogic.DECODE, SoundModeLogic.clamp(1))
    }

    @Test fun sinkAnswersPcmAlwaysAndCompressedOnlyWithoutBlock() {
        assertTrue(SoundModeLogic.sinkSupports(true, true))
        assertFalse(SoundModeLogic.sinkSupports(true, false))
        assertTrue(SoundModeLogic.sinkSupports(false, false))
    }

    @Test fun aKeptPlayerIsNotReusedAfterTheSoundSettingChanged() {
        val a = PlayerHandoverLogic.signature(0, 0, 1, true, "[A]", SoundModeLogic.AUTO)
        val b = PlayerHandoverLogic.signature(0, 0, 1, true, "[A]", SoundModeLogic.DECODE)
        assertNotEquals(a, b)
        assertEquals(a, PlayerHandoverLogic.signature(0, 0, 1, true, "[A]"))
    }
}
