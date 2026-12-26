package com.ipvio.stream

import java.io.File
import java.io.FileInputStream

/**
 * T-570: makes the packed search keys of a playlist database (`pl_<key>.keys`, [SearchKeysLogic]) again when the stored file
 * cannot be used (older version, missing, damaged). A search starts this, and a load may write the next database of the same
 * playlist in the same minutes. So a rebuild has its own temporary files, only one runs at a time, and its file takes the place
 * of the stored one only while its database is still in use. No Android imports.
 */
object KeysRebuildLogic {
    /** Pause after a failed rebuild. Without it every search (every pause while typing) reads all titles of the playlist again. */
    const val RETRY_MS = 5 * 60_000L

    /** May a search try a rebuild? [failedAt] = when the last one for this open database failed, null = none failed. */
    fun mayTry(failedAt: Long?, now: Long): Boolean = failedAt == null || now - failedAt >= RETRY_MS

    /** The temporary names are fixed, so two rebuilds must never run at once (a replaced database can still finish its own). */
    private val oneAtATime = Any()

    /**
     * Writes the key file [keys] with [stamp]. [titles] hands over every movie and series (kind code, row number, title) in row
     * order. [whileOpen] runs its argument only when the database was not closed meanwhile, and keeps it open for that long: a
     * load closes the old database before it puts its new key file in place, so old keys never replace new ones, and a deleted
     * playlist gets no key file back. [failed] gets the error. True = a usable file is in place.
     */
    fun rebuild(
        keys: File, stamp: Long, titles: (add: (Int, Int, String) -> Unit) -> Unit,
        whileOpen: (() -> Boolean) -> Boolean, failed: (Exception) -> Unit
    ): Boolean = synchronized(oneAtATime) {
        // Made while this one waited: nothing left to do
        if (SearchKeysLogic.open(keys, stamp, mapped = true) != null) return true
        val tmp = SearchKeysLogic.rebuildTmp(keys)
        try {
            val w = SearchKeysLogic.Writer(tmp)
            try {
                titles(w::add)
                w.finish(stamp)
            } catch (e: Throwable) {
                w.abort()
                throw e
            }
            // Written through before the lock is taken: a load that is about to replace the database waits for the rename only
            FileInputStream(tmp).use { it.fd.sync() }
            whileOpen { StoredFileLogic.replace(tmp, keys, sync = false) }
        } catch (e: Exception) {
            failed(e)
            false
        } finally {
            for (f in SearchKeysLogic.Writer.filesOf(tmp)) f.delete()
        }
    }
}
