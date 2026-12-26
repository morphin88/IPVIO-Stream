package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-656: tabs of the long settings pages, their search hits and the tab bar that is wider than the screen. */
class SettingsTabLogicTest {
    private val pages = mapOf(
        0 to SettingsTabLogic.GENERAL, 5 to SettingsTabLogic.PLAYER, 6 to SettingsTabLogic.AUDIO, 8 to SettingsTabLogic.LIVE,
        9 to SettingsTabLogic.PLAYLISTS, 11 to SettingsTabLogic.API_KEYS, SettingsNav.BACKUP to BackupFlowLogic.TAB_NAMES
    )

    @Test fun aSearchHitNamesATabOfItsPage() {
        SETTING_HITS.filter { it.page in pages }.forEach { h ->
            h.row?.let { assertTrue(h.label + " -> " + it, it in pages.getValue(h.page)) }
        }
    }

    @Test fun everyHitOfASplitPageNamesItsTab() {
        SETTING_HITS.filter { it.page in pages && it.page != SettingsNav.BACKUP }
            .forEach { assertTrue(it.label, it.row != null) }
    }

    @Test fun bothTrailerSwitchesAreOnTheTrailerTab() {
        val hits = SETTING_HITS.filter { it.label.startsWith("Trailer") }
        assertEquals(2, hits.size)
        hits.forEach { assertEquals(SettingsTabLogic.TRAILER, it.row) }
    }

    @Test fun noTabNameTwiceOnAPage() {
        pages.values.forEach { assertEquals(it.size, it.toSet().size) }
    }

    @Test fun theOpenTabIsScrolledIntoView() {
        assertNull(SettingsTabLogic.reveal(value = 0, viewport = 500, start = 100, width = 100))
        assertEquals(400, SettingsTabLogic.reveal(value = 0, viewport = 500, start = 800, width = 100))
        assertEquals(50, SettingsTabLogic.reveal(value = 300, viewport = 500, start = 50, width = 100))
        assertNull(SettingsTabLogic.reveal(value = 0, viewport = 0, start = 800, width = 100))
    }

    @Test fun arrowsOnlyWhenTheRowIsWiderThanTheScreen() {
        assertFalse(SettingsTabLogic.overflows(0))
        assertFalse(SettingsTabLogic.overflows(Int.MAX_VALUE))   // not laid out yet
        assertTrue(SettingsTabLogic.overflows(1))
    }
}
