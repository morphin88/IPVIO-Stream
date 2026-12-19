package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerHandoverLogicTest {
    private fun take(
        switchOn: Boolean = true, live: Boolean = true, archive: Boolean = false, portal: Boolean = false, buffer: Boolean = false,
        rec: Boolean = false, pid: String? = "c1", id: String = "c1", purl: String? = "http://a/1", url: String = "http://a/1",
        failed: Boolean = false, frame: Boolean = true, taken: Boolean = false
    ) = PlayerHandoverLogic.canTake(switchOn, live, archive, portal, buffer, rec, pid, id, purl, url, failed, frame, taken)

    @Test fun takesAShowingPreviewOfTheSameChannelAndAddress() = assertTrue(take())

    @Test fun neverTakesWithTheSwitchOff() = assertFalse(take(switchOn = false))

    @Test fun neverTakesAnythingButAPlainLiveChannel() {
        assertFalse(take(live = false))
        assertFalse(take(archive = true))
        assertFalse(take(portal = true))
        assertFalse(take(buffer = true))
        assertFalse(take(rec = true))
    }

    @Test fun needsTheSameItemAndTheSameAddress() {
        assertFalse(take(pid = "c2"))
        assertFalse(take(pid = null))
        assertFalse(take(purl = "http://a/2"))
        assertFalse(take(purl = null))
    }

    @Test fun neverTakesAFailedUnshownOrAlreadyTakenPreview() {
        assertFalse(take(failed = true))
        assertFalse(take(frame = false))
        assertFalse(take(taken = true))
    }

    @Test fun stateAfterTakeFollowsThePlayer() {
        val ready = PlayerHandoverLogic.afterTake(PlayerHandoverLogic.STATE_READY, true, true)
        assertFalse(ready.buffering); assertTrue(ready.readyOnce); assertTrue(ready.playing)
        val buf = PlayerHandoverLogic.afterTake(PlayerHandoverLogic.STATE_BUFFERING, false, true)
        assertTrue(buf.buffering); assertFalse(buf.readyOnce); assertEquals(PlayerHandoverLogic.STATE_BUFFERING, buf.playbackState)
        val idle = PlayerHandoverLogic.afterTake(PlayerHandoverLogic.STATE_IDLE, false, false)
        assertFalse(idle.buffering); assertFalse(idle.readyOnce)
    }

    @Test fun previewCapStopsOnSecondsOrBytes() {
        assertFalse(PlayerHandoverLogic.previewStopsLoading(7_000_000L, 3_000_000L, 8_000_000L, 6_000_000L))
        assertTrue(PlayerHandoverLogic.previewStopsLoading(8_000_000L, 0L, 8_000_000L, 6_000_000L))
        assertTrue(PlayerHandoverLogic.previewStopsLoading(1_000_000L, 6_000_000L, 8_000_000L, 6_000_000L))
        assertFalse(PlayerHandoverLogic.previewStopsLoading(1_000_000L, 99_000_000L, 8_000_000L, 0L))
    }

    @Test fun keepsOnlyWithSwitchOnAndMoreThanOneGigabyteAndNoError() {
        assertTrue(PlayerHandoverLogic.keepAllowed(true, 1, false))
        assertTrue(PlayerHandoverLogic.keepAllowed(true, 2, false))
        assertFalse(PlayerHandoverLogic.keepAllowed(true, 0, false))
        assertFalse(PlayerHandoverLogic.keepAllowed(false, 2, false))
        assertFalse(PlayerHandoverLogic.keepAllowed(true, 2, true))
    }

    @Test fun keptPlayerIsUsedOnlyWithTheSameSignature() {
        val a = PlayerHandoverLogic.signature(0, 0, 1, true, "[A]")
        assertTrue(PlayerHandoverLogic.keptUsable(a, PlayerHandoverLogic.signature(0, 0, 1, true, "[A]")))
        assertFalse(PlayerHandoverLogic.keptUsable(a, PlayerHandoverLogic.signature(0, 1, 1, true, "[A]")))
        assertFalse(PlayerHandoverLogic.keptUsable(a, PlayerHandoverLogic.signature(0, 0, 1, false, "[A]")))
        assertFalse(PlayerHandoverLogic.keptUsable(a, PlayerHandoverLogic.signature(0, 0, 1, true, "[B]")))
        assertFalse(PlayerHandoverLogic.keptUsable(null, a))
    }

    @Test fun maskParsingAcceptsNumbersAndNames() {
        assertEquals(0, PlayerHandoverLogic.parseMask(null))
        assertEquals(0, PlayerHandoverLogic.parseMask("nonsense"))
        assertEquals(1, PlayerHandoverLogic.parseMask("1"))
        assertEquals(3, PlayerHandoverLogic.parseMask("7"))
        assertEquals(2, PlayerHandoverLogic.parseMask("keep"))
        assertEquals(3, PlayerHandoverLogic.parseMask("handover,keep"))
        assertEquals(3, PlayerHandoverLogic.parseMask("ALL"))
        assertEquals("handover=off keep=on", PlayerHandoverLogic.describe(1))
        assertEquals("handover=on keep=on", PlayerHandoverLogic.describe(0))
    }

    @Test fun openIndexIsOneBasedAndWraps() {
        assertEquals(0, KeyTestLogic.openIndex(1, 5))
        assertEquals(4, KeyTestLogic.openIndex(5, 5))
        assertEquals(0, KeyTestLogic.openIndex(6, 5))
        assertEquals(-1, KeyTestLogic.openIndex(0, 5))
        assertEquals(-1, KeyTestLogic.openIndex(3, 0))
    }
}
