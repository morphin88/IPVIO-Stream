package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeepAwakeDefaultLogicTest {
    @Test fun freshInstallTurnsOnAndWritesTheMarker() {
        val r = KeepAwakeDefaultLogic.resolve(false, null)
        assertTrue(r.value); assertTrue(r.writeNow)
    }

    @Test fun existingOffValueIsRaisedOnce() {
        val r = KeepAwakeDefaultLogic.resolve(false, false)
        assertTrue(r.value); assertTrue(r.writeNow)
    }

    @Test fun choiceAfterTheMigrationIsKept() {
        val off = KeepAwakeDefaultLogic.resolve(true, false)
        assertFalse(off.value); assertFalse(off.writeNow)
        val on = KeepAwakeDefaultLogic.resolve(true, true)
        assertTrue(on.value); assertFalse(on.writeNow)
    }

    @Test fun missingValueAfterTheMigrationIsOn() {
        assertTrue(KeepAwakeDefaultLogic.resolve(true, null).value)
    }

    @Test fun markerKeyIsNew() {
        assertEquals("keep_awake_browse_on_v1", KeepAwakeDefaultLogic.DONE_KEY)
    }
}
