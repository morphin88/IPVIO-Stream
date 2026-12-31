package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-497: names and descriptions of the designs in every language. */
class DictT497Test {
    private val rows get() = DictT497.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllSixteenLanguages() = rows.forEach { r ->
        assertEquals("row: " + r[0], 16, r.size)
        assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
    }

    @Test fun everyDesignAndBackgroundOfT497IsTranslated() {
        val keys = rows.map { it[0] }.toSet()
        Look.DESIGNS.filter { it.full != null }.forEach { assertTrue(it.name, it.name in keys); assertTrue(it.name, it.full!!.line in keys) }
        Look.BGS.subList(10, 15).forEach { assertTrue(it.name, it.name in keys) }
    }
}
