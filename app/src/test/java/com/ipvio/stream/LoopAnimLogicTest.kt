package com.ipvio.stream

import com.ipvio.stream.LoopAnimLogic.Mode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoopAnimLogicTest {
    @Test fun motion_off_means_no_loop_on_every_device() {
        assertEquals(Mode.OFF, LoopAnimLogic.mode(0, false))
        assertEquals(Mode.OFF, LoopAnimLogic.mode(0, true))
        assertEquals(0, LoopAnimLogic.framesPerSecond(Mode.OFF))
    }

    @Test fun low_memory_steps_and_strong_device_is_smooth() {
        assertEquals(Mode.STEPPED, LoopAnimLogic.mode(1, true))
        assertEquals(Mode.STEPPED, LoopAnimLogic.mode(2, true))
        assertEquals(Mode.SMOOTH, LoopAnimLogic.mode(2, false))
        assertTrue(LoopAnimLogic.framesPerSecond(Mode.STEPPED) <= 4)
        assertEquals(1, LoopAnimLogic.framesPerSecond(Mode.STEPPED, LoopAnimLogic.BAR_STEP_MS))
    }

    @Test fun phase_moves_only_in_whole_steps() {
        assertEquals(0f, LoopAnimLogic.phase(0, 1000, 250, false), 0f)
        assertEquals(0f, LoopAnimLogic.phase(249, 1000, 250, false), 0f)
        assertEquals(0.25f, LoopAnimLogic.phase(250, 1000, 250, false), 1e-6f)
        assertEquals(0.25f, LoopAnimLogic.phase(499, 1000, 250, false), 1e-6f)
    }

    @Test fun phase_wraps_and_stays_in_range() {
        for (t in 0L..30000L step 137L) {
            val p = LoopAnimLogic.phase(t, 900, 250, false)
            assertTrue(p >= 0f && p < 1f)
            val q = LoopAnimLogic.phase(t, 900, 250, true)
            assertTrue(q >= 0f && q <= 1f)
        }
    }

    @Test fun reverse_runs_there_and_back() {
        assertEquals(0f, LoopAnimLogic.phase(0, 1000, 250, true), 1e-6f)
        assertEquals(1f, LoopAnimLogic.phase(1000, 1000, 250, true), 1e-6f)
        assertEquals(0.5f, LoopAnimLogic.phase(1500, 1000, 250, true), 1e-6f)
        assertEquals(0f, LoopAnimLogic.phase(2000, 1000, 250, true), 1e-6f)
    }

    @Test fun invalid_input_gives_zero() {
        assertEquals(0f, LoopAnimLogic.phase(5000, 0, 250, false), 0f)
        assertEquals(0f, LoopAnimLogic.phase(5000, 1000, 0, false), 0f)
        assertEquals(0f, LoopAnimLogic.phase(-5, 1000, 250, false), 0f)
    }

    @Test fun shimmer_alpha_fixed_when_still_and_in_range_when_pulsing() {
        assertEquals(0.08f, LoopAnimLogic.shimmerAlpha(Mode.OFF, 1f), 0f)
        assertEquals(0.05f, LoopAnimLogic.shimmerAlpha(Mode.STEPPED, 0f), 1e-6f)
        assertEquals(0.12f, LoopAnimLogic.shimmerAlpha(Mode.SMOOTH, 1f), 1e-6f)
        assertEquals(0.12f, LoopAnimLogic.shimmerAlpha(Mode.SMOOTH, 7f), 1e-6f)
    }

    @Test fun log_suffix_only_when_loops_run() {
        assertEquals("", LoopAnimLogic.logSuffix(0))
        assertEquals(" loops=3", LoopAnimLogic.logSuffix(3))
    }

    @Test fun slideshow_bar_moves_in_whole_steps_and_stops_full() {
        assertEquals(0f, LoopAnimLogic.barFill(0, 8000, 1000), 0f)
        assertEquals(0f, LoopAnimLogic.barFill(999, 8000, 1000), 0f)
        assertEquals(0.125f, LoopAnimLogic.barFill(1500, 8000, 1000), 1e-6f)
        assertEquals(1f, LoopAnimLogic.barFill(9000, 8000, 1000), 0f)
        assertEquals(0f, LoopAnimLogic.barFill(-5, 8000, 1000), 0f)
        assertEquals(1f, LoopAnimLogic.barFill(100, 0, 1000), 0f)
    }

    @Test fun slideshow_bar_is_stepped_below_the_strong_tier() {
        assertEquals(true, LoopAnimLogic.barStepped(0))
        assertEquals(true, LoopAnimLogic.barStepped(1))
        assertEquals(false, LoopAnimLogic.barStepped(2))
    }
}
