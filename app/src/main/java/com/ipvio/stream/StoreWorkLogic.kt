package com.ipvio.stream

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.delay

/** T-580: when work of [PlaylistStore] goes on, although the screen that asked for it is gone or another load runs. No Android imports. */
object StoreWorkLogic {
    /**
     * S9-07: a reload the viewer asked for ("Try again", "Reload" in the settings). It must not end with the screen it was started on.
     * The start, the hourly job, a switch from the stored copy and "Add playlist" keep their owner: it ends them on purpose.
     */
    fun viewerReload(save: Boolean, skipNetworkWhenCached: Boolean, startup: Boolean, scheduled: Boolean): Boolean =
        !save && !skipNetworkWhenCached && !startup && !scheduled

    /**
     * S10-13: calls [apply] until it says that it ran (false = a load holds the lock). Before, it gave up after 60 tries, about 30 s,
     * and the new choice was shown in the settings but not in the lists. Ends when there is nothing left to do it for ([wanted]).
     */
    suspend fun untilDone(pollMs: Long = POLL_MS, wanted: () -> Boolean = { true }, apply: suspend () -> Boolean) {
        while (wanted() && !apply()) delay(pollMs)
    }

    const val POLL_MS = 500L
}

/**
 * S9-07: runs [work] in this scope and waits for its result. When the caller is cancelled only the waiting ends, the work goes on.
 * When the work itself is cancelled ("Cancel" on the loading screen) the caller gets the CancellationException, as from a direct call.
 */
suspend fun <T> CoroutineScope.outlive(work: suspend () -> T): T = async { work() }.await()

/**
 * S2-15: stores a state that changes on the main thread. [write] stores the state as it is when it runs, so several changes in a row
 * need one write, and an older state never lands on a newer one. [start] runs a block in the background.
 */
class LatestWrite(private val start: (() -> Unit) -> Unit) {
    private val writing = Any()
    private var due = false

    /** The state changed: it is stored in the background, right away. */
    fun soon(write: () -> Unit) {
        val first = synchronized(this) { !due.also { due = true } }
        if (first) start { run(write) }
    }

    /** The state is stored when this returns. */
    fun now(write: () -> Unit) {
        synchronized(this) { due = true }
        run(write)
    }

    private fun run(write: () -> Unit) = synchronized(writing) {
        // Taken before the state is read: a change after this asks for a write of its own
        val go = synchronized(this) { due.also { due = false } }
        if (go) write()
    }
}
