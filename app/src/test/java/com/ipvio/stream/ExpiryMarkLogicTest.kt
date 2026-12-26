package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExpiryMarkLogicTest {
    private val none = PlaylistExpiryLogic.NONE

    @Test fun aShownReminderIsStored() {
        assertEquals(PlaylistExpiryLogic.step(1L), ExpiryMarkLogic.send(1L, none) { true })
    }

    @Test fun aReminderThatCouldNotBeShownComesAgain() {
        assertNull(ExpiryMarkLogic.send(1L, none) { false })
    }

    @Test fun nothingIsSentWhenNothingIsDue() {
        var calls = 0
        assertNull(ExpiryMarkLogic.send(1L, PlaylistExpiryLogic.step(1L)!!) { calls++; true })
        assertNull(ExpiryMarkLogic.send(1000L, none) { calls++; true })
        assertEquals(0, calls)
    }
}
