package com.ipvio.stream

import android.content.Context
import com.ipvio.stream.DiscoverLogic.Candidate
import com.ipvio.stream.DiscoverPoolLogic as L
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File

/**
 * T-275c: the candidate pool of IPVIO Discover (rules and file format in [DiscoverPoolLogic]).
 *
 * - Built only when Discover asks for it ([get]); nothing here runs at app start, and with the main switch off nothing is
 *   built, read or requested ([L.mayBuild]). The Discover screen (T-275f) calls [get] when it opens and [release] when
 *   the area is left; the settings (T-275d) call [off] when the main switch goes off.
 * - Source: the titles with TMDB metadata ([MetaRepo.knownKeys], the slim index), resolved to playlist items. Database
 *   mode (`PlaylistStore.dbKey`): read from the playlist database in steps of [L.CHUNK] keys ([Catalog.byMks], the same
 *   read Home's Top lists use), so the in-memory window is not the limit and no whole-list copy is made. Memory mode: the
 *   in-memory list ([PlaylistStore.channels]) is walked once; it is the whole shown list there.
 * - Filters at build time: the shown languages, parental control, broken titles and ignored categories
 *   ([PlaylistStore.shownFilter], part of the stamp). Private categories and the profile's watched titles are filtered per
 *   request by the screen (T-275f), because they change without a new pool.
 * - Cache: database mode only, one file `files/discover/pool_<playlist key>.tsv` (files of other playlists are removed).
 *   In the memory mode the walk costs about as much as reading the file, so nothing is written there.
 * - All work on [BgWork.io] (low priority), cancellable per step; stops early when the heap is 70 % full.
 */
object DiscoverPool {
    private val scope = CoroutineScope(SupervisorJob() + BgWork.io + BgWork.guard)
    private val lock = Any()
    @Volatile private var running: Deferred<List<Candidate>?>? = null
    @Volatile private var runningFor: L.Stamp? = null

    /**
     * T-275f: TMDB coverage of the last build: shown movies and series with TMDB data (all language versions) and all
     * movies and series of the list. Null until a build ran in this process (a pool read from the cache file has no count).
     */
    @Volatile var coverage: Pair<Int, Int>? = null
        private set

    /** The last pool in memory with its stamp (at most [L.MAX_POOL] entries). Dropped by [release] and [off]. */
    @Volatile private var mem: Pair<L.Stamp, List<Candidate>>? = null

    /**
     * The pool for the shown playlist, or null when Discover is off ([on] = effective main switch of the caller), no TMDB
     * key is set, no playlist is loaded or the build stopped (heap, cancel). Built in the background on first use and
     * reused while the playlist, the filters and the metadata stay the same ([L.stale]). Never on the main thread.
     */
    suspend fun get(c: Context, on: Boolean): List<Candidate>? {
        if (!L.mayBuild(on, MetaRepo.enabled())) {
            if (!on) { runCatching { Diag.note(L.OFF_LINE) }; off() }
            return null
        }
        val app = c.applicationContext
        return withContext(BgWork.io) {
            val now = stampNow(app) ?: return@withContext null
            mem?.let { (s, p) -> if (!L.stale(s, now.first)) return@withContext p }
            val task = synchronized(lock) {
                val r = running
                if (r != null && r.isActive && runningFor?.let { !L.stale(it, now.first) } == true) r
                else scope.async { load(app, now.first, now.second) }.also { running = it; runningFor = now.first }
            }
            task.await()
        }
    }

    /** Main switch off: stops a running build and frees the pool in memory. The cache file stays (it is only a cache). */
    fun off() {
        synchronized(lock) { running?.cancel(); running = null; runningFor = null }
        mem = null
    }

    /** Frees the pool in memory (e.g. when the Discover screen closes); the next [get] reads the cache file again. */
    fun release() { mem = null }

    /**
     * Runtime top-up (plan T-275, section 3.3): for the best titles of a request ([ranked], best first) with an unknown
     * runtime, at most [L.TOP_UP_MAX] detail requests through [MetaRepo.extended] (its cache answers titles asked before).
     * Returns item id to runtime in minutes and updates the pool in memory. Empty when Discover is off or no key is set.
     */
    suspend fun topUp(c: Context, on: Boolean, ranked: List<Candidate>): Map<String, Int> {
        if (!L.mayBuild(on, MetaRepo.enabled())) return emptyMap()
        val ids = L.topUpIds(ranked)
        if (ids.isEmpty()) return emptyMap()
        val app = c.applicationContext
        return withContext(BgWork.io) {
            val items = itemsOf(ids)
            val got = coroutineScope {
                items.map { i -> async { runCatching { MetaRepo.extended(app, i)?.runtime }.getOrNull()?.takeIf { it > 0 }?.let { i.id to it } } }
                    .awaitAll().filterNotNull().toMap()
            }
            mem?.let { (s, p) -> mem = s to L.withRuntimes(p, got) }
            got
        }
    }

    // ---- Internals (background threads only) ----

    private fun dbMode(): Boolean = PlaylistStore.dbKey != null

    /** The stamp of the shown playlist now, with the title keys that have metadata; null without a playlist. */
    private fun stampNow(c: Context): Pair<L.Stamp, List<String>>? {
        val keys = L.vodKeys(MetaRepo.knownKeys())
        val filters = L.filters(PlaylistStore.hiddenLangs(), Parental.hideAdult, IgnoredGroups.version)
        val source = if (dbMode()) {
            val key = PlaylistStore.dbKey ?: return null
            val cat = PlaylistStore.catalog(c) ?: return null
            "db:$key:${cat.counts.keysStamp}"
        } else {
            val list = PlaylistStore.channels
            if (list.isEmpty()) return null
            "mem:${System.identityHashCode(list)}:${list.size}"
        }
        return L.Stamp(source, filters, keys.size) to keys
    }

    private suspend fun load(c: Context, stamp: L.Stamp, keys: List<String>): List<Candidate>? {
        val db = dbMode()
        val key = PlaylistStore.dbKey
        if (db && key != null) readFile(c, key)?.let { (s, p) ->
            if (!L.stale(s, stamp)) { mem = s to p; return p }
        }
        val t0 = System.currentTimeMillis()
        val built = (if (db) buildDb(c, keys) else buildMem()) ?: return null
        val pool = L.cap(built)
        coroutineContextActive()
        mem = stamp to pool
        if (db && key != null) writeFile(c, key, stamp, pool)
        runCatching { Diag.note(L.buildLine(db, keys.size, pool.size, System.currentTimeMillis() - t0)) }
        return pool
    }

    private suspend fun coroutineContextActive() = currentCoroutineContext().ensureActive()

    /** Database mode: the titles of [keys] read in steps, filtered and reduced to one candidate per TMDB title. */
    private suspend fun buildDb(c: Context, keys: List<String>): List<Candidate>? {
        val cat = PlaylistStore.catalog(c) ?: return null
        val shown = PlaylistStore.shownFilter()
        val col = L.Collector(L.langRank(LangVersions.pref()))
        var withMeta = 0
        for (chunk in keys.chunked(L.CHUNK)) {
            coroutineContextActive()
            if (Mem.heapTight(0.70)) { runCatching { Diag.note("Discover pool: stopped, memory tight") }; return null }
            val items = runCatching { cat.byMks(chunk) }.getOrNull() ?: return null
            for (i in items) if (shown(i) && add(col, i)) withMeta++
        }
        val hidden = PlaylistStore.hiddenLangs()
        coverage = withMeta to (cat.counts.count(Kind.MOVIE, hidden) + cat.counts.count(Kind.SERIES, hidden))
        return col.result()
    }

    /** Memory mode: one walk over the shown list (already filtered like every screen). */
    private suspend fun buildMem(): List<Candidate>? {
        val list = PlaylistStore.channels
        val col = L.Collector(L.langRank(LangVersions.pref()))
        var vod = 0
        var withMeta = 0
        for ((n, i) in list.withIndex()) {
            if (n % 2_000 == 0) {
                coroutineContextActive()
                if (Mem.heapTight(0.70)) { runCatching { Diag.note("Discover pool: stopped, memory tight") }; return null }
            }
            if (i.kind == Kind.MOVIE || i.kind == Kind.SERIES) { vod++; if (add(col, i)) withMeta++ }
        }
        coverage = withMeta to vod
        return col.result()
    }

    /** Adds [i] when it is a movie or series with usable TMDB data; true when it had such data. */
    private fun add(col: L.Collector, i: Item): Boolean {
        if (i.kind != Kind.MOVIE && i.kind != Kind.SERIES) return false
        val m = MetaRepo.cached(i) ?: return false
        val c = L.candidate(i.id, m.tmdbId, m.isTv, m.genreIds, m.runtime, m.rating, m.votes, i.group, i.title) ?: return false
        col.add(c, i.lang)
        return true
    }

    /**
     * The playlist items of [ids] (database or in-memory list), in the order of [ids]; missing ones are left out. Used by
     * the detail requests of [topUp] and by the Discover screen (T-275f). Background threads only.
     */
    fun items(ids: List<String>): List<Item> = itemsOf(ids)

    private fun itemsOf(ids: List<String>): List<Item> {
        if (dbMode()) return ids.mapNotNull { runCatching { DbMatch.byId(it) }.getOrNull() }
        val want = ids.toHashSet()
        val out = HashMap<String, Item>()
        for (i in PlaylistStore.channels) if (i.id in want && i.id !in out) { out[i.id] = i; if (out.size == want.size) break }
        return ids.mapNotNull { out[it] }
    }

    private fun dir(c: Context): File = File(c.filesDir, L.DIR)

    private fun readFile(c: Context, playlistKey: Int): Pair<L.Stamp, List<Candidate>>? = runCatching {
        val f = File(dir(c), L.fileName(playlistKey))
        if (!f.exists()) return null
        f.bufferedReader().useLines { seq ->
            val it = seq.iterator()
            val stamp = L.decodeStamp(if (it.hasNext()) it.next() else null) ?: return null
            stamp to L.decodeLines(it.asSequence())
        }
    }.getOrNull()

    /** Writes the cache file in one go (temporary file, then rename) and removes pool files of other playlists. */
    private fun writeFile(c: Context, playlistKey: Int, stamp: L.Stamp, pool: List<Candidate>) {
        runCatching {
            val d = dir(c).apply { mkdirs() }
            val name = L.fileName(playlistKey)
            val tmp = File(d, "$name.tmp")
            tmp.bufferedWriter().use { L.encodeTo(it, stamp, pool) }
            val dst = File(d, name)
            if (!tmp.renameTo(dst)) { dst.delete(); tmp.renameTo(dst) }
            d.listFiles()?.forEach { f -> if (f.name != name && (L.isPoolFile(f.name) || f.name.endsWith(".tmp"))) f.delete() }
        }
    }
}
