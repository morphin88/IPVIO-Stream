package com.ipvio.stream

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * T-566: work of which only the latest start counts (TV guide). [launch] ends the run before it, also its blocked request, and
 * the new run begins only when the old one has really ended, so two never hold their data at the same time. What a run shows
 * or stores goes through [commit]: a run that was ended meanwhile changes nothing any more. No Android imports.
 */
class OneRun(private val scope: CoroutineScope) {
    private val lock = Any()
    private val turn = Mutex()
    private var job: Job? = null
    private var abort: (() -> Unit)? = null

    val busy: Boolean get() = synchronized(lock) { job?.isActive == true }

    fun launch(block: suspend CoroutineScope.() -> Unit) {
        synchronized(lock) {
            end()
            job = scope.launch { turn.withLock { block() } }
        }
    }

    /** Ends the run; [then] runs before any other run can [commit]. */
    fun <T> stop(then: () -> T): T = synchronized(lock) { end(); then() }

    /** Runs [body] when [run] was not ended. false = ended, nothing done. [body] must be short: [launch] and [stop] wait for it. */
    fun commit(run: Job?, body: () -> Unit): Boolean = synchronized(lock) {
        if (run?.isActive != true) false else { body(); true }
    }

    /** Blocking [work] of [run], for example a download: when the run is ended, [cancel] is called so that it returns. */
    fun blocking(run: Job?, cancel: () -> Unit, work: () -> Unit) {
        synchronized(lock) { if (run?.isActive != true) return; abort = cancel }
        try { work() } finally { synchronized(lock) { abort = null } }
    }

    private fun end() { job?.cancel(); abort?.let { runCatching(it) } }
}
