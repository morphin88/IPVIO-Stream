package com.ipvio.stream

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusRetryLogicTest {
    @Test fun rowOnScreenNeedsNoScroll() = runBlocking {
        var scrolls = 0
        assertTrue(askAfterScroll({ true }, { scrolls++ }) {})
        assertEquals(0, scrolls)
    }

    @Test fun refusedRowIsScrolledToAndAskedAgain() = runBlocking {
        var scrolled = false
        var waits = 0
        assertTrue(askAfterScroll({ scrolled && waits >= 2 }, { scrolled = true }) { waits++ })
        assertEquals(2, waits)
    }

    @Test fun givesUpAfterTheTries() = runBlocking {
        var waits = 0
        assertFalse(askAfterScroll({ false }, {}, tries = 5) { waits++ })
        assertEquals(5, waits)
    }
}
