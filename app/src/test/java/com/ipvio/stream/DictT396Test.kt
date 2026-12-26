package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-396: the texts found in the final check, in every language, and every key is used. */
class DictT396Test {
    private val rows = DictT396.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val ph = Regex("""\{#?\d\}""")

    @Test fun everyRowHasAllLanguagesOnce() {
        rows.forEach { r -> assertEquals("row: " + r[0], I18nCore.CODES.size, r.size); assertTrue("empty text in: " + r[0], r.all { it.isNotBlank() }) }
        assertEquals(rows.size, rows.map { it[0] }.toSet().size)
    }

    @Test fun placeholdersAndEnglish() = rows.forEach { r ->
        r.forEach { assertEquals(r[0], ph.findAll(r[0]).count(), ph.findAll(it).count()) }
        assertFalse("German letter in: " + r[1], Regex("[äöüßÄÖÜ„“]").containsMatchIn(r[1]))
    }

    @Test fun everyKeyIsUsed() {
        val dir = java.io.File("src/main/java/com/ipvio/stream").takeIf { it.exists() } ?: error("source not found")
        val code = listOf("DownloadUi", "ListImportUi", "SettingsHub", "SearchScreen").joinToString("") { java.io.File(dir, "$it.kt").readText() }
        rows.forEach { assertTrue("not used: " + it[0], code.contains("\"" + it[0] + "\"")) }
    }

    @Test fun lookup() {
        I18nCore.load(DictT396)
        assertEquals("Show episodes", I18nCore.translate("Folgen anzeigen", I18nCore.CODES.indexOf("en")))
        assertEquals("Не підключено до Trakt", I18nCore.translate("Nicht mit Trakt verbunden", I18nCore.CODES.indexOf("uk")))
    }
}
