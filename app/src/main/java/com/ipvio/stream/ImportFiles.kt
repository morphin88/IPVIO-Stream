package com.ipvio.stream

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

/**
 * Playlist files from the device or phone (round 20): are copied into the app folder "imports" and then loaded like a
 * playlist address ("file://…"). Only real M3U files are accepted.
 */
object ImportFiles {
    fun dir(c: Context): File = File(c.filesDir, "imports").also { it.mkdirs() }
    fun tmpDir(c: Context): File = File(c.cacheDir, "upload").also { it.mkdirs() }

    private fun safeName(raw: String): String {
        val base = raw.substringAfterLast('/').substringBeforeLast('.').replace(Regex("""[^\p{L}\p{N} ._-]"""), "_").trim().take(60)
        return (base.ifBlank { "Playlist" }) + "_" + (System.currentTimeMillis() % 100000) + ".m3u"
    }

    /** Check and accept the file; returns: address to load, or null. */
    fun save(c: Context, name: String, src: File): String? {
        if (!src.exists() || src.length() < 8) return null
        val head = runCatching { src.inputStream().use { s -> val b = ByteArray(512); val n = s.read(b); if (n > 0) String(b, 0, n, Charsets.UTF_8) else "" } }.getOrDefault("")
        if (!XtreamLogic.looksLikeM3u(head)) return null
        removeLeftCopies(c)
        val dst = File(dir(c), safeName(name))
        if (!src.renameTo(dst)) { runCatching { src.copyTo(dst, overwrite = true) }.getOrElse { return null } }
        return Uri.fromFile(dst).toString().also { copies.made(it, System.currentTimeMillis()) }
    }

    /** Copies made since the app started that have not been a playlist. */
    private val copies = PlaylistFormLogic.Copies()

    /** S16-18: [url] is stored as a playlist: its copy is not cleaned up any more. */
    fun becamePlaylist(url: String) = copies.becamePlaylist(url)

    /**
     * S16-18: a cancelled or failed load left its copy (up to 400 MB) for good. Only copies of this run are looked at: an
     * older file may be named by a stored list that cannot be read, or by the state "Undo last restore" goes back to.
     */
    private fun removeLeftCopies(c: Context) {
        if (copies.isEmpty) return
        runCatching {
            for (u in copies.sweep(PlaylistStore.allUrls(c).toSet(), PlaylistStore.loadingUrls(c), System.currentTimeMillis()))
                File(java.net.URI(u)).delete()
        }
    }

    /**
     * S16-17: the name of a picked file as the provider shows it. The last part of the address is only a number for the
     * system's Downloads folder ("msf:123"); it is used when the provider gives no name. Background thread.
     */
    fun displayName(c: Context, uri: Uri): String? = runCatching {
        c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { q -> if (q.moveToFirst()) q.getString(0) else null }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment

    /** Accept a file from the device's file picker. */
    fun fromUri(c: Context, uri: Uri): String? {
        val tmp = File(tmpDir(c), "pick_" + System.currentTimeMillis())
        return try {
            c.contentResolver.openInputStream(uri)?.use { ins -> tmp.outputStream().use { ins.copyTo(it) } } ?: return null
            save(c, displayName(c, uri) ?: "Playlist", tmp)
        } catch (e: Exception) {
            null
        } finally {
            tmp.delete()
        }
    }

    /** Crash report as text for the phone page. */
    fun crashText(c: Context): String? {
        val l = CrashLog.last(c) ?: return null
        return l.first + "\n\n" + java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.ROOT).format(java.util.Date(l.second)) +
            "\nIPVIO Stream " + AppUpdate.currentName(c) + " · Android " + android.os.Build.VERSION.RELEASE + " · " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL
    }
}
