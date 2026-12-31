package com.ipvio.stream

import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the source of a change that needs a device to run: Reset all settings: keep the one-time default markers so trailers stay off. */
class ResetKeepsDefaultMarkersSourceTest {
    private fun src(name: String) =
        java.io.File("src/main/java/com/ipvio/stream/$name").readText().split(Regex("\\s+")).joinToString(" ")

    @Test fun theFixStaysInPlace() {
        assertTrue("it == TrailerDefaultLogic.DONE_KEY" in src("General.kt"))
        assertTrue("it == KeepAwakeDefaultLogic.DONE_KEY" in src("General.kt"))
    }
}
