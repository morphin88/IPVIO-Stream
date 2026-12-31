package com.ipvio.stream

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Recordings in Live TV (round 20). A recording reads from the live buffer ([LiveTap]) of the same channel –
 * if you are watching the channel, it needs no second connection to the provider. If the running show is already
 * in the buffer, the recording starts at its beginning, otherwise from now. End: end of the show according to the TV guide plus
 * overrun, or by hand. Stored as .ts with a small .json next to it (channel, title, times).
 */
object Recorder {
    class Rec(
        val name: String, val channelId: String, val channel: String, val title: String, val file: File,
        val startMs: Long, @Volatile override var endAtMs: Long, val tap: LiveTap
    ) : RecordLogic.State {
        @Volatile override var bytes = 0L
        @Volatile override var running = true
        @Volatile override var stopByte = 0L
            internal set
        @Volatile override var deleted = false
            internal set
        @Volatile var error: String? = null
    }

    /** Finished or running recording on the storage. [broken] = why it broke off ([RecordLogic.brokenReason]), null = it did not. */
    class RecFile(val file: File, val channel: String, val title: String, val startMs: Long, val endMs: Long, val bytes: Long, val running: Boolean, val uploaded: Boolean = false, val broken: String? = null)

    val active = mutableStateListOf<Rec>()

    /** At most this long without a program end (safety in case nobody stops). */
    private const val MAX_MS = 4L * 3600_000

    /** Possible storage locations: internal storage and inserted USB sticks/SD cards (app folder, no permission needed). */
    fun dirs(c: Context): List<File> {
        val ext = runCatching { c.getExternalFilesDirs("recordings").filterNotNull() }.getOrDefault(emptyList())
        return ext.ifEmpty { listOf(File(c.filesDir, "recordings")) }
    }

    fun dirLabel(c: Context, i: Int, f: File): String {
        val free = runCatching { f.usableSpace }.getOrDefault(0L) / (1024L * 1024 * 1024)
        val kind = if (i == 0) "Interner Speicher" else "USB / Speicherkarte $i"
        return Lang.tr(kind) + " · " + free + " GB " + Lang.tr("frei")
    }

    fun dir(c: Context): File {
        val d = dirs(c)
        return (d.getOrNull(LiveSettings.recDir) ?: d.first()).also { it.mkdirs() }
    }

    /** T-612: a stick or card is chosen (index 0 is the internal storage). */
    fun onRemovable(c: Context): Boolean = LiveSettings.recDir in 1..dirs(c).lastIndex

    fun isRecording(channelId: String): Boolean = active.any { it.channelId == channelId && it.running }

    /**
     * Start a recording of channel [ch] from the buffer [tap] (the buffer is held for it).
     * [prog] = running show (start/end), null = from now until stopped. [endAtMs] = a planned recording with this end: it gets a
     * file of its own from the same buffer, also while the channel is recorded already (T-707).
     */
    fun start(c: Context, ch: Item, prog: EpgEntry?, tap: LiveTap, endAtMs: Long? = null): Rec? {
        active.firstOrNull { it.running && RecordLogic.sameRecording(it.channelId, it.endAtMs, ch.id, endAtMs) }?.let { return it }
        val now = System.currentTimeMillis()
        val dir = dir(c)
        if (dir.usableSpace < RecordLogic.RESERVE) return null
        // Start: beginning of the show if it is still in the buffer, otherwise from now
        val progStartMs = prog?.start?.let { it * 1000 }
        val fromTapMs = if (progStartMs != null) (progStartMs - tap.startedWall).coerceIn(tap.oldestMs(), tap.nowMs()) else tap.nowMs()
        val fromByte = if (tap.index.size() == 0) tap.start else tap.index.byteAt(fromTapMs)
        val startMs = tap.startedWall + tap.index.msAt(fromByte).coerceAtMost(tap.nowMs())
        val end = endAtMs ?: prog?.end?.let { it * 1000 + LiveSettings.recPad * 60_000L } ?: (now + MAX_MS)
        val title = prog?.title?.takeIf { it.isNotBlank() } ?: ch.title
        // T-575 (S7-08): a file of this name (same minute) is not overwritten; a recording that just started may not have its file yet
        val name = RecordLogic.freeName(TapLogic.fileName(ch.title, if (prog != null) title else "", startMs)) { n ->
            File(dir, n).let { f -> f.exists() || active.any { it.file.path.equals(f.path, true) } }
        }
        val f = File(dir, name)
        val r = Rec(name, ch.id, ch.title, title, f, startMs, end, tap.acquire())
        val t = Thread({ copy(r, fromByte) }, "Rec-" + ch.id)
        t.isDaemon = true
        active.add(r)
        t.start()
        RecordService.update(c)
        return r
    }

    fun stop(c: Context, r: Rec) {
        halt(r)
        RecordService.update(c)
    }

    /** T-575 (S7-14): the copy thread goes on up to the byte reached now ([RecordLogic.copy]), then it writes the info file. */
    private fun halt(r: Rec) {
        if (!r.running) return
        r.stopByte = r.tap.written
        r.running = false
    }

    /** T-575 (S7-09): the system ends the service of the recordings: each one is broken off, not complete. */
    internal fun breakOff(why: String) {
        active.filter { it.running }.forEach { it.error = why; halt(it) }
    }

    /** T-707: stops only the planned recording of [channelId] that ends at [endAtMs]. */
    fun stopPlanned(c: Context, channelId: String, endAtMs: Long) {
        active.filter { it.running && RecordLogic.sameRecording(it.channelId, it.endAtMs, channelId, endAtMs) }.forEach { stop(c, it) }
    }

    fun stopFor(c: Context, channelId: String) { active.filter { it.channelId == channelId && it.running }.forEach { stop(c, it) } }

    private fun copy(r: Rec, fromByte: Long) {
        try {
            writeMeta(r.file, r, running = true)   // before the file itself: the list never shows it without its title
            FileOutputStream(r.file).use { out -> RecordLogic.copy(r.tap, fromByte, out, r, free = { r.file.parentFile?.usableSpace ?: 0L })?.let { r.error = it } }
        } catch (e: Exception) {
            r.error = RecordLogic.failReason(e.message, r.bytes)
            Diag.note("Recording: writing failed (" + e.javaClass.simpleName + ", " + r.error + ")")
        } finally {
            r.running = false
            if (!r.deleted) writeMeta(r.file, r, running = false)
            if (r.deleted) removeFiles(r.file)   // T-575 (S7-15): also when "Delete" came while the info file was written
            r.tap.release()
            done(r)
        }
    }

    @Volatile private var appCtx: Context? = null
    fun attach(c: Context) { appCtx = c.applicationContext }

    private fun done(r: Rec) {
        val c = appCtx
        // #280: a recording that ended without an error goes to Google Drive by itself when the switch is on
        if (c != null && r.error == null && !r.deleted && DriveSync.available() && DriveSync.connected && DriveSync.autoRecordings(c)) DriveRecUpload.enqueue(c, r.file)
        // T-710: and to the network folder, after the recording is complete on the device
        if (c != null && r.error == null && !r.deleted && WebDav.auto(c)) WebDav.enqueue(c, r.file)
        Handler(Looper.getMainLooper()).post {
            active.remove(r)
            if (c != null) RecordService.update(c)
            // T-612 (S7-13): a recording that broke off says so at once
            val why = r.error
            if (c != null && why != null && !r.deleted) AppToast.show(c, Lang.tr("Aufnahme abgebrochen") + ": " + Lang.tr(RecordLogic.reasonText(RecordLogic.storedReason(why))) + " · " + r.title, long = true)
        }
    }

    private fun metaFile(f: File) = File(f.path.removeSuffix(".ts") + ".json")

    private fun writeMeta(f: File, r: Rec, running: Boolean) {
        runCatching {
            val o = JSONObject().put("ch", r.channel).put("chId", r.channelId).put("title", r.title)
                .put("start", r.startMs).put("end", if (running) 0L else System.currentTimeMillis()).put("bytes", r.bytes)
            if (!running) r.error?.let { o.put("err", RecordLogic.storedReason(it)) }   // T-612: new optional key
            // T-612: written beside the file first: on a full storage the info file of the start stays instead of an empty one
            val mf = metaFile(f)
            val tmp = File(mf.path + ".tmp")
            try {
                tmp.writeText(o.toString())
                if (!tmp.renameTo(mf)) mf.writeText(o.toString())
            } finally {
                tmp.delete()
            }
        }
    }

    /** #280: remembers in the recording's info file that a copy is in Google Drive (the key "drive" is new; nothing else changes). */
    fun markUploaded(f: File) {
        runCatching {
            val mf = metaFile(f)
            val o = if (mf.isFile) JSONObject(mf.readText()) else JSONObject()
            mf.writeText(o.put("drive", true).toString())
        }
    }

    /** Recordings on the chosen storage (and the others), newest first. */
    fun list(c: Context): List<RecFile> {
        val out = ArrayList<RecFile>()
        for (d in dirs(c)) {
            val files = d.listFiles { f -> f.isFile && f.name.endsWith(".ts") } ?: continue
            for (f in files) {
                val m = runCatching { JSONObject(metaFile(f).readText()) }.getOrNull()
                val own = active.firstOrNull { it.file == f }
                val running = own?.running == true
                val end = m?.takeIf { it.has("end") }?.optLong("end")
                out.add(RecFile(f, m?.optString("ch").orEmpty(), m?.optString("title")?.ifBlank { null } ?: f.name.removeSuffix(".ts"),
                    m?.optLong("start") ?: f.lastModified(), m?.optLong("end") ?: f.lastModified(), f.length(), running, m?.optBoolean("drive") == true,
                    RecordLogic.brokenReason(m?.optString("err"), end, own != null)))
            }
        }
        return out.sortedByDescending { it.startMs }
    }

    fun delete(c: Context, f: RecFile) {
        active.firstOrNull { it.file == f.file }?.let { it.deleted = true; stop(c, it) }
        removeFiles(f.file)
    }

    private fun removeFiles(f: File) {
        runCatching { f.delete() }
        runCatching { metaFile(f).delete() }
        runCatching { File(metaFile(f).path + ".tmp").delete() }
    }

    /** A recording as an entry to play (like a movie: seekable, progress is remembered). */
    fun itemOf(f: RecFile): Item = Item("rec:" + f.file.name.hashCode(), Kind.MOVIE, if (f.broken == null) f.title else f.title + " · " + Lang.tr("Abgebrochen"), null, fileUrl(f.file), null, "Aufnahmen")
}

/**
 * Keeps the app alive while a recording runs ("Recording in progress" notification). Without this service
 * Android could end the app in the background and the recording would break off.
 */
class RecordService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    private var lastStart = 0

    // T-575 (S7-02): CPU and Wi-Fi stay awake while something is recorded, also with the screen off. The service protects only the process.
    // One lock of each kind for all recordings, both let go by themselves after a time limit
    private var wake: PowerManager.WakeLock? = null
    private var wifi: WifiManager.WifiLock? = null
    private val main = Handler(Looper.getMainLooper())
    private val timeUp = Runnable { letSleep() }

    private fun keepAwake(ms: Long) {
        main.removeCallbacks(timeUp)
        main.postDelayed(timeUp, ms)
        runCatching {
            val l = wake ?: (applicationContext.getSystemService(Context.POWER_SERVICE) as PowerManager)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ipvio:recording").also { it.setReferenceCounted(false); wake = it }
            l.acquire(ms)
        }
        runCatching {
            @Suppress("DEPRECATION")   // the same kind as the player's (Media3)
            val l = wifi ?: (applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager)
                .createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "ipvio:recording").also { it.setReferenceCounted(false); wifi = it }
            l.acquire()
        }
    }

    private fun letSleep() {
        main.removeCallbacks(timeUp)
        runCatching { wake?.release() }
        runCatching { wifi?.release() }
    }

    override fun onCreate() {
        super.onCreate()
        live = this
    }

    override fun onDestroy() {
        if (live === this) live = null
        letSleep()
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStart = startId
        // A stopped recording may still copy its last part (RecordLogic.FINISH_MS): the service stays until it is done
        val open = Recorder.active.toList()
        val running = open.filter { it.running }.ifEmpty { open }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(CHANNEL, Lang.tr("Aufnahmen"), NotificationManager.IMPORTANCE_LOW))
        val text = running.joinToString(" · ") { it.channel + ": " + it.title }
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else @Suppress("DEPRECATION") Notification.Builder(this)
        val n = b.setSmallIcon(android.R.drawable.presence_video_online)
            .setContentTitle(Lang.tr("Aufnahme läuft"))
            .setContentText(text)
            .setOngoing(true)
            .build()
        // After startForegroundService() startForeground() must always follow – even if it ends right away again
        val ok = try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(ID, n)
            true
        } catch (e: Exception) {
            // Foreground not allowed: recording runs anyway as long as the app lives. T-575 (S7-09): but not this service, Android
            // ends an app whose service was started for the foreground and does not get there
            false
        }
        if (open.isEmpty() || !ok) stopNow() else keepAwake(RecordLogic.awakeMs(running.map { it.endAtMs }, System.currentTimeMillis()))
        return START_NOT_STICKY
    }

    private fun stopNow() {
        letSleep()
        runCatching { if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else @Suppress("DEPRECATION") stopForeground(true) }
        // T-575 (S7-05): only up to the last start seen here. A start on its way still comes to onStartCommand and ends there; ending
        // the service before its startForeground would end the app
        stopSelf(lastStart)
    }

    /** Android 15+: time limit for background data transfer reached – end immediately (otherwise the app crashes). */
    override fun onTimeout(startId: Int, fgsType: Int) {
        Recorder.breakOff(RecordLogic.TIME_LIMIT)
        stopNow()
    }

    companion object {
        private const val CHANNEL = "rec"
        private const val ID = 4711

        /** The service between onCreate and onDestroy. Main thread only. */
        private var live: RecordService? = null

        /**
         * Start or end the service to match the running recordings. T-575 (S7-05): it ends itself. When it is not there yet, its
         * onStartCommand finds nothing to do and ends it; `stopService` before that would end the app.
         */
        fun update(c: Context) {
            val i = Intent(c, RecordService::class.java)
            if (Recorder.active.any { it.running }) runCatching { if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i) }
            else if (Recorder.active.isEmpty()) live?.stopNow()
        }
    }
}
