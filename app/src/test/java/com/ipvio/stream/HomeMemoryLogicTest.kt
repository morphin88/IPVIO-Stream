package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeMemoryLogicTest {
    private val mb = 1048576L

    @Test fun lineShowsEveryHolder() {
        val r = HomeMemoryLogic.Reading(96 * mb, 192 * mb, 40 * mb, 310 * mb, 60_000, 52_000, 20 * mb, 24 * mb, 3, 11 * mb, true)
        assertEquals(
            "Memory after Home: heap 96.0 MB of 192.0 MB, native 40.0 MB, total PSS 310.0 MB, window 60,000 titles, " +
                "slim index 52,000 entries, image cache 20.0 MB of 24.0 MB, baked pictures 3 (11.0 MB), live preview on",
            HomeMemoryLogic.line(r)
        )
    }

    @Test fun unknownValuesAreNamed() {
        val r = HomeMemoryLogic.Reading(-1, -1, -1, -1, -1, -1, -1, -1, -1, -1, false)
        val s = HomeMemoryLogic.line(r)
        assertTrue(s.contains("heap unknown of unknown"))
        assertTrue(s.contains("window unknown titles"))
        assertTrue(s.contains("live preview off"))
    }

    @Test fun delayIsThreeSeconds() = assertEquals(3_000L, HomeMemoryLogic.DELAY_MS)
}
