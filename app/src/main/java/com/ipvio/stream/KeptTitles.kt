package com.ipvio.stream

import android.content.Context
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * T-511: titles of a Stalker portal that the app found later (search, other languages, scrolling a category) are only in
 * memory. One that the viewer played, marked as a favorite or put on My list was therefore missing from "Continue watching",
 * History and the lists after the next start. Those titles are kept in a small file next to the playlist
 * (`stalker_kept_<key>.bin`, the format of the stored list) and join the list again when it is shown.
 * All calls on a background thread.
 */
object KeptTitles {
    /** Most titles kept per playlist, the ones used last. */
    const val MAX = 500

    fun file(c: Context, url: String) = File(c.filesDir, "stalker_kept_" + PlaylistStore.key(url) + ".bin")

    /** [item] in front of [old], every title once, at most [max]. */
    fun with(old: List<Item>, item: Item, max: Int = MAX): List<Item> =
        (listOf(item) + old.filter { it.id != item.id }).take(max)

    /** The kept titles the active profile refers to ([refs]); the file holds those of every profile. */
    fun wanted(kept: List<Item>, refs: Set<String>): List<Item> = kept.filter { it.id in refs }

    @Synchronized fun add(c: Context, url: String, item: Item) {
        val old = read(c, url)
        if (old.firstOrNull() == item) return
        val f = file(c, url)
        val t = File(f.path + ".tmp")
        try {
            BufferedOutputStream(FileOutputStream(t)).use { PlaylistCacheIO.write(it, url, with(old, item), emptyList(), emptyMap()) }
            if (!t.renameTo(f)) { f.delete(); t.renameTo(f) }
        } catch (e: Exception) {
            t.delete()
            Diag.note("Title found on the portal not kept: " + e.javaClass.simpleName)
        }
    }

    @Synchronized fun read(c: Context, url: String): List<Item> {
        val f = file(c, url)
        if (!f.exists()) return emptyList()
        return try {
            BufferedInputStream(FileInputStream(f)).use { PlaylistCacheIO.read(it, url, emptySet()) }?.items.orEmpty()
        } catch (e: Exception) {
            f.delete()   // damaged
            Diag.note("Kept portal titles not readable: " + e.javaClass.simpleName)
            emptyList()
        }
    }
}
