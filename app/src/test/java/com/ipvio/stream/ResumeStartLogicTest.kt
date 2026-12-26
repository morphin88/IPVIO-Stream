package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-389: "Continue watching" on a series whose episodes have to be loaded first. */
class ResumeStartLogicTest {
    @Test
    fun startsWhenNothingChangedWhileLoading() {
        assertTrue(ResumeLogic.startAfterLoad(startsBefore = 3, startsNow = 3, samePage = true))
    }

    @Test
    fun doesNotStartWhenAnotherPlaybackStartedMeanwhile() {
        assertFalse(ResumeLogic.startAfterLoad(startsBefore = 3, startsNow = 4, samePage = true))
    }

    @Test
    fun doesNotStartWhenTheUserLeftThePage() {
        assertFalse(ResumeLogic.startAfterLoad(startsBefore = 3, startsNow = 3, samePage = false))
    }
}
