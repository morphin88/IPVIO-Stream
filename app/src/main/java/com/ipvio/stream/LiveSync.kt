package com.ipvio.stream

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Live sync over Google Drive (W-010b): favorites and history follow the user between devices without any button
 * and without any message.
 *
 * - Upload: a few seconds after a change (favorites 3 s; history, which changes every few seconds while playing,
 *   at most once a minute) and when the app goes to the background.
 * - Download: when the app comes to the front and every minute while it is in front. Only the change times of the
 *   live files are asked for; a file is only loaded when it changed.
 * - Merging instead of overwriting, see [LiveSyncLogic]. Before merged data is written, the current data is saved
 *   ([Backup.saveAutoSafety]), so the last automatic merge can be undone. A merge that changes nothing writes no copy.
 * - T-559: reading, JSON and merging run on a worker, on a copy of the lists ([LiveMergeLogic]). Only the writing is on the
 *   main thread, and only when the lists are still the copied ones; otherwise the merge is worked out again.
 *
 * - T-690: playlists, lists, hidden items, order, TV guide, profiles and settings travel in the same file, each area with its
 *   own switch, see [ExtSync]. They are recorded here and written at the next start.
 *
 * Each device writes only its own live file ([DriveLogic.liveFileName]), apart from the manual backup file.
 * Only the active profile is merged into the app; the logs of other profiles are kept and uploaded unchanged.
 * Everything here is silent: errors are only kept in [lastError] for the Drive section in the settings.
 */
object LiveSync {
    /** Merge bases (last synced state per list), kept on this device and never part of a backup. */
    private const val PREFS = "ipvio_livesync"
    /** Switches of this device (live sync on/off, categories); stay on the device like the Drive sign-in. */
    private const val DRIVE_PREFS = "ipvio_drive"

    const val FORMAT = 3
    private const val FAV_DELAY_MS = 3_000L
    private const val HIST_GAP_MS = 60_000L
    private const val POLL_MS = 60_000L

    /** How often a merge is worked out again when the user changed a list meanwhile; after that the next fetch does it. */
    private const val MERGE_TRIES = 3

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutex = Mutex()
    private var app: Context? = null
    private var started = false
    private var foreground = false
    private var pollJob: Job? = null
    private var scheduled: Job? = null
    /** True while merged data is written, so the change listener does not take it for a change by the user. */
    private var applying = false
    private var dirtyFav = false
    private var dirtyHist = false
    private var lastUpload = 0L
    /** Remote file id -> change time already read. */
    private val seen = HashMap<String, Long>()
    /** News from other devices are not merged yet (also after a failed or cancelled merge): the next fetch merges them. */
    private var unmerged = false
    /** Device id -> its logs (key "file/key"), so a merge always sees all devices, not only the one that changed. */
    private val remote = HashMap<String, Map<String, LiveSyncLogic.Log>>()
    /** T-690: the other areas as they were uploaded last. */
    private var lastExt: String? = null
    /** Android keeps the change listeners only weakly: hold them here. */
    private val listeners = ArrayList<Pair<SharedPreferences, SharedPreferences.OnSharedPreferenceChangeListener>>()

    /** Time of the last successful upload or download (ms), 0 = none yet. */
    var lastOk by mutableLongStateOf(0L)
        private set
    /** Short technical reason of the last failure, empty = none. Shown only in the Drive section. */
    var lastError by mutableStateOf("")
        private set

    private fun drivePrefs(c: Context) = c.applicationContext.getSharedPreferences(DRIVE_PREFS, Context.MODE_PRIVATE)
    private fun basePrefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Live sync switched on for this device. Off by default: the user switches it on in the Drive settings of each device. */
    fun isOn(c: Context): Boolean = DriveSwitches.live(drivePrefs(c))
    fun favoritesOn(c: Context): Boolean = drivePrefs(c).getBoolean("auto_fav", true)
    fun historyOn(c: Context): Boolean = drivePrefs(c).getBoolean("auto_hist", true)

    private fun catOn(c: Context, cat: SyncLogic.Category) = when (cat) {
        SyncLogic.Category.FAVORITES -> favoritesOn(c)
        SyncLogic.Category.HISTORY -> historyOn(c)
        else -> false
    }

    private fun cats(c: Context) = SyncLogic.Category.values().filterTo(HashSet()) { catOn(c, it) }

    private fun enabled(c: Context) = DriveSync.available() && DriveSync.connected && isOn(c)

    /** Switches from the settings; a switch turned on syncs at once. */
    fun setSwitches(c: Context, on: Boolean, fav: Boolean, hist: Boolean) {
        DriveSwitches.setLive(drivePrefs(c), on, fav, hist)
        if (!on) { ExtSync.clear(c); lastExt = null }
        if (on && started) { dirtyFav = true; dirtyHist = true; schedule(0L); scope.launch { pull() } }
    }

    /** T-690: a switch of one of the other areas. */
    fun setExtSwitch(c: Context, cat: ExtSyncLogic.Category, on: Boolean) {
        ExtSync.setOn(c, cat, on)
        if (!started) return
        dirtyHist = true
        // Records with the new set of areas, then uploads
        scope.launch { pull(); schedule(0L) }
    }

    /** Starts the live sync once the data of the active profile is loaded (AppContent). Main thread. */
    fun start(c: Context) {
        if (started) return
        started = true
        val a = c.applicationContext
        app = a
        DriveSync.init(a)
        for (f in LiveMergeLogic.FILES) {
            val sp = Profiles.sp(a, f)
            val cat = LiveMergeLogic.CHANNELS.first { it.file == f }.cat
            val l = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onLocalChange(cat) }
            sp.registerOnSharedPreferenceChangeListener(l)
            listeners += sp to l
        }
        onForeground()
    }

    /** App in front (MainActivity.onStart): fetch now and then every minute. */
    fun onForeground() {
        if (!started) return
        foreground = true
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive && foreground) {
                pull()
                delay(POLL_MS)
            }
        }
    }

    /** App in the background (MainActivity.onStop): stop fetching, upload pending changes at once. */
    fun onBackground() {
        if (!started) return
        foreground = false
        pollJob?.cancel()
        pollJob = null
        // T-690: the other areas have no change listener: a last upload records what was changed
        if (dirtyFav || dirtyHist || app?.let { ExtSync.categories(it).isNotEmpty() } == true) schedule(0L)
    }

    private fun onLocalChange(cat: SyncLogic.Category) {
        if (applying) return
        val c = app ?: return
        if (!enabled(c) || !catOn(c, cat)) return
        if (cat == SyncLogic.Category.FAVORITES) dirtyFav = true else dirtyHist = true
        val now = System.currentTimeMillis()
        val wait = if (dirtyFav) FAV_DELAY_MS else maxOf(FAV_DELAY_MS, lastUpload + HIST_GAP_MS - now)
        schedule(wait)
    }

    /** Upload after [wait] ms; a new change before that starts the wait again (only the last one counts). */
    private fun schedule(wait: Long) {
        scheduled?.cancel()
        scheduled = scope.launch {
            if (wait > 0) delay(wait)
            scheduled = null
            // Own job: a later schedule() must not cancel an upload that is already running
            scope.launch { upload() }
        }
    }

    private fun logKey(scopedFile: String, key: String) = "$scopedFile/$key"

    /** Log key of a channel in the active profile. */
    private val activeKey = { ch: LiveMergeLogic.Channel -> logKey(Profiles.scopedName(ch.file, Profiles.active), ch.key) }

    // ---- Reading and writing the app's own lists ----

    /** The lists and bases at this moment; the values are shared, so this is cheap even for many series. */
    private fun copy(c: Context) =
        LiveMergeLogic.Copy(LiveMergeLogic.FILES.associateWith { Profiles.sp(c, it).all }, basePrefs(c).all)

    private fun saveBases(c: Context, bases: Map<String, String>) {
        if (bases.isEmpty()) return
        val e = basePrefs(c).edit()
        for ((k, v) in bases) e.putString(k, v)
        e.apply()
    }

    /**
     * Records the local changes in the bases and builds the live file of this device: all stored logs (all profiles) of the
     * switched-on categories. Worker. Null = a backup is being restored.
     */
    private fun liveText(c: Context): String? {
        val ticket = LiveMergeLogic.gate.ticket() ?: return null
        val now = System.currentTimeMillis()
        val t = LiveMergeLogic.track(copy(c), cats(c), now, activeKey)
        if (!LiveMergeLogic.gate.write(ticket) { saveBases(c, t.bases) }) return null
        // Old versions read only "logs"; "ext" and "secure" are new fields next to it
        val ext = ExtSync.record(c, false) ?: return null
        lastExt = ext.text
        return JSONObject().put("v", FORMAT).put("kind", "live").put("at", now)
            .put("device", JSONObject().put("id", Backup.deviceId(c)).put("name", Backup.deviceName()))
            .put("app", BuildConfig.VERSION_NAME).put("logs", t.logs).put("ext", ext.ext).put("secure", ext.secure).toString()
    }

    private fun parseLive(text: String): Map<String, LiveSyncLogic.Log>? = runCatching {
        val root = JSONObject(text)
        if (root.optInt("v") != FORMAT || root.optString("kind") != "live") return null
        val logs = root.optJSONObject("logs") ?: return null
        val m = HashMap<String, LiveSyncLogic.Log>()
        for (k in logs.keys()) if (LiveMergeLogic.channelOf(k) != null) m[k] = LiveSyncLogic.fromJson(logs.optJSONObject(k))
        m
    }.getOrNull()

    /** A merge that is worked out but not written yet. */
    private class Ready(val ticket: Long, val cats: Set<SyncLogic.Category>, val copy: LiveMergeLogic.Copy, val plan: LiveMergeLogic.Plan)

    /**
     * Merges the remote logs into the active profile and writes what changed. Main thread, the work runs on a worker. True =
     * a list was written. [unmerged] stays when the merge could not be written; the next fetch tries again.
     */
    private suspend fun merge(c: Context): Boolean {
        val others = remote.values.toList()
        repeat(MERGE_TRIES) {
            var saved = true
            val r = withContext(Dispatchers.IO) {
                val ticket = LiveMergeLogic.gate.ticket() ?: return@withContext null
                val cats = cats(c)
                val copy = copy(c)
                val plan = LiveMergeLogic.plan(copy, others, cats, System.currentTimeMillis(), activeKey)
                if (plan.writes.isNotEmpty()) saved = Backup.saveAutoSafety(c)
                Ready(ticket, cats, copy, plan)
            } ?: return false
            if (!saved) { lastError = "safety copy"; return false }
            if (write(c, r)) { unmerged = false; return r.plan.writes.isNotEmpty() }
        }
        return false
    }

    /**
     * Writes a merge and shows it. Main thread: the stores change their lists only here too, so nothing can come between the
     * look at the lists and the writing. False = nothing written: a list or a switch changed, or a backup was restored.
     */
    private fun write(c: Context, r: Ready): Boolean {
        var done = false
        LiveMergeLogic.gate.write(r.ticket) {
            if (cats(c) != r.cats || !LiveMergeLogic.unchanged(r.plan, r.copy) { Profiles.sp(c, it).all }) return@write
            applying = true
            try {
                for (w in r.plan.writes) {
                    val e = Profiles.sp(c, w.ch.file).edit()
                    for (k in w.remove) e.remove(k)
                    for ((k, v) in w.put) e.putString(k, v)
                    e.apply()
                }
                saveBases(c, r.plan.bases)
            } finally {
                applying = false
            }
            done = true
        }
        if (!done) return false
        // The lists on screen follow the files
        val files = r.plan.writes.mapTo(HashSet()) { it.ch.file }
        if ("ipvio_lib" in files) Library.reload(c)
        if ("ipvio_catfavs" in files) CatFavs.reload(c)
        if ("ipvio_hist" in files) History.reload(c)
        if ("ipvio_watch" in files) WatchStore.reload(c)
        if ("ipvio_eprog" in files) EpProgress.reload()
        return true
    }

    // ---- Network ----

    private fun failed(e: Throwable) {
        lastError = (e as? DriveSync.DriveException)?.let { it.reason.name + (if (it.code != 0) " " + it.code else "") + " " + it.detail }?.trim()
            ?: e.javaClass.simpleName
    }

    private suspend fun upload() {
        val c = app ?: return
        if (!enabled(c)) return
        mutex.withLock {
            // Before the lists are read: a change from now on asks for the next upload
            dirtyFav = false
            dirtyHist = false
            val text = withContext(Dispatchers.IO) { liveText(c) }
            if (text == null) { dirtyHist = true; schedule(FAV_DELAY_MS); return }   // a restore is running: with the restored lists
            DriveSync.uploadLive(c, text)
                .onSuccess { lastUpload = System.currentTimeMillis(); lastOk = lastUpload; lastError = "" }
                .onFailure { failed(it); dirtyHist = true }   // try again with the next change or when leaving the app
        }
    }

    private suspend fun pull() {
        val c = app ?: return
        if (!enabled(c)) return
        mutex.withLock {
            val listed = DriveSync.listLive(c)
            val files = listed.getOrNull()
            if (files == null) {
                listed.exceptionOrNull()?.let { failed(it) }
                recordExt(c, false)   // offline: note the time of the changes made here
                return
            }
            val me = Backup.deviceId(c)
            val present = HashSet<String>()
            var failedAny = false
            var complete = true
            for (r in files) {
                val dev = r.deviceId ?: continue
                if (dev == me) continue
                present += dev
                // Also again after [ExtSync.clear] (switched off and on, signed in anew): the other areas must not look empty
                if (seen[r.id] == r.modified && remote.containsKey(dev) && ExtSync.knows(dev)) continue
                val got = DriveSync.download(c, r)
                val text = got.getOrNull()
                if (text == null) { failedAny = true; got.exceptionOrNull()?.let { failed(it) }; complete = false; continue }
                val logs = withContext(Dispatchers.IO) { parseLive(text)?.also { ExtSync.onRemote(dev, text) } } ?: continue
                remote[dev] = logs
                seen[r.id] = r.modified
                unmerged = true
            }
            // A device whose live file is gone (deleted in Drive) no longer counts
            if (remote.keys.retainAll(present)) unmerged = true
            ExtSync.keepRemotes(present)
            // A failed download keeps its error and does not count as a successful sync
            if (!failedAny) { lastOk = System.currentTimeMillis(); lastError = "" }
            recordExt(c, complete)
            if (!unmerged || !merge(c)) return
            // Our own file should show the merged state too (keeps tombstones of other devices alive)
            dirtyHist = true
            schedule(maxOf(FAV_DELAY_MS, lastUpload + HIST_GAP_MS - System.currentTimeMillis()))
        }
    }

    /** T-690: records the changes of the other areas and uploads when there is something new. */
    private suspend fun recordExt(c: Context, complete: Boolean) {
        if (ExtSync.categories(c).isEmpty()) return
        val ext = withContext(Dispatchers.IO) { runCatching { ExtSync.record(c, complete) }.getOrNull() } ?: return
        if (complete && ext.text != lastExt) {
            dirtyHist = true
            schedule(maxOf(FAV_DELAY_MS, lastUpload + HIST_GAP_MS - System.currentTimeMillis()))
        }
    }
}
