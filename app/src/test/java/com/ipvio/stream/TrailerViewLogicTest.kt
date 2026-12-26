package com.ipvio.stream

import com.ipvio.stream.TrailerViewLogic.Action
import com.ipvio.stream.TrailerViewLogic.Key
import com.ipvio.stream.TrailerViewLogic.PLAY
import com.ipvio.stream.TrailerViewLogic.STOP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-401: every key in every state of the view over a running trailer. */
class TrailerViewLogicTest {
    private val states = listOf(PLAY, STOP)

    private fun press(sel: Int, key: Key, rtl: Boolean = false, armed: Boolean = false, down: Boolean = true, repeat: Int = 0) =
        TrailerViewLogic.onKey(sel, armed, key, down, repeat, rtl)

    @Test fun leftAndRightOnlyMoveBetweenTheTwoButtons() {
        for (s in states) {
            val left = press(s, Key.LEFT)
            val right = press(s, Key.RIGHT)
            assertEquals(PLAY, left.selection)
            assertEquals(STOP, right.selection)
            for (r in listOf(left, right)) { assertEquals(Action.NONE, r.action); assertTrue(r.consume) }
            // a held key stays at the end, the release changes nothing
            assertEquals(PLAY, press(s, Key.LEFT, repeat = 5).selection)
            assertEquals(s, press(s, Key.LEFT, down = false).selection)
            assertEquals(s, press(s, Key.RIGHT, down = false).selection)
        }
    }

    @Test fun mirroredLanguagesSwapLeftAndRight() {
        for (s in states) {
            assertEquals(STOP, press(s, Key.LEFT, rtl = true).selection)
            assertEquals(PLAY, press(s, Key.RIGHT, rtl = true).selection)
        }
    }

    @Test fun upDownAndMenuNeitherEndNorMove() {
        for (s in states) for (k in listOf(Key.UP, Key.DOWN, Key.MENU)) for (down in listOf(true, false)) {
            val r = press(s, k, down = down)
            assertEquals(s, r.selection)
            assertEquals(Action.NONE, r.action)
            assertTrue(r.consume)
        }
    }

    @Test fun okActsOnReleaseAfterItWasPressedHere() {
        for (s in states) {
            val down = press(s, Key.OK)
            assertEquals(Action.NONE, down.action)
            assertTrue(down.armed)
            assertTrue(down.consume)
            val up = press(s, Key.OK, armed = down.armed, down = false)
            assertEquals(if (s == PLAY) Action.PLAY else Action.STOP, up.action)
            assertFalse(up.armed)
            assertTrue(up.consume)
        }
    }

    @Test fun okHeldSinceBeforeTheViewOpenedDoesNothing() {
        for (s in states) {
            val repeat = press(s, Key.OK, repeat = 3)
            assertFalse(repeat.armed)
            val up = press(s, Key.OK, armed = repeat.armed, down = false)
            assertEquals(Action.NONE, up.action)
            assertTrue(up.consume)
        }
    }

    @Test fun backAndOtherKeysAreLeftToTheSystem() {
        for (s in states) for (k in listOf(Key.BACK, Key.OTHER)) for (down in listOf(true, false)) {
            val r = press(s, k, down = down)
            assertEquals(s, r.selection)
            assertEquals(Action.NONE, r.action)
            assertFalse(r.consume)
        }
    }

    @Test fun cursorOnAppearanceStaysOnPlayOrGoesToStop() {
        assertEquals(PLAY, TrailerViewLogic.startSelection(cursorWasOnPlay = true))
        assertEquals(STOP, TrailerViewLogic.startSelection(cursorWasOnPlay = false))
    }

    @Test fun cursorAfterStopOrBackIsNeverPlay() {
        for (s in states) assertFalse(TrailerViewLogic.returnsToPlay(s, byUser = true))
        assertTrue(TrailerViewLogic.returnsToPlay(PLAY, byUser = false))
        assertFalse(TrailerViewLogic.returnsToPlay(STOP, byUser = false))
    }

    @Test fun okIsIgnoredForAMomentAfterTheViewClosed() {
        assertFalse(TrailerViewLogic.guarded(now = 100, closedAt = 0))
        assertTrue(TrailerViewLogic.guarded(now = 1_000, closedAt = 1_000))
        assertTrue(TrailerViewLogic.guarded(now = 1_000 + TrailerViewLogic.GUARD_MS - 1, closedAt = 1_000))
        assertFalse(TrailerViewLogic.guarded(now = 1_000 + TrailerViewLogic.GUARD_MS, closedAt = 1_000))
    }

    @Test fun anOpenViewRunsOnWhateverTheCursorDoes() {
        assertTrue(TrailerViewLogic.runs(asked = false, auto = true, stopped = false, viewOpen = true, cursorStill = false, onHeader = false))
    }

    @Test fun theAutomaticTrailerStartsOnlyWithAStillCursorOnTheHeader() {
        assertTrue(TrailerViewLogic.runs(false, auto = true, stopped = false, viewOpen = false, cursorStill = true, onHeader = true))
        assertFalse(TrailerViewLogic.runs(false, true, false, false, cursorStill = false, onHeader = true))
        assertFalse(TrailerViewLogic.runs(false, true, false, false, cursorStill = true, onHeader = false))
    }

    @Test fun aStoppedOrSwitchedOffAutomaticTrailerStaysAway() {
        assertFalse(TrailerViewLogic.runs(false, auto = true, stopped = true, viewOpen = false, cursorStill = true, onHeader = true))
        assertFalse(TrailerViewLogic.runs(false, auto = false, stopped = false, viewOpen = false, cursorStill = true, onHeader = true))
    }

    @Test fun anAskedTrailerRunsInAnyCase() {
        assertTrue(TrailerViewLogic.runs(asked = true, auto = false, stopped = true, viewOpen = false, cursorStill = false, onHeader = false))
    }
}
