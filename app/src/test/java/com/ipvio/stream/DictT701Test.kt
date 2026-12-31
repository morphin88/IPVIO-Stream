package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-701 (B-1111): texts and backup of the reminder words. */
class DictT701Test {
    private val rows = DictT701.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun theSettingsArePartOfTheBackup() {
        val dir = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream").map { java.io.File(it) }.first { it.isDirectory }
        val text = java.io.File(dir, "BackupCheckLogic.kt").readText()
        assertTrue("\"ipvio_watchlist\" to flags(\"desc\")" in text)
    }
}
