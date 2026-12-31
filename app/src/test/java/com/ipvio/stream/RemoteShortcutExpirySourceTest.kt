package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the source of a change that needs a device to run: Do not run an old remote shortcut hours later. */
class RemoteShortcutExpirySourceTest {
    private fun src(name: String) =
        java.io.File("src/main/java/com/ipvio/stream/$name").readText().split(Regex("\\s+")).joinToString(" ")

    @Test fun theFixStaysInPlace() {
        assertTrue("OpenRequestLogic.expired(android.os.SystemClock.elapsedRealtime() - navSince)) { RemoteNav.request = null" in src("MainActivity.kt"))
        assertFalse("if (all.isEmpty()) return@LaunchedOnList val b" in src("MainActivity.kt"))
    }
}
