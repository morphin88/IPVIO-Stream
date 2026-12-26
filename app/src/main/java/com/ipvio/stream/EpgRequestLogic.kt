package com.ipvio.stream

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async

/*
 * T-515: the guide queries of the provider. Pure logic (no Android), covered by EpgRequestLogicTest.
 */

/**
 * Which queries answered without any show a moment ago, so a channel without program is not asked again every time it comes on
 * screen. Kept for [EMPTY_MS]. A query that failed is not remembered. Holds at most [max] entries.
 */
class EmptyAnswers<K : Any>(private val max: Int = 4_000) {
    private val until = object : LinkedHashMap<K, Long>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, Long>?) = size > max
    }

    @Synchronized fun empty(key: K, nowMs: Long) { until[key] = nowMs + EMPTY_MS }
    @Synchronized fun clear() = until.clear()

    /** True while [key] is not to be asked again. */
    @Synchronized fun skip(key: K, nowMs: Long): Boolean {
        val t = until[key] ?: return false
        // a clock that jumped back must not hold an entry for longer than it was meant to live
        if (nowMs < t && t - nowMs <= EMPTY_MS) return true
        until.remove(key)
        return false
    }

    companion object {
        const val EMPTY_MS = 2 * 60_000L
    }
}

/**
 * One running query per key: callers that ask while it runs get its result. The query is cancelled only when every caller
 * waiting for it was cancelled, as a single caller's query was before.
 */
class SharedCalls<K : Any, V>(private val scope: CoroutineScope) {
    private class Call<V>(val result: Deferred<V>) { var waiting = 0 }
    private val calls = HashMap<K, Call<V>>()

    suspend fun run(key: K, block: suspend () -> V): V {
        val call = synchronized(calls) {
            val c = calls[key] ?: Call(scope.async(start = CoroutineStart.LAZY) { block() }).also { calls[key] = it }
            c.waiting++
            c
        }
        try {
            return call.result.await()
        } finally {
            synchronized(calls) {
                call.waiting--
                if (call.waiting == 0 || call.result.isCompleted) {
                    if (calls[key] === call) calls.remove(key)
                    if (!call.result.isCompleted) call.result.cancel()
                }
            }
        }
    }
}
