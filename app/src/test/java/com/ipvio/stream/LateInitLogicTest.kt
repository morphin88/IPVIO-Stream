package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LateInitLogicTest {
    @Test fun waitsForTheFirstFrame() {
        assertFalse(LateInitLogic.ready(0, true, 10_000))
    }

    @Test fun runsWhenHomeShowedItsRows() {
        assertTrue(LateInitLogic.ready(1, true, 0))
    }

    @Test fun waitsForHomeUntilTheCap() {
        assertFalse(LateInitLogic.ready(1, false, LateInitLogic.CAP_MS - 1))
        assertTrue(LateInitLogic.ready(1, false, LateInitLogic.CAP_MS))
    }

    @Test fun liveSyncOnlyInFront() {
        assertTrue(LateInitLogic.liveSyncMayStart(true))
        assertFalse(LateInitLogic.liveSyncMayStart(false))
    }

    @Test fun lineHasNumbersOnly() {
        assertEquals("Start: late init after 1200 ms, took 35 ms", LateInitLogic.line(1200, 35))
    }
}
