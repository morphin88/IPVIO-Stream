package com.ipvio.stream

/** When the download list has to be redrawn every second. Pure logic, no Android. */
object DownloadRefreshLogic {
    /** [states] = the states of the listed downloads; true while one of them is [downloading] or [queued]. */
    fun needsRefresh(states: List<Int>, downloading: Int, queued: Int): Boolean =
        states.any { it == downloading || it == queued }
}
