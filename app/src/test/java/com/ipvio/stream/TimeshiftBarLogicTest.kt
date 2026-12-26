package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-527c: calculations of the live rewind bar. */
class TimeshiftBarLogicTest {
    private val min = 60_000L
    private val hour = 60 * min

    @Test fun barOnlyForLiveTvWithARunningBufferOutsideSimpleMode() {
        assertTrue(TimeshiftBarLogic.shown(live = true, catchup = false, buffer = true, simple = false))
        assertFalse(TimeshiftBarLogic.shown(live = false, catchup = false, buffer = true, simple = false))
        assertFalse(TimeshiftBarLogic.shown(live = true, catchup = true, buffer = true, simple = false))
        assertFalse(TimeshiftBarLogic.shown(live = true, catchup = false, buffer = false, simple = false))
        assertFalse(TimeshiftBarLogic.shown(live = true, catchup = false, buffer = true, simple = true))
    }

    @Test fun positionMapsToAFractionOfTheSpan() {
        assertEquals(0f, TimeshiftBarLogic.fraction(1000, 1000, 5000), 0f)
        assertEquals(0.5f, TimeshiftBarLogic.fraction(3000, 1000, 5000), 0f)
        assertEquals(1f, TimeshiftBarLogic.fraction(5000, 1000, 5000), 0f)
        assertEquals(0f, TimeshiftBarLogic.fraction(0, 1000, 5000), 0f)
        assertEquals(1f, TimeshiftBarLogic.fraction(0, 0, 0), 0f)
    }

    @Test fun targetStaysInTheBufferAndSnapsToLiveAtTheRightEnd() {
        assertEquals(10 * min, TimeshiftBarLogic.clamp(5 * min, 10 * min, hour))
        assertEquals(30 * min, TimeshiftBarLogic.clamp(30 * min, 10 * min, hour))
        assertEquals(hour, TimeshiftBarLogic.clamp(hour - 2000, 10 * min, hour))
        assertEquals(hour, TimeshiftBarLogic.clamp(2 * hour, 10 * min, hour))
    }

    @Test fun aChosenTargetKeepsItsBufferTimeWhileTheSpanMoves() {
        val target = 30 * min
        assertEquals(target, TimeshiftBarLogic.clamp(target, 10 * min, hour))
        assertEquals(target, TimeshiftBarLogic.clamp(target, 20 * min, hour + 10 * min))
        // Once the old content is gone, the oldest data is the nearest
        assertEquals(40 * min, TimeshiftBarLogic.clamp(target, 40 * min, 2 * hour))
    }

    @Test fun choosingLiveWhileLiveDoesNotReopenTheStream() {
        assertFalse(TimeshiftBarLogic.needsJump(hour, hour - 2500, hour))
        assertTrue(TimeshiftBarLogic.needsJump(hour, hour - 10 * min, hour))
        assertTrue(TimeshiftBarLogic.needsJump(30 * min, hour - 2500, hour))
    }

    @Test fun aVeryShortBufferIsNotSeekable() {
        assertFalse(TimeshiftBarLogic.seekable(0, 2999))
        assertTrue(TimeshiftBarLogic.seekable(0, 3000))
    }

    @Test fun touchPositionBecomesATarget() {
        assertEquals(0L, TimeshiftBarLogic.targetAt(-5f, 100, 0, hour))
        assertEquals(30 * min, TimeshiftBarLogic.targetAt(50f, 100, 0, hour))
        assertEquals(hour, TimeshiftBarLogic.targetAt(100f, 100, 0, hour))
        assertEquals(hour, TimeshiftBarLogic.targetAt(10f, 0, 0, hour))
    }

    @Test fun stepsGrowWhileTheKeyIsHeld() {
        val span = 4 * hour
        assertEquals(10_000L, TimeshiftBarLogic.stepMs(0, 10_000, span))
        assertEquals(min, TimeshiftBarLogic.stepMs(1000, 10_000, span))
        assertEquals(5 * min, TimeshiftBarLogic.stepMs(2000, 10_000, span))
        assertEquals(10 * min, TimeshiftBarLogic.stepMs(4000, 10_000, span))
    }

    @Test fun stepsStaySmallInAShortBufferButNeverBelowTheBaseStep() {
        assertEquals(30_000L, TimeshiftBarLogic.stepMs(5000, 10_000, 10 * min))
        assertEquals(10_000L, TimeshiftBarLogic.stepMs(5000, 10_000, min))
    }

    @Test fun holdingTheKeyGoesBackFourHoursInAFewSeconds() {
        val stepper = TimeshiftBarLogic.Stepper()
        var moved = -stepper.press(0, false, -1, 10_000, 4 * hour)
        var t = 500L   // delay before the key repeats
        while (moved < 4 * hour) {
            moved += -stepper.press(t, true, -1, 10_000, 4 * hour)
            t += 50
        }
        assertTrue("took $t ms", t < 8000)
    }

    @Test fun repeatsThatComeTooSoonDoNotMove() {
        val stepper = TimeshiftBarLogic.Stepper()
        assertEquals(10_000L, stepper.press(1000, false, 1, 10_000, hour))
        assertEquals(0L, stepper.press(1100, true, 1, 10_000, hour))
        assertEquals(10_000L, stepper.press(1200, true, 1, 10_000, hour))
        // A new press is never held back
        assertEquals(-10_000L, stepper.press(1210, false, -1, 10_000, hour))
    }

    @Test fun spanTextWithAndWithoutAChosenTime() {
        assertEquals("1:20", TimeshiftBarLogic.spanText(80 * min + 59_000, 0))
        assertEquals("0:05", TimeshiftBarLogic.spanText(5 * min, 0))
        assertEquals("1:20 von 4:00 h", TimeshiftBarLogic.spanText(80 * min, 4 * hour))
        assertEquals("4:00 von 4:00 h", TimeshiftBarLogic.spanText(4 * hour + 2 * min, 4 * hour))
    }

    @Test fun positionTextShowsTheDistanceOrLive() {
        assertEquals("LIVE", TimeshiftBarLogic.positionText(hour - 1000, hour))
        assertEquals("−1:05", TimeshiftBarLogic.positionText(hour - 65_000, hour))
        assertEquals("−1:00:00", TimeshiftBarLogic.positionText(0, hour))
    }

    @Test fun programmeStartsInsideTheBufferBecomeMarks() {
        val wall = 1_000_000_000L
        val starts = listOf(wall / 1000 - 60, wall / 1000 + 1800, wall / 1000 + 900, wall / 1000 + 900, wall / 1000 + 7200)
        assertEquals(listOf(0.25f, 0.5f), TimeshiftBarLogic.marks(starts, wall, 0, hour))
    }
}
