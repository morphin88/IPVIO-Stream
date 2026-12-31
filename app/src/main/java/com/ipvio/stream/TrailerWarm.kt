package com.ipvio.stream

import android.content.Context
import android.os.SystemClock
import android.webkit.WebSettings
import android.webkit.WebView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** T-636: starts the browser engine for trailers at a quiet moment after the start, see [TrailerWarmLogic]. Runs once per process. */
object TrailerWarm {
    /** True once a web player was created in this process: then there is nothing left to prepare. Main thread only. */
    var done = false

    suspend fun run(c: Context) {
        val app = c.applicationContext
        awaitQuiet()
        if (done || !wanted(app) || NetGate.blocked) return
        // Loads the WebView package and its native library; the only WebView call that is allowed off the main thread
        val t0 = SystemClock.uptimeMillis()
        val works = withContext(Dispatchers.IO) { runCatching { WebSettings.getDefaultUserAgent(app) } }
        val background = SystemClock.uptimeMillis() - t0
        works.onFailure { return failed(it) }
        awaitQuiet()
        if (done || !wanted(app) || NetGate.blocked) return
        val t1 = SystemClock.uptimeMillis()
        // Never shown and loads nothing: creating the first one is what starts the engine
        runCatching { WebView(app).destroy() }.onFailure { return failed(it) }
        done = true
        val line = TrailerWarmLogic.line(background, SystemClock.uptimeMillis() - t1)
        Diag.note(line); StartPerf.event(line)
    }

    /** A device without a working WebView (T-586): the still pictures stay, only a line in Diagnostics. */
    private fun failed(e: Throwable) = Diag.note("Trailer: web player not prepared (${e.javaClass.simpleName})")

    private suspend fun awaitQuiet() {
        while (!TrailerWarmLogic.mayRun(SystemClock.uptimeMillis(), StartGate.homeShownAtMs, Calm.lastKeyUptime(), Reminders.foreground, AppNav.playing)) delay(250)
    }

    // T-643: "Trailer" in the card menu can ask for a trailer at any time, so the engine is prepared whenever a key is there
    private fun wanted(c: Context) = TrailerWarmLogic.wanted(true, General.trailerPreview, MetaRepo.enabled(), Mem.tier(c) == 0 || DevicePerf.reduceVisuals)
}
