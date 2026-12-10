package com.ipvio.stream

/**
 * T-154: index rules for the focus of the archive panel (PlayerArchive.kt). No Android imports, covered by JVM tests.
 *
 * The three columns are lazy lists: a row that is not on screen is not composed and cannot take the focus. The panel therefore
 * scrolls to the row first. The programme list also starts at a row that depends on the day, so its start index is worked out
 * per day, not once.
 */
object ArchiveFocusLogic {
    /** First visible row so that [target] sits [before] rows from the top (never below 0). */
    fun startIndex(target: Int, before: Int): Int = maxOf(target - before, 0)

    /** Row of the selected entry, or -1 when nothing is selected or the entry is not in the list. */
    fun indexOf(items: List<String>, selected: String?): Int = if (selected == null) -1 else items.indexOf(selected)

    /**
     * Programme that takes the focus when the programme column is entered: the one playing now, otherwise the newest of the day
     * (the list is sorted by start time). -1 for an empty day.
     */
    fun programmeTarget(starts: List<Long>, playingStart: Long?): Int {
        if (starts.isEmpty()) return -1
        return playingStart?.let { starts.indexOf(it) }?.takeIf { it >= 0 } ?: starts.lastIndex
    }

    /** A key may be consumed by the panel only when there is a row to move to; otherwise the normal focus search runs. */
    fun canMoveTo(index: Int): Boolean = index >= 0
}
