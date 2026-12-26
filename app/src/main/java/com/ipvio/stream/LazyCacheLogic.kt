package com.ipvio.stream

import java.util.concurrent.ConcurrentMap

/** T-589: how long [LazySeries] uses loaded episodes (no Android imports, tested by LazyCacheLogicTest). */
object LazyCacheLogic {
    const val MAX_AGE_MS = 30 * 60_000L

    /** True while an entry loaded at [at] is used. */
    fun fresh(at: Long, now: Long): Boolean = now - at < MAX_AGE_MS

    /** Removes the entries that are no longer used, so their episodes do not stay in memory while the app runs. */
    fun <K : Any, V : Any> dropOld(map: ConcurrentMap<K, V>, now: Long, at: (V) -> Long) {
        for (e in map.entries) if (!fresh(at(e.value), now)) map.remove(e.key, e.value)
    }
}
