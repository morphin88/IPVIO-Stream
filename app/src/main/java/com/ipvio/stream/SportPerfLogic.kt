package com.ipvio.stream

/**
 * T-322 step 0: the timing lines of the Sports Hub measurement (test builds only, see [SportPerf]). Pure, no Android.
 * A line holds numbers, counts and league paths only: no channel names, no playlist data.
 */
object SportPerfLogic {
    const val TAG = "SportPerf"
    /** Overview builds logged per hub opening; later ones are counted in the "shown" line only. */
    const val MAX_BUILDS = 30

    /** Milliseconds from [t0] (the hub's feed start) to [t]; "?" when there is no start yet or the order is wrong. */
    fun since(t0: Long, t: Long): String = if (t0 <= 0L || t < t0) "?" else (t - t0).toString()

    /** "SportPerf <event> +<ms> k=v k=v", cut to the 160 characters of the diagnostics log. */
    fun line(event: String, t0: Long, t: Long, fields: List<Pair<String, Any?>> = emptyList()): String {
        val sb = StringBuilder(TAG).append(' ').append(event).append(" +").append(since(t0, t)).append("ms")
        for ((k, v) in fields) sb.append(' ').append(k).append('=').append(v ?: "?")
        return sb.toString().take(160)
    }

    /** The slowest league of [durations] (path to ms), or null when there is none. */
    fun slowest(durations: Map<String, Long>): Pair<String, Long>? =
        durations.maxByOrNull { it.value }?.let { it.key to it.value }
}
