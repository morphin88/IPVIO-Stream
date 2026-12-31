package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the source of a change that needs a device to run: Let a user action stop the background rebuild of shown playlists. */
class BackgroundMergeLockSourceTest {
    private fun src(name: String) =
        java.io.File("src/main/java/com/ipvio/stream/$name").readText().split(Regex("\\s+")).joinToString(" ")

    @Test fun theFixStaysInPlace() {
        assertFalse("loadLock.tryTake(LoadLockLogic.Owner.LOAD, u) else takeLoadLock(u)" in src("PlaylistStore.kt"))
    }

    @Test fun onlyTheRebuildIsStoppedNotItsCaller() {
        assertTrue("launch(Dispatchers.IO) { job = currentCoroutineContext()[Job] loadExtras(c, network = false) done = true }" in src("PlaylistStore.kt"))
        assertTrue("extras[url] = r; extrasRenewed.remove(url)" in src("PlaylistStore.kt"))
        assertFalse("if (extrasRenewed.remove(url)) extras.remove(url)" in src("PlaylistStore.kt"))
    }
}
