package com.ipvio.stream

/**
 * T-273 (T-271 package P5): how many requests an Xtream login may run at the same time, and when a failed category is asked
 * again. Pure Kotlin, no Android imports. The worker rule follows the reference app (VesperTV `_categoryConcurrency`).
 */
object XtreamWorkersLogic {
    /** Upper limit of parallel requests, whatever the account allows. */
    const val MAX_WORKERS = 3
    /** A failed category is asked again at most this many times (three attempts in all). */
    const val MAX_RETRIES = 2

    /**
     * `max_connections` of the `user_info` object: a text ("2") or a number (2, 2.0). 0 = unknown (missing, null, empty,
     * not a number, zero or negative). Never throws.
     */
    fun parseMaxConnections(raw: Any?): Int {
        val s = raw?.toString()?.trim().orEmpty()
        if (s.isEmpty() || s == "null") return 0
        val d = s.toDoubleOrNull() ?: return 0
        if (d.isNaN() || d < 1.0) return 0
        return if (d > 10_000.0) 10_000 else d.toInt()
    }

    /**
     * R-15: runs [block] while holding one permit of [gate] (null = no limit, outside a running load). Every request of a load
     * takes a permit, the category lists included, so no more requests than the account allows run at the same time. The permit
     * is released in `finally` (also on an interrupt or a cancel); an interrupted `acquire` holds nothing. Never call it while
     * the same thread holds a permit.
     */
    inline fun <T> withPermit(gate: java.util.concurrent.Semaphore?, block: () -> T): T {
        gate?.acquire()
        try {
            return block()
        } finally {
            gate?.release()
        }
    }

    /** Parallel requests: the account limit clamped to 1..[MAX_WORKERS]; [MAX_WORKERS] when the limit is unknown (0). */
    fun workers(maxConnections: Int): Int =
        if (maxConnections <= 0) MAX_WORKERS else maxConnections.coerceIn(1, MAX_WORKERS)

    /**
     * Ask a failed category again? [failures] = failed attempts so far (1 after the first failure). Not after the entries of
     * the category started to arrive ([delivered] > 0): they would be there twice.
     */
    fun retry(failures: Int, delivered: Int): Boolean = failures in 1..MAX_RETRIES && delivered == 0

    /**
     * R-17: [retry] for a failure that carries an HTTP [status] (0 = none, a network error or an answer without a list). An answer
     * that will not change is not asked again: 401, 403 (login or subscription refused), 404, 410 (address gone), 451. Other codes
     * stay retried, also 429 and the provider's own codes (884, 885, ...) for refused parallel requests. Same set as `isPermanentHttp`.
     */
    fun retry(failures: Int, delivered: Int, status: Int): Boolean = retry(failures, delivered) && !permanentStatus(status)

    /** HTTP answers where a repeat brings nothing (the same set as `isPermanentHttp` of the player). */
    fun permanentStatus(status: Int): Boolean = status == 401 || status == 403 || status == 404 || status == 410 || status == 451

    /** Pause before the next attempt after [failures] failed attempts (1-based), in milliseconds. */
    fun backoffMs(failures: Int): Long = if (failures <= 1) 400L else 1200L

    /** Categories asked for in one round: one per worker, never more than there are categories left. */
    fun round(workers: Int, left: Int): Int = minOf(workers.coerceAtLeast(1), left.coerceAtLeast(0))

    /** Diagnostics line (numbers only, no address, no login data). [maxConnections] 0 is shown as "unknown". */
    fun note(workers: Int, maxConnections: Int, refused: Int): String =
        "Xtream: $workers parallel requests, max_connections ${if (maxConnections > 0) maxConnections.toString() else "unknown"}, $refused refused or repeated"
}
