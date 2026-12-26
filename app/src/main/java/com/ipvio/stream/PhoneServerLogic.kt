package com.ipvio.stream

import java.util.concurrent.Semaphore

/**
 * T-591 (S15-09): the loop that takes the connections of the phone server. Before, every connection got a thread without a limit, a
 * thread that could not be started ended the app, and one failed `accept` ended the loop for good. No Android imports.
 */
internal class PhoneServerLogic<C : Any>(
    private val accept: () -> C,
    private val close: (C) -> Unit,
    private val serve: (C) -> Unit,
    private val stopped: () -> Boolean,
    private val limit: Int = LIMIT,
    private val pause: (Long) -> Unit = { Thread.sleep(it) },
    private val spawn: (() -> Unit) -> Unit = { f -> kotlin.concurrent.thread(isDaemon = true) { f() } }
) {
    private val slots = Semaphore(limit)

    /** Runs until the server is stopped (true) or [MAX_FAILS] connections in a row could not be taken (false). */
    fun run(): Boolean {
        var fails = 0
        while (!stopped()) {
            val c = runCatching(accept).getOrNull()
            if (c == null) {
                if (stopped()) return true
                if (++fails >= MAX_FAILS) return false
                runCatching { pause(PAUSE_MS) }
                continue
            }
            fails = 0
            take(c)
        }
        return true
    }

    private fun take(c: C) {
        if (!slots.tryAcquire()) { runCatching { close(c) }; return }
        // Throwable: a thread that cannot be started is an OutOfMemoryError
        try {
            spawn {
                try { runCatching { serve(c) }; runCatching { close(c) } } finally { slots.release() }
            }
        } catch (_: Throwable) {
            slots.release()
            runCatching { close(c) }
        }
    }

    companion object {
        /** Connections at the same time. A browser keeps up to six per page, some of them idle, and two phones may be open. */
        const val LIMIT = 32
        const val MAX_FAILS = 60
        const val PAUSE_MS = 500L
    }
}
