package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the source of a change that needs a device to run: Decrypt the sync password off the main thread. */
class SyncPasswordOffMainSourceTest {
    private fun src(name: String) =
        java.io.File("src/main/java/com/ipvio/stream/$name").readText().split(Regex("\\s+")).joinToString(" ")

    @Test fun theFixStaysInPlace() {
        assertTrue("pass = withContext(Dispatchers.IO) { DriveSync.passphrase(ctx).orEmpty() }" in src("DriveUi.kt"))
        assertFalse("mutableStateOf(DriveSync.passphrase(ctx)" in src("DriveUi.kt"))
    }
}
