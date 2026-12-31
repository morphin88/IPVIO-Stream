package com.ipvio.stream

import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the source of a change that needs a device to run: Read and write the category choice file off the main thread. */
class ContentChoiceFileIoSourceTest {
    private fun src(name: String) =
        java.io.File("src/main/java/com/ipvio/stream/$name").readText().split(Regex("\\s+")).joinToString(" ")

    @Test fun theFixStaysInPlace() {
        assertTrue("val seen = withContext(Dispatchers.IO) { ContentChoiceStore.seen(c, u) }" in src("PlaylistStore.kt"))
        assertTrue("withContext(Dispatchers.IO) { ContentChoiceStore.carry(c, old, u) }" in src("PlaylistStore.kt"))
    }
}
