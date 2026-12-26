package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import java.util.Collections
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/**
 * T-356: titles of a Stalker portal that the first load left out (only page 1 of each category is loaded, see
 * [StalkerApi.write]). Two triggers:
 *  - detail page: the shown version is in a language the user does not prefer and no preferred version is known
 *    ([StalkerFindLogic.needsLookup]): the same title is looked for in the categories of the preferred languages;
 *  - search: the search text is looked for in those categories, so titles that were never loaded can be found.
 * Found titles are added to the list like titles loaded on demand ([PlaylistStore.appendItems]); the language index is
 * rebuilt right away so the detail page offers the new version. Each title and each search text is looked up once per
 * session. Requests are capped per look-up ([StalkerFindLogic.DETAIL_BUDGET], [StalkerFindLogic.SEARCH_BUDGET]) and per time
 * window for all look-ups of one kind ([StalkerFindLogic.DETAIL_WINDOW_BUDGET], [StalkerFindLogic.SEARCH_BUDGET]).
 */
object StalkerFind {
    private val lock = Any()
    private val done = HashSet<String>()
    /** Search texts (lower case) whose portal search covered every category within its budget. */
    private val complete = HashSet<String>()

    /** A look-up is running (the detail page and search show a short note). */
    var busy by mutableStateOf(false)
        private set

    /** New list loaded: forget which titles were looked up. */
    fun reset() { synchronized(lock) { done.clear(); complete.clear() }; LangVersions.clearFound(); StalkerApi.clearNamePages() }

    /** Search text being typed now (lower case): a portal search for an older text stops at its next request. */
    @Volatile private var latest = ""

    /** The search text changed (called at once, before the pause after typing). */
    fun typing(q: String) { latest = q.trim().lowercase() }

    /** T-356: all search look-ups share one request budget per time window (typing one word starts several). */
    private val searchBudget = StalkerFindLogic.RequestBudget(StalkerFindLogic.SEARCH_BUDGET, StalkerFindLogic.SEARCH_WINDOW_MS)

    /** T-363: milliseconds until the whole search budget is free again (the wait before an automatic retry). */
    fun searchFreeInMs(): Long = retryWait?.invoke() ?: synchronized(lock) { searchBudget.fullIn(System.currentTimeMillis()) }

    /** T-356: all detail-page look-ups share one request budget per time window (see [StalkerFindLogic.DETAIL_WINDOW_BUDGET]). */
    private val detailBudget = StalkerFindLogic.RequestBudget(StalkerFindLogic.DETAIL_WINDOW_BUDGET, StalkerFindLogic.SEARCH_WINDOW_MS)

    private fun once(key: String): Boolean = synchronized(lock) { done.add(key) }

    private fun cats(c: Context, u: String): List<StalkerFindLogic.Cat> =
        StalkerMore.pending(c, u).map { StalkerFindLogic.Cat(it.type, it.id, it.name, it.total) }

    private fun langOf(name: String): String = LangTagLogic.of(name, "", false)

    /** Detail page of [item]: look for its versions in the preferred languages. Returns the number of titles added. */
    suspend fun lookup(c: Context, item: Item): Int {
        if (item.kind == Kind.LIVE) return 0
        val u = PlaylistStore.shownUrl ?: return 0
        val src = StalkerLogic.parse(u) ?: return 0
        val pref = LangVersions.pref()
        if (!StalkerFindLogic.needsLookup(item.lang, pref, LangVersions.langsOf(item))) return 0
        val wanted = LangMergeLogic.normKey(item.mk)
        val key = "t|$u|$wanted"
        if (!once(key)) return 0
        val types = if (item.kind == Kind.MOVIE) setOf("vod") else setOf("series", "vod")
        val cands = StalkerFindLogic.candidates(cats(c, u), pref, ::langOf, types, item.quality)
        if (cands.isEmpty()) return 0
        val budget = synchronized(lock) { StalkerFindLogic.detailBudget(detailBudget.left(System.currentTimeMillis())) }
        if (budget == 0) {
            synchronized(lock) { done.remove(key) }   // may run when the page is opened again later
            Diag.note("T-356 version look-up skipped: request budget used up for now")
            return 0
        }
        // Leaving the page stops the look-up at its next request (the coroutine of the page is cancelled)
        val ctx = currentCoroutineContext()
        return lookupWith(c, u, item) {
            val f = StalkerApi.findTitle(src, cands, item.title, budget, stopAtFirst = true) { ctx.isActive }
            synchronized(lock) {
                detailBudget.spend(f.requests, System.currentTimeMillis())
                if (f.stopped) done.remove(key)   // not looked up to the end: may run again
            }
            val keep = parse(f).filter { it.kind == item.kind && LangMergeLogic.normKey(it.mk) == wanted }
            Diag.note(
                "T-356 version look-up: ${f.requests} requests, ${keep.size} found" +
                    (if (f.unsorted > 0) ", ${f.unsorted} unsorted" else "") + (if (f.stopped) ", stopped: the page was left" else "")
            )
            keep
        }
    }

    /**
     * T-363: outcome of a search look-up, for the note next to the hit count. [phase] null: nothing to show (no Stalker
     * list, every title already loaded, or the text changed before the look-up ended). [added]: titles added to the list.
     */
    class SearchResult(val phase: StalkerFindLogic.Phase?, val added: Int = 0)

    /**
     * Search text [q]: look for titles starting with it, and with "the " before it (T-363, [StalkerFindLogic.portalTexts]),
     * in the categories of the preferred languages. [onStart] runs on the caller's thread right before the first request.
     */
    suspend fun search(c: Context, q: String, onStart: () -> Unit = {}): SearchResult {
        val none = SearchResult(null)
        val text = q.trim()
        if (text.length < StalkerFindLogic.MIN_QUERY) return none
        val u = PlaylistStore.shownUrl ?: return none
        val src = StalkerLogic.parse(u) ?: return none
        val lower = text.lowercase()
        latest = lower
        // Already searched to the end in this session (this text, or a shorter one it starts with): nothing new on the portal
        if (synchronized(lock) { StalkerFindLogic.coveredBy(lower, complete) }) return SearchResult(StalkerFindLogic.Phase.DONE)
        // Still running from an earlier call (the same text typed again), or ended in categories that ignore sorting by name:
        // no note, so the screen never says "searched" while a look-up is still going
        if (!once("s|$u|$lower")) return none
        // T-583: cancelled before its end (Search left, text changed): the same text may be searched again
        return SearchMarkLogic.marked({ synchronized(lock) { done.remove("s|$u|$lower") } }) { searchMarked(c, u, src, text, lower, onStart) }
    }

    /**
     * T-645: adds the trending titles ([names], normalised) that only the title index knows to the list, so "Popular movies" and
     * the other trending rows show them. Reads the index file only, no portal request. Once per app start and list of names.
     */
    suspend fun trending(c: Context, names: Set<String>): Int {
        val u = PlaylistStore.shownUrl ?: return 0
        if (names.isEmpty() || StalkerLogic.parse(u) == null) return 0
        val key = "w|$u|${names.hashCode()}"
        if (!once(key)) return 0
        return SearchMarkLogic.marked({ synchronized(lock) { done.remove(key) } }) {
            lookupWith(c, u) { parse(CatalogIndex.findTitles(c, u, names)).filter { LibMatch.norm(it.title) in names } }
        }.also { Diag.note("T-645 trending titles from the title index: $it new") }
    }

    /** [search] for a text that was just marked as looked up. */
    private suspend fun searchMarked(c: Context, u: String, src: StalkerLogic.Source, text: String, lower: String, onStart: () -> Unit): SearchResult {
        // T-385: titles of the slow index first: found at once, without a request. A complete, fresh index needs no portal search
        val local = withContext(Dispatchers.IO) { CatalogIndex.find(c, u, lower) }
        val localAdded = if (local.isBlank()) 0 else lookupWith(c, u) { parse(local) }
        if (CatalogIndex.complete(c, u)) {
            synchronized(lock) { complete.add(lower) }
            Diag.note("T-385 search from the title index: $localAdded new, no portal request")
            return SearchResult(StalkerFindLogic.Phase.DONE, localAdded)
        }
        return searchPortal(c, u, src, text, lower, onStart).let { r -> if (localAdded == 0) r else SearchResult(r.phase, r.added + localAdded) }
    }

    /** The portal part of [search]: its own search, or the name look-up when it ignores `search=`. */
    private suspend fun searchPortal(c: Context, u: String, src: StalkerLogic.Source, text: String, lower: String, onStart: () -> Unit): SearchResult {
        val none = SearchResult(null)
        val all = cats(c, u)
        // T-365: the portal's own search, when this portal is not known to ignore it
        if (synchronized(lock) { serverSearch[src.key] } != false) {
            val order = StalkerFindLogic.searchOrder(all, LangVersions.pref(), ::langOf, setOf("vod", "series"))
            if (order.isNotEmpty()) serverSearch(c, u, src, order, text, lower, onStart)?.let { return it }
        }
        retryWait = null
        val cands = StalkerFindLogic.candidates(all, LangVersions.pref(), ::langOf, setOf("vod", "series"), null)
        if (cands.isEmpty()) { synchronized(lock) { done.remove("s|$u|$lower") }; return none }
        val budget = synchronized(lock) { searchBudget.left(System.currentTimeMillis()) }
        if (budget < StalkerFindLogic.MIN_LEFT) {
            synchronized(lock) { done.remove("s|$u|$lower") }   // may run later, when the budget allows it again
            Diag.note("T-356 search on the portal skipped: request budget used up for now")
            return SearchResult(StalkerFindLogic.Phase.UNFINISHED)
        }
        onStart()
        var stopped = false
        var unfinished = false
        var unsorted = false
        val job = currentCoroutineContext()
        val added = lookupWith(c, u) {
            val found = ArrayList<Item>()
            val texts = StalkerFindLogic.portalTexts(lower)
            var used = 0
            var requests = 0
            // T-363: category by category, every text before the next category. The second text reuses the category's first
            // and last page (cached by StalkerApi), so it costs only its own binary search; a budget that runs out leaves
            // whole categories for the next try instead of the second text everywhere.
            run {
                for (cat in cands) for (t in texts) {
                    val left = budget - used
                    if (left < StalkerFindLogic.MIN_LEFT) { unfinished = true; return@run }
                    // A newer search text, or leaving Search (T-583), stops this search at its next request; the requests made so far still count
                    val f = StalkerApi.findTitle(src, listOf(cat), t, left, prefix = true) { latest == lower && job.isActive }
                    used += f.requests
                    requests += f.requests
                    synchronized(lock) { searchBudget.spend(f.requests, System.currentTimeMillis()) }
                    found += parse(f)
                    if (f.stopped) { stopped = true; return@run }
                    // Budget ran out: another try later gets further. A category that ignores sorting by name cannot be searched
                    // this way at all, so it does not ask for another try; it only keeps the text from counting as searched to the end
                    if (f.skipped > 0) unfinished = true
                    if (f.unsorted > 0) unsorted = true
                }
            }
            synchronized(lock) {
                // Not searched to the end (text changed or budget used up): the same text may run again later
                if (stopped || unfinished) done.remove("s|$u|$lower")
                else if (!unsorted) complete.add(lower)
            }
            Diag.note(
                "T-356 search on the portal (${texts.size} texts, ${cands.size} categories): $requests requests, ${found.size} found" +
                    (if (unsorted) ", some categories unsorted" else "") + (if (unfinished) ", budget used up" else "") +
                    (if (stopped) ", stopped: the text changed or Search was left" else "")
            )
            found
        }
        return when {
            stopped -> none
            unfinished -> SearchResult(StalkerFindLogic.Phase.UNFINISHED, added)
            else -> SearchResult(StalkerFindLogic.Phase.DONE, added)
        }
    }

    /**
     * T-365: the portal searches by itself (per source key): true = it does, false = it ignores `search=` (then the search
     * looks up names by paging, [StalkerApi.findTitle]), missing = not known yet (the next search asks once).
     */
    private val serverSearch = HashMap<Int, Boolean>()

    /**
     * T-365: progress of the running portal search: search text (lower case), categories searched so far, categories in all.
     * null = no portal search running. Written from the search's threads, read by the search screen.
     */
    var progress by mutableStateOf<Progress?>(null)
        private set

    /** T-365: [done] of [all] categories (or further pages) searched for [text] (lower case), since [started] (ms). */
    data class Progress(val text: String, val done: Int, val all: Int, val started: Long)

    // A plain write to the global snapshot, one thread at a time: nested snapshots from several threads could conflict and throw
    private fun showProgress(v: Progress?) = synchronized(lock) { progress = v }

    /** T-365: requests of the portal's own search, shared by all search texts within [StalkerFindLogic.SEARCH_WINDOW_MS]. */
    private val serverBudget = StalkerFindLogic.RequestBudget(StalkerFindLogic.SERVER_SEARCH_BUDGET, StalkerFindLogic.SEARCH_WINDOW_MS)

    /** T-365: earliest time the next portal search request may start (requests are spread out, see [StalkerFindLogic.SERVER_SEARCH_GAP_MS]). */
    private var nextAt = 0L

    /** T-365: current gap between two portal search requests; wider after each "429" of the running search. */
    private var gap = StalkerFindLogic.SERVER_SEARCH_GAP_MS

    /** T-365: wait before an automatic retry of the last search: set by the last portal search, see [StalkerFindLogic.retryInMs]. */
    @Volatile private var retryWait: (() -> Long)? = null

    /**
     * T-365: search [order]'s categories with the portal's own search: the first category alone (it tells whether the portal
     * searches at all), then the rest [StalkerFindLogic.SERVER_SEARCH_PARALLEL] at a time, at most one request start every
     * [StalkerFindLogic.SERVER_SEARCH_GAP_MS]. Found titles are added after every [StalkerFindLogic.SERVER_SEARCH_CHUNK]
     * categories, so they show while the search goes on. An answer "429 Too Many Requests" starts no further category.
     * null = this portal ignores `search=`: the caller falls back to paging.
     */
    private suspend fun serverSearch(
        c: Context, u: String, src: StalkerLogic.Source, order: List<StalkerFindLogic.Cat>, text: String, lower: String,
        onStart: () -> Unit,
    ): SearchResult? {
        val key = "s|$u|$lower"
        val st = ServerRun()
        retryWait = {
            val full = synchronized(lock) { serverBudget.fullIn(System.currentTimeMillis()) }
            StalkerFindLogic.retryInMs(st.limitedEver.get(), full)
        }
        if (synchronized(lock) { serverBudget.left(System.currentTimeMillis()) } < 1) {
            synchronized(lock) { done.remove(key) }
            Diag.note("T-365 portal search skipped: request budget used up for now")
            return SearchResult(StalkerFindLogic.Phase.UNFINISHED)
        }
        synchronized(lock) { gap = StalkerFindLogic.SERVER_SEARCH_GAP_MS }
        onStart()
        val job = currentCoroutineContext()
        var settled = false
        try {
            val r = serverRun(c, u, src, order, text, lower, st) { job.isActive }
            settled = true
            return r?.also { res ->
                synchronized(lock) {
                    if (res.phase != StalkerFindLogic.Phase.DONE) done.remove(key)
                    else if (!st.beyond.get()) complete.add(lower)
                }
            } ?: run { synchronized(lock) { done.remove(key) }; null }
        } finally {
            // Cancelled (Search left) or failed: the same text may search again later
            if (!settled) synchronized(lock) { done.remove(key) }
        }
    }

    /** T-365: shared state of one portal search, written from the pool's threads. */
    private class ServerRun {
        val stopped = AtomicBoolean(false)
        val unfinished = AtomicBoolean(false)
        val limited = AtomicBoolean(false)
        val limitedEver = AtomicBoolean(false)
        val beyond = AtomicBoolean(false)
        val failed = AtomicInteger(0)
        val dropped = AtomicInteger(0)
        val requests = AtomicInteger(0)
        val maxRunning = AtomicInteger(0)
        val running = AtomicInteger(0)
        val slowdowns = AtomicInteger(0)
        val found = AtomicInteger(0)
        /** T-583: titles were added; the language index is made once, when the search ends. */
        val grown = AtomicBoolean(false)
        /** Categories and further-page jobs in the progress count. */
        val all = AtomicInteger(0)
    }

    /** T-365: pages [from]..[to] of [cat]'s matches; page 1 first everywhere, further pages afterwards ([StalkerFindLogic.extraPages]). */
    private class Job(val cat: StalkerFindLogic.Cat, val from: Int = 1, val to: Int = 1) {
        val key get() = "${cat.id}:$from"
    }

    /**
     * T-365: the search itself (see [serverSearch]). [active] is false once the screen's coroutine is cancelled: no further
     * request starts. null = the portal ignores `search=`.
     */
    private suspend fun serverRun(
        c: Context, u: String, src: StalkerLogic.Source, order: List<StalkerFindLogic.Cat>, text: String, lower: String,
        run: ServerRun, active: () -> Boolean,
    ): SearchResult? {
        // One request from the shared budget, spread out in time; false = text changed or Search left (stop), budget used up,
        // or the portal asked to slow down (the category goes back into the queue)
        val take: () -> Boolean = take@{
            if (latest != lower || !active()) { run.stopped.set(true); return@take false }
            if (run.limited.get()) return@take false
            val wait = synchronized(lock) {
                val now = System.currentTimeMillis()
                if (serverBudget.left(now) < 1) { run.unfinished.set(true); return@take false }
                serverBudget.spend(1, now)
                run.requests.incrementAndGet()
                val at = maxOf(now, nextAt)
                nextAt = at + gap
                at - now
            }
            if (wait > 0) Thread.sleep(wait)   // on a pool or IO thread, never the main thread
            // The wait may have been long (slowed down): ask again before the request goes out
            if (latest != lower || !active()) { run.stopped.set(true); return@take false }
            !run.limited.get()
        }
        fun one(job: Job, alone: Boolean, into: MutableList<Item>): StalkerApi.Searched {
            run.maxRunning.accumulateAndGet(run.running.incrementAndGet(), ::maxOf)
            try {
                val r = StalkerApi.searchCategory(src, job.cat, text, alone, take, job.from, job.to)
                // A further-page job that did not finish goes back into the queue whole: its rows come with the retry
                val items = if (job.from > 1 && !r.finished) emptyList() else parse(r.m3u)
                synchronized(into) { into += items }
                run.found.addAndGet(items.size)
                if (r.beyond) run.beyond.set(true)
                if (r.limited) { run.limited.set(true); run.limitedEver.set(true) }
                if (r.failed) run.failed.incrementAndGet()
                return r
            } finally { run.running.decrementAndGet() }
        }
        val searched = AtomicInteger(0)
        val started = System.currentTimeMillis()
        fun tick(grow: Int) = showProgress(Progress(lower, if (grow == 0) searched.incrementAndGet() else searched.get(), run.all.addAndGet(grow), started))
        run.all.set(order.size)
        showProgress(Progress(lower, 0, order.size, started))
        try {
            return serverRunBody(c, u, src, order, lower, run, ::one, ::tick)
        } finally {
            showProgress(null)
            // T-583: once instead of after every 20 categories; also when Search was left, for the page that opens now
            if (run.grown.get()) withContext(NonCancellable + Dispatchers.IO) { indexLanguages() }
        }
    }

    /**
     * T-365: the probe and the queue of [serverRun]; [one] searches pages of a category, [tick] counts a job as searched
     * (tick(0)) or adds n jobs to the count (tick(n)). Page 1 of every category comes first; categories with more pages of
     * matches get them afterwards, as far as the budget allows ([StalkerFindLogic.extraPages]).
     */
    private suspend fun serverRunBody(
        c: Context, u: String, src: StalkerLogic.Source, order: List<StalkerFindLogic.Cat>, lower: String, run: ServerRun,
        one: (Job, Boolean, MutableList<Item>) -> StalkerApi.Searched, tick: (Int) -> Unit,
    ): SearchResult? {
        var ignored = false
        var probe: StalkerApi.Searched? = null
        val rank = order.withIndex().associate { it.value.id to it.index }
        // Categories with more pages of matches than page 1 (filled from the pool's threads)
        val later = Collections.synchronizedList(ArrayList<Job>())
        fun note(job: Job, r: StalkerApi.Searched) { if (job.from == 1 && r.finished && r.morePages > 0) later += Job(job.cat, 2, 1 + r.morePages) }
        var added = lookupWith(c, u, grown = run.grown) {
            val got = ArrayList<Item>()
            val job = Job(order.first())
            val first = one(job, true, got)
            probe = first
            if (first.finished) { tick(0); note(job, first) }
            if (first.ignored) {
                ignored = true
                synchronized(lock) { serverSearch[src.key] = false }
                Diag.note("T-365 the portal ignores search=: searching by name pages instead")
            } else if (first.finished) synchronized(lock) { serverSearch[src.key] = true }
            got
        }
        if (ignored) return null
        // Jobs still to run: the probe's own category when it was refused, then the rest. One that got "429 Too Many
        // Requests" (or was not started because of one) goes back into the queue up to SERVER_SEARCH_REQUEUE times.
        val probeDone = probe?.finished == true
        val pending = ArrayDeque((if (probeDone) order.drop(1) else order).map { Job(it) })
        val tries = HashMap<String, Int>()
        if (!probeDone) tries[Job(order.first()).key] = 1
        // No answer at all to the first request (portal down, no connection): no further category now; a retry later
        if (probe?.failed == true) { pending.clear(); run.dropped.incrementAndGet() }
        var extra = 0
        val pool = Executors.newFixedThreadPool(StalkerFindLogic.SERVER_SEARCH_PARALLEL)
        try {
            for (pass in 1..2) {
                if (pass == 2) {
                    // Pages 2 and 3 where there are more matches, only with requests to spare (see SERVER_SEARCH_BUDGET)
                    // Not after a stop, a used-up budget, or categories left out: those make the search unfinished anyway
                    if (run.stopped.get() || run.unfinished.get() || pending.isNotEmpty() || run.dropped.get() > 0) break
                    val wanted = later.sortedBy { rank[it.cat.id] ?: Int.MAX_VALUE }
                    val left = synchronized(lock) { serverBudget.left(System.currentTimeMillis()) }
                    extra = StalkerFindLogic.extraPages(wanted.map { it.to - it.from + 1 }, left, order.size)
                    if (extra < wanted.size) run.beyond.set(true)
                    if (extra == 0) break
                    tick(extra)
                    pending.addAll(wanted.take(extra))
                }
                drain(c, u, pending, tries, pool, run, one, tick, ::note).let { added += it }
            }
        } finally { pool.shutdownNow() }
        // Left in the queue (budget, slow-downs) or given up: the search is not complete, a retry may get further
        val left = pending.size + run.dropped.get()
        Diag.note(
            "T-365 portal search (${order.size} categories, up to ${StalkerFindLogic.SERVER_SEARCH_PARALLEL} at a time, " +
                "most at once ${run.maxRunning.get()}): ${run.requests.get()} requests, ${run.found.get()} found, $added new" +
                (if (later.isNotEmpty()) ", further pages in $extra of ${later.size} categories" else "") +
                (if (left > 0) ", $left categories not searched" else "") +
                (if (run.failed.get() > 0) ", ${run.failed.get()} without answer" else "") +
                (if (run.slowdowns.get() > 0) ", slowed down ${run.slowdowns.get()} times after 429 (gap $gap ms)" else "") +
                (if (run.beyond.get()) ", more matches than read in some categories" else "") +
                (if (run.stopped.get()) ", stopped" else "")
        )
        return when {
            run.stopped.get() -> SearchResult(null)
            left > 0 || run.unfinished.get() -> SearchResult(StalkerFindLogic.Phase.UNFINISHED, added)
            else -> SearchResult(StalkerFindLogic.Phase.DONE, added)
        }
    }

    /** T-365: runs [pending]'s jobs on [pool], [StalkerFindLogic.SERVER_SEARCH_CHUNK] at a time; returns the titles added. */
    private suspend fun drain(
        c: Context, u: String, pending: ArrayDeque<Job>, tries: HashMap<String, Int>, pool: java.util.concurrent.ExecutorService,
        run: ServerRun, one: (Job, Boolean, MutableList<Item>) -> StalkerApi.Searched, tick: (Int) -> Unit,
        note: (Job, StalkerApi.Searched) -> Unit,
    ): Int {
        var added = 0
        while (pending.isNotEmpty() && !run.stopped.get() && !run.unfinished.get()) {
            if (run.limited.get()) {
                // The portal asked to slow down: wider gaps from now on, a short pause, then on with the queue
                if (run.slowdowns.incrementAndGet() > StalkerFindLogic.SERVER_SEARCH_SLOWDOWNS) break
                synchronized(lock) { gap = StalkerFindLogic.slowerGap(gap) }
                delay(StalkerFindLogic.SERVER_SEARCH_PAUSE_MS)
                run.limited.set(false)
            }
            val chunk = List(minOf(StalkerFindLogic.SERVER_SEARCH_CHUNK, pending.size)) { pending.removeFirst() }
            added += lookupWith(c, u, grown = run.grown) {
                val got = ArrayList<Item>()
                val again = Collections.synchronizedList(ArrayList<Job>())
                chunk.map { job ->
                    pool.submit {
                        val r = try {
                            if (run.stopped.get() || run.unfinished.get()) null else one(job, false, got)
                        } catch (e: Exception) {
                            // Not searched; the titles the other threads found stay in [got]
                            Diag.note("T-365 portal search of one category failed: ${e.javaClass.simpleName}")
                            run.dropped.incrementAndGet(); tick(0)
                            return@submit
                        }
                        if (r?.finished == true) { note(job, r); tick(0); return@submit }
                        if (run.stopped.get()) return@submit
                        if (r == null) { again += job; return@submit }
                        val n = synchronized(tries) { ((tries[job.key] ?: 0) + 1).also { tries[job.key] = it } }
                        if (n <= StalkerFindLogic.SERVER_SEARCH_REQUEUE) again += job else { run.dropped.incrementAndGet(); tick(0) }
                    }
                }.forEach { it.get() }
                pending.addAll(again)
                got
            }
        }
        return added
    }

    private fun parse(m3u: String): List<Item> = if (m3u.isBlank()) emptyList() else M3uParser.parse("#EXTM3U\n" + m3u)

    private fun parse(f: StalkerApi.Found): List<Item> = if (f.m3u.isBlank()) emptyList() else M3uParser.parse("#EXTM3U\n" + f.m3u)

    /**
     * [opened]: the title whose versions were looked up. It joins the found versions, so a version found later (and
     * shown instead, see [LangVersions.preferredSeries]) also offers the one that was opened.
     * [grown] (T-583): set when titles were added; the caller then makes the language index itself, see [indexLanguages].
     */
    private suspend fun lookupWith(c: Context, u: String, opened: Item? = null, grown: AtomicBoolean? = null, find: () -> List<Item>): Int = withContext(Dispatchers.IO) {
        busy = true
        try {
            val found = runCatching(find).onFailure { Diag.note("T-356 look-up failed: ${it.javaClass.simpleName}") }.getOrDefault(emptyList())
            LangVersions.addFound(if (found.isNotEmpty() && opened != null) listOf(opened) + found else found)
            val fresh = PlaylistStore.appendItems(c, u, found)
            if (fresh.isNotEmpty()) { if (grown != null) grown.set(true) else indexLanguages() }
            fresh.size
        } finally {
            busy = false
        }
    }

    /** The language index of the list with the titles just added. Off the main thread. */
    private fun indexLanguages() {
        runCatching { LangVersions.build(PlaylistStore.channels) }
            .onFailure { Diag.note("T-356 language index not rebuilt: ${it.javaClass.simpleName}") }
    }
}
