package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** Issue #223: short download counts in the subtitle list. */
class SubDownloadsShortTest {
    @Test fun formatsCounts() {
        assertEquals("", SubSearchLogic.downloadsShort(0))
        assertEquals("950", SubSearchLogic.downloadsShort(950))
        assertEquals("1.2k", SubSearchLogic.downloadsShort(1234))
        assertEquals("34k", SubSearchLogic.downloadsShort(34567))
        assertEquals("1.5M", SubSearchLogic.downloadsShort(1_540_000))
    }
}
