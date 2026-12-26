package com.ipvio.stream

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * T-560: a restore and the restart after it belong to the app ([scope]), not to the page that started them. Before, leaving the page ended
 * the coroutine between the two: the files were restored, the app went on with the old lists in memory and wrote them over the restored
 * ones. One restore at a time, so the restart after one never cuts off another.
 */
class RestoreRunLogic(
    private val scope: CoroutineScope,
    private val io: CoroutineContext,
    private val againMs: Long = 10_000,
    private val lookMs: Long = 1_000,
    private val inFront: () -> Boolean,
) {
    private val one = Mutex()

    /**
     * Runs [restore] on [io] and, when it worked (not below zero), [restart] on [scope]. Returns only the error of a failed restore: after
     * a good one the process ends. Android refuses the restart while another app is in front (Home key); then it is asked for again once
     * this app is back.
     */
    suspend fun run(restore: () -> Int, restart: () -> Unit): Int = scope.async {
        one.withLock {
            val n = withContext(io) { restore() }
            while (n >= 0) {
                restart()
                delay(againMs)
                while (!inFront()) delay(lookMs)
            }
            n
        }
    }.await()
}
