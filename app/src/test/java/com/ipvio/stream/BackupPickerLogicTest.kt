package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupPickerLogicTest {
    @Test fun fastCancelMeansNoPicker() {
        assertTrue(BackupPickerLogic.looksMissing(1000, 1300))
    }

    @Test fun slowCancelIsTheUser() {
        assertFalse(BackupPickerLogic.looksMissing(1000, 1000 + BackupPickerLogic.FAST_CANCEL_MS))
        assertFalse(BackupPickerLogic.looksMissing(1000, 9000))
    }

    @Test fun clockGoingBackwardsIsIgnored() {
        assertFalse(BackupPickerLogic.looksMissing(5000, 4000))
    }

    @Test fun playlistMessageNamesTheWifiTransfer() {
        assertTrue(BackupPickerLogic.saveMessage(true).contains("Wi-Fi transfer"))
        assertTrue(BackupPickerLogic.saveMessage(true).contains("Include playlists with logins"))
    }

    @Test fun plainMessageNamesCreateBackup() {
        assertEquals("This device has no file picker. Use \"Create backup\" instead.", BackupPickerLogic.saveMessage(false))
    }
}
