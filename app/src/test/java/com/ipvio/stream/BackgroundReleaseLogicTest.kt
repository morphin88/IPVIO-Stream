package com.ipvio.stream

import com.ipvio.stream.BackgroundReleaseLogic.Resume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-157 (#209): the player releases its decoder after a while in the background (pure, no Android). */
class BackgroundReleaseLogicTest {

    @Test fun releasesWhenStillInBackgroundWithMedia() {
        assertTrue(BackgroundReleaseLogic.shouldRelease(stopped = true, released = false, mediaItemCount = 1))
    }

    @Test fun doesNotReleaseWhenTheAppCameBack() {
        assertFalse(BackgroundReleaseLogic.shouldRelease(stopped = false, released = false, mediaItemCount = 1))
    }

    @Test fun doesNotReleaseTwiceOrWithoutMedia() {
        assertFalse(BackgroundReleaseLogic.shouldRelease(stopped = true, released = true, mediaItemCount = 1))
        assertFalse(BackgroundReleaseLogic.shouldRelease(stopped = true, released = false, mediaItemCount = 0))
    }

    @Test fun delayIsLongerThanAQuickAppSwitch() {
        assertTrue(BackgroundReleaseLogic.DELAY_MS >= 5_000L)
    }

    @Test fun resumeDoesNothingWhenNothingWasReleased() {
        assertEquals(Resume.NONE, BackgroundReleaseLogic.onResume(released = false, live = true, archive = false))
    }

    @Test fun resumeReconnectsLiveWithoutArchive() {
        assertEquals(Resume.RECONNECT_LIVE, BackgroundReleaseLogic.onResume(released = true, live = true, archive = false))
    }

    @Test fun resumePreparesMoviesEpisodesAndArchive() {
        assertEquals(Resume.PREPARE, BackgroundReleaseLogic.onResume(released = true, live = false, archive = false))
        assertEquals(Resume.PREPARE, BackgroundReleaseLogic.onResume(released = true, live = true, archive = true))
    }
}
