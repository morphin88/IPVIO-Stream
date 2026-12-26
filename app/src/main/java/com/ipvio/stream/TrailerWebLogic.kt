package com.ipvio.stream

/**
 * T-586: a device can be without a working WebView package (missing, switched off, being updated). Creating the trailer's
 * WebView throws then, which must end the trailer and not the app. Pure logic, no Android, testable.
 */
object TrailerWebLogic {
    /**
     * Android waits up to 1 s on the main thread for a missing WebView package, at every try. So after a failure no trailer
     * starts by itself for this long; without the pause every title on Home would freeze the screen for that second.
     */
    const val PAUSE_MS = 10 * 60_000L

    /** Whether a player may be created at [now]. [failedAt] = last failure (null = none); one [asked] for by a button always tries. */
    fun mayTry(asked: Boolean, now: Long, failedAt: Long?): Boolean = asked || failedAt == null || now - failedAt >= PAUSE_MS

    /**
     * The view from [make], set up by [prepare], or null when either throws. Everything is caught, also an Error: a broken
     * package can fail while its native library loads. A view that was made but not set up goes to [discard].
     */
    fun <T : Any> create(make: () -> T, prepare: (T) -> Unit, discard: (T) -> Unit, failed: (Throwable) -> Unit): T? {
        var made: T? = null
        return try {
            make().also { made = it; prepare(it) }
        } catch (e: Throwable) {
            made?.let { runCatching { discard(it) } }
            failed(e)
            null
        }
    }
}
