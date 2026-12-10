package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-153: every text of the own TV guide is translated into every language of the app. */
class DictT153Test {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test
    fun everyMainRowHasAllNineLanguages() {
        rows(DictT153).forEach { r ->
            assertEquals("row: " + r[0], 9, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test
    fun everyColumnRowHasTheGermanKeyAndOneTranslation() {
        listOf(DictT153Nl, DictT153Ar, DictT153Pl, DictT153Zh, DictT153Pt, DictT153He).forEach { block ->
            rows(block).forEach { r ->
                assertEquals("row: " + r[0], 2, r.size)
                assertTrue("empty translation for: " + r[0], r[1].isNotBlank())
            }
        }
    }

    @Test
    fun everyColumnKeyExistsInTheMainBlock() {
        val main = rows(DictT153).map { it[0] }.toSet()
        listOf(DictT153Nl, DictT153Ar, DictT153Pl, DictT153Zh, DictT153Pt, DictT153He).forEach { block ->
            rows(block).forEach { r -> assertTrue("unknown key: " + r[0], r[0] in main) }
        }
    }

    @Test
    fun everyKeyHasOneRowInEveryColumnBlock() {
        val keys = rows(DictT153).map { it[0] }
        listOf(DictT153Nl, DictT153Ar, DictT153Pl, DictT153Zh, DictT153Pt, DictT153He).forEach { block ->
            assertEquals(keys.size, rows(block).size)
        }
    }
}
