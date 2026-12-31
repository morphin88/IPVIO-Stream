package com.ipvio.stream

import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the source of a change that needs a device to run: Apply the content mode to titles added after loading. */
class AddedTitlesContentModeSourceTest {
    private fun src(name: String) =
        java.io.File("src/main/java/com/ipvio/stream/$name").readText().split(Regex("\\s+")).joinToString(" ")

    @Test fun theFixStaysInPlace() {
        assertTrue("it.lang !in shownHidden && PlaylistModeLogic.allows(mask, it.kind)" in src("PlaylistStore.kt"))
    }
}
