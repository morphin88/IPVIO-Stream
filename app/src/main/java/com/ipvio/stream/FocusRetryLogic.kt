package com.ipvio.stream

/**
 * T-601 (TV guide, OK on a category): a row that is scrolled away is not built and refuses the cursor. Asked once; refused: [scroll]
 * to it, then ask again up to [tries] times with [pause] between. True when the cursor was taken. Pure, covered by JVM tests.
 */
suspend fun askAfterScroll(ask: () -> Boolean, scroll: suspend () -> Unit, tries: Int = 20, pause: suspend () -> Unit): Boolean {
    if (ask()) return true
    scroll()
    repeat(tries) {
        if (ask()) return true
        pause()
    }
    return false
}
