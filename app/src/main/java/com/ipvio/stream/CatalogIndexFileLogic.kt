package com.ipvio.stream

import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.util.zip.GZIPOutputStream

/**
 * T-572 (S5-06): writes to the end of the portal title index [f] (see [CatalogIndex]), one gzip member per [append]. A write that
 * fails (storage full) leaves the file as it was: a half-written member would hide every title written after it. The caller keeps
 * the lines and tries again, and saves nothing as read until then. Plain Java, no Android.
 */
class CatalogIndexFileLogic(private val f: File, private val open: (File) -> OutputStream = { FileOutputStream(it, true) }) {
    /** Length of the file before the write that failed; -1 = the last write was good. */
    private var whole = -1L

    /** The last write failed and was not repeated with success yet. */
    val stuck: Boolean get() = whole >= 0

    /** Adds [lines] (empty ones are left out). false = nothing was added. */
    fun append(lines: Sequence<String>): Boolean {
        val from = if (whole >= 0) whole else f.length()
        val ok = runCatching {
            cut(from)   // only when an earlier cut did not work
            open(f).use { o ->
                GZIPOutputStream(o).bufferedWriter(Charsets.UTF_8).use { w -> lines.forEach { if (it.isNotEmpty()) { w.write(it); w.write("\n") } } }
            }
        }.isSuccess
        if (!ok) runCatching { cut(from) }
        whole = if (ok) -1L else from
        return ok
    }

    private fun cut(to: Long) { if (f.length() > to) RandomAccessFile(f, "rw").use { it.setLength(to) } }
}
