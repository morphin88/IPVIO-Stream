package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-142: Hebrew as app language. */
class HebrewLanguageTest {
    private val he = I18nCore.CODES.indexOf("he")
    private val hebrew = listOf(DictHe1, DictHe2, DictHe3, DictHe4, DictHe5, DictHe6, DictHe7, DictHe8, DictHe9, DictT109He)

    @Test fun hebrewIsAppendedSoStoredIndicesDoNotMove() {
        assertEquals(14, he)
        assertEquals(I18nCore.CODES.indexOf("uk"), he + 1)
        assertEquals(13, I18nCore.CODES.indexOf("pt"))
        assertEquals("עברית", I18nCore.NATIVE[he])
        assertEquals(I18nCore.CODES.size, I18nCore.NATIVE.size)
    }

    @Test fun legacyAndroidCodeIwSelectsHebrew() {
        assertEquals(he, I18nCore.indexForSystem("iw"))
        assertEquals(he, I18nCore.indexForSystem("he"))
    }

    @Test fun knownTextIsTranslated() {
        I18nCore.load(DictA)
        I18nCore.loadColumn(he, *hebrew.toTypedArray())
        // First row of the add-playlist screen (key and translation read from the dictionary, no literal key here)
        val (key, tr) = DictHe1.lines().first { it.endsWith("¦הוסף פלייליסט") }.split('¦', limit = 2)
        assertEquals(tr, I18nCore.translate(key, he))
    }

    @Test fun everyHebrewLineKeepsThePlaceholdersOfItsKey() {
        val ph = Regex("""\{#?\d\}""")
        for (block in hebrew) for (line in block.lines()) {
            if ('¦' !in line) continue
            val (key, tr) = line.split('¦', limit = 2)
            assertTrue("empty translation for: $key", tr.isNotBlank())
            assertEquals("placeholders differ for: $key", ph.findAll(key).map { it.value }.sorted().toList(), ph.findAll(tr).map { it.value }.sorted().toList())
            assertEquals("line breaks differ for: $key", key.split("\\n").size, tr.split("\\n").size)
        }
    }

    @Test fun israeliGuideIdsFitHebrewChannels() {
        assertTrue(EpgMatchLogic.countryFits("il", "he"))
    }
}
