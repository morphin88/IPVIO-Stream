package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.io.File

/**
 * Issue #280: a finished recording is copied to Google Drive (folder "IPVIO Stream Sync"). The recording stays on the device; it is
 * never deleted by this feature. Only on a connection that is not metered. One job per file.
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
        DriveRecUpload.progress[path] = 0
        val r = DriveSync.uploadFile(c, file, DriveLogic.recordingName(rec.title, rec.startMs)) { done, total ->
            DriveRecUpload.progress[path] = (done * 100 / total).toInt()
        }
        DriveRecUpload.progress.remove(path)
        return r.fold({
            Recorder.markUploaded(file)
            DriveRecUpload.lastError = ""
            Result.success()
        }, { e ->
            val net = (e as? DriveSync.DriveException)?.reason == DriveSync.Reason.NETWORK
            if (DriveLogic.autoRetry(net, runAttemptCount)) Result.retry()
            else {
                DriveRecUpload.lastError = (e as? DriveSync.DriveException)?.let { "${it.reason} ${it.code}".trim() } ?: e.javaClass.simpleName
                Result.success()
            }
        })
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
