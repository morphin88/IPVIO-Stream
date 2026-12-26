package com.ipvio.stream

import org.junit.Assert.*
import org.junit.Test

class ProfilePinAndTrailerTest {
    @Test fun openingAProfileWithAPinAsksForIt() {
        assertEquals(listOf(2), ParentalLogic.pinsToSwitch(1, 2, fromLocked = false, toHasPin = true))
    }

    @Test fun aLockedProfileAsksForItsOwnPinFirst() {
        assertEquals(listOf(1, 2), ParentalLogic.pinsToSwitch(1, 2, fromLocked = true, toHasPin = true))
        assertEquals(listOf(1), ParentalLogic.pinsToSwitch(1, 2, fromLocked = true, toHasPin = false))
    }

    @Test fun stayingInTheSameProfileAsksForNothing() {
        assertEquals(emptyList<Int>(), ParentalLogic.pinsToSwitch(1, 1, fromLocked = true, toHasPin = true))
    }

    @Test fun noTrailerUnderADetailPage() {
        assertTrue(BillboardLogic.trailerOn(setting = true, full = true, stopped = false, hidden = false))
        assertFalse(BillboardLogic.trailerOn(setting = true, full = true, stopped = false, hidden = true))
        assertFalse(BillboardLogic.trailerOn(setting = true, full = true, stopped = true, hidden = false))
    }
}
