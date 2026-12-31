package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-684: two index pages at once, kept in page order. */
class CatalogIndexPaceLogicTest {
    private val P = CatalogIndexPaceLogic
    private val cat = CatalogIndexLogic.CatState("vod", "7", "Films", next = 2, pages = 10)

    private fun page(vararg ids: String, total: Int = 140) = CatalogIndexPaceLogic.Page(
        ids.map { CatalogIndexLogic.Row(it, "vod", "7", "", "", "n$it", "#EXTINF:-1,n$it\nu$it") }, total, 14,
    )
    private val none = CatalogIndexPaceLogic.Page(null, 0, 0)

    private fun keep(vararg answers: CatalogIndexPaceLogic.Page, last: String? = null) = P.keep(cat, answers.toList(), last, 1_000L)

    @Test fun twoPagesAfterTheBaselineAndOnlyWhileNothingFailed() {
        assertEquals(listOf(2), P.pages(cat, 2, 0, false))
        assertEquals(listOf(2), P.pages(cat, 2, P.BASELINE_PAGES - 1, false))
        assertEquals(listOf(2, 3), P.pages(cat, 2, P.BASELINE_PAGES, false))
        assertEquals(listOf(2), P.pages(cat, 2, 1_000, true))
        // no page behind the last known one, and none ahead when the number of pages is unknown
        assertEquals(listOf(10), P.pages(cat, 10, 100, false))
        assertEquals(listOf(2), P.pages(cat.copy(pages = 0), 2, 100, false))
    }

    @Test fun bothPagesAreKeptInOrder() {
        val k = keep(page("a", "b"), page("c"))
        assertEquals(listOf("a", "b", "c"), k.rows.map { it.id })
        assertEquals(4, k.cat.next)
        assertEquals(2, k.pages)
    }

    @Test fun aMissingFirstPageKeepsNothingOfTheSecond() {
        val k = keep(none, page("c"))
        assertTrue(k.rows.isEmpty())
        assertEquals(cat, k.cat)
        assertEquals(0, k.pages)
    }

    @Test fun aMissingSecondPageIsAskedAgain() {
        val k = keep(page("a"), none)
        assertEquals(listOf("a"), k.rows.map { it.id })
        assertEquals(3, k.cat.next)
    }

    @Test fun theEndOfTheCategoryDropsTheLaterPage() {
        val k = keep(page(), page("z"))
        assertTrue(k.cat.done)
        assertTrue(k.rows.isEmpty())
        assertEquals(1, k.pages)
    }

    @Test fun aRepeatedPageEndsTheCategory() {
        val k = keep(page("a"), page("a"))
        assertEquals(listOf("a"), k.rows.map { it.id })
        assertTrue(k.cat.done)
    }

    @Test fun timeLeftCountsRounds() {
        assertEquals(CatalogIndexLogic.leftMs(10, 1_500), P.leftMs(10, 1_500, 1))
        assertEquals(CatalogIndexLogic.leftMs(5, 1_500), P.leftMs(10, 1_500, 2))
        assertEquals(CatalogIndexLogic.leftMs(6, 1_500), P.leftMs(11, 1_500, 2))
    }

    @Test fun theLogHasTheTimePerPageForOneAndForTwo() {
        val m = CatalogIndexPaceLogic.Meter()
        repeat(P.BASELINE_PAGES) { assertNull(m.add(1, 1, 1_600)) }
        assertEquals("T-684 title index speed: one at a time, 40 pages, 1600 ms per page", m.add(2, 2, 1_800))
        repeat(48) { assertNull(m.add(2, 2, 1_800)) }
        assertNull(m.add(1, 1, 5_000))   // a last single page of a category is not counted as "one at a time"
        assertEquals("T-684 title index speed: two at a time, 100 pages, 900 ms per page", m.add(2, 2, 1_800))
        assertNull(m.add(2, 2, 1_800))
        assertEquals("T-684 title index speed: two at a time, 2 pages, 900 ms per page", m.slowed())
    }
}
