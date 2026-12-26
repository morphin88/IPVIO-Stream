package com.ipvio.stream

import com.ipvio.stream.CollectionRules.Area
import com.ipvio.stream.CollectionRules.Rule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-276a. The genres of the example titles are the real TMDB genres. */
class CollectionRulesTest {
    private fun coll(key: String) = CollectionRules.ALL.first { it.key == key }
    private fun movie(key: String, vararg genres: Int) = CollectionRules.genresFit(coll(key).movie!!, genres.toList())

    @Test
    fun fiftyThreeGeneralCollectionsWithUniqueKeys() {
        assertEquals(53, CollectionRules.GENERAL.size)
        val keys = (CollectionRules.ALL + CollectionRules.LISTS).distinct().map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        assertTrue(CollectionRules.GENERAL.all { it.area == Area.GENERAL })
    }

    @Test
    fun everyRuleIsWellFormed() {
        for (c in CollectionRules.ALL + CollectionRules.LISTS) {
            assertTrue(c.key, c.movie != null || c.tv != null)
            for (r in listOfNotNull(c.movie, c.tv)) {
                assertTrue(c.key, r.any.isEmpty() || r.all.isEmpty())
                assertTrue(c.key, r.not.none { it in r.any || it in r.all })
                assertTrue(c.key, r.keywords.all { it > 0 } && r.keywords.toSet().size == r.keywords.size)
            }
            if (c.movie != null && c.tv != null) assertEquals(c.key, c.movie!!.keywords.isEmpty(), c.tv!!.keywords.isEmpty())
        }
    }

    @Test
    fun everyKeywordCollectionHasALoadedList() {
        val lists = CollectionRules.LISTS.map { it.key }.toSet()
        for (c in CollectionRules.ALL) if (!c.local) assertTrue(c.key, c.list in lists)
        assertEquals("dragons", coll("k_dragons").list)
        assertFalse("k_dragons" in lists)
        assertTrue(CollectionRules.ANIME_LIST in lists && CollectionRules.ADULT_ANIMATION_LIST in lists)
    }

    @Test
    fun genreConditionRemovesWrongHits() {
        // "ghost" is a keyword of The Return of the King (Adventure, Fantasy, Action)
        assertFalse(movie("ghosts", 12, 14, 28))
        assertTrue(movie("ghosts", 27, 53))                  // The Conjuring
        assertFalse(movie("vampires", 16, 35, 10751, 14))    // Hotel Transylvania
        assertTrue(movie("vampires", 27, 28))                // Blade
        assertFalse(movie("carracing", 16, 12, 35, 10751))   // Cars
        assertTrue(movie("carracing", 28, 80, 53))           // The Fast and the Furious
        assertFalse(movie("ww2", 28, 12, 878))               // Captain America: The First Avenger
        assertTrue(movie("ww2", 18, 36, 10752))              // Saving Private Ryan
        assertTrue(movie("slasher", 80, 27, 9648))           // Scream
    }

    @Test
    fun genreOnlyCollectionsNeedEveryGenre() {
        assertTrue(coll("horrorcomedy").local)
        assertTrue(movie("horrorcomedy", 27, 35))            // Shaun of the Dead
        assertFalse(movie("horrorcomedy", 27, 53))
        assertTrue(movie("romcom", 35, 18, 10749))           // Crazy, Stupid, Love.
        assertTrue(movie("scifihorror", 27, 28, 53, 878))    // Alien
        assertFalse(movie("romcom"))
    }

    @Test
    fun seriesRuleUsesSeriesGenres() {
        val r = CollectionRules.tvOf(Rule(listOf(1), any = setOf(28, 878, 53), not = setOf(10751)))!!
        assertEquals(setOf(10759, 10765), r.any)
        assertEquals(setOf(10751, 10762), r.not)
        // Nothing of the condition left, or a required genre that series do not have: no series
        assertNull(CollectionRules.tvOf(Rule(listOf(1), any = setOf(27))))
        assertNull(coll("romcom").tv)
        assertNull(coll("foundfootage").tv)
        // Without a condition the rule stays as it is
        assertNotNull(coll("timetravel").tv)
        for (c in CollectionRules.ALL) c.tv?.let { t -> assertTrue(c.key, (t.any + t.all + t.not).none { it in setOf(27, 53, 10749, 36, 10402, 28, 12, 878, 14, 10752) }) }
    }

    /** TMDB removed these keywords (HTTP 404, checked 22 Dec 2026); a list built on them stays empty. */
    @Test
    fun noKeywordThatTmdbRemoved() {
        val gone = setOf(13142, 156786, 195402, 223438)
        for (c in CollectionRules.ALL + CollectionRules.LISTS) for (r in listOfNotNull(c.movie, c.tv)) assertTrue(c.key, r.keywords.none { it in gone })
    }

    @Test
    fun animeCategoriesByKeywordHaveSeries() {
        for (k in listOf("a_shounen", "a_seinen", "a_shoujo", "a_slice", "a_school", "a_isekai", "a_mecha")) assertTrue(k, coll(k).tv!!.keywords.isNotEmpty())
        assertEquals(14, CollectionRules.ANIME.size)
    }

    @Test
    fun discoverAddress() {
        assertEquals(
            "/3/discover/movie?with_keywords=12377&with_genres=27%7C28%7C35&include_adult=false&sort_by=vote_count.desc&page=2",
            CollectionRules.discoverPath(coll("zombies").movie!!, false, 2)
        )
        assertEquals(
            "/3/discover/tv?with_keywords=4379%7C10854&include_adult=false&sort_by=vote_count.desc&page=1",
            CollectionRules.discoverPath(coll("timetravel").tv!!, true, 1)
        )
        assertTrue(CollectionRules.discoverPath(Rule(listOf(5), all = setOf(27, 35)), false, 1)!!.contains("with_genres=27%2C35&"))
        assertNull(CollectionRules.discoverPath(coll("romcom").movie!!, false, 1))
        assertNull(CollectionRules.discoverPath(coll("zombies").movie!!, false, 0))
    }
}
