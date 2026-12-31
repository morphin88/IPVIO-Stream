package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-704 (B-1114): texts of the public guides. */
class DictT704Test {
    private val rows = DictT704.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun theSourceIsTheOnlyAddress() {
        val dir = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream").map { java.io.File(it) }.first { it.isDirectory }
        val text = java.io.File(dir, "PublicGuideLogic.kt").readText()
        assertTrue("epgshare01.online" in text)
    }
}
