@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.ipvio.stream

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.media3.datasource.DataSpec
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Requirements
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * T-052a: the download engine (Media3 offline). One manager per profile (own folder), the files live in the app's own folder
 * on external storage. The service [VodDownloadService] runs the downloads in the foreground.
 * T-626: the engine's index is shared by all profiles. Every id in this object's maps and lists is the plain one; only the
 * engine knows the marked one, see [DownloadOwnerLogic].
 * [progress]: per download id, percent 0..100, or [FAILED] / [DONE]. Compose reads it, so the buttons update.
 */
object DownloadStore {
    const val DONE = 100
    const val FAILED = -2

    private const val PREFS = "ipvio_vod"
    /** Last use is written at most once per hour per download (keeps the preferences quiet during playback). */
    private const val USE_STEP_MS = 60L * 60 * 1000

    /** Progress per download id (observable). */
    val progress = mutableStateMapOf<String, Int>()

    /** T-476: failed downloads. The engine's [DownloadManager.getCurrentDownloads] leaves them out, so they are kept here. */
    private val failedOnes: MutableMap<String, Download> = ConcurrentHashMap()

    /** T-476: why a download failed since the app started (translated when shown). */
    private val failedWhy = mutableStateMapOf<String, String>()

    /** T-592: the HTTP code of a failure, if there was one. */
    private val failedCode: MutableMap<String, Int> = ConcurrentHashMap()

    /** T-592: downloads that changed while [loaded] reads the index: what the engine or the user said last wins. */
    private val touched: MutableSet<String> = Collections.synchronizedSet(HashSet())

    /** T-592: true from the press on "Move and restart" until the move has failed or the app restarts (for the page). */
    var moving by mutableStateOf(false)
        private set
    /** T-592: true while the files are moved: the engine stays open but starts nothing. */
    @Volatile private var held = false

    /** T-684: a download is loading from the provider now (main thread; does not start the engine). */
    fun downloading(): Boolean = manager?.currentDownloads?.any { it.state == Download.STATE_DOWNLOADING } == true

    /** The reason as shown text, or null when none is known. */
    fun whyFailed(id: String): String? = failedWhy[id]

    /** What a waiting download waits for (German key), or null when it waits for its turn. */
    fun waitsFor(c: Context): String? = DownloadFailureLogic.waitsFor(manager(c).notMetRequirements == 0, wifiOnly(c))

    /** T-085: raised on every change of a download (pause, resume, finish, removal); screens read it to redraw. */
    var version by mutableIntStateOf(0)
        private set

    @Volatile private var manager: DownloadManager? = null   // T-095: read without the lock by hasAny
    private var store: SimpleCache? = null
    /** database and download threads of the engine, closed by [release] (before, each release left them open). */
    private var dbProvider: StandaloneDatabaseProvider? = null
    private var pool: java.util.concurrent.ExecutorService? = null
    /** Addresses of finished downloads (address → download id): the player reads these from the cache (cache key = address). */
    private val doneIds: MutableMap<String, String> = ConcurrentHashMap()
    private val bg = CoroutineScope(SupervisorJob() + Dispatchers.IO + BgWork.guard)   // T-093: errors logged, no app crash
    private val ui = CoroutineScope(SupervisorJob() + Dispatchers.Main + BgWork.guard)

    /** T-478: one automatic deletion at a time. */
    private val cleanupLock = Mutex()
    /** T-478: removals of the automatic deletion the engine has not finished yet, and how they ended. Main thread only. */
    private val autoRemoving = HashSet<String>()
    private var autoRemoved = 0
    private var autoFailed = 0
    private const val PLAYING_POLL_MS = 10_000L
    /** T-592: how long a move waits for the end of a paused download, and how often it looks whether the playback has ended. */
    private const val IDLE_WAIT_MS = 30_000L
    private const val PLAYING_WAIT_MS = 1_000L
    /** T-613: how often it looks whether the download service may be started for the waiting downloads. */
    private const val RESUME_WAIT_MS = 2_000L

    /**
     * T-084: the places the downloads can be stored: the app folder on the internal storage and on each SD card or USB stick
     * (no permission needed). The first one is the place used before the choice existed.
     */
    fun baseDirs(c: Context): List<File> {
        val ext = runCatching { c.getExternalFilesDirs(null).filterNotNull() }.getOrDefault(emptyList())
        return ext.ifEmpty { listOf(c.filesDir) }
    }

    /** Preference key of the chosen place (per profile, like the downloads themselves). */
    private fun baseKey(): String = Profiles.scopedName("dl_base", Profiles.active)

    /** The chosen place of the active profile; the first place when none is chosen or the chosen one is no longer there. */
    fun baseDir(c: Context): File {
        val saved = runCatching { prefs(c).getString(baseKey(), null) }.getOrNull()
        val list = baseDirs(c)
        return list.firstOrNull { it.absolutePath == saved } ?: list.first()
    }

    /** Folder of the downloads of the active profile, on the chosen place (app-specific, no permission needed). */
    fun folder(c: Context): File = File(baseDir(c), DownloadLogic.folderName(Profiles.scopedName("downloads", Profiles.active)))

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Setting "download only on Wi-Fi" (default off: the user decides). */
    fun wifiOnly(c: Context): Boolean = runCatching { prefs(c).getBoolean("wifi_only", false) }.getOrDefault(false)

    /** Changes the setting; running downloads pause or continue at once. */
    fun setWifiOnly(c: Context, on: Boolean) {
        runCatching { prefs(c).edit().putBoolean("wifi_only", on).apply() }
        manager(c).setRequirements(requirementsFor(on))
    }

    /** Automatic deletion: days without use after which a finished download is removed (0 = off, the default). */
    fun autoDeleteDays(c: Context): Int = runCatching { prefs(c).getInt("auto_days", 0) }.getOrDefault(0)

    /** Changes the setting and checks the downloads at once. */
    fun setAutoDeleteDays(c: Context, days: Int) {
        runCatching { prefs(c).edit().putInt("auto_days", days).apply() }
        bg.launch { cleanup(c) }
    }

    /** Only unmetered networks (Wi-Fi, Ethernet) when [wifi] is set, otherwise any network. */
    private fun requirementsFor(wifi: Boolean): Requirements =
        Requirements(if (wifi) Requirements.NETWORK_UNMETERED else Requirements.NETWORK)

    /**
     * T-592: the move and the restart after it belong to the app, not to the page that started them (like a restore, T-560). Returns why
     * the move failed; after a good one the process ends.
     */
    suspend fun moveAndRestart(c: Context, base: File): String? {
        if (moving) return null
        moving = true
        val app = c.applicationContext
        var err: String? = null
        restoreRun.run({
            err = runCatching { runBlocking { moveTo(app, base) } }.getOrDefault(DownloadMoveLogic.MSG_FAILED)
            if (err == null) 0 else { moving = false; -1 }
        }) { Profiles.restart(app) }
        return err
    }

    /**
     * T-084: moves the downloads of the active profile to [base]. Refused while something plays or downloads. Copies every
     * file, checks the sizes, remembers the new place and only then removes the old files. Returns null on success: the app
     * then restarts. On failure the old files stay, and the copies are removed again.
     * T-592: the engine stays open during the copy, but paused: closing it made the next reader ([entries]) open a second one on the
     * old folder, which was then deleted under it. It is closed after the copy, in one step with the new place, so whoever asks next
     * gets an engine on the new folder, also when the restart does not come.
     */
    suspend fun moveTo(c: Context, base: File): String? = withContext(Dispatchers.Main) {
        val app = c.applicationContext
        val m = manager(app)
        fun active() = mine(m.currentDownloads).count { it.state == Download.STATE_DOWNLOADING || it.state == Download.STATE_QUEUED }
        DownloadMoveLogic.reason(AppNav.playing, active())?.let { return@withContext it }
        val from = folder(app)
        val to = File(base, DownloadLogic.folderName(Profiles.scopedName("downloads", Profiles.active)))
        if (to.absolutePath == from.absolutePath) return@withContext null
        val wasPaused = m.downloadsPaused
        held = true
        try {
            app.stopService(Intent(app, VodDownloadService::class.java))
            m.pauseDownloads()
            // a download that was just paused or deleted may still write or remove files
            withTimeoutOrNull(IDLE_WAIT_MS) { while (!m.isIdle) delay(50) } ?: return@withContext DownloadMoveLogic.MSG_FAILED
            DownloadMoveLogic.reason(false, active())?.let { return@withContext it }
            withContext(Dispatchers.IO) { copyAndSwitch(app, base, from, to) }
        } finally {
            held = false
            if (manager === m) {
                if (!wasPaused) m.resumeDownloads()
                // one that was added during the copy did not start the service
                if (active() > 0) runCatching { DownloadService.start(app, VodDownloadService::class.java) }
            }
        }
    }

    private suspend fun copyAndSwitch(app: Context, base: File, from: File, to: File): String? {
        val copies = mutableListOf<File>()
        fun failed(): String {
            copies.forEach { runCatching { it.delete() } }
            return DownloadMoveLogic.MSG_FAILED
        }
        val before = try {
            // the cache keeps the downloaded media in sub-folders (0 to 9) next to its index files. Before, only the files
            // at the top were copied and deleted: the moved downloads had no media, and the media stayed on the old place.
            val files = DownloadKeepLogic.copyOrder(DownloadMoveLogic.filesOf(from))
            if (!DownloadMoveLogic.hasRoom(files.sumOf { it.length() }, base.usableSpace)) return DownloadMoveLogic.MSG_ROOM
            if (!DownloadKeepLogic.prepareTarget(from, to)) return failed()
            val sizes = DownloadKeepLogic.sizes(from, files)
            to.mkdirs()
            DownloadMoveLogic.copyTree(from, to, files, copies)
            sizes
        } catch (e: Exception) {
            return failed()
        }
        // The page can be left during the copy: a film that was started meanwhile reads the old files until it ends
        while (AppNav.playing) delay(PLAYING_WAIT_MS)
        if (DownloadKeepLogic.sizes(from, DownloadMoveLogic.filesOf(from)) != before) return failed()
        val stored = synchronized(this) {
            // closed while the old files are still there: closing drops every index entry whose file is missing
            release()
            val old = prefs(app).getString(baseKey(), null)
            prefs(app).edit().putString(baseKey(), base.absolutePath).commit().also { ok ->
                if (!ok) prefs(app).edit().putString(baseKey(), old).commit()
            }
        }
        // the service keeps its engine for the life of the process: the next one has to ask for the new one
        withContext(Dispatchers.Main) { DownloadService.clearDownloadManagerHelpers() }
        if (!stored) return failed()
        runCatching { DownloadKeepLogic.dropId(from); from.deleteRecursively() }
        return null
    }

    /** During a move the service must not start (it would start the engine): the engine is told directly and works it off later. */
    private inline fun tell(c: Context, direct: (DownloadManager) -> Unit, service: () -> Unit) = if (held) direct(manager(c)) else service()

    /** T-604: the decoded list, while the stored text is the same. */
    private val doneMemo = DoneListMemo()

    /** T-086: the app's own list of finished downloads (see DoneListLogic). */
    private fun doneKey(): String = Profiles.scopedName("done_list", Profiles.active)

    private fun doneList(c: Context): List<DoneListLogic.Item> =
        doneMemo.decode(runCatching { prefs(c).getString(doneKey(), null) }.getOrNull())

    @Synchronized
    private fun recordDone(d: Download) {
        val c = appContext ?: return
        runCatching { prefs(c).edit().putString(doneKey(), DoneListLogic.encode(DoneListLogic.add(doneList(c), doneItem(d)))).apply() }
        progress[plain(d)] = DONE
        version++
    }

    private fun doneItem(d: Download): DoneListLogic.Item {
        val title = runCatching { String(d.request.data ?: ByteArray(0), Charsets.UTF_8) }.getOrDefault(plain(d))
        return DoneListLogic.Item(plain(d), title, d.request.uri.toString(), d.bytesDownloaded)
    }

    /** T-592: the finished ones known after a start, in one step (before: the whole list was read and written once per download). */
    @Synchronized
    private fun recordFinished(c: Context, finished: List<Download>) {
        val list = doneList(c)
        val next = DownloadKeepLogic.withFinished(list, finished.map { doneItem(it) })
        if (next != list) runCatching { prefs(c).edit().putString(doneKey(), DoneListLogic.encode(next)).apply() }
    }

    /** T-626: the id the app uses for a download of the engine. */
    private fun plain(d: Download): String = DownloadOwnerLogic.plainId(d.request.id)

    /** T-626: true when the active profile lists this download. */
    private fun mine(d: Download): Boolean = DownloadOwnerLogic.visible(d.request.id, Profiles.active)

    private fun mine(list: List<Download>): List<Download> = DownloadOwnerLogic.visibleOnes(list, Profiles.active) { it.request.id }

    /** T-626: the id the engine knows for [id]: the listed download of this profile, else its stored one. Null = the engine has none. */
    private fun engineId(c: Context, id: String): String? {
        val m = manager(c)
        mine(m.currentDownloads + failedOnes.values).firstOrNull { plain(it) == id }?.let { return it.request.id }
        return listOf(DownloadOwnerLogic.engineId(id, Profiles.active), id)
            .firstOrNull { runCatching { m.downloadIndex.getDownload(it) != null }.getOrDefault(false) }
    }

    /**
     * T-626: downloads of another profile are held while the engine runs here, the own ones that were held are let go again.
     * Told to the engine before anybody else can reach it, so nothing of another profile starts in this folder.
     */
    private fun holdOthers(m: DownloadManager) {
        runCatching {
            readIndex(m, Download.STATE_QUEUED, Download.STATE_STOPPED, Download.STATE_DOWNLOADING, Download.STATE_RESTARTING).forEach { d ->
                DownloadOwnerLogic.holdChange(d.request.id, d.stopReason, Profiles.active)?.let { m.setStopReason(d.request.id, it) }
            }
        }.onFailure { Diag.note("Downloads of other profiles not held, ${it.javaClass.simpleName}") }
    }

    /** Stops the engine and its cache (the next [manager] call starts them again). */
    @Synchronized
    private fun release() {
        DownloadReleaseLogic.releaseAll(
            { manager?.release() },
            { store?.release() },
            { pool?.shutdown() },
            { dbProvider?.close() }
        )
        manager = null
        store = null
        pool = null
        dbProvider = null
        doneIds.clear()
        progress.clear()
        failedOnes.clear()
        failedCode.clear()
        touched.clear()
        autoRemoving.clear()
        autoRemoved = 0
        autoFailed = 0
    }

    /** Free bytes on the download storage. */
    fun freeBytes(c: Context): Long = runCatching { folder(c).apply { mkdirs() }.usableSpace }.getOrDefault(0L)

    @Synchronized
    fun manager(c: Context): DownloadManager {
        manager?.let { return it }
        val app = c.applicationContext
        // T-592: the system can start the download service again in a new process, before anything has read the active profile
        Profiles.init(app)
        appContext = app
        val db = StandaloneDatabaseProvider(app).also { dbProvider = it }   // closed by release
        val dir = folder(app).apply { mkdirs() }
        val cache = SimpleCache(dir, NoOpCacheEvictor(), db)
        store = cache
        val http = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
        val m = DownloadManager(app, db, cache, GatedDataSource.Factory(DefaultDataSource.Factory(app, PlayerUaHttp.wrap(http) { PlayerUaHttp.sources(app) })), Executors.newFixedThreadPool(2).also { pool = it })
        // One download at a time: a slow connection gets the full bandwidth and the progress stays readable
        m.setMaxParallelDownloads(1)
        m.setRequirements(requirementsFor(wifiOnly(app)))
        m.addListener(object : DownloadManager.Listener {
            // T-476: the engine reads the stored downloads after its start and reports no change for them. Without this the
            // app knew nothing about them: an empty Downloads page and "Download" on a title that is already there.
            override fun onInitialized(downloadManager: DownloadManager) = loaded(app, downloadManager)
            override fun onDownloadChanged(manager: DownloadManager, download: Download, finalException: Exception?) {
                // T-085 diagnostics: state changes in the in-app log, to find lists that show "no downloads"
                Diag.note("Download ${download.request.id.take(40)}: state ${download.state}, known ${manager.currentDownloads.size}")
                if (!mine(download)) return
                touched.add(plain(download))
                if (download.state == Download.STATE_FAILED) failed(app, download, finalException) else { failedWhy.remove(plain(download)); failedCode.remove(plain(download)) }
                update(download)
            }
            override fun onDownloadRemoved(manager: DownloadManager, download: Download) {
                Diag.note("Download ${download.request.id.take(40)}: removed from the engine, state ${download.state}")
                if (!mine(download)) return
                version++
                touched.add(plain(download))
                progress.remove(plain(download))
                failedWhy.remove(plain(download))
                failedCode.remove(plain(download))
                failedOnes.remove(plain(download))
                doneIds.remove(download.request.uri.toString())
                removed(app, download)
            }
        })
        holdOthers(m)
        watchGate(app)
        mine(m.currentDownloads).forEach { update(it) }
        Diag.note("Download engine started: ${m.currentDownloads.size} known downloads, folder ${dir.name}")
        manager = m
        return m
    }

    private var gateWatched = false
    private var pausedByGate = false
    /** T-737: downloads that failed while the kill switch blocked; they are started again when it opens. */
    private val failedBlocked: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    /** T-737: while the kill switch blocks, the engine waits as it does without a network; nothing is removed. */
    private fun watchGate(app: Context) {
        if (gateWatched) return
        gateWatched = true
        NetGate.observe { ui.launch { gate(app) } }
    }

    private fun gate(app: Context) {
        val m = manager ?: return
        if (NetGate.blocked) {
            if (!m.downloadsPaused) { m.pauseDownloads(); pausedByGate = true }
            return
        }
        if (pausedByGate && !held) {
            m.resumeDownloads()
            // The service stopped itself while the engine waited: started again, so the downloads run in the foreground
            if (Reminders.foreground) runCatching { DownloadService.start(app, VodDownloadService::class.java) }
        }
        pausedByGate = false
        val again = failedBlocked.toList()
        failedBlocked.clear()
        again.forEach { id -> runCatching { retry(app, id) } }
        resumeQueued(app, m)
    }

    /** T-476: a failed download says so at once, with the reason (before: only the state on the Downloads page). */
    private fun failed(c: Context, d: Download, error: Exception?) {
        if (NetGate.blocked) failedBlocked.add(plain(d))
        val chain = generateSequence<Throwable>(error) { it.cause }.take(8).toList()
        val code = chain.firstNotNullOfOrNull { (it as? HttpDataSource.InvalidResponseCodeException)?.responseCode }
        val why = Lang.tr(DownloadFailureLogic.reason(code, chain.map { it.message.orEmpty() })).replace("{0}", code?.toString().orEmpty())
        failedWhy[plain(d)] = why
        if (code != null) failedCode[plain(d)] = code else failedCode.remove(plain(d))
        val title = runCatching { String(d.request.data ?: ByteArray(0), Charsets.UTF_8) }.getOrDefault("")
        Diag.note("Download ${d.request.id.take(40)}: failed, code ${code ?: "-"}, ${chain.lastOrNull()?.javaClass?.simpleName ?: "-"}")
        AppToast.show(c, Lang.tr("Download fehlgeschlagen: {0}").replace("{0}", title) + " · " + why, true)
    }

    private fun update(d: Download) {
        if (d.state == Download.STATE_FAILED) failedOnes[plain(d)] = d else failedOnes.remove(plain(d))
        version++
        if (d.state == Download.STATE_COMPLETED) recordDone(d)
        val addr = d.request.uri.toString()
        if (d.state == Download.STATE_COMPLETED) doneIds[addr] = plain(d)
        else if (d.state != Download.STATE_DOWNLOADING) doneIds.remove(addr)
        progress[plain(d)] = progressOf(d)
    }

    private fun progressOf(d: Download): Int = when (d.state) {
        Download.STATE_COMPLETED -> DONE
        Download.STATE_FAILED -> FAILED
        else -> d.percentDownloaded.toInt().coerceIn(0, 99)
    }

    /** T-592: the index and the files are read in the background (before: on the main thread, right after the first frame). */
    private fun loaded(c: Context, m: DownloadManager) {
        bg.launch {
            // failed and finished ones are only in the engine's index. T-626: chosen over all states at once, so that an old
            // entry without a mark never stands for a title of which this profile has its own download
            val all = runCatching { mine(readIndex(m)) }.getOrDefault(emptyList())
            val failed = all.filter { it.state == Download.STATE_FAILED }
            // T-478: the index is shared by all profiles, so only finished ones whose files are in this profile's folder are taken over.
            val finished = all.filter { it.state == Download.STATE_COMPLETED && hasFiles(it.request.uri.toString()) }
            val listed = doneList(c).filter { hasFiles(it.uri) }
            withContext(Dispatchers.Main) { publish(c, m, failed, finished, listed) }
            // T-478: the check after a start, once the stored downloads are known
            cleanup(c)
        }
    }

    /** What [loaded] has read, taken over in one step. Whatever changed during the reading is newer and stays. */
    private fun publish(c: Context, m: DownloadManager, failed: List<Download>, finished: List<Download>, listed: List<DoneListLogic.Item>) {
        if (manager !== m) return
        failed.forEach { if (plain(it) !in touched) failedOnes[plain(it)] = it }
        val current = mine(m.currentDownloads)
        val known = current.mapTo(HashSet()) { plain(it) }
        val done = finished.filter { plain(it) !in touched && plain(it) !in known }
        val engine = current + failedOnes.values.filter { plain(it) !in known } + done
        Diag.note("Download engine loaded: ${engine.size} known downloads")
        done.forEach { d -> doneIds[d.request.uri.toString()] = plain(d) }
        val own = listed.filter { it.id !in touched }
        own.forEach { doneIds.putIfAbsent(it.uri, it.id) }
        progress.putAll(DownloadLoadLogic.progressAfterLoad(engine.map { plain(it) to progressOf(it) }, own.map { it.id }))
        // completed ones also go into the app's own list, as on a change (T-086)
        recordFinished(c, done)
        version++
        resumeQueued(c, m)
    }

    /**
     * T-613: queued and interrupted downloads go on after a start of the app. The engine starts paused and only the service
     * lifts that; before, nothing started it until the user started, paused or continued a download.
     */
    private fun resumeQueued(app: Context, m: DownloadManager) {
        ui.launch {
            while (manager === m && m.downloadsPaused && mine(m.currentDownloads).any { DownloadResumeLogic.waiting(it.state, it.stopReason) }) {
                if (DownloadResumeLogic.mayStart(Reminders.foreground, AppNav.playing, held) && !NetGate.blocked) {
                    val started = runCatching { DownloadService.start(app, VodDownloadService::class.java) }
                        .onFailure { Diag.note("Waiting downloads not started, ${it.javaClass.simpleName}") }.isSuccess
                    if (started) break
                }
                delay(RESUME_WAIT_MS)
            }
        }
    }

    private fun readIndex(m: DownloadManager, vararg states: Int): List<Download> =
        m.downloadIndex.getDownloads(*states).use { c -> buildList { while (c.moveToNext()) add(c.download) } }

    /** True when the folder of this profile holds something of this address. */
    private fun hasFiles(url: String): Boolean = runCatching { (store?.getCachedLength(url, 0, 1) ?: 0L) > 0L }.getOrDefault(false)   // closed meanwhile (a move)

    /** T-478: takes a finished download out of the app's own list, with its time of use. */
    @Synchronized
    private fun forget(c: Context, id: String) {
        prefs(c).edit().putString(doneKey(), DoneListLogic.encode(DoneListLogic.remove(doneList(c), id))).remove("used_$id").apply()
        progress.remove(id)
        version++
    }

    /** T-478: after the engine removed a download. The entry goes only together with its files. */
    private fun removed(c: Context, d: Download) {
        val rec = doneList(c).firstOrNull { it.id == plain(d) }
        val left = rec != null && hasFiles(rec.uri)
        if (rec != null && !left) forget(c, rec.id)
        if (!autoRemoving.remove(plain(d))) return
        if (left) {
            autoFailed++
            progress[rec!!.id] = DONE
            doneIds[rec.uri] = rec.id
        } else autoRemoved++
        if (autoRemoving.isEmpty()) {
            Diag.note("Automatic deletion: $autoRemoved removed, $autoFailed kept")
            autoRemoved = 0
            autoFailed = 0
        }
    }

    /**
     * Starts the download of a movie or episode. [variantUrl] = the chosen quality of an HLS master playlist (null = [url] itself).
     * Null = queued; otherwise why not, as a German key.
     */
    fun enqueue(c: Context, item: Item, url: String, variantUrl: String? = null): String? {
        // T-379a: the address without a playlist header suffix (the cache key is the address the player plays); downloads send no playlist headers
        val src = StreamHeaderLogic.clean(variantUrl ?: url)
        if (ClearKeyLogic.of(url) != null || !DownloadLogic.supported(src)) return DownloadFailureLogic.NOT_STARTED
        if (!DownloadLogic.hasRoom(freeBytes(c))) return DownloadFailureLogic.NO_SPACE
        val id = DownloadLogic.keyFor(item)
        progress[id] = 0
        // No custom cache key: the cache key is the address, so the player finds the download by the address it plays.
        // The title travels with the request (shown in the download list).
        // T-626: a download the engine already lists for this profile keeps its id, a new one gets the mark of the profile
        val listed = mine(manager(c).currentDownloads + failedOnes.values).firstOrNull { plain(it) == id }
        val builder = DownloadRequest.Builder(listed?.request?.id ?: DownloadOwnerLogic.engineId(id, Profiles.active), Uri.parse(src)).setData(item.title.toByteArray(Charsets.UTF_8))
        if (HlsLogic.isHls(src)) builder.setMimeType(MimeTypes.APPLICATION_M3U8)
        if (DownloadLogic.isDash(src)) builder.setMimeType(MimeTypes.APPLICATION_MPD)
        return try {
            val request = builder.build()
            tell(c, { it.addDownload(request) }) { DownloadService.sendAddDownload(c, VodDownloadService::class.java, request, true) }
            null
        } catch (e: Exception) {
            // e.g. the system refuses to start the download service
            progress.remove(id)
            Diag.note("Download ${id.take(40)}: not started, ${e.javaClass.simpleName}")
            DownloadFailureLogic.NOT_STARTED
        }
    }

    /**
     * Episodes (T-052a): one tap downloads the episode. An HLS master playlist is resolved to its best quality without a question.
     * Runs in the background; the start itself happens on the main thread (progress state).
     */
    fun startBest(c: Context, item: Item, url: String) {
        val app = c.applicationContext
        bg.launch {
            val best = if (HlsLogic.isHls(url)) {
                EpgNet.fetch(StreamHeaderLogic.clean(url))?.let { HlsLogic.variants(it, StreamHeaderLogic.clean(url)) }.orEmpty().maxByOrNull { it.bandwidth }?.uri
            } else null
            Handler(Looper.getMainLooper()).post {
                enqueue(app, item, url, best)?.let { AppToast.show(app, Lang.tr(it), true) }
            }
        }
    }

    /** Address to play for [item] when it is downloaded (the chosen quality for HLS), otherwise null. */
    fun localUrlFor(c: Context, item: Item): String? {
        val id = DownloadLogic.keyFor(item)
        mine(manager(c).currentDownloads).firstOrNull { plain(it) == id && it.state == Download.STATE_COMPLETED }?.let { return it.request.uri.toString() }
        // T-086: finished, but the engine no longer lists it: play it from the cache if the file is still there
        return doneList(c).firstOrNull { it.id == id }?.uri?.takeIf { hasFiles(it) }
    }

    /** One row of the download list: id, title, Media3 state, bytes on the storage. */
    /** T-604: compared by content, so the list composes again only the rows that changed. */
    data class Entry(val id: String, val title: String, val state: Int, val bytes: Long, val url: String, val percent: Int = 0, val missing: Boolean = false)

    /** All downloads (finished, running, failed), for the download list. */
    fun entries(c: Context): List<Entry> {
        val current = mine(manager(c).currentDownloads)
        val live = current + failedOnes.values.filter { f -> current.none { plain(it) == plain(f) } }
        val fromEngine = live.map { d ->
            Entry(plain(d), runCatching { String(d.request.data ?: ByteArray(0), Charsets.UTF_8) }.getOrDefault(plain(d)), d.state, d.bytesDownloaded, d.request.uri.toString(),
                d.percentDownloaded.toInt().coerceIn(0, 99))
        }
        // T-086: finished downloads the engine no longer lists; "missing" when their files are gone
        val fromList = DoneListLogic.missingFrom(doneList(c), live.map { plain(it) }.toHashSet()).map { r ->
            Entry(r.id, r.title, Download.STATE_COMPLETED, r.bytes, r.uri, 100, missing = !hasFiles(r.uri))
        }
        return fromEngine + fromList
    }

    /** Stop reason used for a paused download (any value other than "none" keeps it stopped). */
    private const val PAUSE_REASON = 1

    /** Pauses a download; the file stays and the download can continue later (T-052a queue). */
    fun pause(c: Context, id: String) = stopReason(c, id, PAUSE_REASON)

    /** Continues a paused download. */
    fun resume(c: Context, id: String) = stopReason(c, id, Download.STOP_REASON_NONE)

    private fun stopReason(c: Context, id: String, reason: Int) {
        val eid = engineId(c, id) ?: return
        tell(c, { it.setStopReason(eid, reason) }) { DownloadService.sendSetStopReason(c, VodDownloadService::class.java, eid, reason, false) }
    }

    /**
     * Starts a failed download again. T-592: a single file goes on where it stopped (the same request once more); HLS and DASH are
     * removed first, then added again (after the removal has been processed).
     */
    fun retry(c: Context, id: String) {
        val request = (failedOnes[id] ?: mine(manager(c).currentDownloads).firstOrNull { plain(it) == id })?.request ?: return
        val add = { tell(c, { it.addDownload(request) }) { DownloadService.sendAddDownload(c, VodDownloadService::class.java, request, true) } }
        if (DownloadKeepLogic.keepsPart(request.uri.toString(), failedCode[id])) { add(); return }
        sendRemove(c, request.id)
        Handler(Looper.getMainLooper()).postDelayed({ add() }, 500L)
    }

    /** [id] = the id the engine knows. */
    private fun sendRemove(c: Context, id: String) =
        tell(c, { it.removeDownload(id) }) { DownloadService.sendRemoveDownload(c, VodDownloadService::class.java, id, false) }

    /** True when at least one download exists. The sidebar asks once after its first frame, which starts the engine. */
    fun hasAny(c: Context): Boolean {
        // T-095: called while the sidebar is composed. The engine is no longer started here (it changed the download state
        // and the log in the middle of a composition, and opened its database in the first frame): it starts right after
        // the frame on the main thread, and [progress] (Compose state) redraws the sidebar when downloads are known.
        if (manager == null) startSoon(c)
        return progress.isNotEmpty()
    }

    private val starting = java.util.concurrent.atomic.AtomicBoolean(false)

    /** T-095: starts the engine on the main thread after the current frame (once; later calls do nothing). */
    private fun startSoon(c: Context) {
        if (!starting.compareAndSet(false, true)) return
        val app = c.applicationContext
        Handler(Looper.getMainLooper()).post { runCatching { manager(app) }; starting.set(false) }
    }

    /** Removes a download by id and its file (and its use record). */
    fun removeId(c: Context, id: String) {
        Diag.note("Download ${id.take(40)}: removed by the user")
        val c0 = c.applicationContext
        val rec = doneList(c0).firstOrNull { it.id == id }
        val eid = engineId(c0, id)   // T-626: never the download of another profile
        touched.add(id)
        if (rec != null) {
            runCatching { prefs(c0).edit().putString(doneKey(), DoneListLogic.encode(DoneListLogic.remove(doneList(c0), id))).apply() }
            progress.remove(id)
            version++
            // Engine does not know it: remove the cached content here (best effort; HLS segments keep their own keys).
            // T-478: asked in the index; finished downloads are not among the current ones, and removing the playlist
            // here before the engine read it would leave the segments of an HLS download behind.
            // the engine has neither an entry without a mark (checked here) nor one of this profile (eid)
            if (runCatching { manager(c0).downloadIndex.getDownload(id) == null }.getOrDefault(false)) if (eid == null) bg.launch { runCatching { store?.removeResource(rec.uri) } }
        }
        runCatching { prefs(c).edit().remove("used_$id").apply() }
        eid?.let { sendRemove(c, it) }
    }

    /** Removes a download and its file. */
    fun remove(c: Context, item: Item) = removeId(c, DownloadLogic.keyFor(item))

    /**
     * Automatic deletion (T-052a, repaired in T-478): removes finished downloads that were not used for the chosen number
     * of days, see [DownloadAutoDeleteLogic]. Runs in the background after the start of the engine and after a change of the
     * setting; it waits while something plays.
     */
    private suspend fun cleanup(c: Context) = cleanupLock.withLock {
        val app = c.applicationContext
        if (autoDeleteDays(app) !in DownloadAutoDeleteLogic.CHOICES) return@withLock
        while (held) delay(PLAYING_POLL_MS)
        while (AppNav.playing) delay(PLAYING_POLL_MS)
        val days = autoDeleteDays(app)
        val m = manager(app)
        val p = prefs(app)
        // the finished downloads are not among the engine's current ones: they are read from the index. When that
        // fails, the exception ends the check and nothing is removed.
        val index = readIndex(m).let { mine(it) }   // T-626: downloads of other profiles have their files elsewhere
        val engineIds = index.associate { plain(it) to it.request.id }
        val known = engineIds.keys
        fun used(id: String) = runCatching { p.getLong("used_$id", 0L) }.getOrDefault(0L)
        val listedOnly = doneList(app).filter { it.id !in known }
        val downloads = index.map {
            val url = it.request.uri.toString()
            DownloadAutoDeleteLogic.Candidate(plain(it), url, it.state == Download.STATE_COMPLETED, hasFiles(url), used(plain(it)), it.updateTimeMs)
        } + listedOnly.map {
            // without the engine's entry only a single file can be removed completely
            val single = !HlsLogic.isHls(it.uri) && !DownloadLogic.isDash(it.uri)
            DownloadAutoDeleteLogic.Candidate(it.id, it.uri, true, single && hasFiles(it.uri), used(it.id), 0L)
        }
        val now = System.currentTimeMillis()
        val plan = DownloadAutoDeleteLogic.plan(days, now, downloads)
        if (plan.stamp.isNotEmpty()) p.edit().apply { plan.stamp.forEach { putLong("used_$it", now) } }.apply()
        Diag.note("Automatic deletion check: $days days, ${plan.delete.size} due")
        if (plan.delete.isEmpty()) return@withLock
        withContext(Dispatchers.Main) {
            // playback or another choice may have started in the meantime
            if (AppNav.playing || held || autoDeleteDays(app) != days || manager !== m) return@withContext
            val busy = mine(m.currentDownloads).map { plain(it) }.toHashSet()
            var direct = 0
            for (id in plan.delete) {
                if (id in busy) continue
                runCatching {
                    if (id in known) {
                        autoRemoving.add(id)
                        m.removeDownload(engineIds.getValue(id))
                    } else listedOnly.firstOrNull { it.id == id }?.let {
                        store?.removeResource(it.uri)
                        if (!hasFiles(it.uri)) { doneIds.remove(it.uri); forget(app, id); direct++ }
                    }
                }.onFailure { autoRemoving.remove(id); Diag.note("Automatic deletion: one not removed, ${it.javaClass.simpleName}") }
            }
            if (direct > 0) Diag.note("Automatic deletion: $direct removed without an engine entry")
        }
    }

    /** Called when a finished download is played: keeps the "last used" date (at most once per hour). */
    private fun touch(id: String) {
        val c = appContext ?: return
        val p = prefs(c)
        val now = System.currentTimeMillis()
        if (now - p.getLong("used_$id", 0L) > USE_STEP_MS) p.edit().putLong("used_$id", now).apply()
    }

    @Volatile private var appContext: Context? = null

    /**
     * Data source factory for playback (T-052a): a finished download is read from the cache, every other address goes to
     * [upstream] exactly as before. The cache is read only, so streaming never fills it.
     */
    fun playbackFactory(c: Context, upstream: DataSource.Factory): DataSource.Factory {
        manager(c)
        appContext = c.applicationContext
        val cacheFactory = CacheDataSource.Factory()
            .setCache(store!!)
            .setUpstreamDataSourceFactory(upstream)
            .setCacheWriteDataSinkFactory(null)
        return DataSource.Factory { DownloadAwareDataSource(cacheFactory.createDataSource(), upstream.createDataSource()) { isLocal(it) } }
    }

    /** Read from the cache: a finished download, or a segment or playlist that the cache already holds (HLS). */
    private fun isLocal(u: Uri): Boolean {
        val id = doneIds[u.toString()]
        if (id != null) { touch(id); return true }
        return hasFiles(u.toString())
    }
}

/** Picks the cache or the network per opened address (T-052a). Keeps the choice until the address is closed. */
@androidx.media3.common.util.UnstableApi
class DownloadAwareDataSource(
    private val local: DataSource, private val remote: DataSource, private val isDone: (Uri) -> Boolean
) : DataSource {
    private var current: DataSource? = null

    override fun open(dataSpec: DataSpec): Long {
        val d = if (isDone(dataSpec.uri)) local else remote
        current = d
        return d.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int = current?.read(buffer, offset, length) ?: -1

    override fun getUri(): Uri? = current?.uri

    override fun getResponseHeaders(): Map<String, List<String>> = current?.responseHeaders ?: emptyMap()

    override fun close() {
        current?.close()
        current = null
    }

    override fun addTransferListener(transferListener: TransferListener) {
        local.addTransferListener(transferListener)
        remote.addTransferListener(transferListener)
    }
}
