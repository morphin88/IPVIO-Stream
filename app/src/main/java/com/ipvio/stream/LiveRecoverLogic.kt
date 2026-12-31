package com.ipvio.stream

/**
 * T-093: how the player gets a live channel back after a short break, without stopping the picture longer than needed and
 * without a message for every hiccup. Pure logic (no Media3), covered by LiveRecoverLogicTest.
 *
 * Before: every error showed "Connection lost – retrying (n)" at once and waited 1.5 s × n; a stream the server ended was
 * reconnected at most 30 times per playback, so a provider that ends streams every few minutes stopped the channel after
 * some hours; a stalled live picture waited 15 s before a reconnect.
 */
object LiveRecoverLogic {
    /** Media3 PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW (guarded by Media3ContractTest). */
    const val BEHIND_LIVE_WINDOW = 1002

    /** Errors in a row that are retried silently (only the loading circle shows) before the message appears. */
    const val SILENT_TRIES = 2

    /** Playback that ran this long without a break counts as stable: the counter of server-ended streams starts again. */
    const val STABLE_MS = 60_000L

    /** Server-ended streams in a row (without [STABLE_MS] of playback in between) before the player gives up. */
    const val MAX_ENDS = 30

    /** Pause before attempt [attempt] (1 = first). Live: at once, then growing up to 10 s. Movies and episodes as before. */
    fun retryDelayMs(live: Boolean, attempt: Int, errorCode: Int): Long {
        val n = attempt.coerceAtLeast(1)
        if (!live) return minOf(1500L * n, 15_000L)
        if (errorCode == BEHIND_LIVE_WINDOW) return 0L
        return when (n) { 1 -> 250L; 2 -> 1_000L; else -> minOf(1_500L * (n - 1), 10_000L) }
    }

    /** Live refusals that may be a used-up connection limit and are retried (many providers answer so while the old connection of the login is still counted). */
    const val LIMIT_TRIES = 4

    /** T-674 (#555): answers besides 401 and 403 that providers give for a used-up connection limit. They are waited out longer. */
    val BUSY_STATUSES = setOf(407, 429, 458, 509)

    /** T-674: shown while such a refusal is waited out (translation key, DictT674). */
    const val MSG_IN_USE = "Vielleicht nutzt gerade ein anderes Gerät die Verbindung – neuer Versuch …"

    /**
     * Retry a live refusal after [retries] earlier tries: only live, only a few times, so a real wrong login still ends with its message.
     * T-379b: only when the stream is on the provider's own server ([providerHost]: a host of a shown playlist or its backup servers).
     * A third-party host (public list) answers 403 for other reasons, waiting 28 s does not help there.
     */
    fun limitRetry(live: Boolean, status: Int, retries: Int, providerHost: Boolean): Boolean =
        live && providerHost && (status == 401 || status == 403 || status in BUSY_STATUSES) && retries < LIMIT_TRIES

    /**
     * Pause before try [attempt] (1 = first) after a live refusal. 401 and 403: 3, 5, 8, 12 s (about 28 s in all, the time a provider
     * needs to free the connection). T-674: [BUSY_STATUSES]: 5, 10, 15, then 20 s (about 50 s for the first four).
     */
    fun limitDelayMs(attempt: Int, status: Int = 403): Long {
        val n = attempt.coerceAtLeast(1)
        return if (status in BUSY_STATUSES) minOf(5_000L * n, 20_000L)
        else when (n) { 1 -> 3_000L; 2 -> 5_000L; 3 -> 8_000L; else -> 12_000L }
    }

    /**
     * Pause before try [attempt] after a playback error with HTTP [status]. T-674: a [BUSY_STATUSES] answer of the provider keeps the
     * long pause after the first [LIMIT_TRIES] as well.
     */
    fun errorDelayMs(live: Boolean, attempt: Int, errorCode: Int, status: Int, providerHost: Boolean, limitTry: Boolean): Long =
        if (limitTry || (live && providerHost && status in BUSY_STATUSES)) limitDelayMs(attempt, status)
        else retryDelayMs(live, attempt, errorCode)

    /**
     * T-674: whether try [attempt] tells the viewer that another device may use the connection. 401 and 403 stay quiet for the first
     * tries, because they usually pass by themselves after a channel change.
     */
    fun inUseHint(live: Boolean, status: Int, attempt: Int, providerHost: Boolean, limitTry: Boolean): Boolean =
        live && providerHost && (status in BUSY_STATUSES || (limitTry && attempt > SILENT_TRIES))

    /** Whether attempt [attempt] shows the "Connection lost" message. Live: not for the first quiet tries, never for a jump back to the live edge. */
    fun showMessage(live: Boolean, attempt: Int, errorCode: Int): Boolean =
        !live || (errorCode != BEHIND_LIVE_WINDOW && attempt > SILENT_TRIES)

    /** Buffering this long without progress triggers a reconnect (live) or a new attempt (movies and episodes, as before). */
    fun stallMs(live: Boolean): Long = if (live) 10_000L else 30_000L

    /** Counter of server-ended streams after a new end at [nowMs]; reset when the last stable start is [STABLE_MS] ago. */
    fun nextEnds(ends: Int, readySinceMs: Long, nowMs: Long): Int =
        if (readySinceMs > 0 && nowMs - readySinceMs >= STABLE_MS) 1 else ends + 1

    /** T-543 (S6-11): why a reconnect was planned. */
    enum class Fault { ERROR, ENDED, STALLED, STOPPED }

    // Mirrored Media3 player states (Player.STATE_*, guarded by LiveRecoverLogicTest).
    private const val STATE_IDLE = 1
    private const val STATE_BUFFERING = 2
    private const val STATE_ENDED = 4

    /**
     * Whether the reason of a planned reconnect is still there. [sameError] = the player still holds the error it was planned for.
     * Otherwise something else has reconnected in the meantime (the network came back, a zap away and back) and the stream that
     * plays again must not be started a second time.
     */
    fun stillBroken(fault: Fault, state: Int, sameError: Boolean): Boolean = when (fault) {
        Fault.ERROR -> sameError
        Fault.ENDED -> state == STATE_ENDED
        Fault.STALLED -> state == STATE_BUFFERING
        Fault.STOPPED -> state == STATE_IDLE
    }

    /** What a round of the stall watchdog does with the connection of a stuck picture. */
    enum class StallStep { KEEP, RECONNECT, RESTART }

    /**
     * T-543 (S6-06): a live connection that brought no picture yet keeps this long before the watchdog replaces it. A slow channel needs
     * more than the [stallMs] of a round: up to 15 s until the first data (read timeout), and the largest buffer fills for 16 s.
     */
    const val OPEN_MS = 30_000L

    /**
     * Media3 ignores the reconnect of a stream that buffers and never got ready since it was opened, and the second one in a row
     * of a stream that did. So a live stream without a picture since [openForMs] is stopped first (RESTART), but not before [OPEN_MS];
     * until then the round only counts (KEEP). With the live buffer ([buffered]), and for movies, a round reconnects as before.
     */
    fun stallStep(live: Boolean, buffered: Boolean, readySinceOpen: Boolean, openForMs: Long): StallStep = when {
        !live || buffered || readySinceOpen -> StallStep.RECONNECT
        openForMs >= OPEN_MS -> StallStep.RESTART
        else -> StallStep.KEEP
    }
}
