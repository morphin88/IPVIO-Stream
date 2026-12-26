package com.ipvio.stream

/**
 * T-589: the order of the MDBList refreshes (no Android imports, tested by MdbListQueueLogicTest). One run at a time; a list
 * added while a run is going waits for the next one instead of being dropped. Not thread-safe: the main thread only.
 */
class MdbListQueueLogic {
    private var busy = false
    private val waiting = ArrayList<MdbListListsLogic.ListRef>()

    /** true = no run is going: the caller starts one. false = [only] waits (a refresh of all lists is dropped, as before). */
    fun start(only: MdbListListsLogic.ListRef?): Boolean {
        if (busy) {
            if (only != null && waiting.none { it.key == only.key }) waiting.add(only)
            return false
        }
        busy = true
        return true
    }

    /** A run has ended: the lists that waited and are still in [stored]. null = none, free again. */
    fun next(stored: List<MdbListListsLogic.ListRef>): List<MdbListListsLogic.ListRef>? {
        val out = waiting.filter { w -> stored.any { it.key == w.key } }
        waiting.clear()
        if (out.isEmpty()) { busy = false; return null }
        return out
    }

    /** A run ended without reaching [next]. */
    fun reset() {
        busy = false
        waiting.clear()
    }

    companion object {
        /** The results of the lists that are still in [stored]: a list removed during the run is not written back. */
        fun <V> stillStored(found: Map<MdbListListsLogic.ListRef, V>, stored: List<MdbListListsLogic.ListRef>): Map<MdbListListsLogic.ListRef, V> =
            found.filterKeys { f -> stored.any { it.key == f.key } }
    }
}
