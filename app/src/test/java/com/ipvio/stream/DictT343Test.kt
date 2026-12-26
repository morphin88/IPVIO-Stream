package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-343 follow-up: the "Choose content" texts are translated into every language (pattern of DictT222Test). */
class DictT343Test {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test
    fun everyRowHasAllSixteenLanguages() {
        rows(DictT343).forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test
    fun noLanguageRepeatsTheEnglishOrGermanText() {
        rows(DictT343).forEach { r ->
            r.drop(2).forEach { assertTrue("copy in: " + r[0], it != r[0] && it != r[1]) }
        }
    }

    @Test
    fun theKeysAreExactlyTheTextsOfTheScreen() {
        val code = java.io.File("src/main/java/com/ipvio/stream/ContentChoiceScreen.kt").takeIf { it.exists() }?.readText() ?: error("source not found")
        rows(DictT343).forEach { r -> assertTrue("not in ContentChoiceScreen: " + r[0], code.contains(r[0])) }
    }

    @Test
    fun ukrainianReconnectRowsExist() {
        rows(DictT222Uk).forEach { r -> assertEquals("row: " + r[0], 2, r.size) }
        assertEquals(rows(DictT222).map { it[0] }, rows(DictT222Uk).map { it[0] })
    }

    @Test
    fun sportsHubColumnsCoverTheFourKeys() {
        val keys = rows(DictT262).map { it[0] }
        listOf(DictT262Nl, DictT262Ar, DictT262Pl, DictT262Zh, DictT262Pt, DictT262He, DictT262Uk).forEach { assertEquals(keys, rows(it).map { r -> r[0] }) }
    }
}
