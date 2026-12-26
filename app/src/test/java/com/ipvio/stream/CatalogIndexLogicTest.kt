package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-385: the slow title index of a Stalker portal: file lines, category state, steps, progress and texts. */
class CatalogIndexLogicTest {
    private val L = CatalogIndexLogic
    private val day = L.REFRESH_MS

    private fun row(id: String = "42", name: String = "Dirty Harry") = CatalogIndexLogic.Row(
        id, "vod", "7", "1971", "2026-12-16 07:43:00", name,
        "#EXTINF:-1 tvg-logo=\"http://p/x.jpg\" group-title=\"EN MOVIES\",$name (1971)\nstalker://1/movie/abc",
    )

    @Test fun `a row survives encode and decode as one line`() {
        val line = L.encode(row())
        assertFalse(line.contains('\n'))
        assertEquals(row(), L.decode(line))
    }

    @Test fun `tabs and line breaks inside fields do not break the line`() {
        val r = row(name = "Bad\tName\nHere")
        val back = L.decode(L.encode(r))
        assertEquals("Bad Name Here", back?.name)
    }

    @Test fun `broken lines are skipped`() {
        assertNull(L.decode(""))
        assertNull(L.decode("42\tvod\t7"))
        assertNull(L.decode("\tvod\t7\t1971\tx\tName\t#EXTINF:-1,Name\turl"))
        assertNull(L.decode("42\tvod\t7\t1971\tx\tName\tnot-an-entry\turl"))
        assertEquals("", L.encode(row().copy(entry = "only one line")))
    }

    @Test fun `search matches anywhere in the name, case ignored`() {
        assertTrue(L.matches("When Harry Met Sally", "harry"))
        assertTrue(L.matches("DIRTY HARRY", " Harry "))
        assertFalse(L.matches("Avatar", "harry"))
        assertFalse(L.matches("Avatar", "  "))
    }

    @Test fun `category state survives encode and decode`() {
        val cats = listOf(
            CatalogIndexLogic.CatState("vod", "7", "EN MOVIES", next = 12, done = false, newest = "99", pages = 400, refreshed = 0),
            CatalogIndexLogic.CatState("series", "3", "TR\tSERIES", next = 50, done = true, newest = "5", pages = 49, refreshed = 123),
        )
        val back = L.decodeState(L.encodeState(cats, 1234))
        assertEquals(cats[0], back[0])
        assertEquals("TR SERIES", back[1].name)
        assertEquals(true, back[1].done)
        assertTrue(L.decodeState(null).isEmpty())
        assertTrue(L.decodeState("v0\nx").isEmpty())
    }

    @Test fun `merge keeps known categories, adds new ones at page 2 and drops gone ones`() {
        val old = listOf(CatalogIndexLogic.CatState("vod", "7", "OLD NAME", next = 30, pages = 100), CatalogIndexLogic.CatState("vod", "8", "GONE", next = 5, pages = 10))
        val m = L.merge(old, listOf(StalkerFindLogic.Cat("vod", "7", "EN MOVIES", 1400), StalkerFindLogic.Cat("series", "3", "TR", 70)), 1_000L)
        assertEquals(2, m.size)
        assertEquals(30, m[0].next)
        assertEquals("EN MOVIES", m[0].name)
        assertEquals(100, m[0].pages)   // 1400 titles = 100 pages
        // The total shrank: the new count wins, but never below the pages already read
        val shrunk = L.merge(listOf(CatalogIndexLogic.CatState("vod", "7", "A", next = 4, pages = 1133)), listOf(StalkerFindLogic.Cat("vod", "7", "A", 70)), 1_000L)
        assertEquals(5, shrunk[0].pages)
        val read = L.merge(listOf(CatalogIndexLogic.CatState("vod", "7", "A", next = 9, pages = 1133)), listOf(StalkerFindLogic.Cat("vod", "7", "A", 70)), 1_000L)
        assertEquals(8, read[0].pages)
        assertEquals(CatalogIndexLogic.CatState("series", "3", "TR", next = 2, pages = 5, total = 70), m[1])
    }

    @Test fun `a category with one page or less is done at once`() {
        val m = L.merge(emptyList(), listOf(StalkerFindLogic.Cat("vod", "1", "SMALL", 10)), 1_000L)
        assertTrue(m[0].done)
    }

    @Test fun `first pass goes category by category, then due refreshes, then waits`() {
        val a = CatalogIndexLogic.CatState("vod", "1", "A", next = 3, pages = 5)
        val b = CatalogIndexLogic.CatState("vod", "2", "B", done = true, pages = 5, refreshed = 1_000)
        assertEquals(CatalogIndexLogic.Step.Read(a, 3), L.next(listOf(b, a), 2_000))
        val a2 = a.copy(done = true, refreshed = 5_000)
        assertEquals(CatalogIndexLogic.Step.Refresh(b), L.next(listOf(a2, b), 1_000 + L.PROBE_MS))
        assertEquals(CatalogIndexLogic.Step.Idle(1_000 + L.PROBE_MS), L.next(listOf(a2, b), 2_000))
    }

    @Test fun `after a read the last page or an empty page ends the first pass`() {
        val c = CatalogIndexLogic.CatState("vod", "1", "A", next = 4, pages = 5)
        assertEquals(CatalogIndexLogic.CatState("vod", "1", "A", next = 5, pages = 5), L.afterRead(c, 4, 14, 5, 99))
        val last = L.afterRead(c, 5, 3, 5, 99)
        assertTrue(last.done)
        assertEquals(99L, last.refreshed)
        // An empty page: the page before was the last one, whatever the list's total said
        val empty = L.afterRead(c.copy(pages = 1133), 6, 0, 0, 99)
        assertTrue(empty.done)
        assertEquals(5, empty.pages)
        // The portal reports more pages than known: the category goes on
        assertFalse(L.afterRead(c, 5, 14, 9, 99).done)
    }

    @Test fun `refresh stops at the first known title`() {
        val known = setOf("5", "6")
        assertEquals(CatalogIndexLogic.RefreshPage(2, true), L.refreshPage(listOf("9", "8", "5", "4")) { it in known })
        assertEquals(CatalogIndexLogic.RefreshPage(3, false), L.refreshPage(listOf("9", "8", "7")) { it in known })
        assertEquals(CatalogIndexLogic.RefreshPage(0, true), L.refreshPage(emptyList()) { it in known })
    }

    @Test fun `progress counts read pages of every category`() {
        val cats = listOf(
            CatalogIndexLogic.CatState("vod", "1", "A", next = 11, pages = 100),
            CatalogIndexLogic.CatState("vod", "2", "B", done = true, pages = 50),
            CatalogIndexLogic.CatState("vod", "3", "C", next = 2, pages = 0),
        )
        assertEquals(10 + 50 + 1 to 100 + 50 + 1, L.progress(cats))
    }

    @Test fun `time left uses the slower of the gap and the answer time`() {
        assertEquals(10_000L, L.leftMs(10, 200))
        assertEquals(25_000L, L.leftMs(10, 2_500))
        assertEquals(0L, L.leftMs(-3, 200))
    }

    @Test fun `complete only when every category is read and fresh`() {
        val now = 10 * day
        val fresh = CatalogIndexLogic.CatState("vod", "1", "A", done = true, refreshed = now - day)
        assertTrue(L.complete(listOf(fresh), now))
        assertFalse(L.complete(listOf(fresh, fresh.copy(id = "2", done = false)), now))
        assertTrue(L.complete(listOf(fresh.copy(refreshed = now - 7 * day)), now))
        assertFalse(L.complete(listOf(fresh.copy(refreshed = now - 9 * day)), now))
        assertFalse(L.complete(emptyList(), now))
    }

    @Test fun `one request per second takes about 4 hours for a big portal`() {
        // About 14,000 pages on a portal with 198,000 titles
        assertEquals(1_000L, L.GAP_MS)
        assertEquals("3:53 h", L.clock(L.leftMs(14_000, 0)))
        assertEquals("0:45", L.clock(45_000))
    }

    @Test fun `settings line shows progress, pause and the finished index`() {
        val tr = { k: String -> k }
        assertEquals("Titelindex: 1200/14000 Seiten · noch 3:33 h", L.line(1_200, 14_000, 16_000, L.leftMs(12_800, 0), false, false, tr))
        assertEquals("Titelindex pausiert · Titelindex: 1/10 Seiten · noch …", L.line(1, 10, 0, null, true, false, tr))
        assertEquals("Titelindex: 198000 Titel, vollständig", L.line(10, 10, 198_000, null, false, true, tr))
    }

    @Test fun `search page says how far the index is, until it is complete`() {
        val tr = { k: String -> k }
        assertEquals("Titelindex wird aufgebaut: 4 % · noch 3:46 h", L.searchNote(649, 14_238, L.leftMs(13_589, 0), false, tr))
        // Never "100 %" before the last page, and "…" while the time is not known
        assertEquals("Titelindex wird aufgebaut: 99 % · noch 0:01", L.searchNote(9_999, 10_000, 1_000, false, tr))
        assertEquals("Titelindex wird aufgebaut: 0 % · noch …", L.searchNote(1, 14_238, null, false, tr))
        // Nothing to say: every page read, complete, or no category to read
        assertNull(L.searchNote(10, 10, null, false, tr))
        assertNull(L.searchNote(5, 10, 5_000, true, tr))
        assertNull(L.searchNote(0, 0, null, false, tr))
    }

    @Test fun `texts are translated in every language with their placeholders`() {
        loadT385Texts()
        mapOf(L.PROGRESS_NOTE to listOf("{0}", "{1}", "{2}"), L.DONE_NOTE to listOf("{0}"), L.PAUSED_NOTE to emptyList(), "Titelindex" to emptyList(),
            L.SEARCH_NOTE to listOf("{0}", "{1}"), L.SEARCH_HINT to emptyList())
            .forEach { (key, marks) ->
                val row = DictT385.lines().first { it.startsWith("$key¦") }.split("¦")
                assertEquals(16, row.size)
                row.forEach { cell -> marks.forEach { assertTrue(cell, cell.contains(it)) } }
            }
        assertEquals("Title index: {0}/{1} pages · {2} left", DictT385.lines().first { it.startsWith(L.PROGRESS_NOTE) }.split("¦")[1])
    }

    @Test fun `state remembers the file length it belongs to`() {
        assertEquals(1234L, L.stateBytes(L.encodeState(emptyList(), 1234)))
        assertEquals(-1L, L.stateBytes("v1\nvod\t1"))
        assertEquals(-1L, L.stateBytes(null))
        // A state without a length still reads its categories
        assertEquals(1, L.decodeState("v1\nvod\t7\t3\t0\t\t10\t0\tA").size)
    }

    @Test fun `a file longer than the saved state is cut back, a shorter one starts again`() {
        assertEquals(CatalogIndexLogic.Recovery.KEEP, L.recovery(5000, 5000))
        assertEquals(CatalogIndexLogic.Recovery.CUT, L.recovery(5300, 5000))
        assertEquals(CatalogIndexLogic.Recovery.RESET, L.recovery(0, 5000))
        assertEquals(CatalogIndexLogic.Recovery.RESET, L.recovery(800, -1))
        assertEquals(CatalogIndexLogic.Recovery.KEEP, L.recovery(0, -1))
    }

    @Test fun `a portal that never ends a category stops at the page cap`() {
        val c = CatalogIndexLogic.CatState("vod", "1", "A", next = L.MAX_PAGES, pages = 1_000_000)
        val r = L.afterRead(c, L.MAX_PAGES, 14, 1_000_000, 5)
        assertTrue(r.done)
        assertEquals(L.MAX_PAGES, r.pages)
        assertEquals(L.MAX_PAGES, L.pagesOf(Int.MAX_VALUE, 14))
    }

    @Test fun `the same page again has the same fingerprint`() {
        assertEquals(L.fingerprint(listOf("9", "8", "7")), L.fingerprint(listOf("9", "8", "7")))
        assertFalse(L.fingerprint(listOf("9", "8", "7")) == L.fingerprint(listOf("6", "5", "4")))
        assertEquals("||0", L.fingerprint(emptyList()))
    }

    @Test fun `the list's counts decide the update without a request`() {
        // Same count, or within one page (page 1 comes with the list): nothing to ask
        assertEquals(CatalogIndexLogic.Delta.NONE, L.delta(500, 500, 0, day))
        assertEquals(CatalogIndexLogic.Delta.NONE, L.delta(500, 486, 0, day))
        // Grew by more than a page: read from page 1 until a known title
        assertEquals(CatalogIndexLogic.Delta.NEW, L.delta(530, 500, 0, day))
        // Shrank by more than a page: read again, but at most every two weeks
        assertEquals(CatalogIndexLogic.Delta.REREAD, L.delta(450, 500, 0, L.REREAD_MS))
        assertEquals(CatalogIndexLogic.Delta.NONE, L.delta(450, 500, L.REREAD_MS, L.REREAD_MS + day))
        assertEquals(CatalogIndexLogic.Delta.NONE, L.delta(0, 500, 0, day))
    }

    @Test fun `after a list load each category is checked once, then the weekly probe`() {
        val now = 20 * day
        val same = CatalogIndexLogic.CatState("vod", "1", "A", done = true, pages = 36, refreshed = now - day, total = 500)
        val grew = CatalogIndexLogic.CatState("vod", "2", "B", done = true, pages = 36, refreshed = now - day, total = 600)
        val shrank = CatalogIndexLogic.CatState("vod", "3", "C", done = true, pages = 36, refreshed = now - day, total = 300)
        val counts = mapOf("vod\t1" to 500, "vod\t2" to 500, "vod\t3" to 500)
        val listAt = now - 1000
        assertEquals(CatalogIndexLogic.Step.Fresh(same), L.next(listOf(same), now, listAt, counts))
        assertEquals(CatalogIndexLogic.Step.Refresh(grew), L.next(listOf(grew), now, listAt, counts))
        assertEquals(CatalogIndexLogic.Step.Reread(shrank), L.next(listOf(shrank), now, listAt, counts))
        // Checked after the list load: no request until the probe is due
        val checked = same.copy(refreshed = now)
        assertEquals(CatalogIndexLogic.Step.Idle(now + L.PROBE_MS), L.next(listOf(checked), now + day, listAt, counts))
        // A list time in the future (wrong clock) does not check the same category again and again
        assertTrue(L.next(listOf(checked), now, now + day, counts) is CatalogIndexLogic.Step.Idle)
    }

    @Test fun `a category read again starts at page 2 and keeps its reread time`() {
        val c = CatalogIndexLogic.CatState("vod", "3", "C", next = 37, done = true, pages = 36, refreshed = 5, total = 300)
        val r = L.startReread(c, 99)
        assertEquals(2, r.next); assertFalse(r.done); assertEquals(22, r.pages); assertEquals(99L, r.reread); assertEquals(0L, r.refreshed)
        assertEquals(99L, L.decodeState(L.encodeState(listOf(r), 0)).single().reread)
    }

    @Test fun `a category missing from the list is kept for two weeks, not asked, then dropped`() {
        val now = 30 * day
        val here = StalkerFindLogic.Cat("vod", "1", "A", 100)
        val a = CatalogIndexLogic.CatState("vod", "1", "A", done = true, pages = 8, refreshed = now)
        val b = CatalogIndexLogic.CatState("vod", "2", "B", done = true, pages = 8, refreshed = now - 8 * day)
        val m = L.merge(listOf(a, b), listOf(here), now)
        assertEquals(listOf(false, true), m.map { it.gone })
        // The missing one is due for its probe, but is not asked; it does not make the index incomplete either
        assertTrue(L.next(m, now) is CatalogIndexLogic.Step.Idle)
        assertTrue(L.complete(L.decodeState(L.encodeState(m, 0)), now + day))
        // Back in a later list: used again as it was
        assertFalse(L.merge(m, listOf(here, StalkerFindLogic.Cat("vod", "2", "B", 100)), now).any { it.gone })
        assertEquals(listOf("1"), L.merge(m, listOf(here), now + 7 * day).map { it.id })
    }

    @Test fun `a refresh reads as many pages as the category has now`() {
        val small = CatalogIndexLogic.CatState("vod", "1", "A", done = true, pages = 1)
        assertEquals(5, L.refreshPages(small, 70))
        assertEquals(1, L.refreshPages(small, 0))
        assertEquals(9, L.refreshPages(small.copy(pages = 9), 70))
    }

    @Test fun `a state saved before the delta update is still read`() {
        val c = L.decodeState("v1\t10\nvod\t7\t6\t1\t99\t5\t123\tEN MOVIES").single()
        assertEquals(CatalogIndexLogic.CatState("vod", "7", "EN MOVIES", next = 6, done = true, newest = "99", pages = 5, refreshed = 123), c)
    }

    @Test fun `titles of dropped categories and of unreadable states leave the file`() {
        fun cat(id: String) = CatalogIndexLogic.CatState("vod", id, "N$id", done = true)
        val inFile = setOf("vod\t1", "vod\t2", "vod\t3")
        // 2 is no longer in use; 3 is in the list but its saved state was not readable: read from the start again
        assertEquals(setOf("vod\t2", "vod\t3"), L.orphans(inFile, listOf(cat("1"), cat("2")), listOf(cat("1"), cat("3"))))
        assertEquals(inFile, L.orphans(inFile, emptyList(), listOf(cat("1"))))
        assertEquals(emptySet<String>(), L.orphans(setOf("vod\t1"), listOf(cat("1")), listOf(cat("1"))))
    }

    @Test fun `a hole that a refresh cannot fill is read again, but rarely`() {
        val now = 100 * day
        val c = CatalogIndexLogic.CatState("vod", "1", "A", done = true, pages = 5, refreshed = now, total = 70)
        assertFalse(L.rereadAfterRefresh(c, 70, now))
        assertTrue(L.rereadAfterRefresh(c, 40, now))
        // The portal's count is simply wrong: not every two weeks again
        assertFalse(L.rereadAfterRefresh(c.copy(reread = now - 20 * day), 40, now))
        assertTrue(L.rereadAfterRefresh(c.copy(reread = now - 57 * day), 40, now))
        // Removed titles: every two weeks at most
        assertTrue(L.rereadAfterRefresh(c.copy(reread = now - 20 * day), 100, now))
        assertFalse(L.rereadAfterRefresh(c.copy(reread = now - 5 * day), 100, now))
    }
}
