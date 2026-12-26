package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-356: finding titles the first load of a Stalker portal left out (shapes taken from a real portal, 2026-12-16). */
class StalkerFindLogicTest {
    private val o = StalkerFindLogic

    /** A category sorted by name like the portal: [per] names per page. */
    private fun pages(names: List<String>, per: Int = 14): List<List<String>> = names.sortedBy { o.key(it) }.chunked(per)

    private fun find(all: List<List<String>>, target: String): Pair<Int?, Int> {
        var requests = 0
        val order = o.order(all.first(), all.last())
        val p = o.startPage(all.size, target, order, all.first().first(), all.last().first()) { requests++; all[it - 1].first() }
        return p to requests
    }

    private val big = (1..1150).map { (if (it % 2 == 0) "Alpha %04d 4K" else "Zulu %04d 4K").format(it) } +
        listOf("Michael 4K", "Michaela", "Mickey 17 4K", "Michael Clayton")

    @Test fun pageOneWithOddFirstEntriesIsStillAscending() {
        // Real "ENGLISH MOVIES | LATEST": page 1 starts with " I Don't Understand", "#VanLife", "$POSITIONS"
        val first = listOf(" I Don't Understand", "#VanLife", "#WorstChristmasEve", "\$POSITIONS", "10 Cloverfield Lane", "1917")
        val last = listOf("Zodiac", "Zombieland", "Zoolander")
        assertEquals(StalkerFindLogic.Order.ASC, o.order(first, last))
    }

    @Test fun descendingAndUnsortedPortalsAreRecognized() {
        assertEquals(StalkerFindLogic.Order.DESC, o.order(listOf("Zoo", "Yes", "Xen"), listOf("Bee", "Ant", "Aal")))
        // A portal that ignores sortby=name sends pages in its own order
        assertEquals(StalkerFindLogic.Order.UNSORTED, o.order(listOf("Zoo", "Ant", "Moon", "Bee", "Yak"), listOf("Car", "Xen", "Dog", "Ape", "Owl")))
    }

    @Test fun binarySearchFindsThePageOfATitleDeepInABigCategory() {
        val all = pages(big)
        val (p, requests) = find(all, "Michael")
        val page = all[(p ?: error("no page")) - 1] + all.getOrElse(p) { emptyList() }
        assertTrue(page.any { o.matches(it, "Michael") })
        // 83 pages: a binary search needs at most 7 more page requests
        assertTrue("requests $requests", requests <= 7)
    }

    @Test fun binarySearchWorksForDescendingCategories() {
        val all = pages(big).map { it.reversed() }.reversed()
        val order = o.order(all.first(), all.last())
        assertEquals(StalkerFindLogic.Order.DESC, order)
        val p = o.startPage(all.size, "Michael", order, all.first().first(), all.last().first()) { all[it - 1].first() }
        val near = all[(p ?: error("no page")) - 1] + all.getOrElse(p) { emptyList() }
        assertTrue(near.any { o.matches(it, "Michael") })
    }

    @Test fun unsortedCategoryIsNotSearched() {
        assertNull(o.startPage(80, "Michael", StalkerFindLogic.Order.UNSORTED, "a", "z") { error("no request expected") })
    }

    @Test fun titleBeforeTheFirstOrAfterTheLastPageNeedsNoExtraRequest() {
        val all = pages(big)
        assertEquals(1, o.startPage(all.size, "!!!", StalkerFindLogic.Order.ASC, all.first().first(), all.last().first()) { error("none") })
        assertEquals(all.size, o.startPage(all.size, "zzzz", StalkerFindLogic.Order.ASC, all.first().first(), all.last().first()) { error("none") })
    }

    @Test fun noAnswerStopsTheSearch() {
        val all = pages(big)
        // "Title 0600" lies in the middle, so the binary search needs a page and gets no answer
        assertNull(o.startPage(all.size, "Title 0600", StalkerFindLogic.Order.ASC, all.first().first(), all.last().first()) { null })
    }

    @Test fun titleMatchesWholeWordsOnlyOnTheDetailPage() {
        assertTrue(o.matches("Michael 4K", "Michael"))
        assertTrue(o.matches("Michael 4K (French)", "michael"))
        assertTrue(o.matches(" Michael", "Michael"))
        assertFalse(o.matches("Michaela", "Michael"))
        assertFalse(o.matches("The Michael", "Michael"))
        // Search: the start of a word is enough
        assertTrue(o.matches("Michaela", "Mich", prefix = true))
    }

    @Test fun runOfMatchingNamesContinuesOnTheNextPage() {
        assertTrue(o.continuesAfter(listOf("Mia", "Michael 4K", "Michael Clayton"), "Michael", StalkerFindLogic.Order.ASC))
        assertTrue(o.continuesAfter(listOf("Lion", "Mia"), "Michael", StalkerFindLogic.Order.ASC))
        assertFalse(o.continuesAfter(listOf("Michael 4K", "Mickey 17"), "Michael", StalkerFindLogic.Order.ASC))
    }

    private val cats = listOf(
        StalkerFindLogic.Cat("vod", "2", "ENGLISH MOVIES | LATEST", 16818),
        StalkerFindLogic.Cat("vod", "134", "ENGLISH MOVIES | 4K", 1150),
        StalkerFindLogic.Cat("vod", "313", "FRENCH | 4K", 329),
        StalkerFindLogic.Cat("vod", "4", "HINDI DUB | ENG MOVIES", 7002),
        StalkerFindLogic.Cat("vod", "1", "ENGLISH MOVIES | COLLECTION", 36515)
    )

    private fun lang(name: String) = LangTagLogic.of(name, "", false)

    @Test fun categoriesOfThePreferredLanguageComeFirstWithTheQualityOfTheTitle() {
        val c = o.candidates(cats, listOf("en"), ::lang, setOf("vod"), "4K")
        assertEquals(listOf("134", "2", "1"), c.map { it.id })
    }

    @Test fun withoutAQualityTheSmallerCategoriesComeFirst() {
        val c = o.candidates(cats, listOf("en"), ::lang, setOf("vod"), null)
        assertEquals(listOf("134", "2", "1"), c.map { it.id })
        assertEquals(listOf("4"), o.candidates(cats, listOf("hi"), ::lang, setOf("vod"), null).map { it.id })
    }

    @Test fun noPreferredLanguageMeansNoCategories() {
        assertTrue(o.candidates(cats, emptyList(), ::lang, setOf("vod"), "4K").isEmpty())
        assertTrue(o.candidates(cats, listOf("en"), ::lang, setOf("series"), "4K").isEmpty())
    }

    @Test fun costStaysWithinTheDetailBudgetForTheBiggestRealCategory() {
        // 36,515 titles = 2,609 pages: order check 2 + binary search 12 + 2 pages
        assertEquals(16, o.cost(36515, 14))
        assertEquals(11, o.cost(1150, 14))
        assertTrue(o.cost(36515, 14) + o.cost(1150, 14) <= StalkerFindLogic.DETAIL_BUDGET)
    }

    @Test fun lookUpOnlyWhenTheShownVersionIsForeignAndNoPreferredOneIsKnown() {
        assertTrue(o.needsLookup("fr", listOf("en"), listOf("fr")))
        assertFalse(o.needsLookup("en", listOf("en"), listOf("en")))
        assertFalse(o.needsLookup("fr", listOf("en"), listOf("fr", "en")))
        assertFalse(o.needsLookup(LangTagLogic.UNKNOWN, listOf("en"), listOf(LangTagLogic.UNKNOWN)))
        assertFalse(o.needsLookup("fr", emptyList(), listOf("fr")))
    }

    @Test fun aLongerSearchTextIsCoveredByACompleteShorterOne() {
        assertTrue(o.coveredBy("Michael", listOf("mich")))
        assertFalse(o.coveredBy("Mi", listOf("mich")))
        assertFalse(o.coveredBy("Mickey", listOf("mich")))
    }

    @Test
    fun searchesTypedOneAfterTheOtherShareOneBudget() {
        val b = StalkerFindLogic.RequestBudget(60, 120_000L)
        assertEquals(60, b.left(0L))
        b.spend(25, 1_000L)   // "mic"
        b.spend(30, 3_000L)   // "mich"
        assertEquals(5, b.left(4_000L))
        b.spend(5, 5_000L)    // "micha"
        assertEquals(0, b.left(6_000L))
    }

    @Test
    fun budgetComesBackWhenTheWindowHasPassed() {
        val b = StalkerFindLogic.RequestBudget(60, 120_000L)
        b.spend(40, 0L)
        b.spend(20, 60_000L)
        assertEquals(0, b.left(119_999L))
        assertEquals(40, b.left(120_000L))
        assertEquals(60, b.left(180_000L))
    }

    @Test
    fun spendingNothingOrMoreThanTheLimitStaysInRange() {
        val b = StalkerFindLogic.RequestBudget(10, 1_000L)
        b.spend(0, 0L)
        b.spend(-3, 0L)
        assertEquals(10, b.left(0L))
        b.spend(15, 0L)
        assertEquals(0, b.left(10L))
    }

    // Device test on a Shield (2026-12-17): the Cinema view of a category shows the focused title's detail page as a
    // preview, and moving across 14 French titles made 310 portal requests. Look-ups start only on an opened page and
    // all detail look-ups share one budget per time window.

    @Test
    fun previewWithoutButtonsStartsNoLookup() {
        assertEquals(false, StalkerFindLogic.lookupOnDetail(isLive = false, demo = false, opened = false))
        assertEquals(true, StalkerFindLogic.lookupOnDetail(isLive = false, demo = false, opened = true))
    }

    @Test
    fun liveChannelsAndDemoModeStartNoLookup() {
        assertEquals(false, StalkerFindLogic.lookupOnDetail(isLive = true, demo = false, opened = true))
        assertEquals(false, StalkerFindLogic.lookupOnDetail(isLive = false, demo = true, opened = true))
    }

    @Test
    fun oneTitleGetsAtMostTheDetailBudget() {
        assertEquals(StalkerFindLogic.DETAIL_BUDGET, StalkerFindLogic.detailBudget(StalkerFindLogic.DETAIL_WINDOW_BUDGET))
        assertEquals(10, StalkerFindLogic.detailBudget(10))
    }

    @Test
    fun noDetailLookupWhenTheSharedBudgetIsUsedUp() {
        assertEquals(0, StalkerFindLogic.detailBudget(StalkerFindLogic.MIN_LEFT - 1))
        assertEquals(0, StalkerFindLogic.detailBudget(0))
    }

    @Test
    fun openingManyTitlesQuicklyStaysWithinTheWindowBudget() {
        val b = StalkerFindLogic.RequestBudget(StalkerFindLogic.DETAIL_WINDOW_BUDGET, StalkerFindLogic.SEARCH_WINDOW_MS)
        var total = 0
        repeat(14) { i ->   // 14 titles opened one second apart, each look-up spends all it may
            val n = StalkerFindLogic.detailBudget(b.left(i * 1_000L))
            b.spend(n, i * 1_000L)
            total += n
        }
        assertTrue(total <= StalkerFindLogic.DETAIL_WINDOW_BUDGET)
        assertTrue(StalkerFindLogic.DETAIL_WINDOW_BUDGET >= StalkerFindLogic.DETAIL_BUDGET)
    }

    // T-358: database mode: search reads movies and series from the database, which never holds titles found later

    @Test
    fun `search without database keeps the in-memory hits`() {
        assertEquals(listOf("a", "b"), o.withLater(null, listOf("a", "b"), setOf("b")) { it })
    }

    @Test
    fun `search in database mode adds in-memory hits that came from the portal later`() {
        assertEquals(listOf("d1", "d2", "x"), o.withLater(listOf("d1", "d2"), listOf("d1", "w", "x"), setOf("x")) { it })
    }

    @Test
    fun `search in database mode does not repeat a later title the database already has`() {
        assertEquals(listOf("d1", "x"), o.withLater(listOf("d1", "x"), listOf("x"), setOf("x")) { it })
    }

    @Test
    fun `search in database mode ignores other in-memory hits`() {
        assertEquals(listOf("d1"), o.withLater(listOf("d1"), listOf("w1", "w2"), emptySet()) { it })
    }

    private fun movie(id: String, title: String, lang: String) = Item(id, Kind.MOVIE, title, 2026, "u/$id", null, "CAT", lang = lang)

    @Test
    fun `later titles matching the search text are found without the in-memory movie index`() {
        // database mode: the in-memory index holds only live channels, so the later titles get their own small index
        val all = listOf(movie("fr", "Michael 4K (French)", "fr"), movie("en", "Michael 4K", "en"), movie("x", "Other", "en"))
        val (m, s, _) = o.laterHits(all, setOf("en", "x"), "michael")
        assertEquals(listOf("en"), m.map { it.id })
        assertTrue(s.isEmpty())
    }

    @Test
    fun `no later titles means no later hits`() {
        val (m, s, l) = o.laterHits(listOf(movie("en", "Michael 4K", "en")), emptySet(), "michael")
        assertTrue(m.isEmpty() && s.isEmpty() && l.isEmpty())
    }
}
