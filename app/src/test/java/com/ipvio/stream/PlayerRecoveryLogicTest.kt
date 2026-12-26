package com.ipvio.stream

import com.ipvio.stream.PlayerRecoveryLogic.Choice
import com.ipvio.stream.PlayerRecoveryLogic.Stall
import org.junit.Assert.*
import org.junit.Test

class PlayerRecoveryLogicTest {
    private val L = PlayerRecoveryLogic

    @Test fun `a stuck movie reconnects up to the limit and then gives up`() {
        val max = PlaybackTuningLogic.watchdogTries(PlaybackTuningLogic.NORMAL)
        assertEquals(Stall.WAIT, L.onStall(false, 30_000, 0, max))
        assertEquals(Stall.RECONNECT, L.onStall(false, 30_001, 0, max))
        assertEquals(Stall.RECONNECT, L.onStall(false, 30_001, max - 1, max))
        assertEquals(Stall.WAIT, L.onStall(false, 30_000, max, max))
        assertEquals(Stall.GIVE_UP, L.onStall(false, 30_001, max, max))
    }

    @Test fun `live never gives up on a stall`() {
        assertEquals(Stall.WAIT, L.onStall(true, 10_000, 500, 2))
        assertEquals(Stall.RECONNECT, L.onStall(true, 10_001, 500, 2))
    }

    @Test fun `only choices that work are offered, and always a way to retry and to leave`() {
        assertEquals(listOf(Choice.RETRY, Choice.BACK), L.choices(live = false, sources = 0, previousChannel = false))
        assertEquals(listOf(Choice.RETRY, Choice.BACK), L.choices(live = false, sources = 1, previousChannel = true))
        assertEquals(listOf(Choice.RETRY, Choice.SOURCE, Choice.BACK), L.choices(live = false, sources = 2, previousChannel = false))
        assertEquals(Choice.entries.toList(), L.choices(live = true, sources = 3, previousChannel = true))
    }

    @Test fun `retry continues where the title stopped`() {
        assertEquals(95_000L, L.retryAt(false, 95_000, 10_000))
        assertEquals(10_000L, L.retryAt(false, 0, 10_000))
        assertEquals(0L, L.retryAt(false, 0, -1))
        assertEquals(0L, L.retryAt(true, 95_000, 10_000))
    }

    @Test fun `the arrow keys keep their live meaning at the ends of the buttons`() {
        assertFalse(L.movesFocus(right = false, index = 0, count = 3))
        assertTrue(L.movesFocus(right = true, index = 0, count = 3))
        assertTrue(L.movesFocus(right = false, index = 2, count = 3))
        assertFalse(L.movesFocus(right = true, index = 2, count = 3))
    }

    @Test fun `the new texts exist in all languages`() {
        for (key in listOf(PLAYER_STALLED, PLAYER_OTHER_SOURCE)) {
            val row = DictT489.lines().first { it.startsWith("$key¦") }.split("¦")
            assertEquals(key, 16, row.size)
            assertTrue(key, row.none { it.isBlank() })
        }
    }

    // T-543

    /** A channel that never starts: rounds of the error path, of the watchdog and of the server ending the stream count alike. */
    @Test fun `a channel that never started offers the buttons from the third round on`() {
        val max = PlaybackTuningLogic.errorRetries(PlaybackTuningLogic.NORMAL, true)
        assertEquals(listOf(false, false) + List(48) { true }, (1..50).map { L.offerEarly(live = true, everReady = false, round = it, limit = max) })
    }

    @Test fun `the buttons come together with the first message, not before it`() {
        val first = (1..10).first { LiveRecoverLogic.showMessage(true, it, 2004) }
        assertEquals(first, (1..10).first { L.offerEarly(true, false, it, 50) })
    }

    @Test fun `the retries go on behind the buttons, with the numbers of T-489`() {
        assertEquals(listOf(20, 50, 100), (0..2).map { PlaybackTuningLogic.errorRetries(it, true) })
        assertEquals(listOf(1, 3, 6), (0..2).map { PlaybackTuningLogic.errorRetries(it, false) })
        assertEquals(Stall.RECONNECT, L.onStall(true, 10_001, 500, 2))
    }

    @Test fun `a channel that had played keeps its quiet retries, only an endless stall offers the buttons`() {
        for (r in 1..50) assertFalse(L.offerEarly(live = true, everReady = true, round = r, limit = 50))
        assertTrue(L.offerEarly(live = true, everReady = true, round = 51, limit = 50))
    }

    @Test fun `movies keep the rule of T-489`() {
        for (r in 1..100) for (ready in listOf(true, false)) assertFalse(L.offerEarly(live = false, everReady = ready, round = r, limit = 3))
    }

    @Test fun `buttons that come or go leave the cursor of an open menu, list, guide or bar alone`() {
        assertFalse(L.takesFocus(open = true, hasFocus = true))
        assertTrue(L.takesFocus(open = false, hasFocus = true))
        assertTrue(L.takesFocus(open = false, hasFocus = false))
        // the cursor was on a button that is gone now
        assertTrue(L.takesFocus(open = true, hasFocus = false))
    }
}
