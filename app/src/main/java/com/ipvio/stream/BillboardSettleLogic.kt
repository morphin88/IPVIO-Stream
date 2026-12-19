package com.ipvio.stream

/**
 * T-293: when the title shown by the billboard (picture and info at the top left) may follow the focus. Pure logic, no
 * Android imports, covered by JVM tests.
 *
 * The focused title (`Billboard.focused`, used by trailer, calm mode and key logic) changes with every step. The shown title
 * (`bbItemState` in `HomeScreen`) follows only after the focus has rested [SETTLE_MS] on one card; while a direction key is held
 * or keys come faster than that, the old billboard stays: no decoding, no upload and no cross-fade per step. Picture and info
 * read the same shown title, so they always change together.
 */
object BillboardSettleLogic {
    /** The focus must stay this long on a card before the billboard changes (before T-293: 280 ms). */
    const val SETTLE_MS = 300L

    /** T-320c (test builds, bit SETTLE_LONG): the focus must rest this long before the billboard changes. */
    const val SETTLE_LONG_MS = 700L

    /** Result of [waitMs]: the shown title already is the focused one. */
    const val NO_CHANGE = -1L

    /**
     * Milliseconds to wait before [focusedId] becomes the shown title; [NO_CHANGE] when it already is, 0 = at once
     * (the first title, or the rest is switched off for a measurement). A new focus event cancels the wait and asks again,
     * so a return to the shown title within [SETTLE_MS] changes nothing.
     */
    fun waitMs(shownId: String?, focusedId: String?, settleOn: Boolean = true, longRest: Boolean = false): Long = when {
        focusedId == shownId -> NO_CHANGE
        shownId == null || !settleOn -> 0L
        else -> if (longRest) SETTLE_LONG_MS else SETTLE_MS
    }

    /** Length of a cross-fade: 0 with "Motion" off (a change without fading), else [baseMs]. */
    fun fadeMs(motion: Int, baseMs: Int): Int = if (motion == 0) 0 else baseMs
}
