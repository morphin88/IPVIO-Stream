package com.ipvio.stream

/**
 * T-108 (F26): when a memory guard may force a real garbage collection. Pure logic, no Android imports (`GcGateLogicTest`).
 *
 * On Android `System.gc()` normally does not collect, so a heap check reads garbage as used memory (F24); a real collection
 * (`Runtime.getRuntime().gc()`) is needed before a guard stops or shrinks anything. But a full collection of a 200 MB heap
 * takes about a second on a weak device, and while a large list is read the heap stays above the limit most of the time
 * (the runtime collects only when it needs to): one collection per check made the maintainer's 562 MB list take minutes
 * longer. So a collection is forced at most every [minGapMs], or at once when the heap is nearly full ([hard]).
 *
 * [usedShare] = heap in use / maximum (garbage included), [now] = a monotonic clock, [collect] = the real collection.
 */
class GcGate(private val minGapMs: Long, private val usedShare: () -> Double, private val now: () -> Long, private val collect: () -> Unit) {
    private var last = Long.MIN_VALUE / 2

    /** Forced collections so far (Diagnostics). */
    var forced = 0
        private set

    /** Is the live heap above [limit]? Collects first when allowed; otherwise assumes the runtime will collect. */
    fun tight(limit: Double, hard: Double = 0.95): Boolean {
        if (usedShare() <= limit) return false
        val t = now()
        if (t - last < minGapMs && usedShare() <= hard) return false
        last = t
        forced++
        collect()
        return usedShare() > limit
    }

    /** The next check collects at once (after episodes were moved or the window was made smaller). */
    fun soon() { last = Long.MIN_VALUE / 2 }
}
