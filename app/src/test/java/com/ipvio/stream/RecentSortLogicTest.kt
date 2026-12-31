package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** #22: "Neu hinzugefügt" sorts by the provider's added date, falls back to the old order without dates. */
class RecentSortLogicTest {

    private data class T(val name: String, val added: Long)

    @Test
    fun withDates_newestFirst() {
        val list = listOf(T("a", 100), T("b", 300), T("c", 200))
        assertEquals(listOf("b", "c", "a"), RecentSortLogic.newestFirst(list) { it.added }.map { it.name })
    }

    @Test
    fun withoutDates_keepsOldOrderReversed() {
        val list = listOf(T("a", 0), T("b", 0), T("c", 0))
        assertEquals(listOf("c", "b", "a"), RecentSortLogic.newestFirst(list) { it.added }.map { it.name })
    }

    @Test
    fun mixedDates_unknownDatesGoLast() {
        val list = listOf(T("a", 0), T("b", 50), T("c", 0))
        // Stable sort: the entries without a date keep their order among themselves
        assertEquals(listOf("b", "a", "c"), RecentSortLogic.newestFirst(list) { it.added }.map { it.name })
    }

    @Test
    fun newestN_matchesTheFirstEntriesOfNewestFirst() {
        // Not sorted by date, as with a provider that does not list by added date (#125)
        val list = (1..200).map { T("t$it", ((it * 37) % 101).toLong() + 1) }
        for (n in listOf(1, 5, 40, 200, 500)) {
            assertEquals(
                RecentSortLogic.newestFirst(list) { it.added }.take(n).map { it.name },
                RecentSortLogic.newestN(list, n) { it.added }.map { it.name }
            )
        }
    }

    @Test
    fun newestN_equalDates_keepPlaylistOrder() {
        val list = listOf(T("a", 5), T("b", 5), T("c", 5), T("d", 9))
        assertEquals(listOf("d", "a"), RecentSortLogic.newestN(list, 2) { it.added }.map { it.name })
    }

    @Test
    fun newestN_withoutDates_isLastEntriesReversed() {
        val list = listOf(T("a", 0), T("b", 0), T("c", 0), T("d", 0))
        assertEquals(listOf("d", "c"), RecentSortLogic.newestN(list, 2) { it.added }.map { it.name })
        assertEquals(emptyList<String>(), RecentSortLogic.newestN(list, 0) { it.added }.map { it.name })
    }

    private data class G(val name: String, val group: String, val added: Long)

    @Test
    fun homeRowN_withDates_isNewestN() {
        val list = listOf(G("a", "x", 10), G("b", "y", 30), G("c", "x", 20), G("d", "z", 5))
        assertEquals(
            RecentSortLogic.newestN(list, 3) { it.added }.map { it.name },
            RecentSortLogic.homeRowN(list, 3, { it.added }) { it.group }.map { it.name }
        )
    }

    @Test
    fun homeRowN_withoutDates_spreadsOverCategories() {
        // Playlist in blocks: the last block (z) would otherwise fill the whole row
        val list = listOf(G("a1", "x", 0), G("a2", "x", 0), G("a3", "x", 0), G("b1", "y", 0), G("b2", "y", 0), G("z1", "z", 0), G("z2", "z", 0))
        // Reversed playlist: z2, z1, b2, b1, a3, a2, a1; one per category in turn, categories in first-appearance order
        assertEquals(
            listOf("z2", "b2", "a3", "z1", "b1", "a2", "a1"),
            RecentSortLogic.homeRowN(list, 7, { it.added }) { it.group }.map { it.name }
        )
    }

    @Test
    fun homeRowN_withoutDates_rowIsNotOnlyTheLastCategory() {
        val list = (1..30).map { G("a$it", "a", 0) } + (1..30).map { G("b$it", "b", 0) } + (1..30).map { G("c$it", "c", 0) }
        val row = RecentSortLogic.homeRowN(list, 40, { it.added }) { it.group }
        assertEquals(40, row.size)
        assertEquals(setOf("a", "b", "c"), row.map { it.group }.toSet())
    }

    @Test
    fun roundRobin_keepsDisplayOrderInsideACategory() {
        val list = listOf(G("1", "x", 0), G("2", "x", 0), G("3", "x", 0))
        assertEquals(listOf("1", "2"), RecentSortLogic.roundRobin(list, 2) { it.group }.map { it.name })
    }

    @Test
    fun roundRobin_fewerItemsThanN_returnsAll() {
        val list = listOf(G("1", "x", 0), G("2", "y", 0))
        assertEquals(listOf("1", "2"), RecentSortLogic.roundRobin(list, 40) { it.group }.map { it.name })
        assertEquals(emptyList<String>(), RecentSortLogic.roundRobin(emptyList<G>(), 40) { it.group })
        assertEquals(emptyList<String>(), RecentSortLogic.roundRobin(list, 0) { it.group }.map { it.name })
    }

    /** T-663: a category row starts with the titles its "Show all" page starts with, and the page still gets the group unsorted. */
    @Test
    fun groupRows_startLikeTheirShowAllPage() {
        val dated = (1..200).map { G("d$it", "NEW", (it * 7919L) % 1000 + 1) }
        val undated = (1..200).map { G("u$it", "OLD", 0) }
        val partly = listOf(G("p1", "MIX", 0), G("p2", "MIX", 5), G("p3", "MIX", 0), G("p4", "MIX", 9))
        val groups = linkedMapOf("OLD" to undated, "NEW" to dated, "MIX" to partly)
        val rows = RecentSortLogic.groupRows(groups) { it.added }
        assertEquals(listOf("OLD", "NEW", "MIX"), rows.keys.toList())
        for ((name, list) in groups)
            assertEquals(name, RecentSortLogic.newestFirst(list) { it.added }.take(RecentSortLogic.ROW_CARDS), rows.getValue(name))
        assertEquals("u200", rows.getValue("OLD").first().name)
        assertEquals("p4", rows.getValue("MIX").first().name)
        assertEquals("u1", groups.getValue("OLD").first().name)
    }
}
