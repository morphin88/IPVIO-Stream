package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-492: the delete button only belongs to a key the user stored. */
class ApiKeyLogicTest {
    @Test fun onlyStoredKeysCanBeDeleted() {
        assertEquals(setOf(ApiKeyLogic.OMDB), ApiKeyLogic.withKey(mapOf(ApiKeyLogic.TMDB to "", ApiKeyLogic.OMDB to "abc123")))
        assertEquals(emptySet<String>(), ApiKeyLogic.withKey(mapOf(ApiKeyLogic.TMDB to "  ")))
    }

    @Test fun onlyAChangedKeyIsWritten() {
        assertEquals(true, ApiKeyLogic.isNewKey("new", "old"))
        assertEquals(true, ApiKeyLogic.isNewKey("new", ""))
        assertEquals(false, ApiKeyLogic.isNewKey("old", "old"))
        assertEquals(false, ApiKeyLogic.isNewKey("", "old"))
    }

    /** T-503: the hint of the Teams search carries no keyboard remark in any language. */
    @Test fun teamSearchHintHasNoRemark() {
        val rows = listOf(DictT321, DictT321Nl, DictT321Ar, DictT321Pl, DictT321Zh, DictT321Pt, DictT321He, DictT321Uk)
            .map { block -> block.lines().single { it.startsWith("Team suchen …¦") } }
        rows.forEach { row -> assertEquals(row, false, row.any { it in "()（）" }) }
        assertEquals(16, rows.sumOf { it.split('¦').size - 1 } + 1)
    }

    @Test fun everyServiceHasItsName() {
        assertEquals(listOf("TMDB", "OMDb", "OpenSubtitles", "SubDL", "MDBList"), ApiKeyLogic.SERVICES.map { ApiKeyLogic.name(it) })
    }
}
