package com.ipvio.stream

import com.ipvio.stream.SmartCatFetchLogic.Act
import com.ipvio.stream.SmartCatFetchLogic.Answer
import com.ipvio.stream.SmartCatFetchLogic.Title
import com.ipvio.stream.SmartCatLogic.ListState
import com.ipvio.stream.SmartCatPrefsLogic.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-276c: loading the TMDB lists of the smart categories. */
class SmartCatFetchLogicTest {
    private val L = SmartCatFetchLogic
    private val slasher = CollectionRules.LISTS.first { it.key == "slasher" }

    @Test
    fun aFailedRequestIsNeverAnEmptyList() {
        assertEquals(Answer.Retry, L.failure(429))
        assertEquals(Answer.Retry, L.failure(503))
        assertEquals(Answer.Retry, L.failure(200))   // no body
        assertEquals(Answer.KeyRejected, L.failure(401))
        assertEquals(Answer.Never, L.failure(404))
        for (a in listOf(Answer.Retry, Answer.KeyRejected, Answer.Never)) assertFalse(L.act(a, slasher.movie!!, 1) is Act.Save)
        assertEquals(Act.Save(0, emptyList()), L.act(Answer.Page(0, emptyList()), slasher.movie!!, 1))
    }

    @Test
    fun onlyTitlesWithFittingGenresAreStoredInOrder() {
        val page = Answer.Page(3, listOf(Title(7, listOf(18)), Title(5, listOf(18, 16)), Title(3, listOf(9648)), Title(9, emptyList())))
        assertEquals(Act.Save(3, listOf(7, 3)), L.act(page, slasher.tv!!, 1))
    }

    @Test
    fun waitsGrowAndThePassEndsAfterTheLastAttempt() {
        val waits = (1 until ClassifierLogic.MAX_ATTEMPTS).map { (L.act(Answer.Retry, slasher.movie!!, it) as Act.Wait).ms }
        assertEquals(waits.sorted().distinct(), waits)
        assertEquals(Act.Stop, L.act(Answer.Retry, slasher.movie!!, ClassifierLogic.MAX_ATTEMPTS))
        assertEquals(Act.Stop, L.act(Answer.KeyRejected, slasher.movie!!, 1))
    }

    @Test
    fun aSkippedListDoesNotBlockTheOthers() {
        val skip = setOf("slasher" to false)
        val s = SmartCatLogic.next(emptyList(), 0, listOf(slasher), skip)!!
        assertTrue(s.isTv)
        assertNull(SmartCatLogic.next(emptyList(), 0, listOf(slasher), skip + ("slasher" to true)))
        assertNull(SmartCatLogic.next(listOf(ListState("slasher", true, 1, 1, 1, 0)), 0, listOf(slasher), skip))
    }

    @Test
    fun onlyListsOfWhatIsSwitchedOnAreLoaded() {
        fun keys(s: Settings) = s.lists(animeLists = true, kidsLists = true).map { it.key }.toSet()
        assertEquals(CollectionRules.LISTS, Settings().lists(animeLists = true, kidsLists = true))
        assertFalse("slasher" in keys(Settings(off = setOf("slasher"))))
        // The Kids hub uses the list of the general collection
        assertTrue("dragons" in keys(Settings(off = setOf("dragons"))))
        assertFalse("dragons" in keys(Settings(off = setOf("dragons"), kids = false)))
        val noHubs = keys(Settings(anime = false, kids = false))
        assertTrue(noHubs.none { it.startsWith("a_") || it.startsWith("k_") || it.startsWith("x_") })
        assertTrue("x_anime" in keys(Settings(anime = false, kids = false, hideAnime = true)))
        assertTrue("x_adultanimation" in keys(Settings(anime = false, kids = false, hideKids = true)))
        assertTrue("x_anime" in keys(Settings(anime = false)))   // "Anime for kids"
        // Without the consent to the hub only the lists of the general collections are requested, as before the hub
        assertEquals(CollectionRules.GENERAL.filter { !it.local }, Settings(hideAnime = true, hideKids = true).lists())
        assertEquals(2_400, SmartCatLogic.maxRequests(Settings().lists()))
    }

    /** T-276f: the consent to the Anime hub adds the anime lists and nothing of the Kids hub. */
    @Test
    fun theAnimeConsentAddsOnlyAnimeLists() {
        val before = Settings().lists()
        val after = Settings(consentAnime = true).lists()
        val added = (after - before.toSet()).map { it.key }.toSet()
        assertEquals(CollectionRules.ANIME.filter { !it.local }.map { it.key }.toSet() + CollectionRules.ANIME_LIST, added)
        assertTrue(after.none { it.key.startsWith("k_") || it.key == CollectionRules.ADULT_ANIMATION_LIST })
        assertEquals(2_800, SmartCatLogic.maxRequests(after))
        assertEquals(before, Settings(consentAnime = true, anime = false).lists())   // switched off: no anime request
    }

    @Test
    fun theDiagnosticsLineHoldsNumbersOnly() {
        assertEquals("Smart categories end: 3 pages loaded, 1 lists skipped, 2 s", L.line("end", 3, 1, 2_500))
    }
}
