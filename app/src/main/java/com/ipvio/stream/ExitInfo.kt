package com.ipvio.stream

import android.app.ActivityManager
import android.content.Context
import android.os.Build

/**
 * T-299: Diagnostics lines that tell whether the system ended the app while a playlist loaded (weak devices). Once per process
 * at the start, on a low-priority thread: the device's memory, the last process ends (Android 11 and later; older systems such
 * as Fire OS 7 do not report them) and a playlist load that did not finish. [memoryNow] is also written when a load stops for
 * memory. Lines only; nothing is stored and no behaviour changes. Texts and rules: [ExitInfoLogic].
 */
object ExitInfo {
    @Volatile private var done = false

    /** Writes the start lines once per process (later calls do nothing). */
    fun noteOnce(c: Context) {
        if (done) return
        done = true
        val app = c.applicationContext
        Thread({
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND)
            runCatching { noteStart(app) }
        }, "exit-info").start()
    }

    private fun noteStart(c: Context) {
        Diag.note(memoryNow(c))
        val am = c.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (am != null && Build.VERSION.SDK_INT >= 30) {
            val now = System.currentTimeMillis()
            runCatching { am.getHistoricalProcessExitReasons(c.packageName, 0, ExitInfoLogic.MAX_LINES) }.getOrNull().orEmpty()
                .filter { ExitInfoLogic.recent(it.timestamp, now) }
                .forEach { Diag.note(ExitInfoLogic.exitLine(it.reason, it.status, it.importance, it.pss, now - it.timestamp)) }
        }
        val p = runCatching { PlaylistStore.pending(c) }.getOrNull()
        if (p != null && p.interrupted) Diag.note(ExitInfoLogic.interruptedLine(p.attempts, LoadLogic.MAX_AUTO))
    }

    /** The device's memory now, as one Diagnostics line ([ExitInfoLogic.memoryLine]). */
    fun memoryNow(c: Context): String {
        val am = c.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        val ok = am != null && runCatching { am.getMemoryInfo(mi) }.isSuccess
        val heap = Runtime.getRuntime().maxMemory()
        return ExitInfoLogic.memoryLine(
            if (ok) mi.totalMem shr 20 else -1L,
            if (ok) mi.availMem shr 20 else -1L,
            am?.isLowRamDevice == true,
            ok && mi.lowMemory,
            heap shr 20,
            LoadLogic.budget(heap) shr 20
        )
    }
}
