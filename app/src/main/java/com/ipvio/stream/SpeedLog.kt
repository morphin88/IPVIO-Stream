package com.ipvio.stream

import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.view.Choreographer

/**
 * T-108b: timing lines for the speed targets of T-108 (S1–S10), written to Settings > Diagnostics > Log through
 * [Diag.note]. Numbers only (see [SpeedLogic]). Measuring costs one clock read per point; nothing else changes.
 */
object SpeedLog {
    @Volatile private var firstTitlesDone = false

    fun now(): Long = SystemClock.elapsedRealtime()

    /** One line for [point] with the time since [t0] (a value of [now]). */
    fun since(point: String, what: String, t0: Long, count: Int = -1, unit: String = "titles") {
        Diag.note(SpeedLogic.line(point, what, now() - t0, count, unit))
    }

    /**
     * S1: once per app process, the first frame after the first titles were handed to the screens, counted from the start
     * of the process. If Android started the process earlier for background work, the time includes that wait.
     */
    fun firstTitles(count: Int) {
        if (firstTitlesDone || count <= 0) return
        firstTitlesDone = true
        val start = runCatching { Process.getStartElapsedRealtime() }.getOrDefault(0L)
        if (start <= 0L) return
        runCatching {
            Handler(Looper.getMainLooper()).post {
                Choreographer.getInstance().postFrameCallback { Diag.note(SpeedLogic.line("S1", "app start to first titles", now() - start, count)) }
            }
        }
    }
}
