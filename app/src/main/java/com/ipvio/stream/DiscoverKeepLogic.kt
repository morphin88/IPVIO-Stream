package com.ipvio.stream

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async

/**
 * T-585: the one candidate pool Discover holds in memory ([V]) with what it was built from ([S]), and the one running build. Pure
 * logic, no Android imports, covered by `DiscoverKeepLogicTest`.
 *
 * After [release] nothing here holds the pool any more: a finished build is forgotten, and a build or a change that ends after the
 * release hands its result to its caller but does not keep it, unless somebody asked for the pool again since.
 *
 * [fits]: may a pool built from the first be used where the second is asked for?
 */
class DiscoverKeep<S : Any, V : Any>(private val scope: CoroutineScope, private val fits: (S, S) -> Boolean) {
    private class Kept<S, V>(val stamp: S, val value: V)

    private val lock = Any()
    @Volatile private var kept: Kept<S, V>? = null
    @Volatile private var releases = 0
    /** The latest visit ([visit]) that asked for a build. */
    private var wanted = 0
    private var running: Deferred<V?>? = null
    private var runningFor: S? = null

    /** The present visit; taken when a request starts, so a request that began before a [release] does not count as a new one. */
    fun visit(): Int = releases

    /**
     * The kept value when it fits [now], else the result of [build] (its argument keeps a value). A running build for a stamp that
     * fits is joined. [visit]: from [visit], taken when the request started.
     */
    suspend fun get(visit: Int, now: S, build: suspend (keep: (S, V) -> Unit) -> V?): V? {
        kept?.let { if (fits(it.stamp, now)) return it.value }
        val task = synchronized(lock) {
            wanted = maxOf(wanted, visit)
            val r = running
            if (r != null && r.isActive && runningFor?.let { fits(it, now) } == true) r
            else scope.async { build(::keep) }.also { t ->
                running = t
                runningFor = now
                t.invokeOnCompletion { synchronized(lock) { if (running === t) { running = null; runningFor = null } } }
            }
        }
        return task.await()
    }

    private fun keep(stamp: S, value: V) = synchronized(lock) { if (wanted == releases) kept = Kept(stamp, value) }

    /** Replaces the kept value by [change] of it; nothing happens when it was released or replaced in the meantime. */
    fun update(change: (V) -> V) {
        val old = kept ?: return
        val new = Kept(old.stamp, change(old.value))
        synchronized(lock) { if (kept === old) kept = new }
    }

    /** Frees the kept value. A running build goes on for whoever waits for it. */
    fun release() = synchronized(lock) { releases++; kept = null }

    /** [release], and a running build ends. */
    fun stop() = synchronized(lock) { release(); running?.cancel(); running = null; runningFor = null }

    /** Is a value or a build held? For tests. */
    val holds: Boolean get() = synchronized(lock) { kept != null || running != null }
}
