package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * T-108e (first part): where a Browse view comes from in the database. Set only by the callers whose list is exactly a
 * provider category ([category] = its name, as in [Item.group]) or the whole kind ("All movies", "Newly added").
 * Every other Browse view (genres, Top lists, history, search, imported lists) keeps the in-memory list.
 */
data class BrowseDbReq(val kind: Kind, val category: String?)

/**
 * T-108e: a Browse list read from the playlist database page by page (decisions E1–E12 in the task file). Its row numbers
 * are known for the whole list (exact count and positions), the cards of a page are read when the focus comes near
 * ([want]) and kept in a small cache. [get] returns a placeholder for a card that is not read yet; screens ask [at] and
 * draw a skeleton for null.
 */
class BrowsePaged internal constructor(
    private val catalog: Catalog, private val rowids: IntArray, private val placeholder: Item
) : AbstractList<Item>(), RandomAccess {
    override val size: Int get() = rowids.size

    private val pages = mutableStateMapOf<Int, List<Item>>()
    private val loading = HashSet<Int>()

    /** A page could not be read (for example the playlist was reloaded meanwhile): the screen goes back to the old path. */
    var broken by mutableStateOf(false)
        private set

    fun at(index: Int): Item? = pages[index / BrowseDbLogic.PAGE]?.getOrNull(index % BrowseDbLogic.PAGE)

    override fun get(index: Int): Item = at(index) ?: placeholder

    /** Same object only: a list compare would read every card (Compose compares state values and effect keys). */
    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = System.identityHashCode(this)

    /** Reads page [p] on the calling (background) thread; the result is put into the cache on the main thread. */
    internal suspend fun loadNow(p: Int) {
        if (pages.containsKey(p)) return
        val from = p * BrowseDbLogic.PAGE
        val to = minOf(from + BrowseDbLogic.PAGE, rowids.size)
        if (from >= to) return
        val items = catalog.cards(rowids.copyOfRange(from, to))
        withContext(Dispatchers.Main) { pages[p] = items }
    }

    /** Read ahead around the focus ([BrowseDbLogic.pagesFor]) and drop far pages ([BrowseDbLogic.evict]). Main thread. */
    fun want(focus: Int, lastVisible: Int = focus) {
        if (broken) return
        val wanted = BrowseDbLogic.pagesFor(focus, size, lastFocus = lastVisible)
        for (p in wanted) {
            if (pages.containsKey(p) || !synchronized(loading) { loading.add(p) }) continue
            scope.launch {
                try {
                    loadNow(p)
                } catch (e: Exception) {
                    Diag.note("Browse database page not read: " + e.javaClass.simpleName)
                    withContext(Dispatchers.Main) { broken = true }
                } finally {
                    synchronized(loading) { loading.remove(p) }
                }
            }
        }
        for (p in BrowseDbLogic.evict(pages.keys.toList(), focus, wanted)) pages.remove(p)
    }

    private companion object {
        val scope = CoroutineScope(SupervisorJob() + BgWork.io + BgWork.guard)
    }
}

/**
 * T-108e: opens a Browse list from the database, or null (old path). The database mode (T-108f, [PlaylistStore.dbKey]) reads
 * it in every build; the memory mode only in the test build ([CatalogSwitch.browse]) with the comparison of E9.
 */
internal object BrowseDb {
    /** E14: the per-title part of a view the index cannot give (filters and TMDB sorts), for the database mode. */
    class Pass(val keep: (Item) -> Boolean, val key: ((Item) -> Double)?, val desc: Boolean)

    /**
     * The list of [db] in Browse sort [sort], with the pages around [focus] already read (the first screen never shows a
     * placeholder, the remembered title is there at once). [want] describes the filters; [oldIds] gives the old path's ids
     * for the test build check (E9); [pass] the filters and sort keys of the view for the database mode ([lang] = language
     * filter). Background thread only.
     */
    suspend fun open(
        c: Context, db: BrowseDbReq?, sort: Int, want: BrowseDbLogic.Want, focus: Int, oldIds: () -> List<String>,
        pass: (() -> Pass)? = null, lang: String? = null,
        /** T-507: the previews of the categories page open a list per selected category: no speed line for them. */
        quiet: Boolean = false
    ): BrowsePaged? {
        if (db == null) return null
        val dbMode = PlaylistStore.dbKey != null
        if (!dbMode && !CatalogSwitch.browse) return null
        try {
            if (dbMode) BrowseDbLogic.dbModeReason(want)?.let { Diag.note("Browse database: window ($it)"); return null }
            else BrowseDbLogic.oldPathReason(want)?.let { Diag.note("Browse database: old path ($it)"); return null }
            val order = BrowseDbLogic.orderOf(sort) ?: BrowseDbLogic.passBase(sort).takeIf { dbMode } ?: return null
            val cat = (if (dbMode) PlaylistStore.catalog(c) else PlaylistStore.shownUrl?.let { Catalog.get(c, PlaylistStore.key(it)) })
                ?: run { Diag.note("Browse database: old path (no database)"); return null }
            if (!cat.serves(PlaylistStore.hiddenNow)) { Diag.note("Browse database: old path (other language choice)"); return null }
            val grp = db.category?.let { name -> cat.category(db.kind, name) ?: run { Diag.note("Browse database: old path (category not found)"); return null } }
            val t0 = SpeedLog.now()
            // T-108 (E30): the whole kind without a language filter: the order finished when the database was written
            val stored = if (dbMode && grp == null && lang == null) cat.storedOrder(db.kind, order, PlaylistStore.hiddenNow, LangVersions.pref()) else null
            var ids: IntArray
            val rowCount: Int
            val idsMs: Long
            if (stored != null) {
                ids = stored; rowCount = stored.size; idsMs = SpeedLog.now() - t0
            } else {
                // F10: a database with every language: rows of hidden languages are left out before the selection
                val rows = BrowseDbLogic.withoutLids(cat.browseIds(db.kind, grp?.id), cat.lidsOf(cat.hiddenLangs(PlaylistStore.hiddenNow)))
                rowCount = rows.size
                idsMs = SpeedLog.now() - t0
                val langId = lang?.let { cat.langIds[it] }
                if (dbMode && lang != null && langId == null) return BrowsePaged(cat, IntArray(0), placeholderOf(db.kind))   // no title in it
                val pref = LangVersions.pref().mapNotNull { cat.langIds[it] }
                val prefLids = (listOfNotNull(langId) + pref).toIntArray()
                val datedBelow = (CatalogLogic.rankBase(db.kind, cat.count(Kind.MOVIE)) + cat.counts.dated(db.kind)).toInt()
                ids = BrowseDbLogic.select(rows, db.kind == Kind.MOVIE, prefLids, order, datedBelow, categoryOnly = grp != null)
                if (dbMode && langId != null) ids = BrowseDbLogic.onlyLang(rows, ids, langId)
            }
            // E14: filters and TMDB sorts in one pass over the cards (database mode only)
            if (dbMode && BrowseDbLogic.needsPass(want) && pass != null) ids = runPass(cat, ids, pass())
            val paged = BrowsePaged(cat, ids, placeholderOf(db.kind))
            val t1 = SpeedLog.now()
            for (p in BrowseDbLogic.pagesFor(focus, ids.size).let { r -> if (r.isEmpty()) r else r.first..minOf(r.last, r.first + 1) }) paged.loadNow(p)
            val pageMs = SpeedLog.now() - t1
            if (!quiet) Diag.note(BrowseDbLogic.speedLine(SpeedLog.now() - t0, ids.size, idsMs, rowCount, pageMs,
                if (grp != null) "category" else if (stored != null) "whole kind, stored order" else "whole kind"))
            if (dbMode) return paged
            // E9: the test build compares with the old path and keeps the old list when anything differs
            val old = oldIds()
            val full = old.size <= BrowseDbLogic.CHECK_FULL
            val dbIds = cat.idsOf(if (full) ids else ids.copyOfRange(0, minOf(ids.size, BrowseDbLogic.CHECK_HEAD)))
            val diff = when {
                full -> BrowseDbLogic.firstDifference(old, dbIds)
                old.size != ids.size -> minOf(old.size, ids.size)
                else -> BrowseDbLogic.firstDifference(old.take(BrowseDbLogic.CHECK_HEAD), dbIds)
            }
            Diag.note(BrowseDbLogic.checkLine(ids.size, diff, full))
            return if (diff < 0) paged else null
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e   // T-108: the view was left while it was read: nothing to show, and no old-path list either
        } catch (e: Exception) {
            Diag.note("Browse database: old path (" + e.javaClass.simpleName + ")")
            return null
        }
    }

    private fun placeholderOf(kind: Kind) = Item("\u0000browse", kind, "", null, "", null, "")

    /** E14: reads the cards of [ids] in chunks (no episodes), keeps those [pass] keeps, then sorts by its key. */
    private fun runPass(cat: Catalog, ids: IntArray, pass: Pass): IntArray {
        val t0 = SpeedLog.now()
        val kept = IntArray(ids.size)
        val keys = if (pass.key != null) DoubleArray(ids.size) else null
        var n = 0
        var from = 0
        while (from < ids.size) {
            val to = minOf(from + 500, ids.size)
            val part = LongArray(to - from) { ids[from + it].toLong() }
            val got = cat.cardsByRow(part)
            for (r in part) {
                val x = got[r] ?: continue
                if (!pass.keep(x)) continue
                keys?.set(n, pass.key!!(x))
                kept[n++] = r.toInt()
            }
            from = to
        }
        val out = kept.copyOf(n)
        val sorted = if (keys != null) BrowseDbLogic.sortByKeys(out, keys.copyOf(n), pass.desc) else out
        Diag.note(BrowseDbLogic.passLine(ids.size, n, SpeedLog.now() - t0))
        return sorted
    }
}

/**
 * T-108e (E18): search in the database mode. Movies and series come from the packed search keys of the database (the same
 * hits as [SearchIndex.find], see `SearchKeysLogic`); live channels stay in memory and keep the in-memory index. At most
 * [MAX_HITS] hits per kind are read as cards (a very short search can hit most of the list). The filters of the in-memory
 * list apply (parental control, broken titles, ignored categories, private categories). Background thread only.
 */
internal object SearchDb {
    const val MAX_HITS = 2_000

    /**
     * Movies and series for [q], or null (not in the database mode, no database, no key file). T-584: [stop] is called between
     * the blocks read from the database and may throw a CancellationException, so a pass ends when the typing went on.
     */
    fun find(c: Context, q: String, stop: () -> Unit = {}): Pair<List<Item>, List<Item>>? {
        if (PlaylistStore.dbKey == null) return null
        val cat = PlaylistStore.catalog(c) ?: return null
        return try {
            val h = cat.search(q)
            if (h.size == 0 && cat.counts.keysStamp == 0L) return null
            val shown = PlaylistStore.shownFilter()
            // F10: hits of hidden languages (a database with every language) are left out before the cap
            val langs = cat.hiddenLangs(PlaylistStore.hiddenNow)
            fun read(hits: LongArray): List<Item> {
                val rows = if (langs.isEmpty() && hits.size > MAX_HITS) hits.copyOf(MAX_HITS) else hits
                val out = ArrayList<Item>()
                var from = 0
                while (from < rows.size && out.size < MAX_HITS) {
                    stop()
                    val to = minOf(from + CatalogLogic.MAX_ARGS, rows.size)
                    for (i in cat.byRowids(rows.copyOfRange(from, to))) if (out.size < MAX_HITS && i.lang !in langs) out.add(i)
                    from = to
                }
                return PrivateCats.filter(out.filter(shown))
            }
            read(h.movies) to read(h.series)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e   // T-584: the typing went on, not a fault of the database
        } catch (e: Exception) {
            Diag.note("Search database: not read (" + e.javaClass.simpleName + ")")
            null
        }
    }
}

/**
 * T-108 (R6): the filter choices of a Browse list read from the database: the old path takes them from the titles of the list,
 * which in the database mode are only the window's. Genres and countries come from the titles with metadata (only those have
 * any), read with their whole title groups as the Top lists ([Catalog.byMks]); years from the database plus the metadata years;
 * languages from the per-language counts in `meta`. Background thread; null outside the database mode.
 */
internal object BrowseFacetsDb {
    class Result(val items: List<Item>, val years: List<Int>, val langs: List<String>)

    /** The last result, so the filter choices and the language choices of one list read the database once. */
    @Volatile private var last: Triple<Any, Long, Result>? = null

    /** T-108 (F53): forgets the kept result (its cards and the previous database's object) before a reload. */
    fun clear() { last = null }

    fun read(c: Context, db: BrowseDbReq): Result? {
        if (PlaylistStore.dbKey == null) return null
        // T-553: with the genres and countries known now: a title that got its first ones on the detail page is not in an older result
        val key = listOf(db, PlaylistStore.hiddenNow, PlaylistStore.dbKey, MetaRepo.choiceChanges)
        last?.let { (k, at, r) -> if (k == key && SpeedLog.now() - at < 10_000L) return r }
        return readNow(c, db)?.also { last = Triple(key, SpeedLog.now(), it) }
    }

    private fun readNow(c: Context, db: BrowseDbReq): Result? {
        val cat = PlaylistStore.catalog(c) ?: return null
        val grp = db.category?.let { cat.category(db.kind, it) ?: return null }
        val shown = PlaylistStore.shownFilter()
        val meta = cat.byMks(MetaRepo.knownKeys().filter { it.startsWith(db.kind.name + "|") })
            .filter { (grp == null || it.group == grp.name) && shown(it) }
        val years = cat.years(db.kind, grp?.id, PlaylistStore.hiddenNow)
        val counts = cat.langCounts(db.kind, grp?.id, PlaylistStore.hiddenNow)
        // the order of BrowseLangPrefs.availableOf: most titles first, unknown last
        val langs = counts.entries.filter { it.value > 0 && it.key != LangTagLogic.UNKNOWN }.sortedByDescending { it.value }.map { it.key } +
            (if ((counts[LangTagLogic.UNKNOWN] ?: 0) > 0) listOf(LangTagLogic.UNKNOWN) else emptyList())
        return Result(meta, years, langs)
    }
}

/**
 * T-108 (E16): card counts of the categories page in the database mode (the old path shows the number of cards of each
 * category, not of entries). Counted once per database, kind, language choice and preferred language in the background
 * ([prefetch], a few seconds after the playlist is shown) and kept, so opening the categories page never waits for it;
 * until a count is ready the page shows the number of entries in the shown languages, as before.
 */
internal object CatCounts {
    private class Done(val cat: Catalog, val kind: Kind, val hidden: Set<String>, val pref: List<String>, val counts: Map<Int, Int>)
    @Volatile private var done: List<Done> = emptyList()
    private val scope = CoroutineScope(SupervisorJob() + BgWork.io + BgWork.guard)
    @Volatile private var running = false

    /** T-108 (F53): forgets the counts kept for the previous database before a reload (counted again after it). */
    fun clear() { done = emptyList(); homeSettled = CompletableDeferred<Unit>() }

    /**
     * T-286 (ADR 0009 decision 4): the counts start only after Home's database lists finished or failed ([homeDone]), at most
     * [HOME_WAIT_MS] after the delay, so the 9 s count of the categories does not run beside the Home rows.
     */
    private const val HOME_WAIT_MS = 20_000L
    @Volatile private var homeSettled = CompletableDeferred<Unit>()

    /** Home's database lists are there (or failed, or were not needed): the counts may start. */
    fun homeDone() { homeSettled.complete(Unit) }

    /** The counts of [kind] for the current state, or null when not counted yet. */
    fun get(cat: Catalog, kind: Kind): Map<Int, Int>? {
        val hidden = PlaylistStore.hiddenLangs()
        val pref = LangVersions.pref()
        return done.firstOrNull { it.cat === cat && it.kind == kind && it.hidden == hidden && it.pref == pref }?.counts
    }

    /**
     * Counts movies and series in the background (database mode only); no-op while counting or when already counted.
     * The start waits for Home ([homeDone]) unless [afterHome] is false: the categories page asks for the counts at once and
     * also ends a wait that is already running.
     */
    fun prefetch(c: Context, delayMs: Long = 8_000L, afterHome: Boolean = true) {
        if (!afterHome) homeDone()
        if (PlaylistStore.dbKey == null || running) return
        running = true
        val app = c.applicationContext
        scope.launch {
            try {
                kotlinx.coroutines.delay(delayMs)
                if (afterHome) {
                    val t = SpeedLog.now()
                    val settled = kotlinx.coroutines.withTimeoutOrNull(HOME_WAIT_MS) { homeSettled.await() } != null
                    Diag.note("Category counts (database): " + (if (settled) "started after Home" else "started without Home") + ", waited ${SpeedLog.now() - t} ms")
                }
                Calm.await()   // T-108 (R7): a full read of each kind; only while the remote is not in use (T-096)
                val cat = PlaylistStore.catalog(app) ?: return@launch
                for (kind in listOf(Kind.MOVIE, Kind.SERIES)) {
                    if (get(cat, kind) != null) continue
                    val hidden = PlaylistStore.hiddenLangs()
                    val pref = LangVersions.pref()
                    val t0 = SpeedLog.now()
                    val m = cat.cardCounts(kind, cat.hiddenLangs(PlaylistStore.hiddenNow), pref) ?: continue
                    done = (done.filter { it.cat === cat && it.kind != kind } + Done(cat, kind, hidden, pref, m))
                    Diag.note("Category counts (database): ${m.size} categories of ${kind.name.lowercase()} counted in ${SpeedLog.now() - t0} ms")
                }
            } catch (e: Exception) {
                Diag.note("Category counts (database) not read: " + e.javaClass.simpleName)
            } finally {
                running = false
            }
        }
    }

    /**
     * The preview of a category on the categories page: its last [n] cards newest first, the same as `takeLast(n).reversed()`
     * of the old path's category list (one entry per title and language, one card per title across languages, shown
     * languages and the in-memory filters). Background thread.
     */
    fun preview(c: Context, kind: Kind, name: String, n: Int = 40): List<Item>? {
        val cat = PlaylistStore.catalog(c) ?: return null
        val g = cat.category(kind, name) ?: return null
        val rows = BrowseDbLogic.withoutLids(cat.browseIds(kind, g.id), cat.lidsOf(cat.hiddenLangs(PlaylistStore.hiddenNow)))
        val prefLids = LangVersions.pref().mapNotNull { cat.langIds[it] }.toIntArray()
        val ids = BrowseDbLogic.select(rows, kind == Kind.MOVIE, prefLids, BrowseDbLogic.Order.PROVIDER, 0, categoryOnly = true)
        val shown = PlaylistStore.shownFilter()
        val out = ArrayList<Item>(n)
        var end = ids.size
        // T-108 (F54): the same film from several entries with one TMDB id is shown once (TopRatedLogic.collapse, as the old path)
        val once = BrowseDbLogic.firstPerKey<Item> { TopRatedLogic.keyOf(it.tmdb, MetaRepo.cached(it)?.tmdbId ?: 0, it.kind == Kind.SERIES) }
        // newest first; titles the in-memory filters leave out are skipped (read a little more than needed)
        while (end > 0 && out.size < n) {
            val from = maxOf(0, end - n)
            out.addAll(cat.cards(ids.copyOfRange(from, end)).asReversed().filter { shown(it) && once(it) })
            end = from
        }
        return out.take(n)
    }
}
