package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-376b: tabs of the Backup page, the Drive status line, "Back up now" and the password of a Drive restore. */
class BackupFlowLogicTest {
    @Test
    fun driveTabIsAlwaysThereAndAWorkingTabIsSelectedFirst() {
        assertEquals(listOf(BackupFlowLogic.Way.DRIVE, BackupFlowLogic.Way.PHONE, BackupFlowLogic.Way.FILE), BackupFlowLogic.WAYS)
        assertEquals(listOf("Google Drive", "Handy (WLAN)", "Datei"), BackupFlowLogic.TAB_NAMES)
        assertEquals(0, BackupFlowLogic.firstWay(BackupFlowLogic.WAYS, driveAvailable = true))
        assertEquals(1, BackupFlowLogic.firstWay(BackupFlowLogic.WAYS, driveAvailable = false))
    }

    @Test
    fun missingDriveNamesOnlyTheWaysThatAreOffered() {
        assertTrue(BackupFlowLogic.driveMissingText(true).contains("Datei"))
        assertFalse(BackupFlowLogic.driveMissingText(false).contains("Datei"))
    }

    @Test
    fun statusLineFollowsThePassword() {
        assertEquals(BackupFlowLogic.DRIVE_WITH_PLAYLISTS, BackupFlowLogic.driveStatusLine(true))
        assertEquals(BackupFlowLogic.DRIVE_WITHOUT_PLAYLISTS, BackupFlowLogic.driveStatusLine(false))
    }

    @Test
    fun backupNowAsksOnlyWithoutValidPassword() {
        assertEquals(BackupFlowLogic.BackupNow.WITH_PLAYLISTS, BackupFlowLogic.backupNow(true))
        assertEquals(BackupFlowLogic.BackupNow.ASK, BackupFlowLogic.backupNow(false))
    }

    @Test
    fun restoreCardAsksForPasswordOnlyWhenNeeded() {
        assertFalse(BackupFlowLogic.restoreNeedsPassword(hasSecure = false, knownPasswordValid = false, wrongOnce = false))
        assertFalse(BackupFlowLogic.restoreNeedsPassword(hasSecure = true, knownPasswordValid = true, wrongOnce = false))
        assertTrue(BackupFlowLogic.restoreNeedsPassword(hasSecure = true, knownPasswordValid = false, wrongOnce = false))
        assertTrue(BackupFlowLogic.restoreNeedsPassword(hasSecure = true, knownPasswordValid = true, wrongOnce = true))
    }

    @Test
    fun restorePasswordPrefersTheKnownOneUntilItFails() {
        assertEquals("knownpass1", BackupFlowLogic.restorePassword("knownpass1", "typed-pass", false))
        assertEquals("typed-pass", BackupFlowLogic.restorePassword("knownpass1", "typed-pass", true))
        assertEquals("typed-pass", BackupFlowLogic.restorePassword("", "typed-pass", false))
        assertEquals("typed-pass", BackupFlowLogic.restorePassword("short", "typed-pass", false))
    }

    @Test
    fun restoreNeedsLongPasswordOnlyForEncryptedPlaylists() {
        assertTrue(BackupFlowLogic.restoreCanProceed(hasSecure = false, playlistsChosen = true, password = ""))
        assertTrue(BackupFlowLogic.restoreCanProceed(hasSecure = true, playlistsChosen = false, password = ""))
        assertFalse(BackupFlowLogic.restoreCanProceed(hasSecure = true, playlistsChosen = true, password = "short"))
        assertTrue(BackupFlowLogic.restoreCanProceed(hasSecure = true, playlistsChosen = true, password = "long-enough"))
    }

    @Test
    fun firstStartAlwaysOffersDriveAndNoFileOnFireTv() {
        val d = BackupFlowLogic.Way.DRIVE; val p = BackupFlowLogic.Way.PHONE; val f = BackupFlowLogic.Way.FILE
        assertEquals(listOf(d, p, f), BackupFlowLogic.firstStartWays(fireTv = false))
        assertEquals(listOf(d, p), BackupFlowLogic.firstStartWays(fireTv = true))
    }

    @Test
    fun fileOptionRule() {
        assertTrue(BackupFlowLogic.fileOptionShown(false))
        assertFalse(BackupFlowLogic.fileOptionShown(true))
    }

    @Test
    fun restoreUrlAppendsTheRestoreRouteOnce() {
        assertEquals("http://192.168.1.5:8080/restore", BackupFlowLogic.restoreUrl("http://192.168.1.5:8080"))
        assertEquals("http://192.168.1.5:8080/restore", BackupFlowLogic.restoreUrl("http://192.168.1.5:8080/"))
    }

    // ---- T-376d ----

    @Test
    fun restartNoteDependsOnPlaylistAfterRestore() {
        assertEquals(BackupFlowLogic.NOTE_RESTORED_TEXT, BackupFlowLogic.restartNote(BackupFlowLogic.NOTE_RESTORED, true))
        assertEquals(BackupFlowLogic.NOTE_RESTORED_NO_PLAYLIST_TEXT, BackupFlowLogic.restartNote(BackupFlowLogic.NOTE_RESTORED, false))
    }

    @Test
    fun undoNoteIgnoresPlaylistState() {
        assertEquals(BackupFlowLogic.NOTE_UNDONE_TEXT, BackupFlowLogic.restartNote(BackupFlowLogic.NOTE_UNDONE, true))
        assertEquals(BackupFlowLogic.NOTE_UNDONE_TEXT, BackupFlowLogic.restartNote(BackupFlowLogic.NOTE_UNDONE, false))
    }

    @Test
    fun unknownOrMissingNoteCodeShowsNothing() {
        assertNull(BackupFlowLogic.restartNote(null, true))
        assertNull(BackupFlowLogic.restartNote("other", false))
    }

    @Test
    fun noPlaylistsLineOnlyForBackupsWithoutPlaylists() {
        assertEquals(BackupFlowLogic.NO_PLAYLISTS_LINE, BackupFlowLogic.noPlaylistsLine(hasSecure = false, hasPlainPlaylists = false))
        assertNull(BackupFlowLogic.noPlaylistsLine(hasSecure = true, hasPlainPlaylists = false))
        assertNull(BackupFlowLogic.noPlaylistsLine(hasSecure = false, hasPlainPlaylists = true))
    }
}
