package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class PausedReconnectLogicTest {
    private fun after(before: Boolean): Boolean {
        var play = before
        keepingPlay({ play }, { play = it }) { play = true }   // opening a stream switches playback on
        return play
    }

    @Test fun pausedViewerStaysPaused() = assertEquals(false, after(false))

    @Test fun playingViewerGoesOn() = assertEquals(true, after(true))
}
