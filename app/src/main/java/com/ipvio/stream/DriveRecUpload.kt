package com.ipvio.stream

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.os.Build
import androidx.compose.runtime.mutableStateMapOf
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

/**
 * Issue #280: a finished recording is copied to Google Drive (folder "IPVIO Stream Sync"). The recording stays on the device; it is
 * never deleted by this feature. Only on a connection that is not metered. One job per file.
 *
 * T-624: a long copy runs in the foreground with a notification, otherwise Android stops it after about 10 minutes. When the
 * foreground is refused, it runs as before as ordinary work.
 */
class DriveRecUploadWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext
        DriveSync.init(c)
        val path = inputData.getString("path") ?: return Result.success()
        val file = File(path)
        if (!DriveSync.available() || !DriveSync.connected || !file.isFile) return Result.success()
        val rec = Recorder.list(c).firstOrNull { it.file == file }
        if (rec == null || rec.running || rec.uploaded) return Result.success()
        if (NetGate.blocked) return Result.retry()   // T-737: later, as without a network
        DriveRecUpload.progress[path] = 0
        try {
            val foreground = goForeground(c, path, rec.title)
            val metered = c.getSystemService(ConnectivityManager::class.java)
            val r = DriveSync.uploadFile(
                c, file, DriveLogic.recordingName(rec.title, rec.startMs),
                stop = { DriveRecUploadLogic.stopForNetwork(foreground, metered?.isActiveNetworkMetered == true) },
                onDone = {
                    Recorder.markUploaded(file)
                    DriveRecUpload.lastError = ""
                }
            ) { done, total -> DriveRecUpload.progress[path] = (done * 100 / total).toInt() }
            return r.fold({ Result.success() }, { e ->
                if (e is CancellationException) return@fold Result.retry()
                val net = (e as? DriveSync.DriveException)?.reason == DriveSync.Reason.NETWORK
                if (DriveLogic.autoRetry(net, runAttemptCount)) Result.retry()
                else {
                    DriveRecUpload.lastError = (e as? DriveSync.DriveException)?.let { "${it.reason} ${it.code}".trim() } ?: e.javaClass.simpleName
                    Result.success()
                }
            })
        } finally {
            DriveRecUpload.progress.remove(path)
        }
    }

    /** True when the work was moved to the foreground; false when Android does not allow it (the copy then runs anyway). */
    private suspend fun goForeground(c: Context, path: String, title: String): Boolean = try {
        runCatching { General.init(c) }   // the chosen language, when no screen of the app was opened in this process
        if (Build.VERSION.SDK_INT >= 26) c.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, Lang.tr("Aufnahmen"), NotificationManager.IMPORTANCE_LOW))
        val open = Intent(c, AppActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        @Suppress("DEPRECATION")
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, CHANNEL) else Notification.Builder(c)
        val n = b.setSmallIcon(android.R.drawable.stat_sys_upload)
            .setContentTitle(Lang.tr("Aufnahme wird nach Google Drive kopiert"))
            .setContentText(title)
            .setContentIntent(PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            .setOngoing(true)
            .build()
        val id = DriveRecUploadLogic.notificationId(path)
        setForeground(
            if (Build.VERSION.SDK_INT >= 29) ForegroundInfo(id, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else ForegroundInfo(id, n)
        )
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Diag.note("Drive upload of a recording: no foreground (${e.javaClass.simpleName})")
        false
    }

    private companion object {
        const val CHANNEL = "rec"   // the channel of the recordings (Recorder.kt)
    }
}

object DriveRecUpload {
    /** Percent sent per file path while an upload runs (for the recordings list). */
    val progress = mutableStateMapOf<String, Int>()
    @Volatile var lastError: String = ""

    /** Queues the upload of [file] (once per file). */
    fun enqueue(c: Context, file: File) {
        try {
            val req = OneTimeWorkRequestBuilder<DriveRecUploadWorker>()
                .setInputData(Data.Builder().putString("path", file.path).build())
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build())
                .build()
            WorkManager.getInstance(c.applicationContext).enqueueUniqueWork("rec_upload_" + file.path.hashCode(), ExistingWorkPolicy.KEEP, req)
            progress[file.path] = 0
        } catch (e: Exception) {
        }
    }
}
