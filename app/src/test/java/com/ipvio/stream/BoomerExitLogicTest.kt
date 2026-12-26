package com.ipvio.stream

import com.ipvio.stream.BoomerExitLogic.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoomerExitLogicTest {
    @Test fun withAPinTheExitAsksForIt() {
        assertEquals(BoomerExitLogic.Exit.ASK_PIN, BoomerExitLogic.onExit(pinSet = true, lock = true))
        assertEquals(Step.PIN, BoomerExitLogic.afterYes(pinSet = true, lock = true))
    }
    @Test fun withoutAPinTheExitLeavesAtOnce() {
        // T-384: a restored backup says "PIN when leaving", but the device has no PIN
        assertEquals(BoomerExitLogic.Exit.LEAVE, BoomerExitLogic.onExit(pinSet = false, lock = true))
        assertEquals(Step.LEFT, BoomerExitLogic.afterYes(pinSet = false, lock = true))
        assertFalse(BoomerExitLogic.lockShown(pinSet = false, lock = true))
    }
    @Test fun withoutProtectionThePinIsNotAsked() {
        assertEquals(Step.LEFT, BoomerExitLogic.afterYes(pinSet = true, lock = false))
        assertTrue(BoomerExitLogic.lockShown(pinSet = true, lock = true))
    }
    @Test fun backNeverLeavesTheModeAndNeverTraps() {
        assertEquals(Step.CLOSED, BoomerExitLogic.back(Step.QUESTION))
        assertEquals(Step.CLOSED, BoomerExitLogic.back(Step.PIN))
        assertEquals(Step.PIN, BoomerExitLogic.back(Step.FORGOTTEN))
        Step.entries.filter { it != Step.LEFT }.forEach { assertFalse(BoomerExitLogic.back(it) == Step.LEFT) }
    }
}
