package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-379b: the texts of the honest 403 handling are translated into every language (pattern of DictT343Test). */
class DictT379Test {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test
    fun everyRowHasAllSixteenLanguages() {
        rows(DictT379).forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test
    fun retryTextWithStatusIsTranslatedWithBothNumbers() {
        I18nCore.load(DictT379)
        assertEquals("Server error (503) – retrying (2)", I18nCore.translate("Serverfehler (503) – neuer Versuch (2)", 1))
    }

    @Test
    fun refusedTextsMatchTheErrorTextRule() {
        I18nCore.load(DictT379)
        for (live in listOf(true, false)) {
            val de = playbackErrorText(0, 403, live, thirdParty = true)
            assertTrue(de, I18nCore.translate(de, 1) != de)
        }
    }

    @Test
    fun soundNoticeIsTranslatedWithTheCodec() {
        I18nCore.load(DictT379)
        assertEquals("This device cannot play the sound of this channel (AC-3)", I18nCore.translate(AudioCheckLogic.notice("AC-3"), 1))
    }

    @Test
    fun soundSettingTextsAreTranslated() {
        I18nCore.load(DictT379)
        assertEquals("Sound output", I18nCore.translate("Tonausgabe", 1))
        assertEquals("Always decode in the app", I18nCore.translate("Immer in der App dekodieren", 1))
    }

    @Test
    fun reportLabelsAreTranslated() {
        I18nCore.load(DictT379)
        assertEquals("Playbacks", I18nCore.translate("Wiedergaben", 1))
        assertEquals("Player settings", I18nCore.translate("Player-Einstellungen", 1))
    }

    @Test
    fun errorSummaryLabelIsTranslated() {
        I18nCore.load(DictT379)
        assertEquals("Error summary", I18nCore.translate("Fehlerübersicht", 1))
    }

    @Test
    fun frameRateTextsAreTranslated() {
        I18nCore.load(DictT379)
        assertEquals("Only seamless", I18nCore.translate("Nur nahtlos", 1))
        assertEquals("Always (short black picture)", I18nCore.translate("Immer (kurz schwarzes Bild)", 1))
    }
}
