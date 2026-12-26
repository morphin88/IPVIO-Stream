package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-602: a late "Play" from the phone, searches that are overtaken, the address for the QR codes, the downloaded update. */
class RemoteStartLogicTest {
    @Test
    fun aPlayRequestIsDroppedOnlyWhenNobodyTookItUpForAMinute() {
        assertFalse(PlayRequestLogic.tooLate(0))
        assertFalse(PlayRequestLogic.tooLate(PlayRequestLogic.TAKE_UP_MS))
        assertTrue(PlayRequestLogic.tooLate(PlayRequestLogic.TAKE_UP_MS + 1))
        assertTrue(PlayRequestLogic.tooLate(3 * 60 * 60_000L))
    }

    @Test
    fun aSearchEndsWhenTheTypingWentOn() {
        val p = SearchPasses()
        val br = p.start("br")
        assertFalse(br())
        val bre = p.start("Bre")
        assertTrue(br())
        assertFalse(bre())
        p.start("br")   // a letter taken back
        assertTrue(bre())
    }

    @Test
    fun aSearchForAnotherTextOrTheSameTextIsLeftAlone() {
        val p = SearchPasses()
        val first = p.start("deich")
        p.start("arena")   // a second phone
        assertFalse(first())
        p.start("deich")
        assertFalse(first())
        p.start("")
        assertFalse(first())
    }

    @Test
    fun theTunnelAddressIsUsedOnlyWhenThereIsNoOther() {
        assertEquals("192.168.1.5", LanAddressLogic.pick(listOf(true to "10.2.0.2", false to "192.168.1.5")))
        assertEquals("192.168.1.5", LanAddressLogic.pick(listOf(false to "192.168.1.5", false to "192.168.2.9")))
        assertEquals("10.2.0.2", LanAddressLogic.pick(listOf(true to "10.2.0.2")))
        assertNull(LanAddressLogic.pick(emptyList<Pair<Boolean, String>>()))
    }

    @Test
    fun onlyAnInstalledOrOlderDownloadGoes() {
        assertTrue(UpdateCacheLogic.done(158, 158))
        assertTrue(UpdateCacheLogic.done(157, 158))
        assertFalse(UpdateCacheLogic.done(159, 158))   // waiting to be installed
        assertFalse(UpdateCacheLogic.done(0, 158))
        assertFalse(UpdateCacheLogic.done(158, 0))
    }
}
