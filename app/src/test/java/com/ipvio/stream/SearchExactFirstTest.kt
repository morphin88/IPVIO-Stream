package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** T-509: a title found later on the portal stands before the typo matches of the database. */
class SearchExactFirstTest {
    private fun movie(title: String) = Item(title, Kind.MOVIE, title, null, "http://h/$title", null, "g")
    private fun titles(l: List<Item>) = l.map { it.title }

    @Test fun exactTitlesOfThePortal_comeBeforeTypoMatches() {
        val db = SearchIndex(listOf(movie("The Matrox Files"), movie("Matriz"))).find("matrix").first
        assertEquals(2, db.size)   // both only by a typo
        val portal = listOf(movie("The Matrix"), movie("Matrix Reloaded"))
        val shown = SearchIndex.exactFirst(StalkerFindLogic.withLater(db, portal, portal.map { it.id }.toSet()) { it.id }, "matrix")
        assertEquals(listOf("The Matrix", "Matrix Reloaded"), titles(shown).take(2))
        assertEquals(4, shown.size)
    }

    @Test fun orderInsideEachGroup_stays() =
        assertEquals(listOf("Alien 3", "Aliens", "Allen", "Alion"), titles(SearchIndex.exactFirst(listOf("Alien 3", "Allen", "Aliens", "Alion").map(::movie), "alien")))

    @Test fun spellingRulesOfTheSearch_count() =
        assertEquals("Spider-Man", SearchIndex.exactFirst(listOf(movie("Spiderwoman"), movie("Spider-Man")), "spider man").first().title)

    @Test fun onlyExactTitles_nothingMoves() {
        val l = listOf(movie("Alien"), movie("Aliens"))
        assertSame(l, SearchIndex.exactFirst(l, "alien"))
        assertSame(l, SearchIndex.exactFirst(l, "--"))
    }
}
