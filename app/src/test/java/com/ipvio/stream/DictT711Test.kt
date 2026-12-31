package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-711 (B-1121): texts of the playing field. */
class DictT711Test {
    private val rows = DictT711.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun theFieldIsOnlyShownWhileTheGameRuns() {
        val dir = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream").map { java.io.File(it) }.first { it.isDirectory }
        val text = java.io.File(dir, "SportMatch.kt").readText()
        assertTrue("g.state == 1 && g.situation != null" in text)
    }
}
