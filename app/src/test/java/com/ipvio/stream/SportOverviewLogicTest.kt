package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-336: Sports Hub Overview rules (loading state, kept featured game, group-cached channel filter). */
class SportOverviewLogicTest {
    private data class G(val key: String, val state: Int)

    @Test fun waitingForBuild_onlyWhenTheModelHadNoGamesAndTheFeedHasSome() {
        assertTrue(SportOverviewLogic.waitingForBuild(0, 35))
        assertFalse(SportOverviewLogic.waitingForBuild(0, 0))    // feed really empty: "No games found today" is right
        assertFalse(SportOverviewLogic.waitingForBuild(12, 35))  // a model with games (maybe filtered to none): shown as is
    }

    @Test fun keptTop_keepsAListedGameThatHasNotEnded() {
        val games = listOf(G("a", 0), G("b", 1), G("c", 2))
        assertEquals(G("b", 1), SportOverviewLogic.keptTop("b", games, { it.key }, { it.state == 2 }))
        assertEquals(G("a", 0), SportOverviewLogic.keptTop("a", games, { it.key }, { it.state == 2 }))
    }

    @Test fun keptTop_noneWhenEndedMissingOrNoPin() {
        val games = listOf(G("a", 0), G("c", 2))
        assertNull(SportOverviewLogic.keptTop("c", games, { it.key }, { it.state == 2 }))
        assertNull(SportOverviewLogic.keptTop("x", games, { it.key }, { it.state == 2 }))
        assertNull(SportOverviewLogic.keptTop(null, games, { it.key }, { it.state == 2 }))
    }

    private data class Ch(val live: Boolean, val group: String, val title: String)

    @Test fun filterByGroup_sameResultAndOrderAsTestingEveryChannel() {
        val re = Regex("""\bsports?\b|dazn""", RegexOption.IGNORE_CASE)
        val groups = listOf("DE| SPORT", "UK| News", "Kids", "ES| Deportes", "", "Sports HD", "Movies")
        val titles = listOf("DAZN 1", "CNN", "Sky Sport 2", "Transport TV", "Arte", "sports extra", "Nick")
        val items = List(5_000) { i -> Ch(i % 11 != 0, groups[i % groups.size], titles[(i / 7) % titles.size] + " $i") }
        val old = items.filter { it.live && (re.containsMatchIn(it.group) || re.containsMatchIn(it.title)) }
        val new = SportOverviewLogic.filterByGroup(items, { it.live }, { it.group }, { it.title }) { re.containsMatchIn(it) }
        assertEquals(old, new)
        assertTrue(new.isNotEmpty())
    }

    @Test fun filterByGroup_testsEachGroupOnce() {
        val items = List(1_000) { Ch(true, "G${it % 4}", "t") }
        val seen = HashMap<String, Int>()
        SportOverviewLogic.filterByGroup(items, { it.live }, { it.group }, { it.title }) { s -> seen.merge(s, 1, Int::plus); false }
        assertEquals(4, seen.filterKeys { it.startsWith("G") }.size)
        assertTrue(seen.filterKeys { it.startsWith("G") }.values.all { it == 1 })
    }

    // ───────── T-390: featured game and order of "Live now" ─────────

    private fun c(g: String, state: Int, fav: Boolean = false, pop: Int = 99, start: Long = 0, solo: Boolean = false, scheduled: Boolean = true) =
        SportOverviewLogic.Candidate(g, state, scheduled, solo, fav, pop, start)

    @Test fun featured_aWatchableGameBeatsAMoreImportantOneWithoutAChannel() =
        assertEquals("small", SportOverviewLogic.featured(listOf(c("top", 1, pop = 0), c("small", 1, pop = 50))) { it == "small" })

    @Test fun featured_runningFavouriteThenTopThenNextFavourite() {
        val all = listOf(c("next", 0, pop = 0, start = 5), c("nextFav", 0, fav = true, start = 9), c("live", 1, pop = 3), c("liveFav", 1, fav = true))
        assertEquals("liveFav", SportOverviewLogic.featured(all) { true })
        assertEquals("live", SportOverviewLogic.featured(all.dropLast(1)) { true })
        assertEquals("nextFav", SportOverviewLogic.featured(all.take(2)) { true })
        assertEquals("next", SportOverviewLogic.featured(all.take(1)) { true })
    }

    @Test fun featured_withoutAnyChannelTheSameOrderOverAllGames() =
        assertEquals("live", SportOverviewLogic.featured(listOf(c("next", 0, pop = 0), c("live", 1, pop = 3))) { false })

    @Test fun featured_postponedGamesAreLeftOutAndTheLatestResultIsLast() {
        assertEquals("late", SportOverviewLogic.featured(listOf(c("off", 0, scheduled = false), c("early", 2, start = 1), c("late", 2, start = 9))) { false })
        assertEquals("race", SportOverviewLogic.featured(listOf(c("race", 1, solo = true), c("done", 2))) { false })
        assertNull(SportOverviewLogic.featured(emptyList<SportOverviewLogic.Candidate<String>>()) { true })
    }

    @Test fun liveNowShowsWatchableGamesFirstAndKeepsTheOrder() =
        assertEquals(listOf("b", "d", "a", "c"), SportOverviewLogic.watchableFirst(listOf("a", "b", "c", "d")) { it == "b" || it == "d" })
}
