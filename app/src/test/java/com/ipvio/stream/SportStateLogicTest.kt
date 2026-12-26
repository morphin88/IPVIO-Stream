package com.ipvio.stream

import com.ipvio.stream.SportStateLogic.Channel
import com.ipvio.stream.SportStateLogic.Feed
import com.ipvio.stream.SportStateLogic.LeagueState
import com.ipvio.stream.SportStateLogic.Main
import com.ipvio.stream.SportStateLogic.Today
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-390: the states of the Sports Hub areas and of the game page. */
class SportStateLogicTest {
    private val ok = LeagueState(1_000, 0)
    private val failing = LeagueState(500, 2_000)
    private val neverAnswered = LeagueState(0, 2_000)

    @Test fun oneFailingLeagueOfManyIsNoBrokenService() = assertEquals(Feed.OK, SportStateLogic.feed(listOf(ok, ok, failing), 0))
    @Test fun halfOfTheLeaguesFailingKeepsTheOldGamesWithANotice() = assertEquals(Feed.STALE, SportStateLogic.feed(listOf(ok, failing), 5))
    @Test fun noAnswerAndNoGamesIsAFailure() = assertEquals(Feed.FAILED, SportStateLogic.feed(listOf(neverAnswered, neverAnswered), 0))
    @Test fun aLeagueThatWasNotAskedYetIsNotFailing() = assertEquals(Feed.OK, SportStateLogic.feed(listOf(LeagueState(0, 0)), 0))
    @Test fun aLeagueThatAnswersAgainIsHealthy() = assertFalse(LeagueState(3_000, 2_000).failing)
    @Test fun noLeaguesMeansNothingIsBroken() = assertEquals(Feed.OK, SportStateLogic.feed(emptyList(), 0))

    @Test fun staleSinceIsTheOldestAnswerOfAFailingLeague() {
        assertEquals(500L, SportStateLogic.staleSince(listOf(ok, failing, LeagueState(800, 2_000), neverAnswered)))
        assertEquals(0L, SportStateLogic.staleSince(listOf(ok, neverAnswered)))
    }

    @Test fun todayStates() {
        assertEquals(Today.RESULTS_OFF, SportStateLogic.today(false, 5, false, Feed.OK, 3))
        assertEquals(Today.NO_LEAGUES, SportStateLogic.today(true, 0, false, Feed.OK, 0))
        assertEquals(Today.LOADING, SportStateLogic.today(true, 5, true, Feed.OK, 0))
        assertEquals(Today.FAILED, SportStateLogic.today(true, 5, false, Feed.FAILED, 0))
        assertEquals(Today.EMPTY, SportStateLogic.today(true, 5, false, Feed.OK, 0))
    }

    @Test fun gamesWinOverLoadingAndFailure() {
        assertEquals(Today.GAMES, SportStateLogic.today(true, 5, true, Feed.OK, 2))
        assertEquals(Today.GAMES, SportStateLogic.today(true, 5, false, Feed.STALE, 2))
    }

    @Test fun channelIsNeverMissingWhileTheSearchRuns() {
        assertEquals(Channel.SEARCHING, SportStateLogic.channel(null, false))
        assertEquals(Channel.SEARCHING, SportStateLogic.channel(0, true))
        assertEquals(Channel.NONE, SportStateLogic.channel(0, false))
        assertEquals(Channel.FOUND, SportStateLogic.channel(2, true))
    }

    @Test fun mainButtonOfTheGamePage() {
        assertEquals(Main.WATCH, SportStateLogic.main(1, Channel.FOUND, false))
        assertEquals(Main.TUNE, SportStateLogic.main(0, Channel.FOUND, false))
        assertEquals(Main.SEARCHING, SportStateLogic.main(1, Channel.SEARCHING, false))
        assertEquals(Main.ASSIGN, SportStateLogic.main(1, Channel.NONE, false))
        assertEquals(Main.ARCHIVE, SportStateLogic.main(2, Channel.NONE, true))
        assertEquals(Main.NONE, SportStateLogic.main(2, Channel.FOUND, false))
    }

    @Test fun noChannelIsClaimedBeyondTheGuideOrForAFinishedGame() {
        assertTrue(SportStateLogic.knowsChannel(0, 1_000 + 47 * 3600L, 1_000))
        assertFalse(SportStateLogic.knowsChannel(0, 1_000 + 49 * 3600L, 1_000))
        assertTrue(SportStateLogic.knowsChannel(1, 0, 1_000))
        assertFalse(SportStateLogic.knowsChannel(2, 0, 1_000))
    }

    @Test fun onlyOtherDaysReloadTheirRunningGames() {
        assertTrue(SportStateLogic.reloads(-1, 1))
        assertFalse(SportStateLogic.reloads(-1, 0))
        assertFalse(SportStateLogic.reloads(0, 4))   // the hub feed refreshes today
    }

    @Test fun archiveIsSearchedForPastDaysAndOnRequestToday() {
        assertTrue(SportStateLogic.searchesArchive(-2, false))
        assertFalse(SportStateLogic.searchesArchive(0, false))
        assertTrue(SportStateLogic.searchesArchive(0, true))
        assertFalse(SportStateLogic.searchesArchive(3, true))
    }
}
