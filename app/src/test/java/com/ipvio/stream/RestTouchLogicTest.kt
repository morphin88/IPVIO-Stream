package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-224l: the touch-only decisions of the last subtask. On TV (touch = false) every answer is today's behaviour. */
class RestTouchLogicTest {
    @Test
    fun archiveTapAndHoldOnlyOnTouch() {
        assertTrue(RestTouchLogic.archiveTapSelects(true))
        assertFalse(RestTouchLogic.archiveTapSelects(false))
        assertTrue(RestTouchLogic.archiveHoldShowsInfo(true))
        assertFalse(RestTouchLogic.archiveHoldShowsInfo(false))
    }

    @Test
    fun simpleModeOverlayTakesTapsOnTouchOnly() {
        assertTrue(RestTouchLogic.boomerOverlayTakesTaps(true))
        assertFalse(RestTouchLogic.boomerOverlayTakesTaps(false))
    }

    @Test
    fun downloadsBackClosesAnOpenSeriesOnTouchOnly() {
        assertTrue(RestTouchLogic.downloadsBackClosesSeries(true, true))
        assertFalse(RestTouchLogic.downloadsBackClosesSeries(true, false))
        assertFalse(RestTouchLogic.downloadsBackClosesSeries(false, true))
        assertFalse(RestTouchLogic.downloadsBackClosesSeries(false, false))
    }

    @Test
    fun updateNotesScrollAndKeyHintOnTouch() {
        assertTrue(RestTouchLogic.updateNotesScroll(true))
        assertFalse(RestTouchLogic.updateNotesScroll(false))
        assertFalse(RestTouchLogic.whatsNewKeyHintShown(true))
        assertTrue(RestTouchLogic.whatsNewKeyHintShown(false))
    }

    @Test
    fun logBoxKeepsTvHeight() {
        assertEquals(380, RestTouchLogic.logBoxHeightDp(false))
        assertEquals(300, RestTouchLogic.logBoxHeightDp(true))
    }

    @Test
    fun donateLinkOpensOnlyOnTouchAndOnlyHttps() {
        assertTrue(RestTouchLogic.donateTapOpens(true, "https://ko-fi.com/ipviodev"))
        assertFalse(RestTouchLogic.donateTapOpens(false, "https://ko-fi.com/ipviodev"))
        assertFalse(RestTouchLogic.donateTapOpens(true, "http://example.org"))
        assertFalse(RestTouchLogic.donateTapOpens(true, "intent://x"))
    }

    @Test
    fun tvKeepsEveryTvTextAndTouchTextsAreNewKeys() {
        val qrTv = "Dieser QR-Code ist der PayPal-Link für meine Spende. Mit der Handy-Kamera scannen, dann öffnet sich PayPal."
        assertEquals(qrTv, RestTouchLogic.donateQrKey(false))
        assertFalse(RestTouchLogic.donateQrKey(true).contains("Kamera"))
    }
}
