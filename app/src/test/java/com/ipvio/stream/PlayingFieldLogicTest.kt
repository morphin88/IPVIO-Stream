package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-711 (#624, B-1121): position of the ball. */
class PlayingFieldLogicTest {
    @Test fun yardLineToPosition() {
        assertEquals(35, PlayingFieldLogic.position("KC 35", "KC", "BUF"))
        assertEquals(65, PlayingFieldLogic.position("BUF 35", "KC", "BUF"))
        assertEquals(50, PlayingFieldLogic.position("50", "KC", "BUF"))
        listOf("", "35", "NYG 35", "KC 60", "KC x").forEach { assertNull(it, PlayingFieldLogic.position(it, "KC", "BUF")) }
    }

    @Test fun lineToGainFollowsTheDirectionOfPlay() {
        assertEquals(45, PlayingFieldLogic.toGain(35, 10, homeHasBall = true))
        assertEquals(25, PlayingFieldLogic.toGain(35, 10, homeHasBall = false))
        assertEquals(100, PlayingFieldLogic.toGain(97, 8, homeHasBall = true))
        assertNull(PlayingFieldLogic.toGain(35, 0, homeHasBall = true))
    }

    @Test fun nothingIsShownBeforeTheDelayIsOver() {
        var h = PlayingFieldLogic.seen(emptyList<Pair<Long, String>>(), "a", 1_000)
        h = PlayingFieldLogic.seen(h, "a", 2_000)
        h = PlayingFieldLogic.seen(h, "b", 31_000)
        assertEquals(2, h.size)
        assertNull(PlayingFieldLogic.delayed(h, 20_000, 30_000))
        assertEquals("a", PlayingFieldLogic.delayed(h, 40_000, 30_000))
        assertEquals("b", PlayingFieldLogic.delayed(h, 61_000, 30_000))
        assertEquals("b", PlayingFieldLogic.delayed(h, 31_000, 0))
    }
}
