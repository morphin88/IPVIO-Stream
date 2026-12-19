package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-262g: rules of the Sports Hub Archive tab. */
class SportArchiveLogicTest {
    private fun e(start: Long, end: Long, title: String = "Game") = EpgEntry(title, "", start, end)
    private val kick = 1_000_000L

    @Test fun rangeIsTodayBackToTheArchiveButNeverMoreThanSevenDays() {
        assertEquals(-3..0, SportArchiveLogic.range(3))
        assertEquals(-7..0, SportArchiveLogic.range(14))
        assertEquals(-7..0, SportArchiveLogic.range(7))
    }

    @Test fun rangeWithoutAnArchiveIsToday() {
        assertEquals(0..0, SportArchiveLogic.range(0))
        assertEquals(0..0, SportArchiveLogic.range(-2))
    }

    @Test fun chipsAreNewestFirst() = assertEquals(listOf(0, -1, -2, -3), SportArchiveLogic.chips(-3..0))

    @Test fun clampKeepsTheDayInsideTheRange() {
        assertEquals(-3, SportArchiveLogic.clampDay(-6, -3..0))
        assertEquals(0, SportArchiveLogic.clampDay(2, -3..0))
        assertEquals(-1, SportArchiveLogic.clampDay(-1, -3..0))
    }

    @Test fun onlyFinishedGamesAreCandidates() {
        assertTrue(SportArchiveLogic.isCandidate(2, 2))
        assertFalse(SportArchiveLogic.isCandidate(1, 1))
        assertFalse(SportArchiveLogic.isCandidate(0, 0))
        assertFalse(SportArchiveLogic.isCandidate(2, 3))   // postponed
        assertFalse(SportArchiveLogic.isCandidate(2, 4))   // canceled
    }

    @Test fun showStartMustBeWithinThreeHoursOfTheKickOff() {
        assertTrue(SportArchiveLogic.startsNear(kick - 3 * 3600, kick))
        assertTrue(SportArchiveLogic.startsNear(kick + 3 * 3600, kick))
        assertFalse(SportArchiveLogic.startsNear(kick + 3 * 3600 + 1, kick))
        assertFalse(SportArchiveLogic.startsNear(kick - 4 * 3600, kick))
    }

    @Test fun bestShowTakesTheNearestMatchingStart() {
        val far = e(kick - 3600, kick + 3600, "Pre")
        val near = e(kick - 300, kick + 6000, "Game")
        val got = SportArchiveLogic.bestShow(listOf(far, near), kick, kick + 10_000, { true }, { _, _ -> true })
        assertEquals(near, got)
    }

    @Test fun bestShowSkipsShowsThatHaveNotEnded() {
        val running = e(kick, kick + 6000)
        assertNull(SportArchiveLogic.bestShow(listOf(running), kick, kick + 3000, { true }, { _, _ -> true }))
    }

    @Test fun bestShowSkipsShowsThatCannotBePlayedFromTheArchive() {
        val s = e(kick, kick + 6000)
        assertNull(SportArchiveLogic.bestShow(listOf(s), kick, kick + 10_000, { false }, { _, _ -> true }))
    }

    @Test fun bestShowNeedsTheGameToMatchTheShow() {
        val a = e(kick, kick + 6000, "News")
        val b = e(kick + 60, kick + 6000, "Game")
        val got = SportArchiveLogic.bestShow(listOf(a, b), kick, kick + 10_000, { true }, { s, _ -> s.title == "Game" })
        assertEquals(b, got)
    }

    @Test fun bestShowPassesTheDistanceToTheMatcher() {
        var seen = -1L
        SportArchiveLogic.bestShow(listOf(e(kick + 120, kick + 6000)), kick, kick + 10_000, { true }, { _, d -> seen = d; true })
        assertEquals(120L, seen)
    }

    @Test fun bestShowDropsShowsWithoutADuration() {
        assertNull(SportArchiveLogic.bestShow(listOf(e(kick, kick)), kick, kick + 10_000, { true }, { _, _ -> true }))
    }

    @Test fun rankSortsByDistanceAndKeepsEachChannelOnce() {
        val hits = listOf(
            SportArchiveLogic.Hit("b", e(kick + 600, kick + 6000), 600),
            SportArchiveLogic.Hit("a", e(kick, kick + 6000), 0),
            SportArchiveLogic.Hit("b", e(kick + 60, kick + 6000), 60)
        )
        val r = SportArchiveLogic.rank(hits) { it }
        assertEquals(listOf("a", "b"), r.map { it.channel })
        assertEquals(60L, r[1].diff)
    }

    @Test fun channelsToReadPutKnownChannelsFirstWithoutDuplicatesAndCapped() {
        assertEquals(listOf("x", "a", "b"), SportArchiveLogic.channelsToRead(listOf("x"), listOf("a", "x", "b", "c"), { it }, 3))
    }

    @Test fun orderIsLatestKickOffFirstThenPopularityThenName() {
        class G(val s: Long, val p: Int, val n: String)
        val l = listOf(G(1, 5, "b"), G(2, 9, "z"), G(2, 1, "y"), G(2, 1, "a"))
        assertEquals(listOf("a", "y", "z", "b"), SportArchiveLogic.order(l, { it.s }, { it.p }, { it.n }).map { it.n })
    }

    @Test fun dayKindNamesTodayYesterdayAndOlder() {
        assertEquals(0, SportArchiveLogic.dayKind(0)); assertEquals(1, SportArchiveLogic.dayKind(-1)); assertEquals(2, SportArchiveLogic.dayKind(-4))
    }

    @Test fun archiveTabIsReadyAndInTheBar() {
        assertTrue(SportHubLogic.ARCHIVE_READY)
        assertTrue(7 in SportHubLogic.visible(emptySet()))
        assertTrue(SportFilterLogic.usesBar(SportHubLogic.ARCHIVE))
        assertEquals(listOf(0, 1, 2, 7, 3, 4, 5, 6), SportHubLogic.visible(emptySet()))
    }

    @Test fun hiddenArchiveStaysHiddenAndOldSettingsKeepTheirMeaning() {
        assertFalse(7 in SportHubLogic.visible(setOf(7)))
        assertEquals(setOf(0, 3), SportHubLogic.decode("0,3"))   // an install from before step 7
        assertEquals(1, SportHubLogic.resolve(1, emptySet()))
    }

    @Test fun hideResultsAppliesToFinishedGames() {
        assertTrue(SportFilterLogic.hidesScore(true, 2))
        assertFalse(SportFilterLogic.hidesScore(false, 2))
    }
}
