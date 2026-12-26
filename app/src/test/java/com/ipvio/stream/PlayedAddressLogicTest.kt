package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayedAddressLogicTest {
    private val a = "stalker://1/live/a"
    private val b = "stalker://1/live/b"
    private val addressA = "http://server.example.invalid/a.ts?token=1"

    @Test fun afterAZapTheChannelBeforeDoesNotFit() {
        assertTrue(PlayedAddressLogic.fits(a, resolvedFor = a))
        assertFalse(PlayedAddressLogic.fits(b, resolvedFor = a))
    }

    @Test fun backOnTheFirstChannelBeforeThePortalAnsweredFitsAgain() = assertTrue(PlayedAddressLogic.fits(a, resolvedFor = a))

    @Test fun nothingFitsBeforeTheFirstAddress() {
        assertFalse(PlayedAddressLogic.fits(a, resolvedFor = ""))
        assertFalse(PlayedAddressLogic.fits("", resolvedFor = ""))
    }

    @Test fun anotherPlayerGetsTheAddressOfThePortal() = assertEquals(addressA, PlayedAddressLogic.of(a, a, addressA))

    @Test fun anotherPlayerNeverGetsTheChannelBefore() = assertEquals(b, PlayedAddressLogic.of(b, a, addressA))

    @Test fun anAddressOfThePlaylistStaysAsItIs() {
        val url = "http://server.example.invalid/live.ts|User-Agent=x"
        assertEquals(url, PlayedAddressLogic.of(url, url, url))
        assertEquals(url, PlayedAddressLogic.of(url, "", ""))
    }
}
