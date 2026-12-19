package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupSelectLogicTest {
    private val files = listOf("ipvio_lib", "ipvio_lib_p2", "ipvio_hist", "ipvio_watch_p3", "ipvio_general", "ipvio_settings", "ipvio_discover")

    @Test fun defaultSelectionIncludesEveryFile() {
        assertTrue(files.all { BackupSelectLogic.includes(BackupSelectLogic.ALL, it) })
        assertTrue(BackupSelectLogic.isComplete(BackupSelectLogic.ALL))
    }

    @Test fun favoritesOnlyKeepsFavoriteFilesOfEveryProfile() {
        val c = setOf(SyncLogic.Category.FAVORITES)
        assertEquals(listOf("ipvio_lib", "ipvio_lib_p2"), files.filter { BackupSelectLogic.includes(c, it) })
    }

    @Test fun historyOnlyKeepsHistoryFiles() {
        val c = setOf(SyncLogic.Category.HISTORY)
        assertEquals(listOf("ipvio_hist", "ipvio_watch_p3"), files.filter { BackupSelectLogic.includes(c, it) })
    }

    @Test fun settingsPartTakesEverythingElse() {
        val c = setOf(SyncLogic.Category.SETTINGS)
        assertEquals(listOf("ipvio_general", "ipvio_settings", "ipvio_discover"), files.filter { BackupSelectLogic.includes(c, it) })
    }

    @Test fun partsTogetherCoverEveryFileExactlyOnce() {
        for (f in files) assertEquals(1, SyncLogic.Category.values().count { BackupSelectLogic.includes(setOf(it), f) })
    }

    @Test fun toggleSwitchesAPartOffAndOn() {
        val off = BackupSelectLogic.toggle(BackupSelectLogic.ALL, SyncLogic.Category.HISTORY)
        assertFalse(SyncLogic.Category.HISTORY in off)
        assertFalse(BackupSelectLogic.isComplete(off))
        assertEquals(BackupSelectLogic.ALL, BackupSelectLogic.toggle(off, SyncLogic.Category.HISTORY))
    }

    @Test fun lastChosenPartCannotBeSwitchedOff() {
        val one = setOf(SyncLogic.Category.SETTINGS)
        assertEquals(one, BackupSelectLogic.toggle(one, SyncLogic.Category.SETTINGS))
    }

    @Test fun orderedFollowsTheEnumOrder() {
        val c = setOf(SyncLogic.Category.SETTINGS, SyncLogic.Category.FAVORITES)
        assertEquals(listOf(SyncLogic.Category.FAVORITES, SyncLogic.Category.SETTINGS), BackupSelectLogic.ordered(c))
    }
}
