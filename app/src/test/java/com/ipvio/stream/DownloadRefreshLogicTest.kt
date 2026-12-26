package com.ipvio.stream

import org.junit.Assert.*
import org.junit.Test

class DownloadRefreshLogicTest {
    private val queued = 0
    private val stopped = 1
    private val downloading = 2
    private val completed = 3

    private fun refresh(vararg states: Int) = DownloadRefreshLogic.needsRefresh(states.toList(), downloading, queued)

    @Test fun refreshesWhileADownloadRunsOrWaits() {
        assertTrue(refresh(completed, downloading))
        assertTrue(refresh(queued))
    }

    @Test fun restsWhenNothingCanChange() {
        assertFalse(refresh())
        assertFalse(refresh(completed, stopped))
    }
}
