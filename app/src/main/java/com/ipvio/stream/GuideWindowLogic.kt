package com.ipvio.stream

/** Time window of the TV guide. Pure logic, no Android imports. */
object GuideWindowLogic {
    /**
     * Start of the visible window while moving Up/Down through the channels: the beginning of the current half hour,
     * so the "now" line stays at the left and the grid does not jump with each channel's show times.
     */
    fun nowAnchor(nowSec: Long, minStart: Long, maxStart: Long): Long {
        val start = nowSec - Math.floorMod(nowSec, 1800L)
        return if (maxStart < minStart) minStart else start.coerceIn(minStart, maxStart)
    }

    /**
     * Minutes to move a show's title and time to the right so they stay readable when the show started before the
     * visible window (e.g. a film 17:30–20:30 in a window from 18:00 → 30). 0 when it starts inside the window.
     * Never more than leaves [minLabelMin] minutes of the show for the text.
     */
    fun labelShiftMin(winStart: Long, start: Long, end: Long, minLabelMin: Long = 20L): Long {
        if (winStart <= start || end <= start) return 0L
        val wanted = (winStart - start) / 60L
        val max = ((end - start) / 60L - minLabelMin).coerceAtLeast(0L)
        return wanted.coerceAtMost(max)
    }

    /**
     * Window start when a show gets the focus. A show that is running now keeps the window at "now" (see [nowAnchor]):
     * a film 17:30–20:30 selected at 18:30 must not pull the guide back to 17:30. Other shows are centred, as before.
     */
    fun startForShow(start: Long, end: Long, nowSec: Long, viewMin: Int, minStart: Long, maxStart: Long): Long {
        if (nowSec in start until end) return nowAnchor(nowSec, minStart, maxStart)
        val center = start + minOf(end - start, viewMin * 60L) / 2
        val s = center - viewMin * 30L
        return if (maxStart < minStart) minStart else s.coerceIn(minStart, maxStart)
    }

    /**
     * Left on a show: back to the channel name when the show already touches the left edge of the window (e.g. the
     * running film 17:30–20:30 in a window from 18:30). Earlier shows lie outside the window then; before, Left jumped
     * to one of them and the channel name needed a second press. Shows further right still go to their left neighbour.
     */
    fun leftGoesToChannel(showStart: Long, winStart: Long): Boolean = showStart <= winStart
}

