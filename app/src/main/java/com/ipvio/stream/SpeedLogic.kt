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

    /**
     * T-286: the usable-start milestones of ADR 0009 (U1 to U4). Written once per app process. U1 counts from the start of the
     * process, U2 to U4 from the moment their screen was opened (the maintainer's bench knows when it pressed the key).
     */
    val MILESTONES: Map<String, String> = mapOf(
        "U1" to "home rows shown",
        "U2" to "detail page shown",
        "U3" to "live channels shown",
        "U4" to "search hits ready"
    )

    /** Text of the milestone line; [sinceStart] tells whether [ms] counts from the process start or from the screen opening. */
    fun milestoneLine(point: String, ms: Long, count: Int, unit: String, sinceStart: Boolean): String? {
        val what = MILESTONES[point] ?: return null
        return line(point, what + (if (sinceStart) " (since app start)" else " (since screen opened)"), ms, count, unit)
    }

    /** T-286: a database read of the screens that took longer than this while a long background read ran is written to the log. */
    const val SLOW_READ_MS = 200L

    /** At most this many such lines per app process, so a long session cannot fill the log. */
    const val SLOW_READ_MAX_LINES = 20

    fun slowRead(ms: Long, backgroundRunning: Boolean): Boolean = backgroundRunning && ms > SLOW_READ_MS

    /** "Speed D1: database read during a background read 320 ms, 12 rows". Numbers only. */
    fun slowReadLine(ms: Long, rows: Int): String = line("D1", "database read during a background read", ms, rows, "rows")
}
