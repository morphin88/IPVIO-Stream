package android.os

/** Desktop stand-in for the one Android clock call the shared UI code uses (monotonic milliseconds). */
object SystemClock {
    fun elapsedRealtime(): Long = System.nanoTime() / 1_000_000L
    fun uptimeMillis(): Long = System.nanoTime() / 1_000_000L
}
