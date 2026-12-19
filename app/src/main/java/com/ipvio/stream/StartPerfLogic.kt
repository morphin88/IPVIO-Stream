package com.ipvio.stream

/**
 * T-339: formatting rules of the start timing lines (logcat tag [TAG]). Pure logic, no Android imports, covered by JVM tests.
 * Times are uptime milliseconds ([android.os.SystemClock.uptimeMillis]); the process start is `Process.getStartUptimeMillis()`.
 */
object StartPerfLogic {
    const val TAG = "StartPerf"

    /** A step shorter than this is not listed on its own (it stays in the summed time). */
    const val MIN_STEP_MS = 3L

    /** Milliseconds from [processStart] to [t]; `?` when a value is missing or odd (never a wrong number). */
    fun since(processStart: Long, t: Long): String = if (processStart <= 0L || t < processStart) "?" else (t - processStart).toString()

    /** One line: `<event> at=<ms after process start> +<ms since the step before>`. */
    fun line(event: String, processStart: Long, t: Long, previous: Long): String {
        val d = if (previous > 0L && t >= previous) " +" + (t - previous) else ""
        return "$event at=${since(processStart, t)}$d"
    }

    /** The steps of [steps] (name, ms) that took at least [min] ms, in the given order. */
    fun slow(steps: List<Pair<String, Long>>, min: Long = MIN_STEP_MS): List<Pair<String, Long>> = steps.filter { it.second >= min }

    /** One summary line of the main-thread steps of `onCreate`: the slow ones and the sum of all (`sum=` includes the fast ones). */
    fun summary(steps: List<Pair<String, Long>>, min: Long = MIN_STEP_MS): String {
        val sum = steps.sumOf { it.second }
        val slow = slow(steps, min).joinToString(" ") { it.first + "=" + it.second }
        return "onCreate steps: sum=$sum" + (if (slow.isEmpty()) "" else " slow: $slow")
    }

    /** Median of [values] (script summary and docs; empty = -1). */
    fun median(values: List<Long>): Long {
        if (values.isEmpty()) return -1L
        val s = values.sorted()
        return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2
    }
}
