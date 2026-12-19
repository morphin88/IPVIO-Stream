package com.ipvio.stream

import com.ipvio.stream.HomeTouchLogic.BackStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeTouchLogicTest {
    @Test fun backFromMoviesAndSeriesGoesHomeInOneStep() {
        assertEquals(BackStep.GO_HOME, HomeTouchLogic.backStep(1, true, 99_999))
        assertEquals(BackStep.GO_HOME, HomeTouchLogic.backStep(2, false, 0))
    }

    @Test fun firstBackOnHomeWarnsWhenConfirmExitIsOn() {
        assertEquals(BackStep.WARN, HomeTouchLogic.backStep(0, true, 99_999))
        assertEquals(BackStep.WARN, HomeTouchLogic.backStep(0, true, -1))
    }

    @Test fun secondBackWithinTheWindowQuits() {
        assertEquals(BackStep.QUIT, HomeTouchLogic.backStep(0, true, 0))
        assertEquals(BackStep.QUIT, HomeTouchLogic.backStep(0, true, HomeTouchLogic.QUIT_WINDOW_MS - 1))
        assertEquals(BackStep.WARN, HomeTouchLogic.backStep(0, true, HomeTouchLogic.QUIT_WINDOW_MS))
    }

    @Test fun homeQuitsAtOnceWithoutConfirmExit() {
        assertEquals(BackStep.QUIT, HomeTouchLogic.backStep(0, false, 99_999))
    }

    @Test fun homeLeavesTheAppInAtMostTwoBackGestures() {
        var last = -1L
        var steps = 0
        var quit = false
        while (!quit && steps < 5) {
            steps++
            when (HomeTouchLogic.backStep(0, true, last)) {
                BackStep.QUIT -> quit = true
                BackStep.WARN -> last = 0
                BackStep.GO_HOME -> error("not expected on Home")
            }
        }
        assertTrue(quit)
        assertTrue(steps <= 2)
    }

    @Test fun calmTrailerNeverRunsOnTouch() {
        assertTrue(BillboardLogic.calmWanted(true, true, false, touch = false))
        assertTrue(BillboardLogic.calmWanted(true, true, false))
        assertFalse(BillboardLogic.calmWanted(true, true, false, touch = true))
        assertFalse(BillboardLogic.calmWanted(false, true, false, touch = false))
    }
}
