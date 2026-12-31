package com.ipvio.stream

import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the source of a change that needs a device to run: Keep episode progress at its limit of series. */
class EpisodeProgressLimitSourceTest {
    private fun src(name: String) =
        java.io.File("src/main/java/com/ipvio/stream/$name").readText().split(Regex("\\s+")).joinToString(" ")

    @Test fun theFixStaysInPlace() {
        assertTrue("val over = p.all.size + (if (p.contains(seriesId)) 0 else 1) - MAX_SERIES" in src("Store.kt"))
    }
}
