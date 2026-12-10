package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-168 (issue #221): every text of the guide preview setting is translated into every language of the app. */
class DictT168Test {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test
    fun everyMainRowHasAllNineLanguages() {
        rows(DictT168).forEach { r ->
            assertEquals("row: " + r[0], 9, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test
    fun everyColumnRowHasTheGermanKeyAndOneTranslation() {
        listOf(DictT168Nl, DictT168Ar, DictT168Pl, DictT168Zh, DictT168Pt, DictT168He).forEach { block ->
            rows(block).forEach { r ->
                assertEquals("row: " + r[0], 2, r.size)
                assertTrue("empty translation for: " + r[0], r[1].isNotBlank())
            }
        }
    }

    @Test
    fun everyColumnKeyExistsInTheMainBlock() {
        val main = rows(DictT168).map { it[0] }.toSet()
        listOf(DictT168Nl, DictT168Ar, DictT168Pl, DictT168Zh, DictT168Pt, DictT168He).forEach { block ->
            rows(block).forEach { r -> assertTrue("unknown key: " + r[0], r[0] in main) }
        }
    }

    @Test
    fun everyKeyHasOneRowInEveryColumnBlock() {
        val keys = rows(DictT168).map { it[0] }
        listOf(DictT168Nl, DictT168Ar, DictT168Pl, DictT168Zh, DictT168Pt, DictT168He).forEach { block ->
            assertEquals(keys.size, rows(block).size)
        }
    }
}
