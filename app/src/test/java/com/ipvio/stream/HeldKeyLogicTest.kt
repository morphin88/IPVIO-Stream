package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test

class HeldKeyLogicTest {
    private val down = 20   // key code of D-pad Down (any int works)
    private val left = 21

    @Test fun singlePressPasses() {
        val t = HeldKeyLogic.Tracker()
        t.press(down, 0, 0L)
        t.release(down, 80L)
        assertFalse(t.press(down, 0, 1000L))
    }

    @Test fun firstPressOfAKeyIsNeverSwallowed() {
        val t = HeldKeyLogic.Tracker()
        assertFalse(t.press(down, 0, 5_000L))
        assertFalse(t.press(left, 0, 5_010L))
    }

    @Test fun heldRepeatsAreThrottled() {
        val t = HeldKeyLogic.Tracker()
        assertFalse(t.press(down, 0, 0L))
        // The remote repeats every 33 ms for one second: only about nine repeats get through.
        var passed = 0
        var time = 33L
        var repeat = 1
        while (time <= 1000L) {
            if (!t.press(down, repeat, time)) passed++
            repeat++
            time += 33L
        }
        assertTrue("passed=$passed", passed in 6..9)
    }

    @Test fun repeatAfterTheStepGapPasses() {
        val t = HeldKeyLogic.Tracker()
        assertFalse(t.press(down, 0, 0L))
        assertTrue(t.press(down, 1, 60L))
        assertFalse(t.press(down, 2, 110L))
    }

    @Test fun fakeRePressWithinGapIsARepeat() {
        val t = HeldKeyLogic.Tracker()
        assertFalse(t.press(down, 0, 0L))
        t.release(down, 40L)
        // R-12: the first quick re-press passes (fast double tap) ...
        assertFalse(t.press(down, 0, 80L))
        t.release(down, 90L)
        // ... the second one in a row, 20 ms later, is the same held key and is throttled.
        assertTrue(t.press(down, 0, 100L))
    }

    @Test fun fastDoubleTapIsTwoSteps() {
        val t = HeldKeyLogic.Tracker()
        assertFalse(t.press(down, 0, 0L))
        t.release(down, 40L)
        // down at 0, up after 40 ms, down again after 60 ms more: 100 ms after the first press, inside the step gap
        assertFalse(t.press(down, 0, 100L))
    }

    @Test fun fakeHoldSeriesIsStillThrottled() {
        val t = HeldKeyLogic.Tracker()
        // a remote that fakes a hold: a new press every 33 ms with a release in between, for one second
        var passed = 0
        var time = 0L
        while (time <= 1000L) {
            if (!t.press(down, 0, time)) passed++
            t.release(down, time + 10L)
            time += 33L
        }
        assertTrue("passed=$passed", passed in 7..11)
    }

    @Test fun aRealPressResetsTheQuickRun() {
        val t = HeldKeyLogic.Tracker()
        assertFalse(t.press(down, 0, 0L))
        t.release(down, 10L)
        assertFalse(t.press(down, 0, 30L))   // first quick re-press passes
        t.release(down, 40L)
        assertTrue(t.press(down, 0, 60L))    // second one throttled
        t.release(down, 70L)
        // a press far after the release is a real press and resets the run
        assertFalse(t.press(down, 0, 1000L))
        t.release(down, 1010L)
        assertFalse(t.press(down, 0, 1030L)) // first quick re-press passes again
    }

    @Test fun fakeRePressAfterTheStepGapIsLetThrough() {
        val t = HeldKeyLogic.Tracker()
        assertFalse(t.press(down, 0, 0L))
        t.release(down, 40L)
        assertFalse(t.press(down, 0, 200L))
    }

    @Test fun realRePressAfterNinetyMsPasses() {
        val t = HeldKeyLogic.Tracker()
        assertFalse(t.press(down, 0, 0L))
        t.release(down, 10L)
        // 90 ms after the release, still within the step gap: a new press by the viewer, not a repeat, so it passes.
        assertFalse(t.press(down, 0, 100L))
    }

    @Test fun fakeRePressJustInsideNinetyMsIsAQuickRePress() {
        val t = HeldKeyLogic.Tracker()
        assertFalse(t.press(down, 0, 0L))
        t.release(down, 10L)
        // 89 ms after the release it counts as a quick re-press: the first of a run passes (R-12), the next is throttled
        assertFalse(t.press(down, 0, 99L))
        t.release(down, 105L)
        assertTrue(t.press(down, 0, 130L))
    }

    @Test fun differentKeysAreIndependent() {
        val t = HeldKeyLogic.Tracker()
        assertFalse(t.press(down, 0, 0L))
        assertTrue(t.press(down, 1, 50L))
        // Left was not pressed before: its first press passes although Down was let through 50 ms ago.
        assertFalse(t.press(left, 0, 60L))
        // And a release of Down does not start a repeat gap for Left.
        t.release(down, 70L)
        assertFalse(t.press(left, 0, 1000L))
    }

    @Test fun dpadCodesAreTheFourArrows() {
        assertTrue((19..22).all { HeldKeyLogic.isDpad(it) })
        assertFalse(HeldKeyLogic.isDpad(23))   // D-pad centre (OK)
        assertFalse(HeldKeyLogic.isDpad(66))   // Enter
        assertFalse(HeldKeyLogic.isDpad(4))    // Back
    }

    @Test fun releaseOfOtherKeyDoesNotMakeAPressARepeat() {
        val t = HeldKeyLogic.Tracker()
        assertFalse(t.press(left, 0, 0L))
        t.release(down, 10L)
        assertFalse(t.press(left, 0, 20L))
    }

    @Test fun isRepeat_countAboveZeroIsARepeat() {
        val t = HeldKeyLogic.Tracker()
        assertTrue(t.isRepeat(down, 1, 0L))
        assertFalse(t.isRepeat(down, 0, 0L))
    }

    @Test fun isRepeat_pressRightAfterAReleaseIsARepeat() {
        val t = HeldKeyLogic.Tracker()
        t.release(down, 100L)
        assertTrue(t.isRepeat(down, 0, 150L))
        assertTrue(t.isRepeat(down, 0, 189L))
        assertFalse(t.isRepeat(down, 0, 190L))
        // another key is not affected
        assertFalse(t.isRepeat(left, 0, 150L))
    }

    @Test fun isRepeat_changesNothing() {
        val t = HeldKeyLogic.Tracker()
        assertFalse(t.press(down, 0, 0L))
        t.release(down, 10L)
        // asking does not count as the first quick re-press: the press after it still passes
        assertTrue(t.isRepeat(down, 0, 30L))
        assertTrue(t.isRepeat(down, 0, 31L))
        assertFalse(t.press(down, 0, 40L))
    }

    @Test fun channelListsLetEveryNewPressThrough() {
        val t = HeldKeyLogic.Tracker(HeldKeyLogic.LIST_STEP_MS, throttleQuick = false)
        for (i in 0 until 5) {
            assertFalse(t.press(20, 0, 1_000L + i * 40))
            t.release(20, 1_010L + i * 40)
        }
    }

    @Test fun channelListsPassEverySecondRepeatOfAHeldKey() {
        val t = HeldKeyLogic.Tracker(HeldKeyLogic.LIST_STEP_MS, throttleQuick = false)
        val passed = (0..8).count { !t.press(20, it, 1_000L + it * 50L) }
        assertEquals(5, passed)
    }
}
