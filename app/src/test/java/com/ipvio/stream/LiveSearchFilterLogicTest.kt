package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-649: the filters "Categories only" and "Catch-up only" of the channel search. */
class LiveSearchFilterLogicTest {
    private fun ch(title: String, group: String) = Item(title, Kind.LIVE, title, null, "http://x/$title", null, group)
    private val live = listOf(ch("RTL HD", "DE| SPORT"), ch("RTL Crime", "DE| KRIMI"), ch("Sky Sport", "DE| SPORT"))
    private val archive: (Item) -> Boolean = { it.title != "RTL HD" }

    private fun channels(q: String, adding: Boolean = false, catchup: Boolean = false) =
        LiveSearchFilterLogic.channels(live, q, adding, catchup, archive).map { it.title }

    @Test fun withoutFiltersAsBefore() {
        assertEquals(emptyList<String>(), channels(""))
        assertEquals(3, channels("", adding = true).size)
        assertEquals(listOf("RTL HD", "RTL Crime"), channels("rtl").sortedByDescending { it.endsWith("HD") })
    }

    @Test fun catchupOnlyKeepsChannelsWithAnArchive() {
        assertEquals(listOf("RTL Crime", "Sky Sport"), channels("", catchup = true))
        assertEquals(listOf("RTL Crime"), channels("rtl", catchup = true))
    }

    private fun cats(q: String, catchup: Boolean = false) = LiveSearchFilterLogic.categories(
        listOf("DE| SPORT", "DE| KRIMI", "DE| LEER"), { it }, { k -> live.filter { it.group == k } }, q, catchup, archive
    ).map { it.name to it.count }

    @Test fun categoriesMatchTheirNameOnly() {
        assertEquals(listOf("DE| SPORT" to 2), cats("sport de"))
        assertEquals(emptyList<Pair<String, Int>>(), cats("rtl"))
        assertEquals(listOf("DE| SPORT" to 2, "DE| KRIMI" to 1, "DE| LEER" to 0), cats(""))
    }

    @Test fun categoriesWithCatchupCountTheArchiveChannels() {
        assertEquals(listOf("DE| SPORT" to 1, "DE| KRIMI" to 1), cats("", catchup = true))
    }
}
