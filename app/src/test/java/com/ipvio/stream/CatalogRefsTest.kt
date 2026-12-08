package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-108 review (R1, R6): the row of an id in a shown language; the year query of a kind or a category. */
class CatalogRefsTest {
    @Test
    fun firstShownRowSkipsHiddenLanguagePartitions() {
        // "s_dark" exists once per language partition (F14): German first, English later
        val rows = listOf(Triple(10L, "s_dark", "de"), Triple(20L, "m1", "en"), Triple(30L, "s_dark", "en"), Triple(40L, "m1", "de"))
        assertEquals(mapOf("s_dark" to 30L, "m1" to 20L), CatalogLogic.firstShownRows(rows, setOf("de")))
        assertEquals(mapOf("s_dark" to 10L, "m1" to 20L), CatalogLogic.firstShownRows(rows, emptySet()))
        assertTrue(CatalogLogic.firstShownRows(rows, setOf("de", "en")).isEmpty())
        assertTrue(CatalogLogic.refRowsSql(2).endsWith("IN (?,?) ORDER BY rowid"))
    }

    @Test
    fun yearQueryCastsNumbersAndFiltersLanguages() {
        val a = CatalogLogic.yearsSql(inCategory = true, hidden = 2)
        assertEquals(2, Regex("CAST\\(\\? AS INTEGER\\)").findAll(a).count())
        assertTrue(a.endsWith("AND lang NOT IN (?,?)"))
        assertTrue(!CatalogLogic.yearsSql(inCategory = false, hidden = 0).contains("grp"))
    }
}
