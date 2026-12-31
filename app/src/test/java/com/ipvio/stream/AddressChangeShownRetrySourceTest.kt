package com.ipvio.stream

import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the source of a change that needs a device to run: Retry the rebuild after a shown playlist gets a new address. */
class AddressChangeShownRetrySourceTest {
    private fun src(name: String) =
        java.io.File("src/main/java/com/ipvio/stream/$name").readText().split(Regex("\\s+")).joinToString(" ")

    @Test fun theFixStaysInPlace() {
        assertTrue("if (!applyMulti(app)) switchScope.launch {" in src("PlaylistStore.kt"))
    }
}
