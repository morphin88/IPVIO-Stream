package com.ipvio.stream

/** Where a jump in the live buffer goes (no Android, tested in LiveSeekLogicTest). All values in ms of buffer time. */
object LiveSeekLogic {
    /** A jump forward stops this long before the newest data. */
    const val LIVE_GAP_MS = 1500L

    /**
     * T-556: the place [deltaMs] from [posMs], not before the oldest data and not beyond the live picture. A buffer that holds less than
     * [LIVE_GAP_MS] (just after a zap) has only one place, its oldest data; before, such a jump closed the app.
     */
    fun target(posMs: Long, deltaMs: Long, oldestMs: Long, nowMs: Long): Long =
        (posMs + deltaMs).coerceIn(oldestMs, maxOf(oldestMs, nowMs - LIVE_GAP_MS))
}
