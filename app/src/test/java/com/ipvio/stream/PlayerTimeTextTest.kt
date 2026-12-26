package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-590 (S13-05): the times of the player are drawn without the dictionary. This is the proof that it never changed them. */
class PlayerTimeTextTest {
    init { Lang.registerDictionaries() }

    @Test fun noLanguageTranslatesATime() {
        val times = (0L..7_200L step 61).map { it * 1000 } + listOf(1_000L, 59_000L, 3_599_000L, 3_600_000L, 36_000_000L, 360_000_000L)
        for (li in I18nCore.CODES.indices) for (t in times) for (text in listOf(fmtTime(t), "−" + fmtTime(t)))
            assertEquals(I18nCore.CODES[li], text, I18nCore.translate(text, li))
    }
}
