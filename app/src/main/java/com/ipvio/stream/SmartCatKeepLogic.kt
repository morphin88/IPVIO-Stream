package com.ipvio.stream

import java.lang.ref.WeakReference

/**
 * T-585: what the results of the smart categories and of the two hubs ([SmartCatTitles]) belong to, without keeping the lists of an
 * earlier playlist in memory. Pure logic, no Android imports, covered by `SmartCatKeepLogicTest`.
 */
object SmartCatKeepLogic {
    /**
     * The Home data a result was made for. Held weakly: it holds every movie and series of the playlist and is only compared by
     * identity, so when nobody else has it any more, nobody can ask for its result either.
     */
    class MadeFor(data: Any) {
        private val data = WeakReference(data)
        fun isFor(data: Any): Boolean = this.data.get() === data
    }

    /**
     * The titles a result was matched with. [list]: the open playlist database, or the identity of the list in memory; [movies] and
     * [series]: stamps of the titles in memory.
     */
    data class Titles(val list: Any, val movies: Long = 0L, val series: Long = 0L)

    /**
     * A result made for other Home data ([current] = false) and another list object is never used again, because its inputs cannot be
     * the same: it may go. One of the same list stays, it is taken over when Home was only built again.
     */
    fun outdated(current: Boolean, made: Titles?, now: Titles): Boolean = !current && made?.list != now.list
}
