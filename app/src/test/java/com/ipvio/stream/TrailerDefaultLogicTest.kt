package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-642: trailers default to off for new installs; existing installs keep them on once. */
class TrailerDefaultLogicTest {
    @Test
    fun newInstallGetsTheOffDefaultAndTheMarker() {
        val r = TrailerDefaultLogic.resolve(done = false, freshFile = true)
        assertFalse(r.keepOn)
        assertTrue(r.markDone)
    }

    @Test
    fun existingInstallKeepsTrailersOnOnce() {
        val r = TrailerDefaultLogic.resolve(done = false, freshFile = false)
        assertTrue(r.keepOn)
        assertTrue(r.markDone)
    }

    @Test
    fun afterTheMigrationNothingIsWritten() {
        val r = TrailerDefaultLogic.resolve(done = true, freshFile = false)
        assertFalse(r.keepOn)
        assertFalse(r.markDone)
    }
}
