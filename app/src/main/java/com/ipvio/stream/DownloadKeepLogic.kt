package com.ipvio.stream

import java.io.File

/** T-592: rules that keep downloaded files: when a folder may be moved, what a repeat may drop, the own list after a start. Pure, no Android imports. */
object DownloadKeepLogic {
    /** The engine marks each of its folders with one empty file `<id>.uid`. It deletes every file its index does not list under that id. */
    private fun ids(dir: File): List<File> = dir.listFiles { f: File -> f.isFile && f.name.endsWith(".uid") }?.toList().orEmpty()

    /**
     * Prepares [to] for the files of [from]; false = the move must not happen. The copied folder needs exactly the id of [from]: with a second
     * one the engine may open it under the wrong id and delete all files. An id without files (the app was started once without the storage
     * card) is removed. Files under another id are other downloads: they stay, and nothing is moved. Files under the same id, or without
     * one, were left by a move that was cut off; they are written again.
     */
    fun prepareTarget(from: File, to: File): Boolean {
        val own = ids(from).singleOrNull()?.name ?: return false   // none: the storage is not there
        val others = ids(to).filter { it.name != own }
        if (others.isEmpty()) return true
        if (DownloadMoveLogic.filesOf(to).any { !it.name.endsWith(".uid") }) return false
        return others.all { it.delete() }
    }

    /**
     * The id goes last: a copy that is cut off has none then. With the id but without all files, an engine opened there would drop the missing
     * files from the index both folders share, and delete them at the old place afterwards.
     */
    fun copyOrder(files: List<File>): List<File> = files.sortedBy { it.name.endsWith(".uid") }

    /** The id goes first when a folder is deleted, for the same reason as in [copyOrder]. */
    fun dropId(dir: File) = ids(dir).forEach { it.delete() }

    /** Path and size of [files] below [dir]: the same before and after a copy = nothing was written or removed meanwhile. */
    fun sizes(dir: File, files: List<File>): Map<String, Long> = files.associate { it.relativeTo(dir).path to it.length() }

    /**
     * True when "Retry" may go on with the part that is there: a single file, unless the server refused to go on at that place (416).
     * A stored HLS or DASH playlist can be out of date, so those start again.
     */
    fun keepsPart(url: String, httpCode: Int?): Boolean = httpCode != 416 && !HlsLogic.isHls(url) && !DownloadLogic.isDash(url)

    /** The own list with all [finished] ones of the engine, as if they had been added one by one. */
    fun withFinished(list: List<DoneListLogic.Item>, finished: List<DoneListLogic.Item>): List<DoneListLogic.Item> {
        val ids = finished.mapTo(HashSet()) { it.id }
        return list.filter { it.id !in ids } + finished
    }
}
