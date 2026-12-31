package com.ipvio.stream

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

/**
 * T-710 (#623): finished recordings are copied to a WebDAV folder on the user's own NAS or PC. The recording stays on the
 * device. The password is stored encrypted; nothing of this is in a backup.
 */
object WebDav {
    private const val PREFS = "ipvio_webdav"

    class Target(val folder: String, val user: String, val password: String) {
        val authorization: String? get() = if (user.isEmpty()) null else Credentials.basic(user, password, Charsets.UTF_8)
    }

    /** Percent sent per file path while a copy runs. */
    val progress = mutableStateMapOf<String, Int>()
    var lastError = mutableStateOf("")

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun folder(c: Context): String = prefs(c).getString("folder", "").orEmpty()
    fun user(c: Context): String = prefs(c).getString("user", "").orEmpty()

    fun target(c: Context): Target? {
        val folder = folder(c).ifEmpty { return null }
        val sealed = prefs(c).getString("pass", "").orEmpty()
        val password = if (sealed.isEmpty()) "" else Secrets.decrypt(sealed) ?: return null
        return Target(folder, user(c), password)
    }

    fun auto(c: Context): Boolean = prefs(c).getBoolean("auto", false)
    fun setAuto(c: Context, v: Boolean) { prefs(c).edit().putBoolean("auto", v).apply() }

    fun isCopied(c: Context, file: File): Boolean = file.path in prefs(c).getStringSet("done", emptySet()).orEmpty()

    private fun markCopied(c: Context, file: File) {
        val done = prefs(c).getStringSet("done", emptySet()).orEmpty().filter { File(it).isFile } + file.path
        prefs(c).edit().putStringSet("done", done.toSet()).apply()
    }

    fun clear(c: Context) { prefs(c).edit().clear().apply() }

    enum class Saved { OK, BAD_ADDRESS, REFUSED, UNREACHABLE, NO_KEYSTORE }

    /** Checks the folder with the login and stores it when it answers. An empty password keeps the stored one of the same user. */
    suspend fun save(c: Context, typed: String, user: String, password: String): Saved = withContext(Dispatchers.IO) {
        val folder = WebDavLogic.folder(typed) ?: return@withContext Saved.BAD_ADDRESS
        val pass = password.ifEmpty { target(c)?.takeIf { it.user == user }?.password.orEmpty() }
        val sealed = if (pass.isEmpty()) "" else Secrets.encrypt(pass) ?: return@withContext Saved.NO_KEYSTORE
        try {
            val request = Request.Builder().url(folder).method("PROPFIND", null).header("Depth", "0")
            Target(folder, user, pass).authorization?.let { request.header("Authorization", it) }
            val code = Net.base.newCall(request.build()).execute().use { it.code }
            when {
                code == 401 || code == 403 -> Saved.REFUSED
                !WebDavLogic.reachable(code) -> Saved.UNREACHABLE
                else -> {
                    prefs(c).edit().putString("folder", folder).putString("user", user).putString("pass", sealed).apply()
                    lastError.value = ""
                    Saved.OK
                }
            }
        } catch (e: IllegalArgumentException) {
            Saved.BAD_ADDRESS
        } catch (e: java.io.IOException) {
            Saved.UNREACHABLE
        }
    }

    /** Queues the copy of [file] (once per file). */
    fun enqueue(c: Context, file: File) {
        runCatching {
            val request = OneTimeWorkRequestBuilder<WebDavWorker>()
                .setInputData(Data.Builder().putString("path", file.path).build())
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build())
                .build()
            WorkManager.getInstance(c.applicationContext).enqueueUniqueWork("webdav_" + file.path.hashCode(), ExistingWorkPolicy.KEEP, request)
            progress[file.path] = 0
        }
    }

    internal fun copied(c: Context, file: File) {
        markCopied(c, file)
        lastError.value = ""
    }
}

class WebDavWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val c = applicationContext
        val path = inputData.getString("path") ?: return@withContext Result.success()
        val file = File(path)
        val target = WebDav.target(c)
        if (target == null || !file.isFile) return@withContext Result.success()
        val rec = Recorder.list(c).firstOrNull { it.file == file }
        if (rec == null || rec.running) return@withContext Result.success()
        // T-737: a folder on the own network stays reachable; anything else waits
        if (NetGate.blocks(target.folder.toHttpUrlOrNull()?.host)) return@withContext Result.retry()
        WebDav.progress[path] = 0
        var code = 0
        try {
            foreground(c, path, rec.title)
            val body = file.asRequestBody("video/mp2t".toMediaType())
            val request = Request.Builder().url(WebDavLogic.fileUrl(target.folder, file.name)).put(body)
            target.authorization?.let { request.header("Authorization", it) }
            val call = Net.withTimeouts(20, 120).newBuilder().writeTimeout(120, java.util.concurrent.TimeUnit.SECONDS).build().newCall(request.build())
            code = call.execute().use { it.code }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Diag.note("Recording: copy to the network folder failed (${e.javaClass.simpleName})")
        } finally {
            WebDav.progress.remove(path)
        }
        when {
            WebDavLogic.stored(code) -> { WebDav.copied(c, file); Result.success() }
            WebDavLogic.retry(code, runAttemptCount) -> Result.retry()
            else -> { WebDav.lastError.value = if (code == 0) "Server nicht erreichbar" else "HTTP $code"; Result.success() }
        }
    }

    /** A long copy is stopped after about 10 minutes without it; a refusal of Android is no error. */
    private suspend fun foreground(c: Context, path: String, title: String) {
        try {
            runCatching { General.init(c) }
            if (Build.VERSION.SDK_INT >= 26) c.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(NotificationChannel("rec", Lang.tr("Aufnahmen"), NotificationManager.IMPORTANCE_LOW))
            @Suppress("DEPRECATION")
            val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, "rec") else Notification.Builder(c)
            val n = b.setSmallIcon(android.R.drawable.stat_sys_upload)
                .setContentTitle(Lang.tr("Aufnahme wird auf die Netzwerkfreigabe kopiert"))
                .setContentText(title)
                .setOngoing(true)
                .build()
            val id = DriveRecUploadLogic.notificationId("webdav:$path")
            setForeground(if (Build.VERSION.SDK_INT >= 29) ForegroundInfo(id, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else ForegroundInfo(id, n))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Diag.note("Recording: copy without foreground (${e.javaClass.simpleName})")
        }
    }
}
