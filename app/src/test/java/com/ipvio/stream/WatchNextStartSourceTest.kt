package com.ipvio.stream

import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the source of a change that needs a device to run: Watch Next card: start the movie when its resume address has to be looked up. */
class WatchNextStartSourceTest {
    private fun src(name: String) =
        java.io.File("src/main/java/com/ipvio/stream/$name").readText().split(Regex("\\s+")).joinToString(" ")

    @Test fun theFixStaysInPlace() {
        assertTrue("if (playing !== before) { WatchNext.request = null; return@LaunchedOnList }" in src("MainActivity.kt"))
    }
}
