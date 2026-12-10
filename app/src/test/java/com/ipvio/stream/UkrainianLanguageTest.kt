package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ukrainian as app language (uk), appended after Hebrew so stored indices do not move. */
class UkrainianLanguageTest {
    private val uk = I18nCore.CODES.indexOf("uk")

    @Test fun ukrainianIsLastSoStoredIndicesDoNotMove() {
        assertEquals(15, uk)
        assertEquals(I18nCore.CODES.size - 1, uk)
        assertEquals("Українська", I18nCore.NATIVE[uk])
        assertEquals(I18nCore.CODES.size, I18nCore.NATIVE.size)
        assertEquals("uk", I18nCore.indexForSystem("uk").let { I18nCore.CODES[it] })
    }

    @Test fun knownTextIsTranslated() {
        I18nCore.load(DictA, DictB, DictC, DictG)
        I18nCore.loadColumn(uk, DictUk1)
        // First row of the dictionary: its key is in the main blocks loaded above (keys read from the dictionary, no German literal here)
        val row = DictUk1.lines().first { '¦' in it }.split('¦', limit = 2)
        assertEquals(row[1], I18nCore.translate(row[0], uk))
    }

    @Test fun everyUkrainianLineKeepsThePlaceholdersOfItsKey() {
        val ph = Regex("""\{#?\d\}""")
        for (line in DictUk1.lines()) {
            if ('¦' !in line) continue
            val (key, tr) = line.split('¦', limit = 2)
            assertTrue("empty translation for: $key", tr.isNotBlank())
            assertEquals("placeholders differ for: $key", ph.findAll(key).map { it.value }.sorted().toList(), ph.findAll(tr).map { it.value }.sorted().toList())
        }
    }
}
