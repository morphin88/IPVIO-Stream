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
}
