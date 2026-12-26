package com.ipvio.stream

import java.util.concurrent.ExecutionException
import java.util.concurrent.FutureTask

/** T-593: one request per key at a time; whoever asks for the same key meanwhile waits for that answer. Blocks: background threads only. */
class OneFlight<T> {
    private val running = HashMap<String, FutureTask<T>>()

    fun get(key: String, load: () -> T): T {
        var mine = false
        val task = synchronized(running) { running[key] ?: FutureTask(load).also { running[key] = it; mine = true } }
        if (mine) try { task.run() } finally { synchronized(running) { running.remove(key) } }
        return try { task.get() } catch (e: ExecutionException) { throw e.cause ?: e }
    }
}

/** T-593: which stored score lists leave when there are too many. Pure logic, covered by JVM tests. */
object SportCacheLogic {
    /** Stored score lists (one per league and day) that are kept. */
    const val MAX = 300

    /** The keys to drop so that at most [keep] entries stay: the ones loaded longest ago. [loadedAt] = key and time of loading. */
    fun oldest(loadedAt: Map<String, Long>, keep: Int): List<String> =
        if (loadedAt.size <= keep) emptyList() else loadedAt.entries.sortedBy { it.value }.take(loadedAt.size - keep).map { it.key }
}
