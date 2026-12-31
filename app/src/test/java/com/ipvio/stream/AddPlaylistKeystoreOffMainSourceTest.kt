package com.ipvio.stream

import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the source of a change that needs a device to run: Write the pending load state off the main thread. */
class AddPlaylistKeystoreOffMainSourceTest {
    private fun src(name: String) =
        java.io.File("src/main/java/com/ipvio/stream/$name").readText().split(Regex("\\s+")).joinToString(" ")

    @Test fun theFixStaysInPlace() {
        assertTrue("withContext(NonCancellable + Dispatchers.IO) { val prev = pending(c)" in src("PlaylistStore.kt"))
    }
}
