package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-291a: the grouping of the automatic genres (the rule `ipvioGroups` had before, now in [GenreLogic]). */
class GenreLogicTest {
    /** A title as a number; its genres come from a map (the stand-in for the metadata). */
    private fun cats(meta: Map<Int, List<String>>): (Int) -> List<String> = { meta[it].orEmpty() }

    @Test
    fun aTitleIsInEveryGenreAndTitlesWithoutOneAreInOther() {
        val g = GenreLogic.groups(listOf(1, 2, 3), cats(mapOf(1 to listOf("Drama", "Krimi"), 2 to listOf("Drama"))))
        assertEquals(listOf(1, 2), g["Drama"])
        assertEquals(listOf(1), g["Krimi"])
        assertEquals(listOf(3), g[GenreLogic.OTHER])
    }

    @Test
    fun groupsAreOrderedAnimeAnimationThenBySizeAndOtherLast() {
        val meta = mapOf(
            1 to listOf("Drama"), 2 to listOf("Drama"), 3 to listOf("Drama"),
            4 to listOf("Horror"), 5 to listOf("Animation"), 6 to listOf("Anime")
        )
        val g = GenreLogic.groups(listOf(1, 2, 3, 4, 5, 6, 7), cats(meta))
        assertEquals(listOf("Anime", "Animation", "Drama", "Horror", GenreLogic.OTHER), g.keys.toList())
    }

    @Test
    fun titlesKeepTheOrderOfTheList() {
        val g = GenreLogic.groups(listOf(9, 3, 7), cats(mapOf(9 to listOf("Drama"), 3 to listOf("Drama"), 7 to listOf("Drama"))))
        assertEquals(listOf(9, 3, 7), g["Drama"])
    }

    @Test
    fun detectedGroupsEqualTheMemoryGroupsWhenEveryTitleHasAGenre() {
        // a generated list that fits memory: every title detected; the database path (complete groups of the known titles,
        // in playlist order) must give the same groups as the memory path
        val meta = HashMap<Int, List<String>>()
        val all = (1..2_000).toList()
        val names = listOf("Action", "Drama", "Komödie", "Horror", "Anime", "Animation", "Sci-Fi")
        for (i in all) meta[i] = if (i % 5 == 0) listOf(names[i % 7], names[(i + 3) % 7]).distinct() else listOf(names[i % 7])
        val memory = GenreLogic.groups(all, cats(meta))
        val known = all.filter { meta.containsKey(it) }   // what knownKeys + byMks give, in playlist order
        val database = GenreLogic.groupsOfDetected(known, cats(meta))
        assertEquals(memory, database)
        assertEquals(memory.keys.toList(), database.keys.toList())
    }

    @Test
    fun detectedGroupsLeaveOutUndetectedTitlesAndHaveNoOtherGroup() {
        val g = GenreLogic.groupsOfDetected(listOf(1, 2, 3), cats(mapOf(1 to listOf("Drama"))))
        assertEquals(listOf("Drama"), g.keys.toList())
        assertFalse(g.containsKey(GenreLogic.OTHER))
        assertEquals(listOf(1), g["Drama"])
    }

    @Test
    fun anEmptyListGivesNoGroups() {
        assertTrue(GenreLogic.groups(emptyList<Int>(), cats(emptyMap())).isEmpty())
        assertTrue(GenreLogic.groupsOfDetected(emptyList<Int>(), cats(emptyMap())).isEmpty())
    }
}
