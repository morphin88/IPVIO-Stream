package com.ipvio.stream

import java.util.concurrent.atomic.AtomicLong

/** T-606: which remembered entries stay when memory is freed. No Android imports, covered by JVM tests. */
object RecentLogic {
    const val KEEP = 3
    private val uses = AtomicLong()

    /** Order of use; newer is larger. */
    fun next(): Long = uses.incrementAndGet()

    /** Removes all but the [KEEP] entries used last. */
    fun <K, V> keepRecent(map: MutableMap<K, V>, used: (V) -> Long) {
        if (map.size <= KEEP) return
        val stay = map.entries.sortedByDescending { used(it.value) }.take(KEEP).mapTo(HashSet()) { it.key }
        map.keys.retainAll(stay)
    }
}

/** T-606: a value read before [drop] was called is not stored after it. */
class DropStaleLogic {
    private var drops = 0

    @Synchronized fun stamp(): Int = drops

    @Synchronized fun drop(clear: () -> Unit) { drops++; clear() }

    @Synchronized fun keep(stamp: Int, store: () -> Unit) { if (stamp == drops) store() }
}
