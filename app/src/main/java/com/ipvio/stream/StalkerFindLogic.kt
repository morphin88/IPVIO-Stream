package com.ipvio.stream

/**
 * T-356: find titles on a Stalker portal that were not loaded at start. The app loads only the first page of each
 * movie/series category ([StalkerApi.write]); a title deeper in a big category (e.g. the English "Michael 4K" on
 * page 40 of "ENGLISH MOVIES | 4K") is then missing, and its loaded sibling in another language is shown and played.
 * Portals of this kind often ignore `search=`, but page by name (`sortby=name`). This finds the page a name would be on
 * by a binary search over the pages, within a fixed request budget. Pure logic, no Android imports (JVM tests).
 */
object StalkerFindLogic {
    /** Most portal requests for one title looked up on the detail page. */
    const val DETAIL_BUDGET = 40
    /** Most portal requests for one search text. */
    const val SEARCH_BUDGET = 60
    /** Shortest search text that is looked up on the portal. */
    const val MIN_QUERY = 3

    /** Search look-ups share [SEARCH_BUDGET] requests within this time: typing "mic", "mich", "micha" is one budget. */
    const val SEARCH_WINDOW_MS = 120_000L

    /** Fewer requests left than this: no search look-up (one category needs at least page 1 and the last page). */
    const val MIN_LEFT = 4

    /**
     * All detail-page look-ups share this many requests within [SEARCH_WINDOW_MS]. Opening title after title (each up
     * to [DETAIL_BUDGET]) must not flood a portal that allows one device per account.
     */
    const val DETAIL_WINDOW_BUDGET = 120

    /**
     * A detail page looks up other language versions only when it is opened. The Cinema view of a category shows the
     * focused title's page as a preview while moving (no buttons): moving across a row must not start look-ups.
     */
    fun lookupOnDetail(isLive: Boolean, demo: Boolean, opened: Boolean): Boolean = opened && !isLive && !demo

    /** Requests one detail look-up may make when [left] remain in the shared window; 0 means skip it for now. */
    fun detailBudget(left: Int): Int = if (left < MIN_LEFT) 0 else minOf(DETAIL_BUDGET, left)

    /**
     * Requests allowed within a sliding time window ([windowMs]), shared by several look-ups. [left] says how many are
     * still allowed at [now]; [spend] books requests made at [now]. Not thread-safe: the caller synchronizes.
     */
    class RequestBudget(private val limit: Int, private val windowMs: Long) {
        private val spent = ArrayDeque<Pair<Long, Int>>()

        fun left(now: Long): Int {
            while (spent.isNotEmpty() && now - spent.first().first >= windowMs) spent.removeFirst()
            return (limit - spent.sumOf { it.second }).coerceAtLeast(0)
        }

        fun spend(n: Int, now: Long) { if (n > 0) spent.addLast(now to n) }

        /** T-363: milliseconds from [now] until every booked request has left the window (the whole budget is free again). */
        fun fullIn(now: Long): Long = spent.lastOrNull()?.let { (it.first + windowMs - now).coerceAtLeast(0) } ?: 0
    }

    enum class Order { ASC, DESC, UNSORTED }

    /** Sort key as the portal compares names (case-insensitive; leading blanks count, as on the portal). */
    fun key(name: String): String = name.lowercase()

    /**
     * Order of a list sorted by name from its first page and its last page. Inside page 1 portals often put odd entries
     * first (" I Don't …", "#VanLife"), so only the end of page 1 against the start of the last page is compared.
     * The pages themselves must be ordered in most of their pairs; otherwise the portal ignores `sortby=name`.
     */
    fun order(first: List<String>, last: List<String>): Order {
        if (first.isEmpty() || last.isEmpty()) return Order.UNSORTED
        val a = key(first.last())
        val b = key(last.first())
        val dir = when {
            a < b -> Order.ASC
            a > b -> Order.DESC
            else -> return Order.UNSORTED
        }
        return if (mostlyOrdered(first, dir) && mostlyOrdered(last, dir)) dir else Order.UNSORTED
    }

    /** At least two thirds of the neighbouring pairs of [names] are in order [dir] (a short page counts as ordered). */
    fun mostlyOrdered(names: List<String>, dir: Order): Boolean {
        if (names.size < 3) return true
        var ok = 0
        for (i in 1 until names.size) {
            val c = key(names[i - 1]).compareTo(key(names[i]))
            if ((dir == Order.ASC && c <= 0) || (dir == Order.DESC && c >= 0)) ok++
        }
        return ok * 3 >= (names.size - 1) * 2
    }

    /**
     * Page on which names starting with [target] begin: the last page whose first name is not after [target] in [order].
     * [firstOf] gives the first name of a page (one portal request; null = no answer, the search stops with null).
     * Pages 1 and [pages] are known already ([firstName], [lastFirstName]).
     */
    fun startPage(pages: Int, target: String, order: Order, firstName: String, lastFirstName: String, firstOf: (Int) -> String?): Int? {
        if (order == Order.UNSORTED || pages < 1) return null
        val t = key(target)
        fun notAfter(name: String): Boolean = if (order == Order.ASC) key(name) <= t else key(name) >= t
        if (pages == 1 || !notAfter(firstName)) return 1
        if (notAfter(lastFirstName)) return pages
        var lo = 1
        var hi = pages - 1   // the last page starts after the target, so the answer is below it
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            val f = firstOf(mid) ?: return null
            if (notAfter(f)) lo = mid else hi = mid - 1
        }
        return lo
    }

    /**
     * Name of a portal entry belongs to [title]: it starts with the title, followed by the end or a character that is not
     * a letter or digit ("Michael 4K", "Michael (French)", but not "Michaela"). Exact title matching (year, cleaned name)
     * happens after parsing, by the title key.
     */
    fun matches(portalName: String, title: String, prefix: Boolean = false): Boolean {
        val n = key(portalName.trim())
        val t = key(title.trim())
        if (t.isEmpty() || !n.startsWith(t)) return false
        return prefix || n.length == t.length || !n[t.length].isLetterOrDigit()
    }

    /**
     * A search for [text] can be skipped: an earlier search for a shorter text it starts with ran to the end within its budget
     * ([complete]), so it already found every title starting with [text] (typing on a TV remote is slow; "mic", "mich" …).
     */
    fun coveredBy(text: String, complete: Collection<String>): Boolean {
        val t = key(text.trim())
        return complete.any { t.startsWith(it) }
    }

    /** Names on a page can still start with [target] after it (the run of matching names goes on to the next page). */
    fun continuesAfter(page: List<String>, target: String, order: Order): Boolean {
        val last = page.lastOrNull() ?: return false
        val l = key(last.trim())
        val t = key(target.trim())
        return if (order == Order.ASC) l <= t || l.startsWith(t) else l >= t || l.startsWith(t)
    }

    /** A category that can still hold unloaded titles: id, name as shown, type ("vod"/"series"), titles on the portal. */
    data class Cat(val type: String, val id: String, val name: String, val total: Int)

    /**
     * Categories to look in, best first: language of the category (from its name, [langOf]) is one of [pref]; with a quality
     * word of the title ([quality], e.g. "4K") the categories naming it come first; then the smaller ones (fewer requests).
     * Categories in other languages and of the wrong type are left out.
     */
    fun candidates(cats: List<Cat>, pref: List<String>, langOf: (String) -> String, types: Set<String>, quality: String?): List<Cat> {
        if (pref.isEmpty()) return emptyList()
        val q = quality?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        return cats.filter { it.type in types && langOf(it.name) in pref }
            .sortedWith(
                compareBy<Cat>(
                    { c -> pref.indexOf(langOf(c.name)) },
                    { c -> if (q != null && c.name.lowercase().split(Regex("[^\\p{L}0-9]+")).contains(q)) 0 else 1 },
                    { c -> c.total }
                )
            )
    }

    /** Requests a search in a category of [total] titles needs at most ([per] titles per page): order check, binary search, 2 pages. */
    fun cost(total: Int, per: Int): Int {
        val pages = ((total + per - 1) / per).coerceAtLeast(1)
        var steps = 0
        var n = pages
        while (n > 1) { n = (n + 1) / 2; steps++ }
        return 2 + steps + 2
    }

    /** The shown version of a title needs a look-up: its language is known and not one of [pref], and no version in [pref] is known. */
    fun needsLookup(lang: String, pref: List<String>, knownLangs: Collection<String>): Boolean =
        pref.isNotEmpty() && lang != LangTagLogic.UNKNOWN && lang !in pref && knownLangs.none { it in pref }

    /**
     * T-358: hits of the search in database mode. [db] are the database's hits (null outside database mode, then [mem]
     * stays). The database never holds titles that came from the portal after the first load ([later], item ids), so
     * those are taken from the in-memory hits [mem] and put after the database's hits.
     */
    fun <T> withLater(db: List<T>?, mem: List<T>, later: Set<String>, id: (T) -> String): List<T> {
        if (db == null) return mem
        if (later.isEmpty()) return db
        val have = db.mapTo(HashSet()) { id(it) }
        return db + mem.filter { id(it) in later && have.add(id(it)) }
    }

    /**
     * T-358: search hits among the titles that came from the portal later ([later], item ids) in [all], with the same
     * matching as the search index. Needed in the database mode, where the in-memory index holds only live channels.
     */
    fun laterHits(all: List<Item>, later: Set<String>, q: String): Triple<List<Item>, List<Item>, List<Item>> {
        if (later.isEmpty()) return Triple(emptyList(), emptyList(), emptyList())
        return SearchIndex(all.filter { it.id in later }).find(q)
    }

    /** T-363: leading word that portal names often start with before the word a user types ("The Altruists" for "altrui"). */
    const val ARTICLE = "the "

    /**
     * T-363: texts looked up on the portal for the search text [text] (lower case). A portal pages by name and ignores
     * `search=`, so it can only find names that start with a text. Besides the text itself, the same text after "the " is
     * looked up, unless the text already starts with it. Words further inside a name are found only among loaded titles.
     */
    fun portalTexts(text: String): List<String> {
        val t = key(text.trim())
        if (t.isEmpty()) return emptyList()
        return if (t.startsWith(ARTICLE)) listOf(t) else listOf(t, ARTICLE + t)
    }

    /**
     * T-365: categories searched at the same time with the portal's own search. Small, because the account allows one device
     * and the portal may block a box that sends many requests at once.
     */
    const val SERVER_SEARCH_PARALLEL = 6

    /** T-365: most pages of matches read per category (about 14 to 20 titles each); more matches are rare for one word. */
    const val SERVER_SEARCH_PAGES = 3

    /**
     * T-365: requests of the portal's own search within [SEARCH_WINDOW_MS]. Page 1 of every category comes first (about 130
     * on a big portal); pages 2 and 3 only use what is left above [extraPages]' reserve, so a second search right after
     * still finds the budget for its own page 1 everywhere.
     */
    const val SERVER_SEARCH_BUDGET = 300

    /**
     * T-365: how many of the categories with more pages of matches ([pages]: pages still to read each, in search order) get
     * them now: as many as fit into the [left] requests while [reserve] stay free (page 1 of every category for the next
     * search text). The rest is left out; the search still counts as done, only not as complete.
     */
    fun extraPages(pages: List<Int>, left: Int, reserve: Int): Int {
        var free = left - reserve
        var n = 0
        for (p in pages) { if (p > free) break; free -= p; n++ }
        return n
    }

    /**
     * T-365: time left of the running portal search, from the [elapsedMs] its first [done] of [all] categories took.
     * null while too few are done to tell (fewer than a tenth, at least 3: the first answers come faster than the rest) or
     * when all are done.
     */
    fun etaMs(done: Int, all: Int, elapsedMs: Long): Long? {
        if (done < maxOf(3, all / 10) || done >= all || elapsedMs <= 0) return null
        return elapsedMs * (all - done) / done
    }

    /** T-365: a time as "m:ss" (rounded up to the next second; never negative), the same in every language. */
    fun clock(ms: Long): String {
        val s = ((ms.coerceAtLeast(0) + 999) / 1000)
        return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
    }

    /** T-365: the progress note with the time left: "Portal 40/120 · 0:08 left" (German key, translated by the caller). */
    const val PROGRESS_ETA_NOTE = "Portal {0}/{1} · noch {2}"

    /** T-365: the note while an unfinished portal search waits for its request budget: "Portal search continues in 1:40". */
    const val WAIT_NOTE = "Portal-Suche geht weiter in {0}"

    /** T-365: share of a wait of [totalMs] that is over when [leftMs] remain (0 to 1), for the bar under the hit count. */
    fun waitFraction(leftMs: Long, totalMs: Long): Float =
        if (totalMs <= 0) 1f else (1f - leftMs.toFloat() / totalMs).coerceIn(0f, 1f)

    /** T-365: at least this long between the starts of two portal search requests (at most 10 per second in all). */
    const val SERVER_SEARCH_GAP_MS = 100L

    /** T-365: found titles are added to the list after this many categories, so hits show while the search goes on. */
    const val SERVER_SEARCH_CHUNK = 20

    /** T-365: widest gap between two portal search requests after slow-downs ([slowerGap]). */
    const val SERVER_SEARCH_MAX_GAP_MS = 1000L

    /** T-365: slow-downs after "429 Too Many Requests" within one search before it stops and tries again later. */
    const val SERVER_SEARCH_SLOWDOWNS = 4

    /** T-365: a category that got "429" is searched again this often within the same search. */
    const val SERVER_SEARCH_REQUEUE = 2

    /** T-365: pause after a "429" before the search goes on with wider gaps. */
    const val SERVER_SEARCH_PAUSE_MS = 2_000L

    /** T-365: gap between requests after one more "429": two and a half times wider, at most [SERVER_SEARCH_MAX_GAP_MS]. */
    fun slowerGap(gap: Long): Long = (gap * 5 / 2).coerceIn(SERVER_SEARCH_GAP_MS, SERVER_SEARCH_MAX_GAP_MS)

    /** T-365: wait before searching on after the portal answered "429 Too Many Requests". */
    const val SERVER_SEARCH_BACKOFF_MS = 15_000L

    /**
     * T-365: wait before the automatic retry of an unfinished portal search: [SERVER_SEARCH_BACKOFF_MS] after a 429 answer
     * ([limited]), otherwise until the request budget is free again ([budgetFullIn]).
     */
    fun retryInMs(limited: Boolean, budgetFullIn: Long): Long = if (limited) SERVER_SEARCH_BACKOFF_MS else budgetFullIn

    /**
     * T-365: the note while the portal's own search runs: categories searched so far / all (German key, translated by the caller).
     * Short, because the search panel is narrow; the bar under the hit count shows the same progress.
     */
    const val PROGRESS_NOTE = "Portal {0}/{1}"

    /** T-365: share of the categories searched, for the bar under the hit count (0 to 1; 0 when [total] is 0). */
    fun progressFraction(done: Int, total: Int): Float = if (total <= 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)

    /** T-365: text sent to the portal's search. */
    fun serverText(text: String): String = text.trim()

    /**
     * T-365: the portal really searched (its STB page searches inside a category), judged from the first page of the answer:
     * [names] on the page, [total] matches the portal reports, [catTotal] titles of the category (0 = unknown), [text] the
     * search text. A portal that ignores `search=` sends the normal list: the full total, and names without the text.
     */
    fun serverSearched(names: List<String>, total: Int, catTotal: Int, text: String): Boolean {
        val t = key(text.trim())
        if (names.isEmpty()) return true
        if (names.all { key(it).contains(t) }) return true
        // Filtered by other fields too (original name, actors): fewer than the whole category
        return catTotal > 0 && total in 0 until catTotal
    }

    /**
     * T-365: categories searched with the portal's own search: those of the preferred languages [pref] first (in their
     * order), then every other category of [types], in the portal's order. One request each, so all can be searched.
     */
    fun searchOrder(cats: List<Cat>, pref: List<String>, langOf: (String) -> String, types: Set<String>): List<Cat> {
        val all = cats.filter { it.type in types }
        val rank = { c: Cat -> pref.indexOf(langOf(c.name)).let { if (it < 0) pref.size else it } }
        return all.sortedBy(rank)   // stable: the portal's order stays within each language
    }

    /** T-365: pages of matches to read in one category: [total] matches, [per] per page, at most [SERVER_SEARCH_PAGES]. */
    fun searchPages(total: Int, per: Int): Int {
        if (per <= 0 || total <= 0) return 1
        return ((total + per - 1) / per).coerceIn(1, SERVER_SEARCH_PAGES)
    }

    /** T-363: state of the portal look-up of one search text, shown next to the hit count. */
    enum class Phase { RUNNING, DONE, WAITING, UNFINISHED }

    /**
     * T-363: an unfinished search look-up (budget used up) runs again this often by itself, each time once the whole budget
     * is free again ([RequestBudget.fullIn]), and only while the same text stays on the search screen.
     */
    const val SEARCH_RETRIES = 2

    /** T-363: phase to show after a look-up ended [UNFINISHED] with [retriesLeft] automatic retries still to come. */
    fun afterUnfinished(retriesLeft: Int): Phase = if (retriesLeft > 0) Phase.WAITING else Phase.UNFINISHED

    /**
     * T-363: the note next to the hit count (German key, translated by the caller). [added]: titles the look-up added.
     * WAITING: the request budget ran out and the look-up goes on by itself once it is free; UNFINISHED: it ran out after
     * the last automatic retry, so the user may search again later.
     */
    fun note(phase: Phase, added: Int): String = when (phase) {
        Phase.RUNNING -> "Suche auch auf dem Portal …"
        Phase.WAITING -> "Portal-Suche geht gleich weiter …"
        Phase.UNFINISHED -> "Portal-Suche nicht fertig – versuch es gleich noch mal"
        Phase.DONE -> when {
            added == 1 -> "1 weiterer Titel vom Portal"
            added > 1 -> "{0} weitere Titel vom Portal"
            else -> "Portal durchsucht"
        }
    }
}
