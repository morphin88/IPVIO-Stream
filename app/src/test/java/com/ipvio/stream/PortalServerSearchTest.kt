package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-365: the portal's own search (per category), its detection and the category order. */
class PortalServerSearchTest {
    private val L = StalkerFindLogic

    @Test fun `every name containing the text means the server searched`() {
        assertTrue(L.serverSearched(listOf("Dirty Harry", "When Harry Met Sally", "HARRY POTTER 4K"), 3, 5000, "harry"))
    }

    @Test fun `the normal list with the category's full total means the server ignored the search`() {
        assertFalse(L.serverSearched(listOf("Avatar", "Harry Brown", "Cars"), 5000, 5000, "harry"))
    }

    @Test fun `an empty answer in a filled category means the server searched and found nothing`() {
        assertTrue(L.serverSearched(emptyList(), 0, 5000, "harry"))
    }

    @Test fun `a smaller total than the category means the server filtered, also by other fields`() {
        // Some portals also match the original name or the actors: names may not contain the text
        assertTrue(L.serverSearched(listOf("Harry Potter", "Die Hard"), 2, 5000, "harry"))
    }

    @Test fun `without a known category total the names decide`() {
        assertTrue(L.serverSearched(listOf("harry 1", "Harry 2"), 2, 0, "harry"))
        assertFalse(L.serverSearched(listOf("Avatar", "Harry 2"), 300, 0, "harry"))
    }

    @Test fun `matching ignores case and works anywhere in the name`() {
        assertTrue(L.serverSearched(listOf("WHEN HARRY MET SALLY (1989)"), 1, 9000, "Harry"))
    }

    @Test fun `search order puts preferred languages first and keeps every other category`() {
        val cats = listOf(
            StalkerFindLogic.Cat("vod", "1", "HINDI MOVIES", 900),
            StalkerFindLogic.Cat("vod", "2", "ENGLISH MOVIES", 5000),
            StalkerFindLogic.Cat("series", "3", "TAMIL SERIES", 100),
            StalkerFindLogic.Cat("vod", "4", "ENGLISH 4K", 300),
            StalkerFindLogic.Cat("itv", "5", "SPORTS", 10),
        )
        val lang = { n: String -> when { n.startsWith("HINDI") -> "hi"; n.startsWith("ENGLISH") -> "en"; n.startsWith("TAMIL") -> "ta"; else -> "?" } }
        val order = L.searchOrder(cats, listOf("en", "ta"), lang, setOf("vod", "series")).map { it.id }
        assertEquals(listOf("2", "4", "3", "1"), order)
    }

    @Test fun `search order without preferred languages keeps the portal order`() {
        val cats = listOf(StalkerFindLogic.Cat("vod", "1", "A", 1), StalkerFindLogic.Cat("vod", "2", "B", 2))
        assertEquals(listOf("1", "2"), L.searchOrder(cats, emptyList(), { "?" }, setOf("vod")).map { it.id })
    }

    @Test fun `pages to read stop at the matches and at the cap`() {
        assertEquals(1, L.searchPages(0, 14))
        assertEquals(1, L.searchPages(14, 14))
        assertEquals(2, L.searchPages(15, 14))
        assertEquals(L.SERVER_SEARCH_PAGES, L.searchPages(1000, 14))
        assertEquals(1, L.searchPages(50, 0))
    }

    @Test fun `server search text is the trimmed text`() {
        assertEquals("harry", L.serverText("  harry "))
    }

    @Test fun `after a 429 answer the retry waits the back-off, otherwise until the budget is free`() {
        assertEquals(L.SERVER_SEARCH_BACKOFF_MS, L.retryInMs(limited = true, budgetFullIn = 90_000))
        assertEquals(90_000L, L.retryInMs(limited = false, budgetFullIn = 90_000))
        assertEquals(0L, L.retryInMs(limited = false, budgetFullIn = 0))
    }

    @Test fun `one search over every category of a big portal fits the budget and the pacing`() {
        val categories = 130
        assertTrue(categories <= L.SERVER_SEARCH_BUDGET)
        // 130 request starts at most every 100 ms: about 13 s in all, at most 10 per second
        assertTrue(categories * L.SERVER_SEARCH_GAP_MS <= 15_000)
        assertTrue(1000 / L.SERVER_SEARCH_GAP_MS <= 10)
    }

    @Test fun `each 429 widens the gap up to the cap`() {
        assertEquals(250L, L.slowerGap(100))
        assertEquals(625L, L.slowerGap(250))
        assertEquals(1000L, L.slowerGap(625))
        assertEquals(1000L, L.slowerGap(1000))
        assertEquals(L.SERVER_SEARCH_GAP_MS, L.slowerGap(0))
    }

    @Test fun `progress fraction counts searched categories and never leaves 0 to 1`() {
        assertEquals(0f, L.progressFraction(0, 120), 0f)
        assertEquals(0.5f, L.progressFraction(60, 120), 0f)
        assertEquals(1f, L.progressFraction(130, 120), 0f)
        assertEquals(0f, L.progressFraction(5, 0), 0f)
    }

    @Test fun `progress note has a translation in every language with both numbers`() {
        loadT365Texts()
        val row = DictT365.trim().lines().single { it.startsWith(L.PROGRESS_NOTE + "¦") }.split("¦")
        assertEquals(16, row.size)
        row.forEach { assertTrue(it, it.contains("{0}") && it.contains("{1}")) }
        assertEquals("Portal {0}/{1}", row[1])
        assertEquals("Portail {0}/{1}", row[7])
    }

    @Test fun `two searches in a row each get page 1 of every category within one budget window`() {
        val categories = 130
        assertTrue(2 * categories <= L.SERVER_SEARCH_BUDGET)
    }

    @Test fun `further pages only use requests above the reserve for the next search`() {
        // 300 left, 130 kept for the next search: 170 to spare
        assertEquals(3, L.extraPages(listOf(2, 2, 1), left = 300, reserve = 130))
        // 135 left: only 5 to spare, the third category does not fit and stops the list (search order is kept)
        assertEquals(2, L.extraPages(listOf(2, 2, 2, 1), left = 135, reserve = 130))
        assertEquals(0, L.extraPages(listOf(2), left = 100, reserve = 130))
        assertEquals(0, L.extraPages(emptyList(), left = 300, reserve = 0))
    }

    @Test fun `time left is estimated from the categories done so far`() {
        assertEquals(30_000L, L.etaMs(done = 40, all = 120, elapsedMs = 15_000))
        assertEquals(null, L.etaMs(done = 2, all = 120, elapsedMs = 1_000))
        // Fewer than a tenth done: too early to tell
        assertEquals(null, L.etaMs(done = 6, all = 120, elapsedMs = 600))
        assertEquals(1_000L, L.etaMs(done = 3, all = 4, elapsedMs = 3_000))
        assertEquals(null, L.etaMs(done = 120, all = 120, elapsedMs = 20_000))
        assertEquals(null, L.etaMs(done = 10, all = 120, elapsedMs = 0))
    }

    @Test fun `clock shows minutes and seconds rounded up`() {
        assertEquals("0:00", L.clock(0))
        assertEquals("0:01", L.clock(1))
        assertEquals("0:08", L.clock(7_200))
        assertEquals("1:40", L.clock(100_000))
        assertEquals("0:00", L.clock(-5))
    }

    @Test fun `wait bar fills as the wait runs out`() {
        assertEquals(0f, L.waitFraction(100_000, 100_000), 0f)
        assertEquals(0.75f, L.waitFraction(25_000, 100_000), 0.0001f)
        assertEquals(1f, L.waitFraction(0, 100_000), 0f)
        assertEquals(1f, L.waitFraction(5, 0), 0f)
    }

    @Test fun `time and wait notes are translated with their placeholders`() {
        loadT365Texts()
        listOf(L.PROGRESS_ETA_NOTE to listOf("{0}", "{1}", "{2}"), L.WAIT_NOTE to listOf("{0}")).forEach { (key, marks) ->
            val row = DictT365.lines().first { it.startsWith("$key¦") }.split("¦")
            assertEquals(16, row.size)
            row.forEach { cell -> marks.forEach { assertTrue(cell, cell.contains(it)) } }
        }
        assertEquals("Portal {0}/{1} · {2} left", DictT365.lines().first { it.startsWith(L.PROGRESS_ETA_NOTE) }.split("¦")[1])
        assertEquals("Portal search continues in {0}", DictT365.lines().first { it.startsWith(L.WAIT_NOTE) }.split("¦")[1])
    }
}
