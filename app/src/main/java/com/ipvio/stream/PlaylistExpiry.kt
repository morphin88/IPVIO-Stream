package com.ipvio.stream

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * T-210: optional end date per playlist, stored in the "ipvio" preferences under the playlist key (like the backup servers).
 * It travels with the playlist in transfers and sync (see [PlaylistStore.exportLists]). A daily background job sends an
 * Android notification 7 days, 1 day and on the day before the end, and once when it has ended ([PlaylistExpiryLogic]).
 */
object PlaylistExpiry {
    private const val DAY_KEY = "pl_expiry_day_"
    private const val SENT_KEY = "pl_expiry_sent_"
    private const val CHANNEL = "ipvio_expiry"
    private const val NAME = "playlist_expiry"

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("ipvio", Context.MODE_PRIVATE)
    private fun dayKey(url: String) = DAY_KEY + PlaylistStore.key(url)
    private fun sentKey(url: String) = SENT_KEY + PlaylistStore.key(url)

    /** Stored end date of a playlist as a day number, or null when none is set. */
    fun get(c: Context, url: String): Long? {
        val p = prefs(c)
        val k = dayKey(url)
        return if (p.contains(k)) p.getLong(k, 0L).takeIf { PlaylistExpiryLogic.valid(it) } else null
    }

    /** Sets or clears the end date. A new date starts the reminders again. Scheduling is done by [apply]. */
    fun set(c: Context, url: String, day: Long?) {
        val e = prefs(c).edit()
        if (day != null && PlaylistExpiryLogic.valid(day)) e.putLong(dayKey(url), day) else e.remove(dayKey(url))
        e.remove(sentKey(url)).apply()
    }

    /** The playlist was re-addressed: the end date moves to the new address (see [PlaylistStore.replaceAddress]). */
    fun move(c: Context, old: String, new: String) {
        val day = get(c, old)
        prefs(c).edit().remove(dayKey(old)).remove(sentKey(old)).apply()
        set(c, new, day)
    }

    /** The playlist was removed. */
    fun clear(c: Context, url: String) {
        prefs(c).edit().remove(dayKey(url)).remove(sentKey(url)).apply()
    }

    /** Today's local day number. */
    fun today(): Long {
        val now = System.currentTimeMillis()
        return PlaylistExpiryLogic.dayOf(now, TimeZone.getDefault().getOffset(now).toLong())
    }

    /** The date as the device shows it (the stored day is a UTC calendar date, so it is formatted in UTC). */
    fun format(day: Long): String =
        DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date(day * PlaylistExpiryLogic.DAY_MS))

    /** Sets up the daily job when at least one playlist has an end date; otherwise it is cancelled. */
    fun apply(c: Context) {
        try {
            val wm = WorkManager.getInstance(c.applicationContext)
            if (prefs(c).all.keys.any { it.startsWith(DAY_KEY) }) {
                wm.enqueueUniquePeriodicWork(
                    NAME, ExistingPeriodicWorkPolicy.KEEP,
                    PeriodicWorkRequestBuilder<PlaylistExpiryWorker>(24, TimeUnit.HOURS).build()
                )
            } else wm.cancelUniqueWork(NAME)
        } catch (e: Exception) {
        }
    }

    /** One pass over all playlists: sends the due reminders and remembers the step that was sent. */
    fun checkAll(c: Context) {
        val today = today()
        for (url in PlaylistStore.allUrls(c)) {
            val day = get(c, url) ?: continue
            val left = PlaylistExpiryLogic.daysLeft(day, today)
            val sent = prefs(c).getInt(sentKey(url), PlaylistExpiryLogic.NONE)
            // S4-22: without the notification permission it is not stored as sent
            val step = ExpiryMarkLogic.send(left, sent) { notify(c, url, left) } ?: continue
            prefs(c).edit().putInt(sentKey(url), step).apply()
        }
    }

    /** True when the notification was handed to the system. */
    private fun notify(c: Context, url: String, left: Long): Boolean {
        return runCatching {
            val nm = c.getSystemService(NotificationManager::class.java) ?: return false
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(
                NotificationChannel(CHANNEL, Lang.tr("Playlist-Ablauf"), NotificationManager.IMPORTANCE_DEFAULT)
            )
            if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
            val name = PlaylistStore.lists.firstOrNull { it.url == url }?.name ?: PlaylistStore.hostOf(url)
            val open = Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val pi = PendingIntent.getActivity(c, url.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            @Suppress("DEPRECATION")
            val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, CHANNEL) else Notification.Builder(c)
            val note = b.setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(name)
                .setContentText(Lang.tr(text(left)).replace("{0}", left.toString()))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            nm.notify(("expiry:" + url).hashCode(), note)
        }.isSuccess
    }

    /** Notification text (German keys, see TRANSLATION-QUEUE). */
    private fun text(left: Long): String = when {
        left < 0L -> "Abgelaufen"
        left == 0L -> "Läuft heute ab"
        left == 1L -> "Läuft morgen ab"
        else -> "Läuft in {0} Tagen ab"
    }
}

/** Daily check of the playlist end dates (T-210). Local data only, no network. */
class PlaylistExpiryWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        PlaylistExpiry.checkAll(applicationContext)
        return Result.success()
    }
}
