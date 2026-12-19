package com.ipvio.stream

import android.os.Process
import android.os.SystemClock
import android.util.Log

/**
 * T-339: start timing of the app (test builds only: debug and bench, see [TestBuildLogic]). In the build for users every call
 * returns at once and nothing is logged. Lines go to logcat (tag [StartPerfLogic.TAG]); the first-frame line also stays in
 * Settings > Diagnostics (T-318a). Nothing here changes what the app does.
 *
 * Marks: [step] after each init of `onCreate` (main thread, time since the step before), [event] for single moments (first
 * composition, first frame, Home rows shown, stored list read). [watchGates] polls the two start flags of [StartGate] from a
 * low-priority thread so no screen code has to call into this object.
 */
object StartPerf {
    private val on: Boolean get() = TestBuildLogic.allowed(BuildConfig.DEBUG, BuildConfig.BUILD_TYPE)

    private val steps = ArrayList<Pair<String, Long>>()
    private val done = HashSet<String>()
    private var last = 0L
    private val procStart: Long get() = Process.getStartUptimeMillis()

    private fun emit(s: String) { Log.d(StartPerfLogic.TAG, s) }

    /** Start of `onCreate` (also the base of the first step). Main thread. */
    fun begin() {
        if (!on) return
        val t = SystemClock.uptimeMillis()
        last = t
        emit(StartPerfLogic.line("onCreate-begin", procStart, t, 0L))
    }

    /** One init of `onCreate` ended. Main thread. Steps of the first call per name only. */
    fun step(name: String) {
        if (!on || last == 0L) return
        val t = SystemClock.uptimeMillis()
        steps.add(name to (t - last))
        last = t
    }

    /** A single moment, written once per name. Any thread. */
    @Synchronized fun event(name: String) {
        if (!on || !done.add(name)) return
        emit(StartPerfLogic.line(name, procStart, SystemClock.uptimeMillis(), 0L))
    }

    /** End of `onCreate`: the summary of the steps and the slow ones, one line each. */
    fun created() {
        if (!on) return
        event("onCreate-end")
        emit(StartPerfLogic.summary(steps))
        StartPerfLogic.slow(steps).forEach { emit("step ${it.first} ${it.second} ms") }
    }

    /** Logs when [StartGate.listRead] and [StartGate.homeShown] turn true (polls every 20 ms, ends after 40 s). */
    fun watchGates() {
        if (!on) return
        Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            val end = SystemClock.uptimeMillis() + 40_000L
            while (SystemClock.uptimeMillis() < end) {
                if (StartGate.listRead) event("stored-list-read")
                if (StartGate.homeShown) { event("home-rows-shown"); break }
                runCatching { Thread.sleep(20) }
            }
        }, "start-perf").start()
    }
}
