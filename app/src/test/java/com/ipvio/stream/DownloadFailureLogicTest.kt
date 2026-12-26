package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-476: a download that fails or waits says why. */
class DownloadFailureLogicTest {
    @Test fun aRefusingServerIsNamed() = assertEquals(DownloadFailureLogic.REFUSED, DownloadFailureLogic.reason(403, listOf("Response code: 403")))

    @Test fun aFullStorageIsNamed() = assertEquals(
        DownloadFailureLogic.NO_SPACE, DownloadFailureLogic.reason(null, listOf("write failed", "write failed: ENOSPC (No space left on device)"))
    )

    @Test fun everythingElseSaysTheFileCouldNotBeLoaded() =
        assertEquals(DownloadFailureLogic.UNREADABLE, DownloadFailureLogic.reason(null, listOf("timeout")))

    @Test fun waitingNamesTheMissingNetwork() {
        assertNull(DownloadFailureLogic.waitsFor(requirementsMet = true, wifiOnly = true))
        assertEquals(DownloadFailureLogic.WAITS_WIFI, DownloadFailureLogic.waitsFor(false, true))
        assertEquals(DownloadFailureLogic.WAITS_NETWORK, DownloadFailureLogic.waitsFor(false, false))
    }
}
