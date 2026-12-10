package com.ipvio.stream

import android.content.Context
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** "Last modified" of Xtream series, saved per playlist when the list is downloaded (see [SeriesModLogic]). */
object SeriesMod {
    private const val PREFIX = "smod_"
    private const val EXT = ".tsv"
    @Volatile private var cache: Map<String, Long>? = null
    @Volatile private var dir: File? = null

    /** Called after a successful Xtream download; replaces the file of this playlist. */
    fun save(c: Context, playlistKey: Int, base: String, entries: List<Pair<String, Long>>) {
        runCatching {
            dir = c.filesDir
            val f = File(c.filesDir, PREFIX + playlistKey + EXT)
            val tmp = File(c.filesDir, PREFIX + playlistKey + EXT + ".tmp")
            tmp.writeText(SeriesModLogic.encode(base, entries))
            if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f) }
            cache = null
        }
    }

    fun init(c: Context) { if (dir == null) dir = c.filesDir }

    private fun all(): Map<String, Long> {
        cache?.let { return it }
        val d = dir ?: return emptyMap()
        val m = ConcurrentHashMap<String, Long>()
        runCatching {
            d.listFiles { f -> f.name.startsWith(PREFIX) && f.name.endsWith(EXT) }?.forEach { f ->
                runCatching { SeriesModLogic.decode(f.readText(), m) }
            }
        }
        cache = m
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
