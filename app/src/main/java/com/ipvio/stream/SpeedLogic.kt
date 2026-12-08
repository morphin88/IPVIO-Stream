package com.ipvio.stream

/**
 * T-108b: text of the timing lines in Settings > Diagnostics > Log for the speed targets S1–S10 of T-108
 * (`docs/tasks/T-108-playlist-database.md`, "How the speed is measured"). Numbers only: never an address, a title or a
 * search text. The old path writes these lines first, so a baseline exists before the database path changes anything;
 * the database path writes the same lines. Pure, no Android.
 */
object SpeedLogic {
    /** Every line starts with this, so the lines can be found in the log and in the phone report. */
    const val PREFIX = "Speed "

    /** "Speed S7: list read and parsed 4210 ms, 182000 titles". [count] < 0 leaves the count out. */
    fun line(point: String, what: String, ms: Long, count: Int = -1, unit: String = "titles"): String {
        val sb = StringBuilder(PREFIX).append(point).append(": ").append(what).append(' ').append(maxOf(0L, ms)).append(" ms")
        if (count >= 0) sb.append(", ").append(count).append(' ').append(unit)
        return sb.toString()
    }
}
