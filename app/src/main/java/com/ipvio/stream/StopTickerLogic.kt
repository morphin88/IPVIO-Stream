package com.ipvio.stream

/**
 * T-610: lets a long pass over many titles end when nobody waits for its result. [stop] throws (a CancellationException) then;
 * it is asked at the first title and after every [EVERY] titles. Results are not changed. One pass, one thread.
 * No Android imports, covered by JVM tests.
 */
class StopTicker(private val stop: () -> Unit) {
    private var n = 0

    fun tick() {
        if (n == 0) stop()
        if (++n == EVERY) n = 0
    }

    /** [f], with a tick before each call. */
    fun <A, R> on(f: (A) -> R): (A) -> R = { tick(); f(it) }

    companion object { const val EVERY = 500 }
}
