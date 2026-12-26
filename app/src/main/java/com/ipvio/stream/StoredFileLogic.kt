package com.ipvio.stream

import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream

/**
 * T-547 (#367): replaces a stored file in one step, so a power cut leaves the old or the new content, never no file and never
 * a part of one. The new content goes to `<name>.tmp`, is written through to the storage, and only then takes the place of
 * the old file. Used for the stored lists and the small files next to them; names and formats are the callers' business.
 *
 * The sync waits for the storage (seconds for a large list on a slow box): call it on a background thread only.
 * No Android imports.
 */
object StoredFileLogic {
    /** Suffix of the get.php list that is kept aside while the same playlist is loaded through the API. */
    const val LIVE_ONLY = ".liveonly"

    private val LEFTOVERS = listOf(".m3u", ".part", ".info", ".tmp", LIVE_ONLY)

    /** True for a file that only a stopped load leaves behind (raw list, partial download, temporary file), of any playlist. */
    fun isLeftover(name: String): Boolean = name.startsWith("pl_") && LEFTOVERS.any { name.endsWith(it) }

    /**
     * Writes [target] anew with [body] (buffered, closed here). When [body] fails, the old file stays, the temporary file goes
     * and the error is passed on. Result as in [replace].
     */
    fun write(target: File, sync: Boolean = true, body: (OutputStream) -> Unit): Boolean {
        val tmp = File(target.path + ".tmp")
        try {
            BufferedOutputStream(FileOutputStream(tmp), 1 shl 16).use(body)
        } catch (e: Throwable) {
            tmp.delete()
            throw e
        }
        return replace(tmp, target, sync)
    }

    /**
     * Puts the finished file [tmp] in the place of [target]. false = not done: [target] is as it was and [tmp] is gone.
     * [sync] = false saves the wait for a file that may be lost in a power cut (it can then be empty, but the old one is not
     * deleted first).
     */
    fun replace(tmp: File, target: File, sync: Boolean = true): Boolean {
        try {
            // Opened for reading on purpose: opened for writing, a missing file would be created and an empty one put in place
            if (sync) FileInputStream(tmp).use { it.fd.sync() }
        } catch (e: IOException) {
            tmp.delete()
            return false
        }
        if (tmp.renameTo(target)) return true
        // Only when the storage refuses to replace a file: never while there is nothing to put in its place
        if (tmp.isFile) {
            target.delete()
            if (tmp.renameTo(target)) return true
            tmp.delete()
        }
        return false
    }
}
