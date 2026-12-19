package com.ipvio.stream

/**
 * T-277 to T-280 (ANRs with a 56,632-channel playlist): passes over a big list run in the background, and the screen shows
 * the result only when it belongs to the list on screen. Pure logic, no Android imports, covered by JVM tests.
 */
object ListWorkLogic {
    /**
     * The value of [tagged] when it was made from [input] (the same object, `===`), else null. A background result carries
     * the list it was computed from; after a playlist or category change the old result is never shown for the new list.
     */
    fun <V> forInput(tagged: Pair<Any, V>?, input: Any): V? = tagged?.takeIf { it.first === input }?.second

    /** What the shown list getter does while the filters are re-applied in the background (T-280). */
    enum class Interim {
        /** The kept list is still correct for the current filters. */
        CURRENT,
        /** Show the previous filtered list until the new one is ready: it may only show too few titles, never a hidden one. */
        KEEP_PREVIOUS,
        /** Show an empty list until the new one is ready: the previous list may contain titles that must be hidden now. */
        EMPTY
    }

    /**
     * T-280: parental control must never show an adult title, not even for the moment the background filter needs.
     * - [sameList] false: the kept list belongs to another playlist, so it is never shown ([Interim.EMPTY]).
     * - parental control is on now but the kept list was filtered without it: [Interim.EMPTY].
     * - otherwise (parental control switched off, broken links, ignored groups): [Interim.KEEP_PREVIOUS]. The kept list
     *   may briefly lack titles or still show a broken or ignored one; neither is a protection.
     * [upToDate]: the kept list was made with the current filter state.
     */
    fun interim(sameList: Boolean, upToDate: Boolean, hideAdultNow: Boolean, previousHidAdult: Boolean): Interim = when {
        sameList && upToDate -> Interim.CURRENT
        !sameList -> Interim.EMPTY
        hideAdultNow && !previousHidAdult -> Interim.EMPTY
        else -> Interim.KEEP_PREVIOUS
    }
}
