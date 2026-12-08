package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-139: favorite categories of Movies and Series go to the top, newest first. */
class CatFavLogicTest {
    @Test fun favoritesFirstInMarkedOrderRestKeepsItsOrder() {
        val (fav, rest) = CatFavLogic.split(listOf("A", "B", "C", "D"), listOf("D", "B"))
        assertEquals(listOf("D", "B"), fav)
        assertEquals(listOf("A", "C"), rest)
    }

    @Test fun markedCategoryThatIsNotShownIsIgnored() {
        val (fav, rest) = CatFavLogic.split(listOf("A", "B"), listOf("X", "A", "A"))
        assertEquals(listOf("A"), fav)
        assertEquals(listOf("B"), rest)
    }

    @Test fun noFavoritesChangesNothing() {
        val names = listOf("A", "B")
        val (fav, rest) = CatFavLogic.split(names, emptyList())
        assertEquals(emptyList<String>(), fav)
        assertEquals(names, rest)
    }

    @Test fun keyHoldsAreaAndName() {
        assertEquals("movie|DE | Action", CatFavLogic.key(CatOrder.MOVIE, "DE | Action"))
    }
}
