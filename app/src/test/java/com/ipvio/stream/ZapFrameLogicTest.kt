package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZapFrameLogicTest {
    private fun may(enabled: Boolean = true, fromLive: Boolean = true, played: Boolean = true, same: Boolean = false, tunneled: Boolean = false, split: Boolean = false) =
        ZapFrameLogic.mayCapture(enabled, fromLive, played, same, tunneled, split)

    @Test fun aPlayingLiveChannelThatChangesKeepsItsPicture() = assertTrue(may())

    @Test fun noPictureWhenSwitchedOff() = assertFalse(may(enabled = false))

    @Test fun noPictureFromAMovieOrTheArchive() = assertFalse(may(fromLive = false))

    @Test fun noPictureBeforeTheChannelPlayedOrWithAnError() = assertFalse(may(played = false))

    @Test fun noPictureForTheSameAddress() = assertFalse(may(same = true))

    @Test fun noPictureWithTunneledPlayback() = assertFalse(may(tunneled = true))

    @Test fun noPictureWithTwoPicturesSideBySide() = assertFalse(may(split = true))

    @Test fun lowMemoryDevicesStoreASmallerPicture() {
        assertEquals(640 to 360, ZapFrameLogic.width(0) to ZapFrameLogic.height(0))
        assertEquals(960 to 540, ZapFrameLogic.width(1) to ZapFrameLogic.height(1))
        assertEquals(960 to 540, ZapFrameLogic.width(2) to ZapFrameLogic.height(2))
    }

    @Test fun thePictureStaysEightSecondsAtMost() = assertEquals(8_000L, ZapFrameLogic.MAX_MS)

    @Test fun aChannelWithoutVideoDropsThePicture() {
        assertTrue(ZapFrameLogic.hasNoPicture(anyTracks = true, videoSelected = false))
        assertFalse(ZapFrameLogic.hasNoPicture(anyTracks = true, videoSelected = true))
        assertFalse(ZapFrameLogic.hasNoPicture(anyTracks = false, videoSelected = false))
    }
}
