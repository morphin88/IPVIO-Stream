package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveFallbackLogicTest {
    @Test fun startFailsAfterThreeErrorsWithoutPicture() {
        assertFalse(LiveFallbackLogic.startFailed(readyOnce = false, errors = 2))
        assertTrue(LiveFallbackLogic.startFailed(readyOnce = false, errors = 3))
        assertFalse(LiveFallbackLogic.startFailed(readyOnce = true, errors = 30))
    }

    @Test fun addKeepsTheOrderAndRefusesSelfDoublesAndAFourth() {
        var list = LiveFallbackLogic.add(emptyList(), "a", "b")
        list = LiveFallbackLogic.add(list, "a", "c")
        assertEquals(listOf("b", "c"), LiveFallbackLogic.add(list, "a", "a"))
        assertEquals(listOf("b", "c"), LiveFallbackLogic.add(list, "a", "b"))
        list = LiveFallbackLogic.add(list, "a", "d")
        assertEquals(listOf("b", "c", "d"), LiveFallbackLogic.add(list, "a", "e"))
    }

    @Test fun nextOwnSkipsTriedAndCurrent() {
        val own = listOf("u1", "u2", "u3")
        assertEquals("u1", LiveFallbackLogic.nextOwn(own, "main", emptySet()))
        assertEquals("u3", LiveFallbackLogic.nextOwn(own, "u2", setOf("main", "u1")))
        assertNull(LiveFallbackLogic.nextOwn(own, "u3", setOf("u1", "u2")))
    }
}
