package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadResumeLogicTest {
    @Test fun queuedAndInterruptedDownloadsWaitForTheEngine() {
        listOf(0, 2, 7).forEach { assertTrue("state $it", DownloadResumeLogic.waiting(it, 0)) }
    }

    @Test fun aPauseOfTheUserDoesNotStartTheQueue() {
        assertFalse(DownloadResumeLogic.waiting(1, 1))
    }

    @Test fun aDownloadHeldForThisProfileWaits() {
        assertTrue(DownloadResumeLogic.waiting(1, DownloadOwnerLogic.HELD))
    }

    @Test fun finishedFailedAndRemovedOnesDoNotCount() {
        listOf(3, 4, 5).forEach { assertFalse("state $it", DownloadResumeLogic.waiting(it, 0)) }
    }

    @Test fun startedOnlyInFrontAndWhenNothingIsInTheWay() {
        assertTrue(DownloadResumeLogic.mayStart(appInFront = true, playing = false, moving = false))
        assertFalse(DownloadResumeLogic.mayStart(appInFront = false, playing = false, moving = false))
        assertFalse(DownloadResumeLogic.mayStart(appInFront = true, playing = true, moving = false))
        assertFalse(DownloadResumeLogic.mayStart(appInFront = true, playing = false, moving = true))
    }
}
