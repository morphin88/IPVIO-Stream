package com.ipvio.stream

import com.ipvio.stream.AddPlaylistStepLogic.Back
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AddPlaylistStepLogicTest {
    @Test fun interruptedEntryOpensManualStep() {
        assertTrue(AddPlaylistStepLogic.startsManual(true))
        assertFalse(AddPlaylistStepLogic.startsManual(false))
    }

    @Test fun tvManualStepBackGoesToStepOne() {
        assertEquals(Back.TO_STEP_ONE, AddPlaylistStepLogic.back(tv = true, manual = true, canCancel = false))
        assertEquals(Back.TO_STEP_ONE, AddPlaylistStepLogic.back(tv = true, manual = true, canCancel = true))
    }

    @Test fun stepOneBackCancelsOnlyWithAnExistingPlaylist() {
        assertEquals(Back.CANCEL, AddPlaylistStepLogic.back(tv = true, manual = false, canCancel = true))
        assertEquals(Back.NONE, AddPlaylistStepLogic.back(tv = true, manual = false, canCancel = false))
    }

    @Test fun tabletAndPhoneKeepTheOldBackRule() {
        // Not TV: one screen, Back cancels when a playlist exists (same as before T-140)
        assertEquals(Back.CANCEL, AddPlaylistStepLogic.back(tv = false, manual = true, canCancel = true))
        assertEquals(Back.NONE, AddPlaylistStepLogic.back(tv = false, manual = false, canCancel = false))
    }
}
