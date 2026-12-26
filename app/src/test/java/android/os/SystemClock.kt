package android.os

/**
 * T-587: a running clock for the JVM tests. The class in the Android stubs throws on every call, which kept objects that take
 * the time (the language, the start-up log) out of the tests. Only the calls the app uses.
 */
object SystemClock {
    private fun ms() = System.nanoTime() / 1_000_000

    @JvmStatic fun elapsedRealtime(): Long = ms()
    @JvmStatic fun uptimeMillis(): Long = ms()
    @JvmStatic fun currentThreadTimeMillis(): Long = ms()
}
