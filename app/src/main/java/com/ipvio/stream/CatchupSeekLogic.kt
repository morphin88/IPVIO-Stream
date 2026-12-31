package com.ipvio.stream

/**
 * T-062: rewinding a live catch-up channel (pure logic, no Android).
 *
 * The archive link of a show is built from the start and end of that show (see [CatchupLogic]), and many servers take the
 * start only to the minute. So "back N seconds" plays the show that contains the target time from its start and then
 * jumps to the offset inside it, instead of asking the server for an arbitrary start time.
 */
object CatchupSeekLogic {
    /** The [show] that contains the target time and the offset of the target in it. */
    class Pick(val show: EpgEntry, val offsetSec: Long)

    /** Target time in seconds: [stepSec] before [nowSec]. */
    fun target(nowSec: Long, stepSec: Long): Long = nowSec - stepSec.coerceAtLeast(1L)

    /**
     * The show of [list] that is on air at [target] (seconds), or null if the schedule has none.
     * If shows overlap, the one that started last wins.
     */
    fun pick(list: List<EpgEntry>, target: Long): Pick? {
        val e = list.filter { it.end > it.start && target >= it.start && target < it.end }.maxByOrNull { it.start } ?: return null
        return Pick(e, target - e.start)
    }

    /** T-725: this close to now the archive ends: a jump there goes back to the live picture. */
    const val EDGE_SEC = 5L

    enum class Jump { SEEK, LIVE, PREVIOUS }

    /**
     * T-725: a jump to [toMs] of a show that started at [startSec], while the Live TV player shows the archive. LIVE = the
     * target is not yet in the past, PREVIOUS = it is before the show and there is an earlier one ([hasPrevious]).
     */
    fun jump(startSec: Long, toMs: Long, nowSec: Long, hasPrevious: Boolean): Jump = when {
        startSec + toMs / 1000 >= nowSec - EDGE_SEC -> Jump.LIVE
        toMs < 0 && hasPrevious -> Jump.PREVIOUS
        else -> Jump.SEEK
    }

    /** Position in the earlier show [previous] for a jump [toMs] (negative) before the start [startSec] of the present one. */
    fun inPrevious(previous: EpgEntry, startSec: Long, toMs: Long): Long =
        ((startSec - previous.start) * 1000L + toMs).coerceIn(0L, ((previous.end - previous.start) * 1000L - 1000L).coerceAtLeast(0L))

    /** How far the picture at [posMs] of the show is behind the live one, in seconds. */
    fun behind(startSec: Long, posMs: Long, nowSec: Long): Long = (nowSec - startSec - posMs / 1000).coerceAtLeast(0L)
}
