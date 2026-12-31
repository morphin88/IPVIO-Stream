package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the source of a change that needs a device to run: Remove the titles of a deleted shown playlist at once. */
class RemoveShownPlaylistSourceTest {
    private fun src(name: String) =
        java.io.File("src/main/java/com/ipvio/stream/$name").readText().split(Regex("\\s+")).joinToString(" ")

    @Test fun theFixStaysInPlace() {
        assertTrue("withContext(Dispatchers.Default) { rebuild(app) }" in src("PlaylistStore.kt"))
        assertFalse("if (!wasShown) extras.remove(lists[i].url)" in src("PlaylistStore.kt"))
    }
}
