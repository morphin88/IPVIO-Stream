package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-727 (#555): the question comes after three episodes without any input. */
class StillWatchingLogicTest {
    @Test fun asksAfterThreeEpisodesWithoutInput() {
        val c = StillWatchingLogic.Counter()
        // episode 1 was started by hand: it does not count
        assertEquals(listOf(false, false, false, true), List(4) { c.ask(10, true) })
        // after the question the count starts again
        assertEquals(listOf(false, false, false, true), List(4) { c.ask(11, true) })
    }

    @Test fun anyInputStartsTheCountAgain() {
        val c = StillWatchingLogic.Counter()
        c.ask(1, true); c.ask(1, true); c.ask(1, true)
        assertTrue(c.wouldAsk(1, true)); assertFalse(c.wouldAsk(2, true))
        assertEquals(listOf(false, false, false, true), List(4) { c.ask(2, true) })
    }

    @Test fun switchedOffNeverAsks() {
        val c = StillWatchingLogic.Counter()
        assertFalse((1..20).any { c.ask(1, false) })
    }

    @Test fun everyTextHasAllLanguages() {
        val rows = DictT727.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
        assertTrue(rows.isNotEmpty())
        for (r in rows) { assertEquals(r[0], 16, r.size); assertTrue(r[0], r.none { it.isBlank() }) }
    }
}
