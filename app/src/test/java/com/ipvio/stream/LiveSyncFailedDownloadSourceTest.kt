package com.ipvio.stream

import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the source of a change that needs a device to run: Keep the error when a live sync download fails. */
class LiveSyncFailedDownloadSourceTest {
    private fun src(name: String) =
        java.io.File("src/main/java/com/ipvio/stream/$name").readText().split(Regex("\\s+")).joinToString(" ")

    @Test fun theFixStaysInPlace() {
        assertTrue("if (!failedAny) { lastOk = System.currentTimeMillis(); lastError = \"\" }" in src("LiveSync.kt"))
    }
}
