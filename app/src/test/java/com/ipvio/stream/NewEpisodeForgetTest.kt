package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-589 (S11-25, first part): the stored episode count of a series that is no longer a favorite is forgotten. */
class NewEpisodeForgetTest {
    @Test fun removedFavoriteIsForgotten() {
        val known = hashMapOf("a" to 2, "b" to 3)
        assertTrue(NewEpisodeLogic.forget(known, listOf("a"), setOf("a")))
        assertEquals(mapOf("a" to 2), known)
    }

    @Test fun favoriteThatIsNotInTheShownListKeepsItsCount() {
        // other playlist, hidden language, database mode: a favorite that could not be checked now
        val known = hashMapOf("a" to 2, "b" to 3)
        assertFalse(NewEpisodeLogic.forget(known, listOf("a", "b", "movie"), setOf("a")))
        assertEquals(mapOf("a" to 2, "b" to 3), known)
    }

    @Test fun checkedSeriesKeepsItsCountUnderTheIdOfTheList() {
        val known = hashMapOf("listId" to 4)
        assertFalse(NewEpisodeLogic.forget(known, listOf("storedId"), setOf("listId")))
        assertEquals(mapOf("listId" to 4), known)
    }

    @Test fun noFavoritesAtAllForgetsEverything() {
        val known = hashMapOf("a" to 2)
        assertTrue(NewEpisodeLogic.forget(known, emptyList(), emptySet()))
        assertTrue(known.isEmpty())
        assertFalse(NewEpisodeLogic.forget(known, emptyList(), emptySet()))
    }

    @Test fun seriesMadeFavoriteAgainStartsWithoutNotice() {
        val known = hashMapOf("a" to 2)
        NewEpisodeLogic.forget(known, emptyList(), emptySet())
        val r = NewEpisodeLogic.detect(known, listOf(NewEpisodeLogic.Show("a", "A", listOf(1 to 1, 1 to 2, 1 to 3))))
        assertTrue(r.notices.isEmpty())
        assertEquals(3, r.known["a"])
    }
}
