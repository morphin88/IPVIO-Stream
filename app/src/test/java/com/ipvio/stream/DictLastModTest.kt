package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Sort order "Zuletzt geändert": the text is translated into every language of the app. */
class DictLastModTest {
    private fun keys(block: String) = block.lineSequence().filter { it.contains('¦') }.map { it.substringBefore('¦') }.toList()

    @Test
    fun everyLanguageHasEveryRow() {
        val main = keys(DictLastMod)
        assertEquals(1, main.size)
        for (line in DictLastMod.lineSequence().filter { it.contains('¦') }) assertEquals(line.substringBefore('¦'), 9, line.split('¦').size)
        for (col in listOf(DictLastModNl, DictLastModAr, DictLastModPl, DictLastModZh, DictLastModPt, DictLastModHe)) assertEquals(main, keys(col))
    }

    @Test
    fun textsAreTranslated() {
        I18nCore.load(DictLastMod)
        for ((code, col) in listOf("nl" to DictLastModNl, "ar" to DictLastModAr, "pl" to DictLastModPl, "zh" to DictLastModZh, "pt" to DictLastModPt, "he" to DictLastModHe))
            I18nCore.loadColumn(I18nCore.CODES.indexOf(code), col)
        assertEquals("Last modified", I18nCore.translate("Zuletzt geändert", 1))
        for (li in 1 until I18nCore.CODES.size) for (k in keys(DictLastMod)) {
            val t = I18nCore.translate(k, li)
            assertTrue(I18nCore.CODES[li] + ": " + k, t.isNotBlank())
            assertNotEquals(I18nCore.CODES[li] + ": " + k, k, t)
        }
    }
}
