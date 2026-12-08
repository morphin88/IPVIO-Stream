package com.ipvio.stream

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * T-110: automatic device test of T-108 (test build only, `BuildConfig.DEBUG`). Started by the PC script
 * `tools/device-test/t108-autotest.sh` with `am start … --es autotest 1` (then `2` after a restart); never by a user.
 *
 * Phase 1: add the playlist (address from `files/autotest.url`, written by the script with `run-as` and deleted here at once),
 * wait for the TV guide, add an old movie from the database to the favorites, check an old series' episodes, reload the
 * playlist as the Home screen does, check that the guide comes back, start a second reload and cancel it, check that list and
 * guide come back. Phase 2 (after the script restarted the app): the start must not download the playlist again, and the
 * favorite must still be in memory.
 *
 * Each phase writes `files/autotest-N.txt` (checks and the Diagnostics log: numbers only, no address) and then
 * `files/autotest-N.done`; progress goes to logcat (tag IPVIO-AUTO) and `files/autotest-progress.txt`.
 */
object AutoTest {
    const val EXTRA = "autotest"
    private const val TAG = "IPVIO-AUTO"
    private const val MIN = 60_000L
    @Volatile private var started = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** Called by MainActivity.onCreate; does nothing in the release build or without the extra. */
    fun maybeStart(c: Context, intent: Intent?) {
        if (!BuildConfig.DEBUG) return
        val phase = intent?.getStringExtra(EXTRA) ?: return
        if (started) return
        started = true
        val app = c.applicationContext
        File(app.filesDir, "autotest-$phase.done").delete()
        scope.launch {
            try {
                when (phase) {
                    "1" -> one(app)
                    "2" -> two(app)
                    else -> finish(app, phase, listOf(AutoTestLogic.Check("known phase", false, phase.take(10))), 0L)
                }
            } catch (e: Throwable) {
                // class and top frames only: an exception message could hold an address
                val where = e.stackTrace.take(4).joinToString(" < ") { "${it.fileName}:${it.lineNumber}" }
                finish(app, phase, listOf(AutoTestLogic.Check("test ran to the end", false, e.javaClass.simpleName + " at " + where)), 0L)
            }
        }
    }

    private fun progress(c: Context, msg: String) {
        Log.i(TAG, msg)
        runCatching { File(c.filesDir, "autotest-progress.txt").appendText(java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date()) + "  " + msg + "\n") }
    }

    private suspend fun waitFor(ms: Long, cond: () -> Boolean): Boolean {
        val end = SystemClock.elapsedRealtime() + ms
        while (SystemClock.elapsedRealtime() < end) { if (cond()) return true; delay(1_000) }
        return cond()
    }

    private fun secs(t0: Long) = (SystemClock.elapsedRealtime() - t0) / 1000

    /** Log lines since [from], after the queued writes reached the main thread. */
    private suspend fun lines(from: Long): List<String> { delay(1_500); return AutoTestLogic.since(Diag.history, from) }

    private fun inMemory(id: String) = PlaylistStore.unfilteredChannels().any { it.id == id }

    private fun guideOk() = Xmltv.channelCount > 0 && !Xmltv.busy

    /** The guide is back with (nearly) all channels it had before: a guide read only in part does not count (F42). */
    private fun guideBack(before: Int) = guideOk() && Xmltv.channelCount >= before * 9 / 10

    private suspend fun one(c: Context) {
        val f = File(c.filesDir, "autotest.url")
        val url = withContext(Dispatchers.IO) { if (f.isFile) f.readText().trim() else null }
        f.delete()
        val start = System.currentTimeMillis()
        val out = ArrayList<AutoTestLogic.Check>()
        if (url.isNullOrEmpty()) { finish(c, "1", listOf(AutoTestLogic.Check("address file", false, "files/autotest.url missing")), start); return }
        delay(3_000)

        progress(c, "1/6 adding the playlist")
        var t = SystemClock.elapsedRealtime()
        val added = PlaylistStore.load(c, url, true)
        out += AutoTestLogic.Check("add: load finished", added && PlaylistStore.error == null, "${secs(t)} s, ${PlaylistStore.channels.size} titles shown")
        out += AutoTestLogic.firstLoadChecks(lines(start))
        if (!added) { finish(c, "1", out, start); return }

        progress(c, "2/6 waiting for the TV guide")
        t = SystemClock.elapsedRealtime()
        delay(10_000)
        val guide = waitFor(15 * MIN) { guideOk() }
        out += AutoTestLogic.Check("guide loaded", guide, "${Xmltv.channelCount} channels after ${secs(t)} s")
        out += AutoTestLogic.Check("guide not cut for memory", guide && !Xmltv.cut, "${Xmltv.channelCount} channels")
        val guideChannels = Xmltv.channelCount

        progress(c, "3/6 old movie to favorites, old series episodes")
        val cat = withContext(Dispatchers.IO) { PlaylistStore.catalogNow() }
        out += AutoTestLogic.Check("database open", cat != null)
        var favId: String? = null
        if (cat != null) {
            val movie = withContext(Dispatchers.IO) {
                runCatching { cat.pageAt(Kind.MOVIE, null, CatalogLogic.Sort.TITLE, false, cat.count(Kind.MOVIE) * 3 / 4)?.rows?.firstOrNull { !inMemory(it.id) } }.getOrNull()
            }
            out += AutoTestLogic.Check("old movie found outside memory", movie != null)
            if (movie != null) {
                Library.init(c)
                if (!Library.isFav(movie.id)) Library.toggleFav(c, movie.id)
                favId = movie.id
                withContext(Dispatchers.IO) { File(c.filesDir, "autotest.state").writeText(movie.id) }
                out += AutoTestLogic.Check("favorite joins the list in memory", waitFor(30_000) { inMemory(movie.id) })
            }
            val eps = withContext(Dispatchers.IO) {
                runCatching {
                    val s = cat.pageAt(Kind.SERIES, null, CatalogLogic.Sort.TITLE, false, cat.count(Kind.SERIES) * 3 / 4)?.rows?.firstOrNull()
                    if (s == null) -1 else cat.episodes(s.id).size
                }.getOrDefault(-1)
            }
            out += AutoTestLogic.Check("old series has episodes", eps > 0, "$eps episodes")
        }

        progress(c, "4/6 reload")
        val u = PlaylistStore.savedUrl(c)
        if (u == null) { out += AutoTestLogic.Check("saved playlist", false); finish(c, "1", out, start); return }
        val r1 = System.currentTimeMillis()
        t = SystemClock.elapsedRealtime()
        val reloaded = PlaylistStore.load(c, u, false)
        out += AutoTestLogic.Check("reload: load finished", reloaded && PlaylistStore.error == null && PlaylistStore.refreshError == null, "${secs(t)} s, ${PlaylistStore.channels.size} titles shown")
        val rl = lines(r1)
        out += AutoTestLogic.reloadChecks(rl)
        t = SystemClock.elapsedRealtime()
        val back = waitFor(5 * MIN) { guideBack(guideChannels) }
        out += AutoTestLogic.Check("reload: guide there afterwards", back,
            "${Xmltv.channelCount} of $guideChannels channels after ${secs(t)} s" + if (AutoTestLogic.guideFreed(rl)) " (it was freed while reading)" else " (not freed)")
        if (favId != null) out += AutoTestLogic.Check("reload: favorite still in memory", waitFor(30_000) { inMemory(favId) })

        progress(c, "5/6 reload, cancelled while reading")
        val shown = PlaylistStore.channels.size
        val r2 = System.currentTimeMillis()
        val job = scope.launch { PlaylistStore.load(c, u, false) }
        val reading = waitFor(10 * MIN) { AutoTestLogic.since(Diag.history, r2).any { it.startsWith("Database mode: memory keeps") } }
        if (reading) delay(30_000)
        PlaylistStore.cancel()
        job.join()
        out += AutoTestLogic.Check("cancel: reached the reading step", reading)
        val listBack = waitFor(2 * MIN) { !PlaylistStore.loading && PlaylistStore.channels.size >= shown * 9 / 10 }
        out += AutoTestLogic.Check("cancel: list back", listBack, "${PlaylistStore.channels.size} titles (before: $shown)")
        t = SystemClock.elapsedRealtime()
        out += AutoTestLogic.Check("cancel: guide back", waitFor(5 * MIN) { guideBack(guideChannels) }, "${Xmltv.channelCount} of $guideChannels channels after ${secs(t)} s")

        progress(c, "6/6 report")
        finish(c, "1", out, start)
    }

    private suspend fun two(c: Context) {
        val start = System.currentTimeMillis()
        val t = SystemClock.elapsedRealtime()
        val out = ArrayList<AutoTestLogic.Check>()
        progress(c, "restart: waiting for the list")
        val shown = waitFor(5 * MIN) { PlaylistStore.channels.isNotEmpty() && !PlaylistStore.loading }
        out += AutoTestLogic.Check("restart: list shown", shown, "${PlaylistStore.channels.size} titles after ${secs(t)} s")
        progress(c, "restart: watching for a download (90 s)")
        delay(90_000)
        out += AutoTestLogic.restartChecks(AutoTestLogic.since(Diag.history, 0L))
        val id = withContext(Dispatchers.IO) { File(c.filesDir, "autotest.state").takeIf { it.isFile }?.readText()?.trim() }
        if (id.isNullOrEmpty()) out += AutoTestLogic.Check("restart: favorite from phase 1", false, "no state file")
        else {
            Library.init(c)
            out += AutoTestLogic.Check("restart: favorite kept", Library.isFav(id))
            out += AutoTestLogic.Check("restart: favorite in memory", waitFor(60_000) { inMemory(id) })
        }
        // T-132: the whole stored guide, not only some channels (before: more than 0 was enough, a guide cut for memory passed)
        out += AutoTestLogic.Check("restart: guide there, not cut", waitFor(5 * MIN) { Xmltv.channelCount > 0 && !Xmltv.cut }, "${Xmltv.channelCount} channels, cut=${Xmltv.cut}")
        finish(c, "2", out, start)
    }

    private suspend fun finish(c: Context, phase: String, checks: List<AutoTestLogic.Check>, from: Long) {
        val extra = ArrayList<String>()
        extra += "Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
        extra += "Titles shown: ${PlaylistStore.channels.size}; guide: ${Xmltv.channelCount} channels, cut=${Xmltv.cut}"
        extra += "Heap: ${Runtime.getRuntime().maxMemory() / 1_000_000} MB max"
        extra += ""
        extra += "Log since the phase started:"
        delay(1_500)
        val fmt = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US)
        for ((at, msg) in Diag.history) if (at >= from) extra += fmt.format(java.util.Date(at)) + "  " + msg
        val text = AutoTestLogic.report("IPVIO Stream automatic device test, phase $phase", checks, extra)
        withContext(Dispatchers.IO) {
            File(c.filesDir, "autotest-$phase.txt").writeText(text)
            File(c.filesDir, "autotest-$phase.done").writeText(if (checks.all { it.ok }) "PASS" else "FAIL")
        }
        progress(c, "phase $phase done: " + if (checks.all { it.ok }) "PASS" else "FAIL")
    }
}
