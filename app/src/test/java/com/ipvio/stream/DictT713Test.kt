package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-713 (B-1123): texts, the tab for own servers and the switch of the football field. */
class DictT713Test {
    private val rows = DictT713.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private fun source(name: String) = java.io.File(
        listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream").map { java.io.File(it) }.first { it.isDirectory }, name
    ).readText()

    @Test fun everyRowHasAllLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
            if ("{0}" in r[0]) assertTrue("placeholder missing in row: " + r[0], r.all { "{0}" in it })
        }
    }

    @Test fun ownServersAreTheLastTabOfThePlaylistPage() =
        assertEquals(3, SettingsTabLogic.PLAYLISTS.indexOf(SettingsTabLogic.SERVERS))

    @Test fun theFieldHasItsOwnSwitchAndDoesNotFollowHideResults() {
        val line = source("SportMatch.kt").lines().single { "g.situation != null" in it }
        assertTrue("SportHubPrefs.showField" in line)
        assertFalse("hideResults" in line)
        assertTrue(PlayerMenuLogic.isSwitch(PlayerMenuLogic.FIELD))
        assertTrue("\"field\"" in source("BackupCheckLogic.kt"))
    }
}
