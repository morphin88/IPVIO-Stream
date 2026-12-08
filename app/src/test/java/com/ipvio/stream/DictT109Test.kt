package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-109c: every text of the content choice is translated into every language of the app. */
class DictT109Test {
    private fun keys(block: String) = block.lineSequence().filter { it.contains('¦') }.map { it.substringBefore('¦') }.toList()

    @Test
    fun everyLanguageHasEveryRow() {
        val main = keys(DictT109)
        assertEquals(25, main.size)
        for (line in DictT109.lineSequence().filter { it.contains('¦') }) assertEquals(line.substringBefore('¦'), 9, line.split('¦').size)
        for (col in listOf(DictT109Nl, DictT109Ar, DictT109Pl, DictT109Zh, DictT109Pt, DictT109He)) assertEquals(main, keys(col))
    }

    @Test
    fun textsAreTranslated() {
        I18nCore.load(DictT109)
        for ((code, col) in listOf("nl" to DictT109Nl, "ar" to DictT109Ar, "pl" to DictT109Pl, "zh" to DictT109Zh, "pt" to DictT109Pt))
            I18nCore.loadColumn(I18nCore.CODES.indexOf(code), col)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictHe1, DictHe2, DictHe3, DictHe4, DictHe5, DictHe6, DictHe7, DictHe8, DictT109He)
        assertEquals("Select all", I18nCore.translate("Alle auswählen", 1))
        assertEquals("The app found 1,234 categories in 5 languages. Only the chosen languages are loaded. This is faster and needs less memory.",
            I18nCore.translate("Die App hat 1,234 Kategorien in 5 Sprachen gefunden. Nur die gewählten Sprachen werden geladen. Das geht schneller und braucht weniger Speicher.", 1))
        for (li in 1 until I18nCore.CODES.size) for (k in keys(DictT109).filter { !it.contains("{") }) {
            val t = I18nCore.translate(k, li)
            assertTrue(I18nCore.CODES[li] + ": " + k, t.isNotBlank())
            assertNotEquals(I18nCore.CODES[li] + ": " + k, k, t)
        }
    }
}
