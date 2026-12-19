package com.ipvio.stream

/**
 * T-235 (#104, #108): how the stall watchdog reconnects a movie, episode or catch-up show. Media3 acts on prepare()
 * only in the IDLE state; a player stuck in buffering (a throttled link that never reaches the read timeout) ignored
 * it, so "Connection stalled – trying again" sent no new request. Such a player is stopped and prepared again at the
 * same position. Pure logic, no Android, testable.
 */
object StallReconnectLogic {

    enum class Action { PREPARE, RESTART_AT_POSITION }

    /** [idle] = the player is in the IDLE state (after an error): prepare() alone is enough there. */
    fun action(idle: Boolean): Action = if (idle) Action.PREPARE else Action.RESTART_AT_POSITION

    /** Position to continue from; a negative or unknown position starts at 0. */
    fun resumeAt(positionMs: Long): Long = positionMs.coerceAtLeast(0L)
}
