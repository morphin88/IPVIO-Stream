package com.ipvio.stream

import android.content.Context
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** "Last modified" of Xtream series, saved per playlist when the list is downloaded (see [SeriesModLogic]). */
object SeriesMod {
    private const val PREFIX = "smod_"
    private const val EXT = ".tsv"
    /** Dates as read for what was shown then: [url] and [also], compared by reference, because [of] runs once per title. */
    private class Dates(val url: String?, val also: Set<Int>, val byKey: Map<String, Long>)
    @Volatile private var cache: Dates? = null
    @Volatile private var dir: File? = null
    /** T-606: a read that began before a change or a memory trim is not kept. */
    private val kept = DropStaleLogic()

    /** T-606: memory is low; the dates are read again when they are needed. */
    fun trim() = kept.drop { cache = null }

    private fun file(dir: File, playlistKey: Int) = File(dir, PREFIX + playlistKey + EXT)

    /** Called after a successful Xtream download; replaces the file of this playlist. */
    fun save(c: Context, playlistKey: Int, base: String, entries: List<Pair<String, Long>>) {
        runCatching {
            dir = c.filesDir
            StoredFileLogic.write(file(c.filesDir, playlistKey)) { it.write(SeriesModLogic.encode(base, entries).toByteArray()) }   // T-547
            trim()
        }
    }

    /** T-547: the playlist is deleted (or got another address): its dates go with it. */
    fun delete(c: Context, playlistKey: Int) {
        val f = file(c.filesDir, playlistKey)
        for (x in listOf(f, File(f.path + ".tmp"))) runCatching { x.delete() }
        trim()
    }

    fun init(c: Context) { if (dir == null) dir = c.filesDir }

    private fun all(): Map<String, Long> {
        val url = PlaylistStore.shownUrl
        val also = PlaylistStore.multi
        cache?.let { if (it.url === url && it.also === also) return it.byKey }
        val d = dir ?: return emptyMap()
        // The active playlist last: for a series name that two shown playlists have, its date counts
        val keys = url?.let { PlaylistStore.key(it) }?.let { (also - it) + it }
        val stamp = kept.stamp()
        val m = read(d, keys)
        kept.keep(stamp) { cache = Dates(url, also, m) }
        return m
    }

    /**
     * T-547: the dates of the playlists [keys] only. The file of a playlist that is not shown (or was deleted) would give its
     * date to a series of the same name. null = nothing is shown yet (a start from the database): every file, as before.
     */
    internal fun read(dir: File, keys: Collection<Int>?): Map<String, Long> {
        val m = ConcurrentHashMap<String, Long>()
        val files = keys?.map { file(dir, it) }?.filter { it.exists() }
            ?: dir.listFiles { f -> f.name.startsWith(PREFIX) && f.name.endsWith(EXT) }?.toList().orEmpty()
        for (f in files) runCatching { SeriesModLogic.decode(f.readText(), m) }
        return m
    }

    /**
     * Seconds of the last change of this series; 0 = unknown (not Xtream, or the list was loaded before this existed).
     * Lists loaded via the API carry the series ID; lists loaded via get.php are matched by name.
     */
    fun of(i: Item): Long {
        val m = all()
        val url = XtreamLogic.lazyUrls(i).firstOrNull()?.first
        if (url != null) XtreamLogic.parseLazy(url)?.let { (acct, sid) -> m[SeriesModLogic.key(acct.base, sid)]?.let { return it } }
        return m[SeriesModLogic.key(SeriesModLogic.BY_NAME, SeriesModLogic.nameKey(i.title))] ?: 0L
    }

    /**
     * Xtream login whose list came via get.php (series without IDs): fetch the provider's series list once in the
     * background and keep "last_modified" by name. Never blocks or breaks loading the playlist; errors are ignored.
     */
    fun fetchByName(c: Context, playlistKey: Int, api: XtreamApi, acct: XtreamLogic.Acct) {
        val app = c.applicationContext
        Thread {
            runCatching {
                val list = api.seriesLastModified(acct)
                if (list.isNotEmpty()) save(app, playlistKey, SeriesModLogic.BY_NAME, SeriesModLogic.byName(list))
            }
        }.apply { isDaemon = true; name = "series-mod" }.start()
    }
}
