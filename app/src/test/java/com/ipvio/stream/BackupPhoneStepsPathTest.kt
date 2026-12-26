package com.ipvio.stream

import org.junit.Assert.assertTrue
import org.junit.Test

/** T-625: the steps for the phone transfer name the backup tile as it is written on screen, in every language. */
class BackupPhoneStepsPathTest {
    @Test
    fun thePathUsesTheNameOfTheTile() {
        Lang.registerDictionaries()
        fun tr(s: String, code: String) = I18nCore.translate(s, I18nCore.CODES.indexOf(code))
        assertTrue(BackupFlowLogic.PHONE_STEPS.contains("Einstellungen > Sicherung > Handy (WLAN)"))
        for (code in I18nCore.CODES - "de") {
            val text = tr(BackupFlowLogic.PHONE_STEPS, code)
            val path = listOf("Einstellungen", "Sicherung", "Handy (WLAN)").joinToString(" > ") { tr(it, code) }
            assertTrue("$code: $text", text.contains(path.substringAfter(" > ")))
        }
    }
}
