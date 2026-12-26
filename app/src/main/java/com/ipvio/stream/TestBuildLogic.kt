package com.ipvio.stream

/**
 * T-318a: which builds count as test builds. Pure logic, no Android imports, covered by JVM tests.
 * The debug build and the local `bench` build (optimized like the release, not debuggable, debug key, test app ID) may run
 * the automatic device test, the load profile and the measurement mask. The build for users never does.
 */
object TestBuildLogic {
    /** [buildType] is `BuildConfig.BUILD_TYPE`. */
    fun allowed(debug: Boolean, buildType: String): Boolean = debug || buildType == "bench"

    /** True only for the debuggable test build: `run-as` works there, and the main-thread database guard may throw. */
    fun debuggable(debug: Boolean): Boolean = debug
}

/** T-318a: the one start timing line of a process (Diagnostics log, numbers only). */
object StartTimingLogic {
    /** T-379g: longest start time that counts as a measurement. */
    const val MAX_MS = 60_000L
    const val NOT_MEASURABLE = "Start: not measurable (the process start time of this device looks wrong)"

    /** True when a known process start gives a value over [MAX_MS] for the end of `onCreate` or the first frame. */
    fun notMeasurable(processStartUptime: Long, onCreateDone: Long, firstFrame: Long): Boolean =
        processStartUptime > 0L && (onCreateDone - processStartUptime > MAX_MS || firstFrame - processStartUptime > MAX_MS)

    /**
     * [processStartUptime] is `Process.getStartUptimeMillis()`, [onCreateDone] and [firstFrame] are `SystemClock.uptimeMillis()`
     * taken at the end of `onCreate` and at the first draw. A missing or odd value gives `?` instead of a wrong number.
     */
    fun line(processStartUptime: Long, onCreateDone: Long, firstFrame: Long): String {
        // T-379g: a start that "took" over a minute is a wrong process start time (seen: 4.4 hours on a TV box), not a real start
        if (notMeasurable(processStartUptime, onCreateDone, firstFrame)) return NOT_MEASURABLE
        fun ms(t: Long): String = if (processStartUptime <= 0L || t < processStartUptime) "?" else (t - processStartUptime).toString()
        return "Start: onCreate ${ms(onCreateDone)} ms, first frame ${ms(firstFrame)} ms after process start"
    }
}
