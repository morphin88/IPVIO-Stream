package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-586: a device without a working WebView package keeps the still picture instead of closing the app. */
class TrailerWebLogicTest {
    private class View { var ready = false }

    private val discarded = mutableListOf<View>()
    private val errors = mutableListOf<Throwable>()

    private fun create(make: () -> View, prepare: (View) -> Unit = { it.ready = true }, discard: (View) -> Unit = { discarded += it }) =
        TrailerWebLogic.create(make, prepare, discard) { errors += it }

    @Test
    fun aWorkingViewIsPreparedAndKept() {
        val v = View()
        assertSame(v, create({ v }))
        assertTrue(v.ready)
        assertEquals(0, discarded.size + errors.size)
    }

    @Test
    fun aMissingPackageGivesNoViewAndIsReportedOnce() {
        val e = RuntimeException("Failed to load WebView provider: No WebView installed")
        assertNull(create({ throw e }))
        assertSame(e, errors.single())
        assertEquals(0, discarded.size)
    }

    @Test
    fun aLibraryThatDoesNotLoadIsAnErrorAndIsCaughtToo() {
        assertNull(create({ throw UnsatisfiedLinkError("libwebviewchromium.so") }))
        assertEquals(1, errors.size)
    }

    @Test
    fun aViewThatCannotBeSetUpIsDiscarded() {
        val v = View()
        assertNull(create({ v }, prepare = { throw IllegalStateException() }))
        assertSame(v, discarded.single())
        assertEquals(1, errors.size)
    }

    @Test
    fun aFailureWhileDiscardingStaysInside() {
        assertNull(create({ View() }, prepare = { throw IllegalStateException("first") }, discard = { throw IllegalStateException("second") }))
        assertEquals("first", errors.single().message)
    }

    @Test
    fun trailersThatStartByThemselvesPauseAfterAFailure() {
        val t = 5_000L
        assertTrue(TrailerWebLogic.mayTry(asked = false, now = t, failedAt = null))
        assertFalse(TrailerWebLogic.mayTry(asked = false, now = t, failedAt = t))
        assertFalse(TrailerWebLogic.mayTry(asked = false, now = t + TrailerWebLogic.PAUSE_MS - 1, failedAt = t))
        assertTrue(TrailerWebLogic.mayTry(asked = false, now = t + TrailerWebLogic.PAUSE_MS, failedAt = t))
    }

    @Test
    fun theTrailerButtonAlwaysTries() {
        assertTrue(TrailerWebLogic.mayTry(asked = true, now = 5_000L, failedAt = 5_000L))
    }
}
