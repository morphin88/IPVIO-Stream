package com.ipvio.stream

/** T-577: the info window of the channel list in the player. No Android imports. */
object PlayerListLogic {
    /**
     * From when on the programme of the highlighted channel is asked for again. The window holds the whole table of the channel, not
     * only the next shows: the running one is found in it, and only after the last show there is something to ask. Null: nothing is left.
     */
    fun dueAt(shows: List<EpgEntry>, nowSec: Long): Long? = shows.maxOfOrNull { it.end }?.takeIf { it > nowSec }
}
