package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-682 (B-1060): texts, quick settings row and backup of the card style. */
class DictT682Test {
    private val rows = DictT682.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun theQuickSettingsOfLiveTvOfferTheCardStyle() {
        for (playlists in listOf(true, false)) assertTrue(QuickPanelLogic.Row.CARD_STYLE in QuickPanelLogic.live(playlists))
        assertFalse(QuickPanelLogic.Row.CARD_STYLE in QuickPanelLogic.guide(touch = false))
    }

    @Test fun theCardStyleIsPartOfTheBackup() {
        val dir = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream").map { java.io.File(it) }.first { it.isDirectory }
        assertTrue("\"card_colors\"" in java.io.File(dir, "BackupCheckLogic.kt").readText())
        assertTrue("\"ipvio_livetv\"" in java.io.File(dir, "Backup.kt").readText())
    }
}
