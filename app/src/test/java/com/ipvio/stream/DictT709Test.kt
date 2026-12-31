package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-709 (B-1119): texts of the Jellyfin window; its file never leaves the device. */
class DictT709Test {
    private val rows = DictT709.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun theSignInIsNotPartOfTheBackup() {
        val dir = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream").map { java.io.File(it) }.first { it.isDirectory }
        val text = java.io.File(dir, "Backup.kt").readText()
        org.junit.Assert.assertFalse("ipvio_jellyfin" in text)
    }
}
