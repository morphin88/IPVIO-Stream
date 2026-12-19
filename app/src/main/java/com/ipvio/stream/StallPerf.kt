package com.ipvio.stream

import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.util.Printer
import android.view.Choreographer

/**
 * T-340: main-thread stall log and frame statistics of the first 30 seconds (test builds only, see [TestBuildLogic]; in the
 * build for users [start] returns at once and nothing is installed). Lines go to the tag of [StartPerf].
 *
 * - `stall at=<ms after process start> dur=<ms> <handler and callback>`: one line for every main-looper message that ran 100 ms
 *   or more ([StallPerfLogic.STALL_MS]). The text is the message the looper prints (handler class and callback), not our own names.
 * - `frames first 30 s: total=... slow=... (P%) frozen=... max=... p90=... p99=...`: frame intervals from a [Choreographer] frame
 *   callback. Written once, 30 s after the process start. Nothing here changes what the app does.
 */
object StallPerf {
    private val on: Boolean get() = TestBuildLogic.allowed(BuildConfig.DEBUG, BuildConfig.BUILD_TYPE)

    private val frames = StallPerfLogic.Frames()
    private var lastFrameNs = 0L
    private var reported = false

    /** Main thread, once, early in `onCreate`. */
    fun start() {
        if (!on) return
        val procStart = Process.getStartUptimeMillis()
        val base = if (procStart > 0L) procStart else SystemClock.uptimeMillis()   // the window ends even without a process start time
        var begin = 0L
        var what = "?"
        Looper.getMainLooper().setMessageLogging(Printer { s ->
            if (StallPerfLogic.isStart(s)) {
                begin = SystemClock.uptimeMillis(); what = StallPerfLogic.what(s)
            } else if (StallPerfLogic.isEnd(s) && begin != 0L) {
                val end = SystemClock.uptimeMillis()
                val d = end - begin
                begin = 0L
                if (StallPerfLogic.isStall(d)) Log.d(StartPerfLogic.TAG, StallPerfLogic.stallLine(procStart, end, d, what))
            }
        })
        Choreographer.getInstance().postFrameCallback(object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                val now = SystemClock.uptimeMillis()
                if (lastFrameNs != 0L) frames.add((frameTimeNanos - lastFrameNs) / 1_000_000L)
                lastFrameNs = frameTimeNanos
                if (now - base >= StallPerfLogic.WINDOW_MS) {
                    if (!reported) { reported = true; Log.d(StartPerfLogic.TAG, frames.summary(StallPerfLogic.WINDOW_MS / 1000)) }
                } else {
                    Choreographer.getInstance().postFrameCallback(this)
                }
            }
        })
    }
}
