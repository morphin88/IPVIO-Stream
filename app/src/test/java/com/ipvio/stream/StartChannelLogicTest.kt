package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** #210: the fixed start channel (pure, no Android). */
class StartChannelLogicTest {
    private val live = setOf("a", "b")

    @Test fun target_isTheChosenChannelWhenItIsStillALiveChannel() {
        assertEquals("a", StartChannelLogic.target("a") { it in live })
    }

    @Test fun target_isNullWhenNothingIsChosenOrTheChannelIsGone() {
        assertNull(StartChannelLogic.target("") { it in live })
        assertNull(StartChannelLogic.target("  ") { it in live })
        assertNull(StartChannelLogic.target("x") { it in live })
    }

    @Test fun toggle_choosesAndClears() {
        assertEquals("b", StartChannelLogic.toggle("", "b"))
        assertEquals("b", StartChannelLogic.toggle("a", "b"))
        assertEquals("", StartChannelLogic.toggle("b", "b"))
    }
}
