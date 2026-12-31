package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.zip.GZIPOutputStream
import kotlin.coroutines.coroutineContext

/**
 * T-385: slow title index of the shown Stalker playlist (rules in [CatalogIndexLogic]). Reads every page of every movie and
 * series category that the first load left out, one request every [CatalogIndexLogic.GAP_MS] (T-684: two pages of a category
 * at once until a request gets no answer, see [CatalogIndexPaceLogic]), and appends the titles to a
 * gzip file (`stalker_index_<key>.gz`, one gzip member per write; a reader reads all members). The state of each category
 * is in `stalker_index_<key>.tsv`, so the index goes on where it stopped after a restart. It waits while something plays
 * and while a portal search runs. Search reads the file directly ([find]), so the titles cost no memory until found.
 */
object CatalogIndex {
    private val scope = CoroutineScope(SupervisorJob() + BgWork.io + BgWork.guard)
    private val lock = Any()
    private var job: Job? = null
    private var runningFor: String? = null

    /** Progress for Settings: pages read, pages in all, titles in the file, time left (ms, null = not known yet), paused. */
    data class State(val read: Int, val all: Int, val titles: Int, val leftMs: Long?, val paused: Boolean, val complete: Boolean)

    var state by mutableStateOf<State?>(null)
        private set

    private fun file(c: Context, u: String) = File(c.filesDir, "stalker_index_" + PlaylistStore.key(u) + ".gz")
    /** A compacted file (a category's titles dropped) before it replaces the index file; see [compact]. */
    private fun tmpFile(c: Context, u: String) = File(c.filesDir, "stalker_index_" + PlaylistStore.key(u) + ".gz.tmp")
    private fun stateFile(c: Context, u: String) = File(c.filesDir, "stalker_index_" + PlaylistStore.key(u) + ".tsv")

    /** Playlists removed while their index ran: the stopping run must not write their files again. */
    private val removed = HashSet<String>()

    /**
     * The playlist [u] was removed, cleared or changed its address: stop its index and delete its files. The run stops at
     * its next step; the files are deleted now and once more after it ended, so its last save cannot leave them behind.
     */
    fun delete(c: Context, u: String) {
        val ctx = c.applicationContext
        val old = synchronized(lock) {
            removed += u
            if (runningFor == u) { job?.cancel(); runningFor = null; state = null }
            job
        }
        fun rm() { file(ctx, u).delete(); stateFile(ctx, u).delete(); tmpFile(ctx, u).delete(); File(stateFile(ctx, u).path + ".tmp").delete() }
        rm()
        // Not when the same playlist was added again meanwhile (its new run owns the files then)
        scope.launch { old?.join(); if (synchronized(lock) { u in removed }) rm() }
    }

    /** Titles in the index file (counted while reading it, also by [find]). */
    @Volatile private var titles = 0

    /** Start (or keep running) the index for the shown playlist [u] when it is a Stalker portal. */
    fun start(c: Context, u: String?) {
        val src = u?.let { StalkerLogic.parse(it) } ?: run { stop(); return }
        val ctx = c.applicationContext
        synchronized(lock) {
            if (runningFor == u && job?.isActive == true) return
            removed -= u
            // The old run may still be in a request or a write: the new one waits for it, so only one writes the files
            val old = job
            old?.cancel()
            runningFor = u
            job = scope.launch {
                old?.join()
                try { run(ctx, u, src) } catch (e: CancellationException) { throw e } catch (e: Exception) {
                    Diag.note("T-385 title index stopped: ${e.javaClass.simpleName}")
                }
            }
        }
    }

    /** A new list was loaded: stop; [start] begins again with the new categories (the state of known ones is kept). */
    fun stop() = synchronized(lock) { job?.cancel(); runningFor = null }   // the job is kept: the next start waits for it

    private fun busy(): Boolean = AppNav.playing || StalkerFind.progress != null

    private suspend fun run(c: Context, u: String, src: StalkerLogic.Source) {
        val cats0 = StalkerMore.pending(c, u).filter { it.type == "vod" || it.type == "series" }
            .map { StalkerFindLogic.Cat(it.type, it.id, it.name, it.total) }
        val saved = runCatching { stateFile(c, u).readText() }.getOrNull()
        val f = file(c, u)
        // A compaction stopped after its state was saved: its file is whole and the state belongs to it; else drop it
        tmpFile(c, u).takeIf { it.exists() }?.let { t ->
            if (t.length() == CatalogIndexLogic.stateBytes(saved)) t.renameTo(f) else t.delete()
        }
        val keepState = when (CatalogIndexLogic.recovery(f.length(), CatalogIndexLogic.stateBytes(saved))) {
            CatalogIndexLogic.Recovery.KEEP -> true
            CatalogIndexLogic.Recovery.CUT -> {
                // Bytes after the last save: perhaps a write cut off by a crash; its pages are read again
                runCatching { RandomAccessFile(f, "rw").use { it.setLength(CatalogIndexLogic.stateBytes(saved)) } }.isSuccess
            }
            CatalogIndexLogic.Recovery.RESET -> false
        }
        if (!keepState) { Diag.note("T-385 title index starts again (file and state did not fit)"); f.delete() }
        val old = if (keepState) CatalogIndexLogic.decodeState(saved) else emptyList()
        var cats = CatalogIndexLogic.merge(old, cats0, System.currentTimeMillis())
        if (cats.isEmpty()) return
        // T-581: one writer of the state for the whole run, also for a compaction, so it knows what is in the file
        val stateOut = CatalogIndexReadLogic.StateFile { writeState(c, u, it) }
        val counts = countByCat(file(c, u))
        val orphans = CatalogIndexLogic.orphans(counts.keys, old, cats)
        if (orphans.isNotEmpty() && compact(c, u, orphans) { stateOut.save(cats, it) }) counts.keys.removeAll(orphans)
        titles = counts.values.sum()
        val listAt = PlaylistStore.stalkerMoreFile(c, u).lastModified()
        val known = CatalogIndexReadLogic.KnownIds()
        var knownLoaded = false
        val buf = ArrayList<CatalogIndexLogic.Row>()
        var sincePages = 0
        var roundMs = 0L
        var width = 1
        var pagesRead = 0
        var slowed = false
        val meter = CatalogIndexPaceLogic.Meter()
        val lastFp = HashMap<String, String>()
        val out = CatalogIndexFileLogic(file(c, u))
        /** false = the titles could not be written (T-572): they stay in [buf], and the state is not saved, so no page counts as read. */
        fun save(): Boolean {
            if (synchronized(lock) { u in removed }) { buf.clear(); return true }
            if (buf.isNotEmpty() && file(c, u).length() >= CatalogIndexLogic.MAX_FILE_BYTES) {
                Diag.note("T-385 title index full: no further titles are kept"); buf.clear()
            }
            if (buf.isNotEmpty()) {
                val again = out.stuck
                if (!out.append(buf.asSequence().map(CatalogIndexLogic::encode))) {
                    if (!again) Diag.note("T-385 title index not written: it waits and tries again")
                    return false
                }
                titles += buf.size
                buf.forEach { r -> counts.merge(r.type + "\t" + r.cat, 1, Int::plus) }
                buf.clear()
            }
            // The state is written after the titles, with the file length it belongs to (see CatalogIndexLogic.recovery)
            runCatching { stateOut.save(cats, file(c, u).length()) }
                .onFailure { Diag.note("T-385 title index state not written: ${it.javaClass.simpleName}") }
            sincePages = 0
            return true
        }
        fun show(paused: Boolean) {
            val (read, all) = CatalogIndexLogic.progress(cats)
            val now = System.currentTimeMillis()
            state = State(read, all, titles + buf.size, if (read >= all) null else CatalogIndexPaceLogic.leftMs(all - read, roundMs, width),
                paused, CatalogIndexLogic.complete(cats, now))
        }
        show(false)
        try {
            while (coroutineContext.isActive) {
                if (busy()) { show(true); if (!out.stuck) save(); delay(5_000); continue }
                // T-572: titles that could not be written (storage full): no further page until they are in the file
                if (out.stuck && !save()) { show(true); delay(CatalogIndexLogic.BACKOFF_MS); continue }
                val now = System.currentTimeMillis()
                fun put(x: CatalogIndexLogic.CatState) { cats = cats.map { if (it.type == x.type && it.id == x.id) x else it } }
                fun reread(x: CatalogIndexLogic.CatState) {
                    // The count does not fit: drop the category from the file and read it again (search keeps the other ones)
                    if (!save()) return   // the state written with the smaller file must not count titles that are not in it
                    val restarted = CatalogIndexLogic.startReread(x, now)
                    if (compact(c, u, setOf(x.key)) { len -> stateOut.save(cats.map { if (it.type == x.type && it.id == x.id) restarted else it }, len) }) {
                        put(restarted); titles -= counts.remove(x.key) ?: 0
                        known.clear(); knownLoaded = false
                        Diag.note("T-385 title index reads a category again (its count did not fit)")
                    } else put(x.copy(refreshed = now))
                }
                when (val step = CatalogIndexLogic.next(cats, now, listAt, counts)) {
                    is CatalogIndexLogic.Step.Fresh -> { put(step.cat.copy(refreshed = now)); continue }
                    is CatalogIndexLogic.Step.Reread -> { reread(step.cat); save(); continue }
                    is CatalogIndexLogic.Step.Idle -> { if (!save()) continue; show(false); delay((step.atMs - now).coerceIn(60_000, 3_600_000)); continue }
                    is CatalogIndexLogic.Step.Read -> {
                        val t0 = System.currentTimeMillis()
                        val ask = CatalogIndexPaceLogic.pages(step.cat, step.page, pagesRead, slowed)
                        val got = if (ask.size == 1) listOf(StalkerApi.indexPage(src, step.cat.type, step.cat.id, step.cat.name, step.page))
                            else StalkerApi.indexPages(src, step.cat.type, step.cat.id, step.cat.name, ask)
                        val took = System.currentTimeMillis() - t0
                        val answers = got.map { CatalogIndexPaceLogic.Page(it.rows, it.total, it.per) }
                        val kept = CatalogIndexPaceLogic.keep(step.cat, answers, lastFp[step.cat.key], System.currentTimeMillis())
                        if (kept.pages > 0) {
                            kept.fingerprint?.let { lastFp[step.cat.key] = it }
                            roundMs = if (roundMs == 0L || width != ask.size) took else (roundMs * 4 + took) / 5
                            width = ask.size
                            pagesRead += kept.pages
                            sincePages += kept.pages
                            buf += kept.rows
                            put(kept.cat)
                            meter.add(ask.size, kept.pages, took + CatalogIndexLogic.GAP_MS)?.let(Diag::note)
                        }
                        val missing = got.firstOrNull { it.rows == null }
                        if (missing != null) {
                            if (!slowed) meter.slowed()?.let(Diag::note)
                            slowed = true
                            width = 1
                            show(true); save(); Diag.note("T-385 title index waits: ${if (missing.limited) "429" else "no answer"}"); delay(CatalogIndexLogic.BACKOFF_MS); continue
                        }
                        if (sincePages >= CatalogIndexLogic.FLUSH_PAGES || kept.cat.done) save()
                    }
                    is CatalogIndexLogic.Step.Refresh -> {
                        if (!knownLoaded) { if (!save()) continue; readIds(file(c, u), known); knownLoaded = true }
                        refresh(src, step.cat, known, buf)?.let { done ->
                            put(done)
                            if (save() && CatalogIndexLogic.rereadAfterRefresh(done, counts[done.key] ?: 0, now)) { reread(done); save() }
                        } ?: run { show(true); delay(CatalogIndexLogic.BACKOFF_MS); continue }
                    }
                }
                show(false)
                delay(CatalogIndexLogic.GAP_MS)
            }
        } finally { save() }
    }

    /**
     * Refresh of [cat]: page 1, 2, … until a title the index has in this category; new ones into [buf]. null = no answer:
     * nothing is kept then, because the next try stops at the first known title and would leave a gap below it.
     */
    private suspend fun refresh(
        src: StalkerLogic.Source, cat: CatalogIndexLogic.CatState, known: CatalogIndexReadLogic.KnownIds, buf: MutableList<CatalogIndexLogic.Row>,
    ): CatalogIndexLogic.CatState? {
        var p = 1
        var total = cat.total
        val fresh = LinkedHashMap<String, CatalogIndexLogic.Row>()
        while (true) {
            val pg = StalkerApi.indexPage(src, cat.type, cat.id, cat.name, p)
            val rows = pg.rows ?: return null
            if (p == 1 && pg.total > 0) total = pg.total
            // A page that only repeats this refresh's own titles (a portal that ignores p=) ends it too
            val repeated = rows.isNotEmpty() && rows.all { it.id in fresh }
            val r = CatalogIndexLogic.refreshPage(rows.map { it.id }) { known.has(cat.key, it) }
            rows.take(r.keep).forEach { fresh.putIfAbsent(it.id, it) }
            if (r.stop || repeated || p >= CatalogIndexLogic.refreshPages(cat, total)) {
                fresh.values.forEach { known.add(cat.key, it.id); buf += it }
                return cat.copy(refreshed = System.currentTimeMillis(), newest = rows.firstOrNull()?.id ?: cat.newest, total = total)
            }
            p++
            delay(CatalogIndexLogic.GAP_MS)
        }
    }

    /** Every line of the index file; a read or write error is thrown (see [lines] for reading what is readable). */
    private fun linesOrThrow(f: File, each: (String) -> Unit) {
        if (f.exists()) CatalogIndexReadLogic.lines(f.inputStream()) { each(it); true }
    }

    private fun lines(f: File, each: (String) -> Unit) = linesWhile(f) { each(it); true }

    /** [lines] until [each] returns false. */
    private fun linesWhile(f: File, each: (String) -> Boolean) {
        runCatching { if (f.exists()) CatalogIndexReadLogic.lines(f.inputStream(), each) }.onFailure { Diag.note("T-385 title index read stopped: ${it.javaClass.simpleName}") }   // a cut last member: the rest is kept
    }

    /** Titles per category in the index file (key "type\tid"). */
    private fun countByCat(f: File): HashMap<String, Int> {
        val m = HashMap<String, Int>()
        lines(f) { l ->
            val p = l.split('\t', limit = 4)
            if (p.size >= 3 && p[0].isNotEmpty()) m.merge(p[1] + "\t" + p[2], 1, Int::plus)
        }
        return m
    }

    /**
     * Writes the index file without the titles of the categories [keys] to [tmpFile], saves the state with that file's length
     * ([saveState]), then puts it in place. A stop in between is finished at the next start (see run). false = not done.
     */
    private fun compact(c: Context, u: String, keys: Set<String>, saveState: (Long) -> Unit): Boolean {
        if (synchronized(lock) { u in removed }) return false
        val t = tmpFile(c, u)
        val ok = runCatching {
            GZIPOutputStream(FileOutputStream(t)).bufferedWriter(Charsets.UTF_8).use { w ->
                // An unreadable part must stop this: it would drop titles the state counts as read
                linesOrThrow(file(c, u)) { l ->
                    val p = l.split('\t', limit = 4)
                    if (p.size < 3 || p[1] + "\t" + p[2] !in keys) { w.write(l); w.write("\n") }
                }
            }
            saveState(t.length())
            check(t.renameTo(file(c, u)))
        }
        ok.onFailure { Diag.note("T-385 title index not compacted: ${it.javaClass.simpleName}"); t.delete() }
        return ok.isSuccess
    }

    /** Ids of the titles in the index file per category (a title in another category does not end a refresh). */
    private fun readIds(f: File, into: CatalogIndexReadLogic.KnownIds) = lines(f) { l ->
        val p = l.split('\t', limit = 4)
        if (p.size >= 3 && p[0].isNotEmpty()) into.add(p[1] + "\t" + p[2], p[0])
    }

    /** The state file, replaced as a whole: a crash leaves the old or the new one, never half of it. */
    private fun writeState(c: Context, u: String, text: String) {
        val t = File(stateFile(c, u).path + ".tmp")
        t.writeText(text)
        check(t.renameTo(stateFile(c, u)))
    }

    /** Every category is indexed and fresh: search needs no portal request. */
    fun complete(c: Context, u: String): Boolean =
        CatalogIndexLogic.complete(CatalogIndexLogic.decodeState(runCatching { stateFile(c, u).readText() }.getOrNull()), System.currentTimeMillis())

    /** Titles of playlist [u] in the index whose name contains [text], as M3U lines (at most [CatalogIndexLogic.FIND_MAX]). */
    fun find(c: Context, u: String, text: String): String = CatalogIndexReadLogic.find(text) { each -> linesWhile(file(c, u), each) }

    /** T-645: titles of playlist [u] in the index whose name contains one of [names] (normalised), as M3U lines. */
    fun findTitles(c: Context, u: String, names: Set<String>): String =
        CatalogIndexReadLogic.findTitles(CatalogIndexReadLogic.TitleNames(names)) { each -> linesWhile(file(c, u), each) }
}
