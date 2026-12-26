package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream

/**
 * T-632: the stored new channels of each playlist (`pl_<key>.newch`, hashes only, see [NewChannelsLogic]). Not part of any
 * backup. Updated only after a freshly downloaded list was stored.
 */
object NewChannels {
    /** Raised when the stored marks change (Live TV reads them again). */
    var version by mutableIntStateOf(0)
        private set
    private val memo = HashMap<String, Map<Long, Long>>()
    private var changes = 0

    fun file(c: Context, url: String) = File(c.filesDir, "pl_" + PlaylistStore.key(url) + ".newch")

    /** Background thread. A failure leaves the old state; it never fails the load. */
    @Synchronized fun commit(c: Context, url: String, got: NewChannelsLogic.Collector, scope: Long) {
        try {
            val f = file(c, url)
            val prev = if (f.exists()) runCatching { BufferedInputStream(FileInputStream(f), 1 shl 16).use { NewChannelsLogic.read(it) } }.getOrNull() else null
            val next = NewChannelsLogic.apply(prev, got, scope, System.currentTimeMillis()) ?: return
            if (!StoredFileLogic.write(f) { NewChannelsLogic.write(it, next) }) return
            changed()
        } catch (e: Exception) {
            Diag.note("New channels: not stored (" + e.javaClass.simpleName + ")")
        } catch (e: OutOfMemoryError) {
            Diag.note("New channels: not stored (OutOfMemoryError)")
        } finally {
            got.clear()
        }
    }

    /**
     * The channels of [live] that are new now, in their order, without the ones in a hidden category. [urls] = the playlist
     * address by source number. Background thread.
     */
    fun pick(c: Context, live: List<Item>, urls: List<String>, hidden: Set<String>): List<Item> {
        val keys = urls.map { current(c, it) }
        if (keys.all { it.isEmpty() }) return emptyList()
        return live.filter { it.group !in hidden && keys.getOrNull(it.src)?.let { k -> k.isNotEmpty() && NewChannelsLogic.nameKey(it.title) in k } == true }
    }

    /** Name keys of the channels of [url] that are new now. Background thread. */
    @Synchronized private fun current(c: Context, url: String): Set<Long> {
        val marks = memo.getOrPut(url) {
            runCatching { file(c, url).takeIf { it.exists() }?.let { f -> BufferedInputStream(FileInputStream(f), 1 shl 14).use { NewChannelsLogic.readMarks(it) } } }
                .getOrNull() ?: emptyMap()
        }
        return NewChannelsLogic.current(marks, System.currentTimeMillis())
    }

    /** The address of a playlist changes: its state goes along, so the new address is compared with the old list. */
    @Synchronized fun carry(c: Context, from: String, to: String) {
        runCatching { file(c, from).takeIf { it.exists() }?.copyTo(file(c, to), overwrite = true) }
        changed()
    }

    @Synchronized fun delete(c: Context, url: String) {
        runCatching { file(c, url).delete(); File(file(c, url).path + ".tmp").delete() }
        changed()
    }

    private fun changed() {
        memo.clear()
        changes++
        version = changes
    }
}
