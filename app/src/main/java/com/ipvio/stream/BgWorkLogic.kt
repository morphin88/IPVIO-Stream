package com.ipvio.stream

/** T-093: timing rules for background work after a start (pure logic, BgWorkLogicTest). */
object BgWorkLogic {
    /** Linux nice value of a thread while it does background work ([BgWork]); the screens run at 0 or better. Below 10 on purpose. */
    const val NICE = 5

    /**
     * Longest wait of the genre detection, the search index and the movie source index for a running playlist load. A new
     * list restarts them anyway, so work done during the load would be thrown away; a load that hangs must not stop them.
     */
    const val LIST_WAIT_MAX_MS = 120_000L

    /** T-305: the same wait while a load continues after the system ended the app (a weak device needs minutes for it). */
    const val LIST_WAIT_RESUMED_MAX_MS = 15L * 60 * 1000

    /**
     * True while the background job should keep waiting for the playlist load ([loading]) after [waitedMs].
     * [resumedLoad] = the load continues after the app was ended (T-305): the other work waits up to [LIST_WAIT_RESUMED_MAX_MS].
     */
    fun keepWaiting(loading: Boolean, waitedMs: Long, resumedLoad: Boolean = false): Boolean =
        loading && waitedMs < (if (resumedLoad) LIST_WAIT_RESUMED_MAX_MS else LIST_WAIT_MAX_MS)
}
