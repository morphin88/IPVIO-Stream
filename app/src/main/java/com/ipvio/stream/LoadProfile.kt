package com.ipvio.stream

import android.os.Debug
import android.os.Process
import android.os.SystemClock

/**
 * T-135: profile of a long load step, in the test builds only (debug and `bench`; the build for users never starts it).
 * Every [EVERY_MS] a helper thread takes the stack of the loading thread and of the playlist reader thread ([LinePump]);
 * at the end the step writes to Settings > Diagnostics > Log where the time went ([LoadProfileLogic]): the most frequent
 * frames, the processor time of the app and of the loading thread, the runtime's garbage collection and the heap.
 * Measuring a stack pauses the thread for a moment (the line "taking the samples took" gives the total), so the step itself gets
 * a little slower; the build for users is not affected.
 */
class LoadProfile private constructor(private val phase: String) {
    private val main = Thread.currentThread()
    private val mainTally = LoadProfileLogic.Tally()
    private val readerTally = LoadProfileLogic.Tally()
    private val begin = snap()
    @Volatile private var stop = false
    /** Time spent taking and counting the samples (the sampled threads pause for part of it). */
    @Volatile private var costNs = 0L
    /** T-312: no stack samples during the automatic test (sampling made the parse about a quarter slower); counters only. */
    private val sampling = AutoTestLogic.sampleStacks(AutoTest.running)
    private val sampler: Thread? = if (sampling) Thread({ run() }, "load-profile").apply { isDaemon = true; start() } else null

    private fun run() {
        while (!stop) {
            try {
                Thread.sleep(EVERY_MS)
            } catch (e: InterruptedException) {
                return
            }
            if (stop) return
            val t0 = System.nanoTime()
            runCatching { mainTally.add(main.stackTrace) }
            LinePump.current?.let { r -> runCatching { readerTally.add(r.stackTrace) } }
            costNs += System.nanoTime() - t0
        }
    }

    /** Ends the profile and writes its lines; [top] = number of frames per list. Call it on the thread that started it. */
    fun finish(top: Int = 12) {
        stop = true
        val s = sampler
        s?.interrupt()
        if (s != null) runCatching { s.join(2_000) }
        val end = snap()
        val lines = ArrayList<String>()
        lines += LoadProfileLogic.statsLines(phase, begin, end, Thread.currentThread() === main)
        if (sampling) lines += LoadProfileLogic.costLine(phase, costNs / 1_000_000)
        else lines += "Profile $phase: stack samples off (automatic test), counters only"
        if (readerTally.samples > 0) {
            LinePump.last?.let { p ->
                val tail = if (p.endNs > 0) (System.nanoTime() - p.endNs) / 1_000_000 else -1L
                lines += LoadProfileLogic.pumpLine(phase, p.readerCpuMs, p.readerWaitNs / 1_000_000, p.parserWaitNs / 1_000_000, tail)
            }
        }
        if (sampling) lines += LoadProfileLogic.lines(phase, "loading thread", mainTally, EVERY_MS, top, top, top)
        if (readerTally.samples > 0) lines += LoadProfileLogic.lines(phase, "reader thread", readerTally, EVERY_MS, top / 2, 0, 0)
        for (l in lines) Diag.note(l)
    }

    companion object {
        const val EVERY_MS = 50L

        /** Test builds only: the debug build and the local bench build (T-318a, see [TestBuildLogic]). */
        val on: Boolean get() = TestBuildLogic.allowed(BuildConfig.DEBUG, BuildConfig.BUILD_TYPE)

        /** A profile of the step [phase] started on the calling thread, or null in the build for users. */
        fun start(phase: String): LoadProfile? {
            if (!on) return null
            LinePump.cpuClock = { SystemClock.currentThreadTimeMillis() }
            return runCatching { LoadProfile(phase) }.getOrNull()
        }

        private fun stat(key: String): Long = runCatching { Debug.getRuntimeStat(key)?.toLong() }.getOrNull() ?: -1L

        fun snap(): LoadProfileLogic.Snap {
            val rt = Runtime.getRuntime()
            return LoadProfileLogic.Snap(
                SystemClock.elapsedRealtime(), runCatching { Process.getElapsedCpuTime() }.getOrDefault(-1L),
                SystemClock.currentThreadTimeMillis(),
                stat("art.gc.gc-count"), stat("art.gc.gc-time"), stat("art.gc.blocking-gc-count"), stat("art.gc.blocking-gc-time"),
                stat("art.gc.bytes-allocated"), rt.totalMemory() - rt.freeMemory(), rt.maxMemory()
            )
        }
    }
}
