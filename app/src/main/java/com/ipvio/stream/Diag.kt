package com.ipvio.stream

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Small error log for the diagnostics area. Deliberately stores ONLY short messages:
 * no addresses, no user names, no passwords.
 */
object Diag {
    var lastError by mutableStateOf<String?>(null)
    var lastErrorAt by mutableLongStateOf(0L)
    var errorCount by mutableLongStateOf(0L)

    /** The last [DiagLogic.MAX] messages with their time, oldest first (before, each message replaced the last one). */
    var history by mutableStateOf<List<Pair<Long, String>>>(emptyList())
        private set

    /**
     * T-095: every change of the log runs on the main thread, outside composition. The log is written from background
     * threads (playlist load, downloads, guide) and from code that can run while a screen is composed (the download engine
     * started by the sidebar). A write from both sides at the same moment ended the app in 1.5.3 with "Unsupported concurrent
     * change during composition". The time stamp is taken at the call, so the order of the lines stays right.
     */
    private val main by lazy { Handler(Looper.getMainLooper()) }

    private fun onMain(block: () -> Unit) {
        if (runCatching { main.post(block) }.getOrDefault(false)) return
        block()   // no main thread (should not happen in the app): write at once
    }

    /** A neutral line for the log in Settings > Diagnostics (timings and the like): not counted as an error. */
    fun note(msg: String) {
        val now = System.currentTimeMillis()
        onMain { history = DiagLogic.append(history, now, msg) }
    }

    /** T-379g: the errors since the start as kind and channel tag (no address, no name), for the grouped summary in the report. */
    private val errors = ArrayList<DiagLogic.Err>()

    /** The grouped summary of the errors since the start, e.g. "HTTP 403 ×97 on 23 channels, decoder ×5". */
    fun errorSummary(): String = DiagLogic.summarize(errors.toList(), errorCount)

    /** [channel] = [DiagLogic.channelTag] of the channel the error belongs to, when there is one. */
    fun report(msg: String, channel: String? = null) {
        val now = System.currentTimeMillis()
        onMain {
            lastError = msg.take(160)
            lastErrorAt = now
            errorCount++
            errors.add(DiagLogic.Err(DiagLogic.errorKind(msg), channel))
            if (errors.size > DiagLogic.MAX_ERRORS) errors.removeAt(0)
            history = DiagLogic.append(history, now, msg)
        }
    }
}
