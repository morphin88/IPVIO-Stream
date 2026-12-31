package com.ipvio.stream

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * T-707 (#616): planned recordings ([PlannedRecLogic]). Stored on this device only, with the stream address encrypted;
 * never part of a backup. An exact alarm starts the existing [Recorder].
 */
object PlannedRecordings {
    private const val PREFS = "ipvio_plannedrec"
    val list = mutableStateListOf<PlannedRecLogic.Entry>()
    /** The show the dialog "Record" is open for. */
    var asking by mutableStateOf<Pair<Item, EpgEntry>?>(null)
    private var inited = false

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @Synchronized fun init(c: Context) {
        if (inited) return
        inited = true
        list.addAll(PlannedRecLogic.decode(prefs(c).getString("l", "")))
    }

    private fun save(c: Context, next: List<PlannedRecLogic.Entry>) {
        list.clear()
        list.addAll(next)
        prefs(c).edit().putString("l", PlannedRecLogic.encode(next)).apply()
    }

    fun isPlanned(chId: String, start: Long): Boolean = list.any { it.chId == chId && it.start == start && it.state == PlannedRecLogic.State.PLANNED }

    /** Plans [show] of [ch]. False when the address cannot be stored encrypted on this device. */
    @Synchronized fun plan(c: Context, ch: Item, show: EpgEntry, before: Int, after: Int): Boolean {
        init(c)
        val url = Secrets.encrypt(ch.url)?.takeIf { it != ch.url } ?: return false
        save(c, PlannedRecLogic.add(list.toList(), PlannedRecLogic.Entry(ch.id, ch.title, show.title.ifBlank { ch.title }, show.start, show.end, before, after, url)))
        schedule(c)
        return true
    }

    /** Removes the entry; a recording that runs for it is stopped. */
    @Synchronized fun cancel(c: Context, e: PlannedRecLogic.Entry) {
        init(c)
        if (e.state == PlannedRecLogic.State.STARTED) Recorder.stopPlanned(c, e.chId, e.until * 1000)
        save(c, list.filter { it.key != e.key })
        schedule(c)
    }

    /** Starts what is due, drops what is over and sets the next alarm. */
    @Synchronized fun schedule(c: Context) {
        init(c)
        val app = c.applicationContext
        val now = System.currentTimeMillis() / 1000
        var next = PlannedRecLogic.tidy(list.toList(), now)
        for (e in PlannedRecLogic.due(next, now)) {
            val state = if (start(app, e)) PlannedRecLogic.State.STARTED else PlannedRecLogic.State.FAILED
            next = next.map { if (it.key == e.key) it.copy(state = state) else it }
        }
        if (next != list.toList()) save(app, next)
        val am = app.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(app, 4712, Intent(app, PlannedRecordingReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val at = PlannedRecLogic.nextAlarm(next, now)
        if (at == null) { am.cancel(pi); return }
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at * 1000, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at * 1000, pi)
        } catch (e: SecurityException) {
            runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at * 1000, pi) }
        }
    }

    private fun start(app: Context, e: PlannedRecLogic.Entry): Boolean = try {
        val url = Secrets.decrypt(e.url)
        LiveSettings.init(app)
        Recorder.attach(app)
        val tap = if (url == null) null else LiveTaps.open(app, url)
        if (tap == null || url == null) false
        else try {
            val item = Item(e.chId, Kind.LIVE, e.channel, null, url, null, "")
            Recorder.start(app, item, EpgEntry(e.title, "", e.begin, e.until), tap, endAtMs = e.until * 1000) != null
        } finally {
            tap.release()
        }
    } catch (ex: Exception) {
        Diag.note("Recording: planned start failed (" + ex.javaClass.simpleName + ")")
        false
    }
}

class PlannedRecordingReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        runCatching { General.init(c) }   // the language of the notification
        runCatching { PlannedRecordings.schedule(c) }
    }
}
