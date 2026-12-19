package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-224f: the touch hints of the Movies / Series lists is translated into every language of the app (pattern of DictT153Test). */
class DictT224fTest {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val columns get() = listOf(DictT224fNl, DictT224fAr, DictT224fPl, DictT224fZh, DictT224fPt, DictT224fHe, DictT224fUk)
    private val ph = Regex("""\{#?(\d)\}""")

    @Test
    fun everyMainRowHasAllNineLanguages() {
        rows(DictT224f).forEach { r ->
            assertEquals("row: " + r[0], 9, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test
    fun everyColumnRowHasTheGermanKeyAndOneTranslation() {
        columns.forEach { block ->
            rows(block).forEach { r ->
                assertEquals("row: " + r[0], 2, r.size)
                assertTrue("empty translation for: " + r[0], r[1].isNotBlank())
            }
        }
    }

    @Test
    fun everyColumnKeyExistsInTheMainBlock() {
        val main = rows(DictT224f).map { it[0] }.toSet()
        columns.forEach { block -> rows(block).forEach { r -> assertTrue("unknown key: " + r[0], r[0] in main) } }
    }

    @Test
    fun everyKeyHasOneRowInEveryColumnBlock() {
        val keys = rows(DictT224f).map { it[0] }
        columns.forEach { block -> assertEquals(keys, rows(block).map { it[0] }) }
    }

    @Test
    fun placeholdersAreTheSameInEveryLanguage() {
        val all = rows(DictT224f) + columns.flatMap { rows(it) }
        all.forEach { r ->
            val de = ph.findAll(r[0]).map { it.groupValues[1] }.toSet()
            r.drop(1).forEach { assertEquals("placeholders in: " + r[0] + " | " + it, de, ph.findAll(it).map { m -> m.groupValues[1] }.toSet()) }
        }
    }

    @Test
    fun englishColumnHasNoGermanLetters() {
        rows(DictT224f).forEach { r -> assertFalse("German letter in: " + r[1], Regex("[äöüßÄÖÜ„“]").containsMatchIn(r[1])) }
    }

    @Test
    fun theKeysAreExactlyTheTextsOfTheCode() {
        // Lang.tr finds a row only by the exact German text, as written in BrowseScreen.kt and CategoriesScreen.kt
        val keys = rows(DictT224f).map { it[0] }.toSet()
        listOf(
            "Tippen für Details und Abspielen",
            "Kategorie lange berühren = Favorit"
        ).forEach { assertTrue("missing key: $it", it in keys) }
        assertEquals(2, keys.size)
    }
}
