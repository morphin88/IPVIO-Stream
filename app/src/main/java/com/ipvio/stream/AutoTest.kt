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
    /** T-312: true from the start of a phase until its report is written; the profiler and the read tests keep out of the way. */
    @Volatile var running = false
        private set
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** Called by MainActivity.onCreate; does nothing in the release build or without the extra. */
    fun maybeStart(c: Context, intent: Intent?) {
        if (!TestBuildLogic.allowed(BuildConfig.DEBUG, BuildConfig.BUILD_TYPE)) return   // T-318a: debug and bench builds
        val phase = intent?.getStringExtra(EXTRA) ?: return
        if (started) return
        started = true
        running = true
        val app = c.applicationContext
        for (d in outDirs(app)) File(d, "autotest-$phase.done").delete()
        emitLogcat("autotest-$phase.done", "", append = false)   // T-319: the same "marker deleted" step for the logcat copy
        liveDump(app, phase)
        answerQuestions(app)
        scope.launch {
            try {
                when (phase) {
                    "1" -> one(app)
                    "2" -> two(app)
                    "a" -> one(app, quick = true)
                    "b" -> two(app, quick = true)
                    else -> finish(app, phase, listOf(AutoTestLogic.Check("known phase", false, phase.take(10))), 0L)
                }
            } catch (e: Throwable) {
                // class and top frames only: an exception message could hold an address
                val where = e.stackTrace.take(4).joinToString(" < ") { "${it.fileName}:${it.lineNumber}" }
                finish(app, phase, listOf(AutoTestLogic.Check("test ran to the end", false, e.javaClass.simpleName + " at " + where)), 0L)
            }
        }
    }

    /**
     * While a phase runs, every [LIVE_DUMP_MS] the state of the load and the Diagnostics log since the phase started go to
     * `files/autotest-live.txt` (replaced each time; numbers and log lines only, no address). A phase that hangs until the PC
     * script gives up and ends the app otherwise leaves nothing: the log is only in memory. Test build only (as the whole test).
     */
    private fun liveDump(c: Context, phase: String) {
        val from = System.currentTimeMillis()
        val fmt = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US)
        scope.launch {
            while (running) {
                delay(LIVE_DUMP_MS)
                val rt = Runtime.getRuntime()
                val head = "Phase $phase live state at ${fmt.format(java.util.Date())}: loading=${PlaylistStore.loading} " +
                    "step=\"${PlaylistStore.phase}\" read=${PlaylistStore.bytesRead / 1_000_000} MB of ${PlaylistStore.totalBytes / 1_000_000} MB, " +
                    "titles shown=${PlaylistStore.channels.size}, guide=${Xmltv.channelCount} (busy=${Xmltv.busy}, \"${Xmltv.status}\"), " +
                    "heap ${(rt.totalMemory() - rt.freeMemory()) / 1_000_000} of ${rt.maxMemory() / 1_000_000} MB"
                val body = Diag.history.filter { it.first >= from }.joinToString("\n") { fmt.format(java.util.Date(it.first)) + "  " + it.second }
                withContext(Dispatchers.IO) { runCatching { out(c, "autotest-live.txt", head + "\n\n" + body + "\n", append = false) } }
            }
        }
    }

    private const val LIVE_DUMP_MS = 60_000L

    /**
     * T-318a: where the result, live and progress files go. The debug build keeps writing to `files/` (the PC script reads it with
     * `run-as`) and also to the app's folder on shared storage; the bench build is not debuggable (`run-as` does not work), so
     * it writes only to `/sdcard/Android/data/<package>/files/`, which `adb shell cat` can read. Numbers and log lines only, no address.
     */
    private fun outDirs(c: Context): List<File> = buildList {
        if (BuildConfig.DEBUG) add(c.filesDir)
        runCatching { c.getExternalFilesDir(null) }.getOrNull()?.let { add(it) }
        if (isEmpty()) add(c.filesDir)
    }

    private fun out(c: Context, name: String, text: String, append: Boolean) {
        for (d in outDirs(c)) runCatching { val f = File(d, name); if (append) f.appendText(text) else f.writeText(text) }
        emitLogcat(name, text, append)
    }

    private var logSeq = 0

    /**
     * T-319: every file also goes to logcat (tag IPVIO-AUTO) in chunks of at most 3,000 characters ([AutoLogLogic]; web addresses are
     * replaced there), because on the Fire TV stick the PC script could not read the files on shared storage (16 Dec 2026). The script
     * rebuilds the files from its own logcat capture when the file path gives nothing. Numbers and log lines only.
     */
    @Synchronized private fun emitLogcat(name: String, text: String, append: Boolean) {
        runCatching {
            val id = AutoLogLogic.newId(System.currentTimeMillis(), ++logSeq)
            for (m in AutoLogLogic.messages(if (append) 'A' else 'W', id, name, text)) Log.i(TAG, m)
        }
    }

    /**
     * T-319: test-build intent extras of the key test (script `weak1-autotest.ps1`), read in onCreate and onNewIntent. `autotest_home`:
     * back to Home tab 0 with the focus on the content, by the existing path ([AppNav.homeSignal], [AppNav.focusTab]). `autotest_tab`
     * (value = name of the key test): write the shown tab to the log; the summary marks a key test "not on Home" when it is not 0.
     */
    fun keyTestExtras(intent: Intent?) {
        if (!TestBuildLogic.allowed(BuildConfig.DEBUG, BuildConfig.BUILD_TYPE) || intent == null) return
        if (intent.getBooleanExtra(KeyTestLogic.EXTRA_HOME, false)) { AppNav.testHome = true; AppNav.homeSignal++ }
        if (intent.getBooleanExtra(KeyTestLogic.EXTRA_SPORT, false)) AppNav.testSportSignal++   // T-322: open the Sports Hub
        intent.getIntExtra(KeyTestLogic.EXTRA_OPEN, 0).takeIf { it > 0 }?.let { AppNav.testOpenIndex = it; AppNav.testOpenSignal++ }   // T-342b: open the n-th live channel
        intent.getStringExtra(KeyTestLogic.EXTRA_TAB)?.let {
            val line = KeyTestLogic.endLine(KeyTestLogic.safeName(it), NavState.tab)
            Log.i(TAG, line)
            Diag.note(line)
        }
    }

    /**
     * A playlist added with "Choose content" on asks which categories (and maybe languages) to load and waits for a person.
     * The 16 Dec weak1 run hung 90 min at "adding the playlist", most likely on this question. The test answers it like
     * "Load all" after [ANSWER_AFTER_MS], and notes it in the progress file.
     */
    private fun answerQuestions(c: Context) {
        scope.launch {
            while (running) {
                delay(ANSWER_AFTER_MS)
                PlaylistStore.contentAsk?.let { it.choose(emptySet()); progress(c, "content question answered: load all") }
                PlaylistStore.langAsk?.let { it.chooseAll(); progress(c, "language question answered: load all") }
            }
        }
    }

    private const val ANSWER_AFTER_MS = 2_000L

    private fun progress(c: Context, msg: String) {
        Log.i(TAG, msg)
        runCatching { out(c, "autotest-progress.txt", java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date()) + "  " + msg + "\n", append = true) }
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

    /**
     * [quick] (phase "a", script switch -Quick): only add the playlist and wait for the TV guide, then the report. No database
     * steps, no reloads, so a weak device shows the cost of reading the list alone.
     */
    private suspend fun one(c: Context, quick: Boolean = false) {
        val ph = if (quick) "a" else "1"
        val f = File(c.filesDir, "autotest.url")
        val url = withContext(Dispatchers.IO) { if (f.isFile) f.readText().trim() else null }
        f.delete()
        val start = System.currentTimeMillis()
        val out = ArrayList<AutoTestLogic.Check>()
        if (url.isNullOrEmpty()) { finish(c, ph, listOf(AutoTestLogic.Check("address file", false, "files/autotest.url missing")), start); return }
        delay(3_000)

        progress(c, if (quick) "1/2 adding the playlist" else "1/6 adding the playlist")
        var t = SystemClock.elapsedRealtime()
        val added = PlaylistStore.load(c, url, true)
        out += AutoTestLogic.Check("add: load finished", added && PlaylistStore.error == null, "${secs(t)} s, ${PlaylistStore.channels.size} titles shown")
        out += AutoTestLogic.firstLoadChecks(lines(start))
        if (!added) { finish(c, ph, out, start); return }

        progress(c, if (quick) "2/2 waiting for the TV guide" else "2/6 waiting for the TV guide")
        t = SystemClock.elapsedRealtime()
        delay(10_000)
        val guide = waitFor(15 * MIN) { guideOk() }
        out += AutoTestLogic.Check("guide loaded", guide, "${Xmltv.channelCount} channels after ${secs(t)} s")
        out += AutoTestLogic.Check("guide not cut for memory", guide && !Xmltv.cut, "${Xmltv.channelCount} channels")
        if (quick) { finish(c, ph, out, start); return }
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

    /** [quick] (phase "b", after phase "a"): the restart checks without the favorite, which only the full phase 1 sets. */
    private suspend fun two(c: Context, quick: Boolean = false) {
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
        if (quick) { /* phase "a" sets no favorite */ }
        else if (id.isNullOrEmpty()) out += AutoTestLogic.Check("restart: favorite from phase 1", false, "no state file")
        else {
            Library.init(c)
            out += AutoTestLogic.Check("restart: favorite kept", Library.isFav(id))
            out += AutoTestLogic.Check("restart: favorite in memory", waitFor(60_000) { inMemory(id) })
        }
        // T-132: the whole stored guide, not only some channels (before: more than 0 was enough, a guide cut for memory passed)
        out += AutoTestLogic.Check("restart: guide there, not cut", waitFor(5 * MIN) { Xmltv.channelCount > 0 && !Xmltv.cut }, "${Xmltv.channelCount} channels, cut=${Xmltv.cut}")
        finish(c, if (quick) "b" else "2", out, start)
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
            out(c, "autotest-$phase.txt", text, append = false)
            out(c, "autotest-$phase.done", if (checks.all { it.ok }) "PASS" else "FAIL", append = false)
        }
        progress(c, "phase $phase done: " + if (checks.all { it.ok }) "PASS" else "FAIL")
        running = false   // T-312: the read tests may run now
    }
}
