package com.ipvio.stream

import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the source of a change that needs a device to run: Disconnect Trakt without a disk write on the main thread. */
class TraktDisconnectNoCommitSourceTest {
    private fun src(name: String) =
        java.io.File("src/main/java/com/ipvio/stream/$name").readText().split(Regex("\\s+")).joinToString(" ")

    @Test fun theFixStaysInPlace() {
        assertTrue("slot.set { prefs(context).edit().remove(KEY).apply(); true }" in src("TraktAuth.kt"))
    }
}
