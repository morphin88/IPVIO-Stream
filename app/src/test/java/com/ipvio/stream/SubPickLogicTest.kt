package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubPickLogicTest {
    @Test fun onlyTheSearchedTitleTakesTheSubtitle() {
        assertTrue(SubPickLogic.stillRunning("s1#S1E2", "s1#S1E2"))
        assertFalse(SubPickLogic.stillRunning("s1#S1E2", "s1#S1E3"))
        assertFalse(SubPickLogic.stillRunning("s1#S1E2", ""))
        assertFalse(SubPickLogic.stillRunning("", ""))
    }
}
