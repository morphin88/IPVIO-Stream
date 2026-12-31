package com.ipvio.stream

/**
 * T-546: how the live buffer ([LiveTap]) gets its one connection back. The player has the same rules for a stream it plays
 * directly ([LiveRecoverLogic], [PortalRetryLogic]), but a recording often has no player next to it.
 * Pure logic (no Android), covered by LiveTapLogicTest.
 */
object LiveTapLogic {
    /**
     * S6-14: whether a connection was a good one after [ms] and [bytes] of data, so that the pauses start again at one second. The answer
     * alone is not enough: a server that closes at once, or a full storage, would mean a new connection every second. Some servers send
     * a few seconds of video at full speed and close; they count as good and are asked again as quickly as before.
     */
    fun good(ms: Long, bytes: Long): Boolean = ms >= 2_000L || bytes >= 512L * 1024

    /** No data for this long: the connection is stuck, and a newer address is used at once. */
    const val STUCK_MS = 10_000L

    /**
     * 401 or 403 answers in a row that the buffer waits out while only the player reads from it (3 and 5 s). It ends before the player's
     * watchdog steps in (10 s); the player then goes on without the buffer and has its own pauses.
     */
    const val VIEWER_TRIES = 2

    /** Pause after [failures] rounds in a row without a good connection: 1, 2, 4, then 8 s. */
    fun pauseMs(failures: Int): Long = 1_000L shl (failures - 1).coerceIn(0, 3)

    /**
     * Pause after an answer 401 or 403 that the provider may give because it still counts the old connection of the login (B-396), after
     * [refusals] earlier ones; -1 = this answer is no such case, or it came too often. A [recording] has nobody else who tries again
     * and waits as long as the player does (28 s).
     * T-674: 407, 429, 458 and 509 of the provider are never final; they always get the longer pause (up to 20 s).
     */
    fun refusedPauseMs(status: Int, refusals: Int, providerHost: Boolean, recording: Boolean): Long = when {
        providerHost && status in LiveRecoverLogic.BUSY_STATUSES -> LiveRecoverLogic.limitDelayMs(refusals + 1, status)
        LiveRecoverLogic.limitRetry(true, status, refusals, providerHost) && (recording || refusals < VIEWER_TRIES) -> LiveRecoverLogic.limitDelayMs(refusals + 1)
        else -> -1L
    }

    /**
     * Whether the buffer of a portal channel asks the portal for a new address before its next request: after every refusal, as the
     * player does (B-823), and for a [recording] after every third failed round, because the old address may have run out.
     */
    fun asksPortal(refused: Boolean, failures: Int, recording: Boolean): Boolean = refused || (recording && failures % 3 == 0)
}
