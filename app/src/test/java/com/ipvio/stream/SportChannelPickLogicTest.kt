package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-490: several channels per game, the stored text and the search of the channel window. */
class SportChannelPickLogicTest {
    private val id = { s: String -> s }

    @Test
    fun anOldEntryWithOneChannelStillReads() {
        assertEquals(mapOf("1|Nordliga" to listOf("ch1"), "2|Nordliga" to listOf("ch2")), SportFixLogic.parse("1|Nordliga\tch1\n2|Nordliga\tch2"))
        assertEquals(emptyMap<String, List<String>>(), SportFixLogic.parse(""))
        assertEquals(emptyMap<String, List<String>>(), SportFixLogic.parse("broken\n\tx\nkey\t"))
    }

    @Test
    fun severalChannelsKeepTheirOrderThroughStoring() {
        var ids = emptyList<String>()
        ids = SportFixLogic.toggle(ids, "b")
        ids = SportFixLogic.toggle(ids, "a")
        ids = SportFixLogic.toggle(ids, "c")
        val text = SportFixLogic.encode(mapOf("g" to ids))
        assertEquals("g\tb\ng\ta\ng\tc", text)
        assertEquals(listOf("b", "a", "c"), SportFixLogic.parse(text)["g"])
        assertEquals(listOf("b", "c"), SportFixLogic.toggle(ids, "a"))
    }

    @Test
    fun chosenChannelsAreFoundInTheirOrderAndMissingOnesLeftOut() {
        assertEquals(listOf("c", "a"), SportFixLogic.pick(listOf("c", "gone", "a"), listOf("a", "b", "c"), id))
    }

    @Test
    fun chosenThenSportsThenTheRestEachOnce() {
        val all = listOf("news", "sport1", "movie", "sport2", "sport1")
        val sports = listOf("sport1", "sport2", "sport1")
        val ordered = SportChannelPickLogic.order(listOf("movie"), sports, all, id)
        assertEquals(listOf("movie", "sport1", "sport2", "news"), ordered)
        assertEquals(listOf("movie", "sport1", "sport2"), SportChannelPickLogic.withoutSearch(ordered, listOf("movie"), sports, id))
        assertEquals(ordered, SportChannelPickLogic.withoutSearch(ordered, listOf("movie"), emptyList(), id))
    }

    @Test
    fun theSearchCoversNameAndCategoryAndKeepsTheOrder() {
        val names = listOf("Arena Sport 1" to "Sport", "Kino Halvern" to "Film", "Deich TV" to "Sport Nord")
        val hay = names.map { SportShowGroupLogic.haystack(listOf(it.first, it.second)) }
        assertEquals(listOf(names[0], names[2]), SportChannelPickLogic.search(names, hay, "sport"))
        assertEquals(listOf(names[2]), SportChannelPickLogic.search(names, hay, "nord deich"))
        assertEquals(names, SportChannelPickLogic.search(names, hay, " "))
    }

    @Test
    fun aSearchOverSixtyThousandChannelsIsQuick() {
        val names = (1..60_000).map { "Arena $it HD" }
        val hay = names.map { SportShowGroupLogic.haystack(listOf(it, "Kategorie ${it.length % 7}")) }
        val start = System.nanoTime()
        val found = SportChannelPickLogic.search(names, hay, "arena 59999")
        val ms = (System.nanoTime() - start) / 1_000_000
        println("search of 60000 channels: $ms ms")
        assertEquals(listOf("Arena 59999 HD"), found)
        assertTrue("$ms ms", ms < 2_000)
    }
}
