package com.ipvio.stream

import com.ipvio.stream.DiscoverLogic.Genre as G
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KidsHubLogicTest {
    private val day = 24L * 3600 * 1000
    private fun age(a: Int?, at: Long = 0L) = SmartCatDbLogic.Age(a, at)
    private val movie = KidsHubLogic.Ref(false, 1)
    private val series = KidsHubLogic.Ref(true, 1)
    private val family = listOf(G.FAMILY)

    @Test fun neverAskedTitlesComeFirstAndEachOnce() {
        val old = KidsHubLogic.Ref(false, 2)
        val new = KidsHubLogic.Ref(false, 3)
        val now = 200 * day
        val due = KidsHubLogic.due(listOf(old, new, new, KidsHubLogic.Ref(false, 0)), { mapOf(2 to age(6)) }, now)
        assertEquals(listOf(new, old), due)
    }

    @Test fun theBestKnownTitlesAreAskedFirstMoviesAndSeriesInTurn() {
        fun m(id: Int) = KidsHubLogic.Ref(false, id)
        fun s(id: Int) = KidsHubLogic.Ref(true, id)
        val order = KidsHubLogic.bestKnownFirst(mapOf(m(1) to 10, m(2) to 20_000, s(1) to 5, s(2) to 900, m(3) to 3_000, m(4) to 0))
        assertEquals(listOf(m(2), s(2), m(3), s(1), m(1), m(4)), order)
        // the requests keep that order; a title asked before comes after all new ones
        assertEquals(order - m(2) + m(2), KidsHubLogic.due(order, { tv -> if (tv) emptyMap() else mapOf(2 to age(0)) }, 200 * day))
    }

    @Test fun moviesAndSeriesWithTheSameNumberAreDifferentTitles() {
        val due = KidsHubLogic.due(listOf(movie, series), { tv -> if (tv) emptyMap() else mapOf(1 to age(0)) }, 1 * day)
        assertEquals(listOf(series), due)
    }

    @Test fun aMissingRatingIsAskedAgainAfterAMonthAKnownOneAfterHalfAYear() {
        val stored = { _: Boolean -> mapOf(1 to age(null), 2 to age(6)) }
        val both = listOf(movie, KidsHubLogic.Ref(false, 2))
        assertEquals(emptyList<KidsHubLogic.Ref>(), KidsHubLogic.due(both, stored, 29 * day))
        assertEquals(listOf(movie), KidsHubLogic.due(both, stored, 31 * day))
        assertEquals(both.toSet(), KidsHubLogic.due(both, stored, 181 * day).toSet())
    }

    @Test fun onlyRatingsWithinTheSettingAreShown() {
        assertTrue(KidsHubLogic.allows(family, age(6), 6, showUnrated = false, blocked = false, adultListLoaded = true))
        assertFalse(KidsHubLogic.allows(family, age(12), 6, showUnrated = false, blocked = false, adultListLoaded = true))
        assertFalse(KidsHubLogic.allows(family, age(0), 6, showUnrated = false, blocked = true, adultListLoaded = true))
        assertFalse(KidsHubLogic.allows(listOf(G.FAMILY, G.HORROR), age(0), 16, showUnrated = false, blocked = false, adultListLoaded = true))
        assertFalse(KidsHubLogic.allows(listOf(G.DRAMA), age(0), 16, showUnrated = false, blocked = false, adultListLoaded = true))
    }

    @Test fun aTitleThatWasNeverAskedIsOutAlsoWithUnratedOn() {
        assertFalse(KidsHubLogic.allows(family, null, 6, showUnrated = true, blocked = false, adultListLoaded = true))
        assertTrue(KidsHubLogic.allows(family, age(null), 6, showUnrated = true, blocked = false, adultListLoaded = true))
        assertFalse(KidsHubLogic.allows(family, age(null), 6, showUnrated = false, blocked = false, adultListLoaded = true))
        assertFalse(KidsHubLogic.allows(family, age(null), 6, showUnrated = true, blocked = false, adultListLoaded = false))
    }

    @Test fun theKidsHubHasItsOwnCategoriesInItsOwnOrder() {
        val eight = (1..8).toList()
        val cats = AnimeHubLogic.categories(
            AnimeHubLogic.ALL, mapOf("k_family" to eight, "a_movies" to eight), mapOf("k_animseries" to eight), CollectionRules.KIDS
        )
        assertEquals(listOf("k_animseries", "k_family"), cats.keys.toList())
    }

    @Test fun theKidsEntryIsHiddenOnItsOwn() {
        val menu = listOf(0, MenuLogic.ANIME, MenuLogic.KIDS)
        assertEquals(listOf(0, MenuLogic.ANIME), AnimeHubLogic.gate(menu, false, MenuLogic.KIDS))
        assertEquals(menu, AnimeHubLogic.gate(menu, true, MenuLogic.KIDS))
    }

    @Test fun everyKidsCategoryHasOneName() {
        assertEquals(CollectionRules.KIDS.map { it.key }, SmartCatTexts.KIDS.map { it.first })
    }

    @Test fun aResetNeverRaisesTheAgeOfAProfileWithAPin() {
        assertEquals(0, SmartCatPrefsLogic.ageAfterReset(0, pinSet = true))
        assertEquals(6, SmartCatPrefsLogic.ageAfterReset(16, pinSet = true))
        assertEquals(6, SmartCatPrefsLogic.ageAfterReset(0, pinSet = false))
    }

    @Test fun aFailedAgeRequestIsNotTakenForAMissingRating() {
        assertEquals(SmartCatFetchLogic.AgeAnswer.Retry, SmartCatFetchLogic.ageFailure(503))
        assertEquals(SmartCatFetchLogic.AgeAnswer.Retry, SmartCatFetchLogic.ageFailure(429))
        assertEquals(SmartCatFetchLogic.AgeAnswer.KeyRejected, SmartCatFetchLogic.ageFailure(401))
        assertEquals(SmartCatFetchLogic.AgeAnswer.Ratings(emptyMap()), SmartCatFetchLogic.ageFailure(404))
    }
}
