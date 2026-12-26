package com.ipvio.stream

import com.ipvio.stream.DiscoverLogic.Genre as G
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.ipvio.stream.AnimeHubLogic as L

/** T-276f: the Anime hub. */
class AnimeHubLogicTest {
    @Test
    fun aTitleWithoutStoredGenresNeedsTheAnimeList() {
        assertTrue(L.isAnime(emptyList(), null, emptyList(), inAnimeList = true))
        assertFalse(L.isAnime(emptyList(), "ja", listOf("JP"), inAnimeList = false))
    }

    @Test
    fun withGenresTheAnimeRuleDecides() {
        assertTrue(L.isAnime(listOf(G.ANIMATION), "ja", emptyList(), false))
        assertFalse(L.isAnime(listOf(G.DRAMA), "ja", listOf("JP"), true))   // live action is never anime
        assertFalse(L.isAnime(listOf(G.ANIMATION), "en", listOf("US", "JP"), false))
    }

    @Test
    fun theSwitchShowsMoviesSeriesOrBoth() {
        val m = listOf("m1", "m2", "m3"); val s = listOf("s1")
        assertEquals(listOf("m1", "s1", "m2", "m3"), L.pick(L.ALL, m, s))
        assertEquals(m, L.pick(L.MOVIES, m, s))
        assertEquals(s, L.pick(L.SERIES, m, s))
        assertTrue(L.shows(L.ALL, true) && L.shows(L.ALL, false) && L.shows(L.SERIES, true) && L.shows(L.MOVIES, false))
        assertFalse(L.shows(L.SERIES, false) || L.shows(L.MOVIES, true))
        assertEquals(3, L.VIEW_NAMES.size)
    }

    @Test
    fun aCategoryNeedsEnoughTitlesInWhatIsShown() {
        val movies = mapOf("a_mecha" to (1..5).map { "m$it" }, "a_shounen" to (1..8).map { "m$it" }, "slasher" to (1..9).map { "x$it" })
        val series = mapOf("a_mecha" to (1..3).map { "s$it" })
        assertEquals(listOf("a_shounen", "a_mecha"), L.categories(L.ALL, movies, series).keys.toList())   // order of the rules
        assertEquals(listOf("a_shounen"), L.categories(L.MOVIES, movies, series).keys.toList())
        assertTrue(L.categories(L.SERIES, movies, series).isEmpty())
    }

    @Test
    fun theMenuEntryNeedsTheHub() {
        val ids = listOf(0, 2, MenuLogic.ANIME, 5)
        assertEquals(ids, L.gate(ids, true))
        assertEquals(listOf(0, 2, 5), L.gate(ids, false))
    }

    @Test
    fun theEntryStandsAfterSeriesAlsoInAStoredOrder() {
        assertEquals(MenuLogic.ANIME, MenuLogic.DEFAULT_ORDER[MenuLogic.DEFAULT_ORDER.indexOf(MenuLogic.SERIES) + 1])
        val old = MenuLogic.parseOrder("0,2,1,3,5")
        assertEquals(listOf(0, 2, MenuLogic.ANIME, MenuLogic.KIDS, 1), old.take(5))
        assertEquals(MenuLogic.COUNT, old.toSet().size)
    }

    @Test
    fun aStepInTheMenuGoesPastAnEntryThatIsNotListed() {
        val order = listOf(0, 2, MenuLogic.ANIME, 10, 5)
        assertEquals(listOf(0, MenuLogic.ANIME, 10, 2, 5), MenuLogic.move(order, 2, 1, setOf(MenuLogic.ANIME)))
        assertEquals(listOf(0, 10, 2, MenuLogic.ANIME, 5), MenuLogic.move(order, 10, -1, setOf(MenuLogic.ANIME)))
        assertEquals(listOf(0, MenuLogic.ANIME, 2, 10, 5), MenuLogic.move(order, 2, 1))
    }

    @Test
    fun theBigPreviewStaysAwayFromTheHubsOwnPicture() {
        for (key in listOf("hero14", "top14", "hint14")) {
            assertFalse(BillboardLogic.showsFor(key, classic = false))
            assertFalse(BillboardLogic.showsFor(key, classic = true))
        }
        assertTrue(BillboardLogic.showsFor("new14", classic = false))
        assertFalse(BillboardLogic.showsFor("res14", classic = true))   // as on Movies and Series
    }

    @Test
    fun theSwitchKeepsItsLabelsInANarrowHeader() {
        val tabs = listOf(3, 5, 6, 10, 10)
        val icons = HeaderCompactLogic.need(3, tabs, true, false, false, false)
        val switch = HeaderCompactLogic.need(3, tabs, true, false, false, false, labelled = 3)
        assertEquals(tabs.take(3).sumOf { HeaderCompactLogic.tabWidth(it, false) - HeaderCompactLogic.tabWidth(it, true) }, switch - icons)
    }
}
