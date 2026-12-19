package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-286: text of the start milestones U1 to U4 and the rule for the slow-read line. */
class SpeedMilestoneTest {
    @Test fun milestone_lines_for_u1_to_u4() {
        assertEquals("Speed U1: home rows shown (since app start) 1300 ms, 1500 titles", SpeedLogic.milestoneLine("U1", 1300, 1500, "titles", true))
        assertEquals("Speed U2: detail page shown (since screen opened) 420 ms", SpeedLogic.milestoneLine("U2", 420, -1, "titles", false))
        assertEquals("Speed U3: live channels shown (since screen opened) 90 ms, 56632 channels", SpeedLogic.milestoneLine("U3", 90, 56632, "channels", false))
        assertEquals("Speed U4: search hits ready (since screen opened) 700 ms, 12 hits", SpeedLogic.milestoneLine("U4", 700, 12, "hits", false))
    }

    @Test fun unknown_milestone_has_no_line() {
        assertNull(SpeedLogic.milestoneLine("U9", 1, 1, "titles", true))
    }

    @Test fun negative_time_is_written_as_zero() {
        assertEquals("Speed U1: home rows shown (since app start) 0 ms", SpeedLogic.milestoneLine("U1", -5, -1, "titles", true))
    }

    @Test fun slow_read_only_while_a_background_read_runs_and_over_the_limit() {
        assertFalse(SpeedLogic.slowRead(5000, false))
        assertFalse(SpeedLogic.slowRead(SpeedLogic.SLOW_READ_MS, true))
        assertTrue(SpeedLogic.slowRead(SpeedLogic.SLOW_READ_MS + 1, true))
    }

    @Test fun slow_read_line_has_numbers_only() {
        assertEquals("Speed D1: database read during a background read 320 ms, 12 rows", SpeedLogic.slowReadLine(320, 12))
    }
}
