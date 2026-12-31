package com.ipvio.stream

/**
 * T-684 (#558): how many pages the title index of a portal asks at once, in which order they are kept, and how long a page
 * takes. Two pages of one category are asked together; after a missing answer or "429" it is one again for the rest of the
 * run. A run begins with [BASELINE_PAGES] single pages, so the log holds the time per page with one and with two on the
 * same portal. Pure logic, no Android.
 */
object CatalogIndexPaceLogic {
    const val WIDTH = 2
    /** Pages read one at a time at the start of a run (the time to compare with). */
    const val BASELINE_PAGES = 40
    /** Pages between two log lines. */
    const val REPORT_PAGES = 500
    /** The first log line with two at a time comes earlier. */
    const val FIRST_REPORT_PAGES = 100

    /**
     * The pages of [cat] to ask at once, from [page] on. [read]: pages of this run so far; [slowed]: a request got no answer
     * in this run. A page behind the last known one is never asked ahead.
     */
    fun pages(cat: CatalogIndexLogic.CatState, page: Int, read: Int, slowed: Boolean): List<Int> {
        if (slowed || read < BASELINE_PAGES) return listOf(page)
        return List(WIDTH) { page + it }.filter { it == page || (it <= cat.pages && it <= CatalogIndexLogic.MAX_PAGES) }
    }

    /** One asked page: [rows] null = no answer. */
    class Page(val rows: List<CatalogIndexLogic.Row>?, val total: Int, val per: Int)

    /** What is kept of the answers: the category's state, the rows in page order, the last page's fingerprint. */
    class Kept(val cat: CatalogIndexLogic.CatState, val rows: List<CatalogIndexLogic.Row>, val fingerprint: String?, val pages: Int)

    /**
     * Keeps the [answers] for the pages [cat].next, next + 1, … strictly in order: the first missing answer ends it (the later
     * page is asked again), and so does the end of the category. A page like the one before ([lastFingerprint]; a portal that
     * ignores p=) adds nothing and ends the category.
     */
    fun keep(cat: CatalogIndexLogic.CatState, answers: List<Page>, lastFingerprint: String?, now: Long): Kept {
        var state = cat
        var fp = lastFingerprint
        val rows = ArrayList<CatalogIndexLogic.Row>()
        var kept = 0
        for (a in answers) {
            val got = a.rows ?: break
            val mark = CatalogIndexLogic.fingerprint(got.map { it.id })
            val again = fp == mark
            fp = mark
            if (!again) rows += got
            state = CatalogIndexLogic.afterRead(state, state.next, if (again) 0 else got.size, CatalogIndexLogic.pagesOf(a.total, a.per), now)
            kept++
            if (state.done) break
        }
        return Kept(state, rows, fp, kept)
    }

    /** Time left for [left] pages, [width] at once, one round every [CatalogIndexLogic.GAP_MS] or [roundMs] if longer. */
    fun leftMs(left: Int, roundMs: Long, width: Int): Long =
        CatalogIndexLogic.leftMs((left.coerceAtLeast(0) + width - 1) / width.coerceAtLeast(1), roundMs)

    /** Time per page as it really passes (answer plus pause), counted apart for one and for two at a time. */
    class Meter {
        private var width = 1
        private var pages = 0
        private var ms = 0L
        private var reported = false

        /** A round of [asked] pages, [kept] of them, took [tookMs]. Returns a line for the log when it is time for one. */
        fun add(asked: Int, kept: Int, tookMs: Long): String? {
            val w = if (asked > 1) WIDTH else 1
            var line: String? = null
            if (w != width) {
                // A single last page of a category while two at a time is not a change of pace
                if (w == 1 && width == WIDTH) return null
                line = take()
                width = w
                reported = false
            }
            pages += kept
            ms += tookMs
            val due = if (!reported && width == WIDTH) FIRST_REPORT_PAGES else REPORT_PAGES
            if (line == null && pages >= due) { line = take(); reported = true }
            return line
        }

        /** The pace changed to one at a time (a missing answer): the line for what was measured with two. */
        fun slowed(): String? {
            val line = take()
            width = 1
            reported = false
            return line
        }

        private fun take(): String? {
            if (pages == 0) return null
            val line = "T-684 title index speed: ${if (width == 1) "one" else "two"} at a time, $pages pages, ${ms / pages} ms per page"
            pages = 0
            ms = 0
            return line
        }
    }
}
