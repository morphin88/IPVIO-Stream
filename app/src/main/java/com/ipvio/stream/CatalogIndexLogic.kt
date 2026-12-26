package com.ipvio.stream

/**
 * T-385: pure rules of the slow title index of a Stalker portal ([CatalogIndex]). The first load reads only page 1 of each
 * category; the index reads every further page in the background, one request every [GAP_MS], and keeps the titles in a
 * compressed file, so search finds every title of the portal without asking it.
 *
 * Keeping it up to date costs few requests ([delta]): each list load brings the title count of every category for free.
 * A category whose count did not change costs nothing; one that grew is read from page 1 (newest first) until a title the
 * index has; one that shrank (titles removed) is read again on its own, at most every [REREAD_MS]. Without a list load,
 * one page per category is asked every [PROBE_MS].
 */
object CatalogIndexLogic {
    /** Time between two index requests: slow on purpose (the account allows one device; playback comes first). */
    const val GAP_MS = 1_000L

    /** Wait after "429 Too Many Requests" or no answer before the index asks again. */
    const val BACKOFF_MS = 60_000L

    /** A day: the free check against the list's counts runs at most this often per category. */
    const val REFRESH_MS = 24 * 60 * 60 * 1000L

    /** Without a newer list, page 1 of each category is asked after this long (one request each). */
    const val PROBE_MS = 7 * REFRESH_MS

    /** A category that lost titles is read again at most this often (removed titles leave search within this time). */
    const val REREAD_MS = 14 * REFRESH_MS

    /** Pages read before the found titles are written to the file and the state is saved (a restart goes on from there). */
    const val FLUSH_PAGES = 20

    /** Most titles one index search returns (a short word can match thousands). */
    const val FIND_MAX = 500

    /**
     * Most pages read per category: a portal that never ends a category (or reports a huge total) cannot keep the index
     * reading forever. 3000 pages are about 42,000 titles, more than the biggest category of a big portal (about 16,000).
     */
    const val MAX_PAGES = 3_000

    /** Largest index file: no further titles are written beyond it (about 40 times the size of a 200,000-title portal). */
    const val MAX_FILE_BYTES = 200L * 1024 * 1024

    /** A category that still misses titles after a refresh is read again at most this often (a portal's count can be wrong). */
    const val GAP_REREAD_MS = 4 * REREAD_MS

    /** Fingerprint of a page (first id, last id, count): a portal that sends the same page again ends the category. */
    fun fingerprint(ids: List<String>): String = ids.firstOrNull().orEmpty() + "|" + ids.lastOrNull().orEmpty() + "|" + ids.size

    /** Titles per page when the portal does not say (Stalker portals send 14). */
    const val DEFAULT_PER = 14

    /** One title in the index file: one line, tab-separated. [entry] is the title's two M3U lines as the app loads them. */
    data class Row(val id: String, val type: String, val cat: String, val year: String, val added: String, val name: String, val entry: String)

    private fun clean(s: String) = s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')

    /** [row] as one line; the M3U entry's line break becomes a tab, so it stays one line. */
    fun encode(row: Row): String {
        // The address is the last line; anything before it is the #EXTINF line (a line break inside a name is cleaned)
        val e = row.entry.trim()
        if (!e.contains('\n')) return ""
        val info = clean(e.substringBeforeLast('\n'))
        val url = clean(e.substringAfterLast('\n'))
        return listOf(row.id, row.type, row.cat, row.year, row.added, row.name).joinToString("\t") { clean(it) } + "\t" + info + "\t" + url
    }

    /** A line of the index file; null for a broken line (a crash in the middle of a write). */
    fun decode(line: String): Row? {
        val f = line.split('\t')
        if (f.size != 8 || f[0].isEmpty() || !f[6].startsWith("#EXTINF")) return null
        return Row(f[0], f[1], f[2], f[3], f[4], f[5], f[6] + "\n" + f[7])
    }

    /** The title [name] matches the search [text]: contains it, case ignored (as the portal's own search). */
    fun matches(name: String, text: String): Boolean {
        val t = text.trim().lowercase()
        return t.isNotEmpty() && name.lowercase().contains(t)
    }

    /**
     * Index state of one category: [next] page to read in the first pass, [done] read to the end, [newest] id of the newest
     * title (page 1, first row) when it was last read, [pages] pages the category has (from the portal's total), [refreshed]
     * time of the last read of page 1 (ms).
     */
    data class CatState(
        val type: String, val id: String, val name: String, val next: Int = 2, val done: Boolean = false,
        val newest: String = "", val pages: Int = 0, val refreshed: Long = 0L,
        /** Last time the category was read again from the start (ms); stored. */
        val reread: Long = 0L,
        /** Titles the portal has in it, from the last list load or probe; not stored. */
        val total: Int = 0,
        /** The last list no longer has it (or only its one page); kept for [REREAD_MS], then dropped. */
        val gone: Boolean = false,
    ) {
        /** Key of the category in counts and in the index file's lines. */
        val key: String get() = "$type\t$id"
    }

    /**
     * The state file: a header with the index file's length when the state was saved ([bytes]: everything up to there is
     * whole), then one line per category.
     */
    fun encodeState(cats: List<CatState>, bytes: Long): String = "v1\t$bytes\n" + cats.joinToString("\n") {
        listOf(it.type, it.id, it.next.toString(), if (it.done) "1" else "0", it.newest, it.pages.toString(), it.refreshed.toString(), clean(it.name), it.reread.toString(), if (it.gone) "1" else "0")
            .joinToString("\t")
    }

    fun decodeState(text: String?): List<CatState> {
        val lines = text?.lines() ?: return emptyList()
        if (lines.firstOrNull()?.substringBefore('\t') != "v1") return emptyList()
        return lines.drop(1).mapNotNull { l ->
            val f = l.split('\t')
            // 8 fields: a state saved before the delta update (no reread time, no gone mark)
            if (f.size < 8) return@mapNotNull null
            CatState(f[0], f[1], f[7], f[2].toIntOrNull() ?: 2, f[3] == "1", f[4], f[5].toIntOrNull() ?: 0, f[6].toLongOrNull() ?: 0L,
                f.getOrNull(8)?.toLongOrNull() ?: 0L, gone = f.getOrNull(9) == "1")
        }
    }

    /** Length of the index file the state was saved with; -1 = not known. */
    fun stateBytes(text: String?): Long = text?.lineSequence()?.firstOrNull()?.substringAfter('\t', "")?.toLongOrNull() ?: -1L

    /**
     * Categories (keys) whose titles must leave the file at start: those with titles in it ([inFile]) that are not in use
     * any more, and those whose saved state could not be read, since they are read from the start again (else every title
     * would be in the file twice).
     */
    fun orphans(inFile: Set<String>, saved: List<CatState>, now: List<CatState>): Set<String> =
        inFile - saved.mapTo(HashSet()) { it.key }.intersect(now.mapTo(HashSet()) { it.key })

    /** What to do with the index file at start: keep it, cut it back to the saved length, or start again. */
    enum class Recovery { KEEP, CUT, RESET }

    /**
     * The file is [fileBytes] long, the state was saved with [savedBytes]. Longer: a write after the last save (perhaps cut
     * off by a crash, which would make every later member unreadable): cut it back, those pages are read again. Shorter: the
     * file was lost or cleared, so the state no longer fits it: start again.
     */
    fun recovery(fileBytes: Long, savedBytes: Long): Recovery = when {
        savedBytes < 0 -> if (fileBytes > 0) Recovery.RESET else Recovery.KEEP
        fileBytes > savedBytes -> Recovery.CUT
        fileBytes < savedBytes -> Recovery.RESET
        else -> Recovery.KEEP
    }

    /**
     * The state for the portal's categories [cats] (type, id, name, total titles): known categories keep their state, new
     * ones start at page 2 (page 1 comes with the list). A category missing from [cats] was removed, shrank to one page,
     * failed once or was loaded to its end while browsing: it is kept ([CatState.gone]) until it was not checked for
     * [REREAD_MS], then dropped (its titles leave the file, see [CatalogIndex]).
     */
    fun merge(old: List<CatState>, cats: List<StalkerFindLogic.Cat>, now: Long): List<CatState> {
        val byKey = old.associateBy { it.key }
        val here = cats.mapTo(HashSet()) { it.type + "\t" + it.id }
        val gone = if (cats.isEmpty()) emptyList()
            else old.filter { it.key !in here && it.done && now - it.refreshed < REREAD_MS }.map { it.copy(gone = true) }
        return cats.map { c ->
            val pages = pagesOf(c.total, DEFAULT_PER)
            // The portal's current total decides (a category shrinks or grows); a finished one keeps the count it ended with
            byKey[c.type + "\t" + c.id]?.let { o ->
                o.copy(name = c.name, total = c.total, gone = false, pages = if (o.done) o.pages else if (pages > 0) maxOf(pages, o.next - 1) else o.pages)
            }
                ?: CatState(c.type, c.id, c.name, pages = pages, done = c.total in 1..DEFAULT_PER, total = c.total)
        } + gone
    }

    fun pagesOf(total: Int, per: Int): Int = if (total <= 0 || per <= 0) 0 else ((total.toLong() + per - 1) / per).toInt().coerceAtMost(MAX_PAGES)

    /** What the index does next. */
    sealed interface Step {
        /** Read page [page] of category [cat] in the first pass. */
        data class Read(val cat: CatState, val page: Int) : Step
        /** Read category [cat] from page 1 until a known title (it grew, or the weekly probe). */
        data class Refresh(val cat: CatState) : Step
        /** The list's count of [cat] fits the index: nothing to ask, only note the check. */
        data class Fresh(val cat: CatState) : Step
        /** [cat] lost titles: drop its titles from the file and read it again. */
        data class Reread(val cat: CatState) : Step
        /** Nothing to do before [atMs]. */
        data class Idle(val atMs: Long) : Step
    }

    /** Next step at time [now]: the first pass first, in the given order; then refreshes that are due. */
    /** What the list's count says about a category that has [count] titles in the index. */
    enum class Delta { NONE, NEW, REREAD }

    /**
     * Compares the portal's [total] with the index's [count] of a category. Page 1 (up to [DEFAULT_PER] titles) comes with
     * the list and may or may not be in the index, so differences up to one page are no change. More than one page over the
     * total: titles were removed, read the category again, unless that was done in the last [REREAD_MS].
     */
    fun delta(total: Int, count: Int, reread: Long, now: Long): Delta = when {
        total <= 0 -> Delta.NONE
        count > total + DEFAULT_PER -> if (now - reread >= REREAD_MS) Delta.REREAD else Delta.NONE
        total > count + DEFAULT_PER -> Delta.NEW
        else -> Delta.NONE
    }

    /**
     * After a refresh of [cat], which has [count] titles now: read it again from the start? Yes when titles were removed
     * ([delta]), or when more than a page is still missing: the hole lies below the first known title, where no refresh gets.
     */
    fun rereadAfterRefresh(cat: CatState, count: Int, now: Long): Boolean = when (delta(cat.total, count, cat.reread, now)) {
        Delta.REREAD -> true
        Delta.NEW -> now - cat.reread >= GAP_REREAD_MS
        Delta.NONE -> false
    }

    /**
     * Next step at time [now]: the first pass first, in the given order. Then the free check of each category against the
     * list loaded at [listAt] ([counts]: titles per category in the index, key "type\tid"); then the weekly probe.
     */
    fun next(cats: List<CatState>, now: Long, listAt: Long = 0L, counts: Map<String, Int> = emptyMap()): Step {
        @Suppress("NAME_SHADOWING") val cats = cats.filter { !it.gone }
        cats.firstOrNull { !it.done }?.let { return Step.Read(it, it.next) }
        // A list time after now (a wrong clock) counts as now, so a checked category is not checked again at once
        val at = minOf(listAt, now)
        cats.firstOrNull { at > it.refreshed && it.total > 0 }?.let { c ->
            return when (delta(c.total, counts[c.key] ?: 0, c.reread, now)) {
                Delta.NONE -> Step.Fresh(c)
                Delta.NEW -> Step.Refresh(c)
                Delta.REREAD -> Step.Reread(c)
            }
        }
        cats.minByOrNull { it.refreshed }?.let { c ->
            return if (now - c.refreshed >= PROBE_MS) Step.Refresh(c) else Step.Idle(c.refreshed + PROBE_MS)
        }
        return Step.Idle(now + PROBE_MS)
    }

    /** [cat] is read again from the start (page 1 comes with the list): its old titles were dropped from the file. */
    fun startReread(cat: CatState, now: Long): CatState =
        cat.copy(next = 2, done = false, pages = pagesOf(cat.total, DEFAULT_PER).coerceAtLeast(1), reread = now, refreshed = 0L)

    /** After page [page] of [cat] gave [rows] titles: a page with no titles, or the last page, ends the first pass. */
    fun afterRead(cat: CatState, page: Int, rows: Int, pages: Int, now: Long): CatState {
        val all = maxOf(cat.pages, pages).coerceAtMost(MAX_PAGES)
        val end = rows == 0 || (all > 0 && page >= all) || page >= MAX_PAGES
        // At the end the real page count is known: an empty page means the one before was the last (the list's total was too high)
        val real = if (!end) all else if (rows == 0) maxOf(page - 1, 1) else page
        return cat.copy(next = page + 1, done = end, pages = real, refreshed = if (end && cat.refreshed == 0L) now else cat.refreshed)
    }

    /**
     * Daily refresh: page [page] gave the ids [ids] (newest first). It stops at the first id it already knows ([known]) or at
     * an empty page; [stop] true = no further page. [keep]: how many of the ids are new.
     */
    data class RefreshPage(val keep: Int, val stop: Boolean)

    /** Most pages a refresh reads: the category's pages as last read or by the portal's [total] now (it may have grown). */
    fun refreshPages(cat: CatState, total: Int): Int = maxOf(cat.pages, pagesOf(total, DEFAULT_PER), 1)

    fun refreshPage(ids: List<String>, known: (String) -> Boolean): RefreshPage {
        val i = ids.indexOfFirst(known)
        return if (i >= 0) RefreshPage(i, true) else RefreshPage(ids.size, ids.isEmpty())
    }

    /** Pages read and pages in all of the first pass (for the progress bar and the time left). */
    fun progress(cats: List<CatState>): Pair<Int, Int> {
        var read = 0
        var all = 0
        for (c in cats) {
            val p = maxOf(c.pages, 1)
            all += p
            read += if (c.done) p else (c.next - 1).coerceIn(0, p)
        }
        return read to all
    }

    /** Time left of the first pass: [left] pages, one every [GAP_MS] (plus the answer time [perPageMs] seen so far). */
    fun leftMs(left: Int, perPageMs: Long): Long = left.coerceAtLeast(0) * maxOf(GAP_MS, perPageMs)

    /** Every category read to the end, and none waits for its probe for longer than a day past due: search needs no portal. */
    fun complete(cats: List<CatState>, now: Long): Boolean =
        cats.any { !it.gone } && cats.all { it.gone || (it.done && now - it.refreshed < PROBE_MS + REFRESH_MS) }

    /** The progress note in Settings: "Title index: 3200/14000 pages · 0:45 left" (German key, translated by the caller). */
    const val PROGRESS_NOTE = "Titelindex: {0}/{1} Seiten · noch {2}"

    /** The note when every page is read: "Title index: 198000 titles, complete". */
    const val DONE_NOTE = "Titelindex: {0} Titel, vollständig"

    /** The note while the index waits (something plays, a portal search runs, or the portal asked to slow down). */
    const val PAUSED_NOTE = "Titelindex pausiert"

    /** A time as "h:mm" for long waits, "m:ss" below an hour (the same in every language). */
    fun clock(ms: Long): String {
        val s = (ms.coerceAtLeast(0) + 999) / 1000
        return if (s >= 3600) "${s / 3600}:${((s % 3600) / 60).toString().padStart(2, '0')} h" else StalkerFindLogic.clock(ms)
    }

    /**
     * The line in Settings for [read] of [all] pages, [titles] kept, [leftMs] time left (null = not known), [paused], [complete];
     * [tr] translates a German key.
     */
    fun line(read: Int, all: Int, titles: Int, leftMs: Long?, paused: Boolean, complete: Boolean, tr: (String) -> String): String = when {
        complete || (all > 0 && read >= all) -> tr(DONE_NOTE).replace("{0}", titles.toString())
        else -> (if (paused) tr(PAUSED_NOTE) + " · " else "") +
            tr(PROGRESS_NOTE).replace("{0}", read.toString()).replace("{1}", all.toString()).replace("{2}", leftMs?.let { clock(it) } ?: "…")
    }

    /** T-488: the note on the search page while the index is not complete: "Building the title index: 4 % · 3:46 h left". */
    const val SEARCH_NOTE = "Titelindex wird aufgebaut: {0} % · noch {1}"

    /** T-488: the line under [SEARCH_NOTE]: the search works already, and the index only grows while the app is open. */
    const val SEARCH_HINT = "Du kannst schon alles suchen. Mit dem fertigen Index geht es schneller. Er wächst, solange die App offen ist."

    /** T-488: [SEARCH_NOTE] for [read] of [all] pages and [leftMs] (null = not known), or null when there is nothing to say. */
    fun searchNote(read: Int, all: Int, leftMs: Long?, complete: Boolean, tr: (String) -> String): String? =
        if (complete || all <= 0 || read >= all) null
        else tr(SEARCH_NOTE).replace("{0}", (read * 100L / all).toString()).replace("{1}", leftMs?.let { clock(it) } ?: "…")
}
