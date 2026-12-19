package com.ipvio.stream

/**
 * T-299: numbers-only Diagnostics lines that show whether a weak device ends the app while a playlist loads: the device's
 * memory, how the app's earlier processes ended (Android 11 and later) and a playlist load that did not finish. No Android
 * imports, so JVM tests cover it.
 *
 * Origin: the idea of VesperTV `lib/services/device_memory_service.dart` (`describeFree`, `lastExits`; GPL-3.0-only,
 * https://github.com/NoXqc/VesperTV), written again here in Kotlin. The Android side is [ExitInfo].
 */
object ExitInfoLogic {
    /** Earlier process ends reported at most (newest first). */
    const val MAX_LINES = 3

    /** Process ends older than this are not reported (a week). */
    const val MAX_AGE_MS = 7L * 24 * 60 * 60 * 1000

    /** `ApplicationExitInfo.REASON_*` (API 30 to 34) as English words; unknown numbers stay visible. */
    fun reasonName(reason: Int): String = when (reason) {
        0 -> "unknown"
        1 -> "ended by itself"
        2 -> "signal"
        3 -> "low memory"
        4 -> "crash"
        5 -> "native crash"
        6 -> "not responding"
        7 -> "start failed"
        8 -> "permission changed"
        9 -> "too much resource use"
        10 -> "user request"
        11 -> "user stopped it"
        12 -> "dependency ended"
        13 -> "other"
        14 -> "frozen"
        15 -> "package state changed"
        16 -> "package updated"
        else -> "reason $reason"
    }

    /** `ActivityManager.RunningAppProcessInfo.IMPORTANCE_*` of the ended process, in words (rounded to the nearest class). */
    fun importanceName(importance: Int): String = when {
        importance <= 0 -> "unknown state"
        importance <= 100 -> "in front"
        importance <= 125 -> "foreground service"
        importance <= 200 -> "visible"
        importance <= 230 -> "perceptible"
        importance <= 300 -> "service"
        importance <= 350 -> "in background"
        else -> "cached"
    }

    /** Is a process end at [timestamp] recent enough to report at [now]? A time in the future (clock change) counts as recent. */
    fun recent(timestamp: Long, now: Long): Boolean = now - timestamp <= MAX_AGE_MS

    /**
     * One line per earlier process end, for example "Previous end: low memory, in front, 212 MB in use, 35 min ago".
     * [status] is the signal number for reason 2 (signal 9 = killed, the usual low-memory kill before Android 11's reasons).
     * [pssKb] below 1 = unknown.
     */
    fun exitLine(reason: Int, status: Int, importance: Int, pssKb: Long, ageMs: Long): String {
        val what = if (reason == 2) "signal $status" + (if (status == 9) " (killed)" else "") else reasonName(reason)
        val mem = if (pssKb > 0) ", ${pssKb / 1024} MB in use" else ""
        return "Previous end: $what, ${importanceName(importance)}$mem, ${age(ageMs)} ago"
    }

    /** "35 min", "3 h", "2 days". */
    fun age(ms: Long): String {
        val min = (ms.coerceAtLeast(0L) / 60_000L)
        return when {
            min < 120 -> "$min min"
            min < 48 * 60 -> "${min / 60} h"
            else -> "${min / (24 * 60)} days"
        }
    }

    /**
     * The device's memory in one line, for example
     * "Device memory: 1,024 MB RAM, 180 MB free, low-RAM device yes, system low no, app heap 192 MB, playlist budget 118 MB".
     * Values below 0 = unknown.
     */
    fun memoryLine(totalMb: Long, availMb: Long, lowRamDevice: Boolean, lowNow: Boolean, heapMb: Long, budgetMb: Long): String =
        "Device memory: ${mb(totalMb)} RAM, ${mb(availMb)} free, low-RAM device ${yes(lowRamDevice)}, system low ${yes(lowNow)}, " +
            "app heap ${mb(heapMb)}, playlist budget ${mb(budgetMb)}"

    /** A load that was still running when the app ended last time ([LoadLogic.Pending.interrupted]; [maxAttempts] = [LoadLogic.MAX_AUTO]). */
    fun interruptedLine(attempts: Int, maxAttempts: Int): String =
        "Start: the last playlist load did not finish (attempt $attempts of $maxAttempts); the app was ended while loading"

    private fun mb(v: Long): String = if (v < 0) "unknown" else "%,d MB".format(java.util.Locale.ROOT, v)

    private fun yes(b: Boolean) = if (b) "yes" else "no"
}
