package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** T-684: the switch "Retry broken channels": texts in every language, off by default, and nothing is tried while it is off. */
class DictT684Test {
    private val rows = DictT684.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val dir = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream").map(::File).first { it.isDirectory }

    @Test fun everyRowHasAllLanguages() {
        assertEquals(2, rows.size)
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun theSettingsPageUsesTheseTexts() {
        val page = File(dir, "SettingsExtra.kt").readText()
        rows.forEach { assertTrue(it[0], "\"" + it[0] + "\"" in page) }
    }

    @Test fun offUntilSwitchedOn() {
        assertTrue("retry = p.getBoolean(\"_retry_on\", false)" in File(dir, "Playback.kt").readText())
        val run = File(dir, "DeadRetry.kt").readText()
        // before anything else in a run, and first in the check that also stops a running try
        assertTrue("DeadLinks.init(c)\n        if (!DeadLinks.retry) return" in run)
        assertTrue("!DeadLinks.retry || AppNav.playing" in run)
    }
}
