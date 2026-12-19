package com.ipvio.stream

/**
 * T-318d: when the silent playlist refresh at the start may begin and when it pauses. Pure logic, no Android imports, covered
 * by JVM tests. Times are milliseconds of one monotonic clock (`SystemClock.uptimeMillis`); a last key time of 0 or less means
 * "no key pressed yet", a Home time of 0 or less means "Home did not show its first rows yet".
 *
 * The silent refresh is the download, parse and database write of the playlist that follows the start when the stored list is
 * already on screen. It used to start 4 s after the stored list, in the middle of the first screens. Now it waits for a calm
 * moment and pauses while the viewer presses keys. A refresh the viewer asks for (reload, add, switch) is not covered.
 */
object RefreshCalmLogic {
    /** The refresh starts at the earliest this long after Home showed its first rows (milestone U1). */
    const val AFTER_HOME_MS = 60_000L

    /** ... and only after this time without a key. */
    const val QUIET_MS = 20_000L

    /** Longest wait counted from the end of the stored-list read; then the refresh starts anyway (not while something plays). */
    const val MAX_WAIT_MS = 600_000L

    /** While the refresh runs, a key within this time pauses the next step (download chunk, 2,000-entry guard). */
    const val PAUSE_QUIET_MS = 1_500L

    /** One pause lasts at most this long (a download connection must not idle for good). */
    const val PAUSE_MAX_MS = 10_000L

    /** All pauses of one refresh together; after that the refresh runs on at once (constant key presses cannot stop it for good). */
    const val PAUSE_TOTAL_MS = 180_000L

    /** Poll step of the waiting loop and of a pause. */
    const val STEP_MS = 250L

    /** The silent refresh is the load at a start that already shows the stored list ([usedCache]); other loads are the viewer's. */
    fun isSilent(usedCache: Boolean, startup: Boolean): Boolean = usedCache && startup

    /**
     * Whether the waiting refresh may begin. [waitedMs] counts from the end of the stored-list read. Nothing starts while a film
     * or channel plays ([playing]), the cap does not change that: the refresh waits for the end of the playback (the daily
     * background job and the next start still refresh the list).
     */
    fun mayStart(nowMs: Long, homeShownAtMs: Long, lastKeyMs: Long, waitedMs: Long, playing: Boolean): Boolean {
        if (playing) return false
        if (waitedMs >= MAX_WAIT_MS) return true
        if (homeShownAtMs <= 0L || nowMs - homeShownAtMs < AFTER_HOME_MS) return false
        return CalmLogic.isCalm(nowMs, lastKeyMs, QUIET_MS)
    }

    /**
     * How long the running refresh sleeps before its next step: [STEP_MS] while a key was pressed within [PAUSE_QUIET_MS], this
     * pause ([pausedNowMs]) is below [PAUSE_MAX_MS] and all pauses ([pausedTotalMs], including this one) are below
     * [PAUSE_TOTAL_MS]; otherwise 0 (go on).
     */
    fun pauseStepMs(nowMs: Long, lastKeyMs: Long, pausedNowMs: Long, pausedTotalMs: Long): Long {
        if (pausedNowMs >= PAUSE_MAX_MS || pausedTotalMs + pausedNowMs >= PAUSE_TOTAL_MS) return 0L
        return if (CalmLogic.isCalm(nowMs, lastKeyMs, PAUSE_QUIET_MS)) 0L else STEP_MS
    }

    /** Diagnostics line when the refresh begins (numbers only, no address). */
    fun startLine(waitedMs: Long): String = "Refresh: silent update started after ${waitedMs / 1000} s"

    /** Diagnostics line when the refresh ends: the time it paused for keys ([pausedMs], [pauses] times). */
    fun endLine(pausedMs: Long, pauses: Int): String = "Refresh: silent update paused $pauses times for keys, ${pausedMs / 1000.0} s in total"

    /** Name of the test-build intent extra that marks the playlist refresh as due (debug and bench builds only). */
    const val EXTRA_DUE = "refresh_due"
}
