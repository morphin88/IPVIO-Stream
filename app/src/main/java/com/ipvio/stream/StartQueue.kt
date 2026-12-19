package com.ipvio.stream

import android.os.SystemClock
import kotlinx.coroutines.delay

/**
 * T-318c: runs the start jobs one at a time in the order of [StartQueueLogic]. A job calls [run] (or [enter] and [leave]);
 * the call returns when Home showed its first rows, the job has its turn and the remote was quiet for a moment. State is in
 * memory only. A cancelled job (a list change restarts most of them) leaves the queue at once.
 */
object StartQueue {
    private val lock = Any()
    private val waiting = ArrayList<StartQueueLogic.Waiting>()
    private var nextArrival = 1L
    private var holder = 0L
    private var holderSince = 0L
    private var holderHold = 0L

    /** Waits for Home's first rows, the turn and a calm moment. Returns a ticket for [leave]. */
    suspend fun enter(rank: Int, holdMs: Long = StartQueueLogic.HOLD_MS): Long {
        var waited = 0L
        while (StartQueueLogic.homeKeepsWaiting(StartGate.homeShown, waited, StartGate.weak)) {
            delay(StartQueueLogic.HOME_POLL_MS)
            waited += StartQueueLogic.HOME_POLL_MS
        }
        val id = synchronized(lock) { val n = nextArrival++; waiting.add(StartQueueLogic.Waiting(n, rank)); n }
        try {
            while (!tryTake(id, holdMs)) delay(StartQueueLogic.POLL_MS)
            Calm.await(StartQueueLogic.QUIET_MS, StartQueueLogic.CALM_MAX_MS)
            // The hold time counts from the start of the job, not from the calm wait
            synchronized(lock) { if (holder == id) holderSince = SystemClock.uptimeMillis() }
            return id
        } catch (e: Throwable) {
            leave(id)
            throw e
        }
    }

    private fun tryTake(id: Long, holdMs: Long): Boolean = synchronized(lock) {
        val now = SystemClock.uptimeMillis()
        if (!StartQueueLogic.slotFree(holder, holderSince, holderHold, now)) return false
        if (StartQueueLogic.nextId(waiting) != id) return false
        waiting.removeAll { it.id == id }
        holder = id; holderSince = now; holderHold = holdMs
        true
    }

    /** Gives the slot back (also leaves the line). A ticket whose hold time ran out is already gone: nothing happens then. */
    fun leave(ticket: Long) = synchronized(lock) {
        waiting.removeAll { it.id == ticket }
        if (holder == ticket) holder = 0L
    }

    /** [enter], the job, [leave]. */
    suspend fun <T> run(rank: Int, holdMs: Long = StartQueueLogic.HOLD_MS, block: suspend () -> T): T {
        val t = enter(rank, holdMs)
        try { return block() } finally { leave(t) }
    }

    /**
     * For a job that starts its own long job (or a loop that never ends) and returns: it keeps the slot for
     * [StartQueueLogic.SETTLE_MS] (the burst of its start) and the slot then frees itself; the next job does not start in the same moment.
     */
    suspend fun <T> runSettled(rank: Int, block: suspend () -> T): T {
        enter(rank, StartQueueLogic.SETTLE_MS)
        return block()
    }
}
