package com.ipvio.stream

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Issue #279: the backup to Google Drive once a day in the background, same content and file as "Back up to Drive now".
 * Off by default. Runs only on a connection that is not metered (Wi-Fi or LAN). Playlists and API keys are included only when
 * the user has saved a sync password (the same rule as the button).
 */
class DriveBackupWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext
        DriveSync.init(c)
        if (!DriveSync.available() || !DriveSync.connected || !DriveSync.autoBackup(c)) return Result.success()
        if (NetGate.blocked) return Result.retry()   // T-737: later, as without a network
        val pass = DriveSync.passphrase(c)?.takeIf { SyncLogic.validPassphrase(it) }
        val text = withContext(Dispatchers.IO) { Backup.exportSync(c, pass) }
        if (text == null) { DriveSync.setAutoError(c, "Backup could not be created"); return Result.success() }
        return DriveSync.upload(c, text).fold({
            DriveSync.setAutoError(c, "")
            Result.success()
        }, { e ->
            val net = (e as? DriveSync.DriveException)?.reason == DriveSync.Reason.NETWORK
            if (DriveLogic.autoRetry(net, runAttemptCount)) Result.retry()
            else {
                DriveSync.setAutoError(c, (e as? DriveSync.DriveException)?.let { "${it.reason} ${it.code}".trim() } ?: e.javaClass.simpleName)
                Result.success()
            }
        })
    }
}

object DriveAutoBackup {
    private const val NAME = "drive_auto_backup"

    /** Sets up or removes the daily job to match the setting. Safe to call at every start and after a change. */
    fun apply(c: Context) {
        try {
            val wm = WorkManager.getInstance(c.applicationContext)
            if (DriveSync.available() && DriveSync.autoBackup(c)) {
                val req = PeriodicWorkRequestBuilder<DriveBackupWorker>(24, TimeUnit.HOURS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build())
                    .build()
                wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
            } else wm.cancelUniqueWork(NAME)
        } catch (e: Exception) {
        }
    }
}
