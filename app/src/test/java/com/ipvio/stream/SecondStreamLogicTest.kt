package com.ipvio.stream

import com.ipvio.stream.SecondStreamState.Back
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-557: second picture and multi view tiles in the background and after a stream broke (pure, no Android). */
class SecondStreamLogicTest {
    private val url = "http://x/1"
    private val minute = LiveRecoverLogic.STABLE_MS
    private fun playing() = SecondStreamState().apply { begin(url); onReady(1_000) }

    // ---- S6-01: the app leaves the screen

    @Test fun homeKeyReleasesAfterTheDelayAndTheReturnOpensAgain() {
        val s = playing()
        s.onPause(playWhenReady = true, failed = false)
        s.onStop()
        assertTrue(s.release(mediaItemCount = 1))
        assertFalse("only once", s.release(mediaItemCount = 1))
        s.onStart()
        assertEquals(Back.OPEN, s.onResume(broken = false))
        assertTrue("starts like the first time (staggered tiles)", s.begin(url))
        assertTrue(s.mayOpen())
    }

    @Test fun quickReturnPlaysOnWithoutANewConnection() {
        val s = playing()
        s.onPause(playWhenReady = true, failed = false)
        s.onStop()
        s.onStart()
        assertFalse(s.release(mediaItemCount = 1))
        assertEquals(Back.PLAY, s.onResume(broken = false))
    }

    @Test fun aShortPauseNeverReleases() {
        val s = playing()
        s.onPause(playWhenReady = true, failed = false)
        assertFalse(s.release(mediaItemCount = 1))
        assertEquals(Back.PLAY, s.onResume(broken = false))
    }

    @Test fun nothingOpensInTheBackgroundAndTheReturnCatchesUp() {
        val s = SecondStreamState()
        s.begin(url)
        s.onPause(playWhenReady = false, failed = false)
        s.onStop()
        assertFalse(s.mayOpen())
        assertFalse("nothing loaded yet", s.release(mediaItemCount = 0))
        s.onStart()
        assertEquals(Back.OPEN, s.onResume(broken = false))
        assertTrue(s.mayOpen())
        s.onPause(playWhenReady = true, failed = false)
        assertEquals("caught up only once", Back.PLAY, s.onResume(broken = false))
    }

    @Test fun aStreamThatBrokeInTheBackgroundOpensAgain() {
        val s = playing()
        s.onPause(playWhenReady = true, failed = false)
        s.onFault(ended = false, nowMs = 5_000)
        assertEquals(Back.OPEN, s.onResume(broken = true))
    }

    @Test fun aPictureThatHadFailedBeforeStaysFailedAfterAShortPause() {
        val s = playing()
        s.onPause(playWhenReady = true, failed = true)
        assertEquals(Back.NONE, s.onResume(broken = true))
    }

    @Test fun theFirstResumeOfANewObserverChangesNothing() {
        val s = SecondStreamState()
        s.onStart()
        assertEquals(Back.NONE, s.onResume(broken = false))
        assertTrue(s.mayOpen())
    }

    // ---- S6-08: the stream breaks

    @Test fun anEndedStreamIsOpenedAgainWithinTheLimit() {
        val s = playing()
        repeat(SecondStreamState.MAX_ENDS) { assertTrue(s.onFault(ended = true, nowMs = 2_000L + it)) }
        assertFalse(s.onFault(ended = true, nowMs = 3_000))
    }

    @Test fun oneErrorIsRetriedTheSecondInARowIsShown() {
        val s = SecondStreamState()
        s.begin(url)
        assertTrue(s.onFault(ended = false, nowMs = 1_000))
        assertFalse("another try of the same channel", s.begin(url))
        assertFalse(s.onFault(ended = false, nowMs = 3_000))
    }

    @Test fun faultsOfALongEveningDoNotAddUp() {
        val s = SecondStreamState()
        s.begin(url)
        var now = 1_000L
        repeat(50) {
            s.onReady(now); now += minute
            assertTrue("fault $it", s.onFault(ended = it % 2 == 0, nowMs = now)); now += 1_500
        }
    }

    @Test fun rebufferingDoesNotRestartTheCleanMinute() {
        val s = playing()
        s.onFault(ended = false, nowMs = 2_000)
        s.onReady(3_000); s.onReady(3_000 + minute - 1)
        assertTrue(s.onFault(ended = false, nowMs = 3_000 + minute))
    }

    /** A login with one connection: main and second picture end each other's stream. The second one must give up. */
    @Test fun aOneConnectionLoginDoesNotLoop() {
        for (pattern in listOf<(Int) -> Boolean>({ true }, { false }, { it % 2 == 0 }, { it % 2 == 1 })) {
            val s = SecondStreamState()
            s.begin(url)
            var opened = 1; var now = 1_000L; var i = 0
            while (opened < 100) { s.onReady(now); now += 3_000; if (!s.onFault(pattern(i++), now)) break; opened++ }
            assertTrue("$opened connections", opened <= 1 + SecondStreamState.MAX_ENDS + SecondStreamState.MAX_ERRORS)
        }
    }

    @Test fun anotherChannelStartsWithFreshTries() {
        val s = SecondStreamState()
        s.begin(url)
        s.onFault(ended = false, nowMs = 1_000)
        assertTrue(s.begin("http://x/2"))
        assertTrue(s.onFault(ended = false, nowMs = 2_000))
    }
}
