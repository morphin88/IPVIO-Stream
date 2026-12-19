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
     * T-285d: one line for [point] with the time since the app process started (steps of the start-up, e.g. when the stored
     * covers or the first big picture were there). No line when the start time is unknown.
     */
    fun sinceStart(point: String, what: String, count: Int = -1, unit: String = "titles") {
        val start = runCatching { Process.getStartElapsedRealtime() }.getOrDefault(0L)
        if (start > 0L) Diag.note(SpeedLogic.line(point, "$what (since app start)", now() - start, count, unit))
    }

    private val milestonesDone: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    /**
     * T-286: milestone [point] (U1 to U4, [SpeedLogic.MILESTONES]) once per app process, written after the next drawn frame.
     * [t0] = the time the screen was opened ([now]); null counts from the start of the process. Numbers only.
     */
    fun milestone(point: String, count: Int = -1, unit: String = "titles", t0: Long? = null) {
        if (!milestonesDone.add(point)) return
        val from = t0 ?: runCatching { Process.getStartElapsedRealtime() }.getOrDefault(0L)
        if (from <= 0L) return
        runCatching {
            Handler(Looper.getMainLooper()).post {
                Choreographer.getInstance().postFrameCallback {
                    SpeedLogic.milestoneLine(point, now() - from, count, unit, sinceStart = t0 == null)?.let { Diag.note(it) }
                }
            }
        }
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
