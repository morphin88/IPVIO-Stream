package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * T-235: the stall watchdog must really reconnect. Media3 ignores prepare() unless the player is IDLE, so a player that
 * is stuck in buffering has to be stopped first and resumed at the same position (pure, no Android).
 */
class StallReconnectLogicTest {

    @Test
    fun idlePlayer_onlyNeedsPrepare() {
        assertEquals(StallReconnectLogic.Action.PREPARE, StallReconnectLogic.action(idle = true))
    }

    @Test
    fun bufferingPlayer_isRestartedAtItsPosition() {
        assertEquals(StallReconnectLogic.Action.RESTART_AT_POSITION, StallReconnectLogic.action(idle = false))
    }

    @Test
    fun resumePosition_neverNegative() {
        assertEquals(0L, StallReconnectLogic.resumeAt(-1L))
        assertEquals(0L, StallReconnectLogic.resumeAt(Long.MIN_VALUE))
        assertEquals(754_000L, StallReconnectLogic.resumeAt(754_000L))
    }
}
