package com.ipvio.stream

/** T-472: the coming shows below the preview in Live TV. Pure logic, no Android imports. */
object UpcomingLogic {
    /** T-638: the list follows the rest of the panel by this long, so stepping through channels does not build it each time. */
    const val LIST_DELAY_MS = 300L

    /** The shows after the running one; without a running show, those that are not over yet. */
    fun shows(epg: List<EpgEntry>, running: EpgEntry?, nowSec: Long): List<EpgEntry> =
        epg.filter { if (running != null) it.start >= running.end else it.end > nowSec }

    /** For each show the day to write above it: only the first show of a day that is not [today]. */
    fun dayHeads(today: String, days: List<String>): List<String?> =
        days.mapIndexed { i, d -> if (d != (if (i == 0) today else days[i - 1])) d else null }

    /** How many rows of [heights], with [gap] between them, fit completely into [space] (all in pixels). */
    fun fit(heights: List<Int>, gap: Int, space: Int): Int {
        var used = 0
        var n = 0
        for (h in heights) {
            used += (if (n > 0) gap else 0) + h
            if (used > space) break
            n++
        }
        return n
    }
}
