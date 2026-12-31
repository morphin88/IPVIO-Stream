package com.ipvio.stream

/**
 * T-733: when a programme already on screen takes over a guide that was loaded meanwhile. Pure logic, no Android imports,
 * covered by JVM tests.
 */
object GuideStepLogic {
    /** Time without a key before anything on screen changes. */
    const val QUIET_MS = 3_000L

    /** [held] = the cursor is on one of the shows that would be replaced: they stay until it has left them. */
    fun mayFollow(calm: Boolean, held: Boolean): Boolean = calm && !held

    /** The programme to show after reading again: [fresh], but a programme that is there never gives way to an empty answer. */
    fun <T> keep(old: List<T>?, fresh: List<T>): List<T> = if (fresh.isEmpty() && !old.isNullOrEmpty()) old else fresh
}
