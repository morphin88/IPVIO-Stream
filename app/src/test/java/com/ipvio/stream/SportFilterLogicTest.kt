package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SportFilterLogicTest {
    private data class G(val sport: String, val fav: Boolean = false)
    private val games = listOf(G("soccer", true), G("soccer"), G("basketball"), G("tennis", true))
    private fun f(sport: String?, favOnly: Boolean) = SportFilterLogic.filter(games, sport, favOnly, { it.sport }, { it.fav })
    private fun c(favOnly: Boolean) = SportFilterLogic.counts(games, favOnly, { it.sport }, { it.fav })

    @Test fun noChoiceShowsEverything() = assertEquals(games, f(null, false))
    @Test fun sportKeepsOnlyThatSport() = assertEquals(games.take(2), f("soccer", false))
    @Test fun favoritesOnlyKeepsFavorites() = assertEquals(listOf(games[0], games[3]), f(null, true))
    @Test fun sportAndFavoritesCombine() = assertEquals(listOf(games[0]), f("soccer", true))
    @Test fun unknownSportGivesNothing() = assertTrue(f("golf", false).isEmpty())
    @Test fun countsPerSport() = assertEquals(mapOf("soccer" to 2, "basketball" to 1, "tennis" to 1), c(false))
    @Test fun countsFollowFavoritesOnly() = assertEquals(mapOf("soccer" to 1, "tennis" to 1), c(true))
    @Test fun chipsOnlyForSportsWithGamesInOrder() =
        assertEquals(listOf("soccer", "tennis"), SportFilterLogic.chips(listOf("soccer", "basketball", "tennis"), mapOf("soccer" to 2, "tennis" to 1), null))
    @Test fun chosenSportKeepsItsChipWithoutGames() =
        assertEquals(listOf("basketball", "tennis"), SportFilterLogic.chips(listOf("soccer", "basketball", "tennis"), mapOf("tennis" to 1), "basketball"))
    @Test fun barOnOverviewLiveScheduleLeaguesAndTeams() {
        assertTrue(SportFilterLogic.usesBar(0)); assertTrue(SportFilterLogic.usesBar(1)); assertTrue(SportFilterLogic.usesBar(2))
        assertFalse(SportFilterLogic.usesBar(8)); assertFalse(SportFilterLogic.usesBar(-1))
    }

    // T-262b: Overview helpers
    private data class M(val id: Int, val state: Int, val start: Long, val fav: Boolean, val league: String = "L")
    private fun yg(items: List<M>, limit: Int = 3) = SportFilterLogic.yourGames(items, { it.state }, { it.start }, { it.fav }, limit).map { it.id }

    @Test fun yourGamesLiveFirstThenNextThenResults() {
        val items = listOf(M(1, 2, 100, true), M(2, 0, 500, true), M(3, 1, 300, true), M(4, 0, 400, true), M(5, 2, 200, true))
        assertEquals(listOf(3, 4, 2), yg(items))
        assertEquals(listOf(3, 4, 2, 5, 1), yg(items, 10))
    }
    @Test fun yourGamesIgnoreOtherGames() = assertEquals(listOf(2), yg(listOf(M(1, 1, 1, false), M(2, 0, 2, true))))
    @Test fun yourGamesEmptyWithoutFavorites() = assertTrue(yg(listOf(M(1, 1, 1, false))).isEmpty())
    @Test fun yourGamesLimitZeroGivesNothing() = assertTrue(yg(listOf(M(1, 1, 1, true)), 0).isEmpty())
    @Test fun leagueCountsLiveAndTotal() {
        val c = SportFilterLogic.leagueCounts(listOf(M(1, 1, 1, false, "A"), M(2, 0, 2, false, "A"), M(3, 2, 3, false, "B")), { it.league }, { it.state })
        assertEquals(1, c["A"]!!.live); assertEquals(2, c["A"]!!.total)
        assertEquals(0, c["B"]!!.live); assertEquals(1, c["B"]!!.total)
        assertFalse(c.containsKey("C"))
    }
    @Test fun yourLeaguesUseFavoritesElsePopular() {
        assertEquals(listOf("x", "y"), SportFilterLogic.yourLeagues(listOf("x", "y", "x"), listOf("p")))
        assertEquals(listOf("p", "q"), SportFilterLogic.yourLeagues(emptyList(), listOf("p", "q", "p")))
    }
    @Test fun rowsSplitIntoGroupsOfFour() {
        assertEquals(listOf(listOf(1, 2, 3, 4), listOf(5)), SportFilterLogic.rows(listOf(1, 2, 3, 4, 5), 4))
        assertEquals(listOf(listOf(1), listOf(2)), SportFilterLogic.rows(listOf(1, 2), 0))
        assertTrue(SportFilterLogic.rows(emptyList<Int>(), 4).isEmpty())
    }

    // T-262c: Live list order and competition list
    private data class LG(val name: String, val pop: Int, val comp: String, val start: Long, val fav: Boolean = false)

    @Test fun liveOrderPutsFavouritesFirstThenPopularityCompetitionStart() {
        val a = LG("a", 5, "B", 10)
        val b = LG("b", 1, "Z", 30)
        val c = LG("c", 1, "Z", 20)
        val d = LG("d", 1, "A", 40)
        val f = LG("f", 99, "Q", 50, fav = true)
        val out = SportFilterLogic.liveOrder(listOf(a, b, c, d, f), { it.fav }, { it.pop }, { it.comp }, { it.start })
        assertEquals(listOf("f", "d", "c", "b", "a"), out.map { it.name })
    }

    @Test fun liveOrderKeepsEmptyListEmpty() {
        assertTrue(SportFilterLogic.liveOrder(emptyList<LG>(), { it.fav }, { it.pop }, { it.comp }, { it.start }).isEmpty())
    }

    @Test fun competitionsAreUniqueAndMostPopularFirst() {
        val l = listOf(LG("1", 7, "Cup", 1), LG("2", 2, "League", 2), LG("3", 7, "Cup", 3), LG("4", 99, "Other", 4))
        assertEquals(listOf("League", "Cup", "Other"), SportFilterLogic.competitions(l, { it.comp }, { it.pop }))
    }

    // T-262d: Schedule day chips and order
    @Test fun chipsStartWithYesterdayTodayTomorrow() = assertEquals(listOf(-1, 0, 1, 2, 3, 4, 5), SportFilterLogic.scheduleChips(0))
    @Test fun farChosenDayGetsItsOwnChip() = assertEquals(listOf(-1, 0, 1, 2, 3, 4, 5, 12), SportFilterLogic.scheduleChips(12))
    @Test fun chosenPastDayGetsItsOwnChipFirst() = assertEquals(listOf(-6, -1, 0, 1, 2, 3, 4, 5), SportFilterLogic.scheduleChips(-6))
    @Test fun chosenDayInsideChipsAddsNothing() = assertEquals(7, SportFilterLogic.scheduleChips(3).size)
    @Test fun chosenDayOutsideRangeIsClamped() = assertEquals(14, SportFilterLogic.scheduleChips(40).last())
    @Test fun scheduleRangeIsMinus7To14() = assertEquals(22, SportFilterLogic.SCHEDULE_RANGE.count())
    @Test fun dayChipKinds() {
        assertEquals(-1, SportFilterLogic.dayChipKind(-1)); assertEquals(0, SportFilterLogic.dayChipKind(0))
        assertEquals(1, SportFilterLogic.dayChipKind(1)); assertEquals(2, SportFilterLogic.dayChipKind(4)); assertEquals(2, SportFilterLogic.dayChipKind(-5))
    }
    private data class S(val start: Long, val pop: Int, val name: String)
    @Test fun scheduleOrderByStartThenPopularityThenName() {
        val l = listOf(S(20, 1, "b"), S(10, 5, "z"), S(10, 2, "y"), S(10, 2, "a"))
        assertEquals(listOf(S(10, 2, "a"), S(10, 2, "y"), S(10, 5, "z"), S(20, 1, "b")), SportFilterLogic.scheduleOrder(l, { it.start }, { it.pop }, { it.name }))
    }

    // T-262e: Leagues grid and Teams grid
    private val pop = listOf("Premier League", "Champions League", "Bundesliga")
    @Test fun topLeaguesFollowPopularOrder() {
        val (top, other) = SportFilterLogic.splitLeagues(listOf("Serie A", "Bundesliga", "Premier League", "Ligue 1"), { it }, pop)
        assertEquals(listOf("Premier League", "Bundesliga"), top)
        assertEquals(listOf("Serie A", "Ligue 1"), other)
    }
    @Test fun sportWithoutPopularLeaguesShowsFirstEightAsTop() {
        val l = (1..11).map { "L$it" }
        val (top, other) = SportFilterLogic.splitLeagues(l, { it }, pop)
        assertEquals(l.take(8), top)
        assertEquals(l.drop(8), other)
    }
    @Test fun splitKeepsEveryLeagueExactlyOnce() {
        val l = listOf("a", "Bundesliga", "b", "Premier League")
        val (top, other) = SportFilterLogic.splitLeagues(l, { it }, pop)
        assertEquals(l.sorted(), (top + other).sorted())
    }
    @Test fun splitOfNothingIsEmpty() {
        val (top, other) = SportFilterLogic.splitLeagues(emptyList<String>(), { it }, pop)
        assertTrue(top.isEmpty() && other.isEmpty())
    }
    @Test fun chosenLeagueIsKeptWhileListed() = assertEquals("b", SportFilterLogic.chosenLeague(listOf("a", "b"), "b"))
    @Test fun chosenLeagueFallsBackToFirst() = assertEquals("a", SportFilterLogic.chosenLeague(listOf("a", "b"), "z"))
    @Test fun noChosenLeagueTakesFirst() = assertEquals("a", SportFilterLogic.chosenLeague(listOf("a", "b"), null))
    @Test fun noLeaguesGivesNoChoice() = assertEquals(null, SportFilterLogic.chosenLeague(emptyList(), "a"))
    private data class T(val name: String, val abbr: String, val fav: Boolean = false)
    private val teams = listOf(T("Zulte", "ZUL"), T("Arsenal", "ARS"), T("Milan", "MIL", true), T("Bayern", "FCB", true))
    private fun v(q: String) = SportFilterLogic.teamsView(teams, q, { it.name }, { it.abbr }, { it.fav }).map { it.name }
    @Test fun teamsFavoritesFirstThenByName() = assertEquals(listOf("Bayern", "Milan", "Arsenal", "Zulte"), v(""))
    @Test fun teamSearchMatchesNameIgnoringCase() = assertEquals(listOf("Arsenal"), v("arSEn"))
    @Test fun teamSearchMatchesAbbreviation() = assertEquals(listOf("Bayern"), v("fcb"))
    @Test fun blankSearchShowsAllTeams() = assertEquals(4, v("   ").size)
    @Test fun searchWithoutHitGivesNothing() = assertTrue(v("xyz").isEmpty())
    @Test fun barTabsIncludeLeaguesAndTeams() {
        assertTrue(SportFilterLogic.usesBar(3)); assertTrue(SportFilterLogic.usesBar(4))
    }

    // ───────── T-262f: Favorites and Channels ─────────
    @Test fun barTabsIncludeFavoritesAndChannelsButNotTheReservedArchive() {
        assertTrue(SportFilterLogic.usesBar(5)); assertTrue(SportFilterLogic.usesBar(6)); assertTrue(SportFilterLogic.usesBar(7))
        assertEquals((0..7).toSet(), SportFilterLogic.BAR_TABS)
    }
    @Test fun outcomeOfAScore() {
        assertEquals(1, SportFilterLogic.outcome(2, 1)); assertEquals(-1, SportFilterLogic.outcome(0, 3)); assertEquals(0, SportFilterLogic.outcome(1, 1))
    }
    @Test fun outcomeWithoutScoreIsNull() { assertEquals(null, SportFilterLogic.outcome(null, 1)); assertEquals(null, SportFilterLogic.outcome(1, null)) }
    @Test fun scoreNumberReadsPlainNumbersOnly() {
        assertEquals(3, SportFilterLogic.scoreNumber(" 3 ")); assertEquals(null, SportFilterLogic.scoreNumber("2 (4)")); assertEquals(null, SportFilterLogic.scoreNumber(null)); assertEquals(null, SportFilterLogic.scoreNumber(""))
    }
    private data class R(val start: Long, val out: Int?)
    private fun form(l: List<R>, n: Int = 5) = SportFilterLogic.form(l, { it.start }, { it.out }, n)
    @Test fun formListsTheLatestFiveOldestFirst() {
        val l = (1L..7L).map { R(it, if (it % 2 == 0L) 1 else -1) }   // 1 L, 2 W, 3 L, 4 W, 5 L, 6 W, 7 L
        assertEquals(listOf(-1, 1, -1, 1, -1), form(l))   // games 3..7
    }
    @Test fun formIsIndependentOfTheInputOrder() = assertEquals(form(listOf(R(1, 1), R(2, 0), R(3, -1))), form(listOf(R(3, -1), R(1, 1), R(2, 0))))
    @Test fun formSkipsGamesWithoutOutcome() = assertEquals(listOf(1, 0), form(listOf(R(1, 1), R(2, null), R(3, 0))))
    @Test fun formOfNoGamesIsEmpty() = assertTrue(form(emptyList()).isEmpty())
    @Test fun formRespectsTheCount() = assertEquals(2, form((1L..9L).map { R(it, 1) }, 2).size)
    @Test fun sameTeamByIdWhenBothKnown() {
        assertTrue(SportFilterLogic.sameTeam("12", "A", "12", "B")); assertFalse(SportFilterLogic.sameTeam("12", "A", "13", "A"))
    }
    @Test fun sameTeamByNameWhenAnIdIsMissing() {
        assertTrue(SportFilterLogic.sameTeam("", "Dortmund", "9", "dortmund ")); assertFalse(SportFilterLogic.sameTeam("", "Dortmund", "9", "Bayern"))
    }
    @Test fun blankNamesNeverMatch() = assertFalse(SportFilterLogic.sameTeam("", "", "", ""))
    @Test fun unknownSportStaysVisible() {
        assertTrue(SportFilterLogic.matchesSport("soccer", null)); assertTrue(SportFilterLogic.matchesSport(null, "tennis"))
        assertTrue(SportFilterLogic.matchesSport("soccer", "soccer")); assertFalse(SportFilterLogic.matchesSport("soccer", "tennis"))
    }
    @Test fun guideCategoriesMapToSportKeys() {
        assertEquals("soccer", SportFilterLogic.sportKeyOfCat("Fußball")); assertEquals("nfl", SportFilterLogic.sportKeyOfCat("American Football"))
        assertEquals("f1", SportFilterLogic.sportKeyOfCat("Motorsport")); assertEquals("other", SportFilterLogic.sportKeyOfCat("Radsport"))
        assertEquals("other", SportFilterLogic.sportKeyOfCat("Sonstige"))
    }
    @Test fun everyMappedKeyIsASportOfTheBar() {
        // the keys of the mapping must be the keys the sport bar uses (SportData.SPORTS), or a chip would never show them
        val bar = setOf("soccer", "basketball", "nfl", "nhl", "tennis", "f1", "mlb", "ufc", "cricket", "golf", "tabletennis", "rally")
        listOf("Fußball", "Basketball", "American Football", "Eishockey", "Tennis", "Motorsport", "Kampfsport", "Golf", "Baseball", "Rugby & Cricket")
            .forEach { assertTrue(it, SportFilterLogic.sportKeyOfCat(it) in bar) }
    }
    @Test fun mentionsAnyIgnoresCase() = assertTrue(SportFilterLogic.mentionsAny("Live: BORUSSIA DORTMUND - Bayern", listOf("Dortmund")))
    @Test fun mentionsAnyIgnoresShortNames() = assertFalse(SportFilterLogic.mentionsAny("Live: AC Milan", listOf("AC", " ")))
    @Test fun mentionsAnyWithoutNamesIsFalse() = assertFalse(SportFilterLogic.mentionsAny("Live: Bayern", emptyList()))
    @Test fun progressRunsFromZeroToOne() {
        assertEquals(0f, SportFilterLogic.progress(100, 200, 50), 0f); assertEquals(0.5f, SportFilterLogic.progress(100, 200, 150), 0.0001f); assertEquals(1f, SportFilterLogic.progress(100, 200, 900), 0f)
    }
    @Test fun progressOfAnEmptySpanIsZero() = assertEquals(0f, SportFilterLogic.progress(100, 100, 150), 0f)
    @Test fun hideResultsHidesFinishedGamesOnly() {
        assertTrue(SportFilterLogic.hidesScore(true, 2)); assertFalse(SportFilterLogic.hidesScore(true, 1)); assertFalse(SportFilterLogic.hidesScore(true, 0))
    }
    @Test fun resultsAreShownWhenHidingIsOff() = assertFalse(SportFilterLogic.hidesScore(false, 2))
    @Test fun hiddenScoreHasNoDigits() = assertFalse(SportFilterLogic.HIDDEN_SCORE.any { it.isDigit() })

    // T-321b: the number after the sport name on a chip
    @Test fun chipCountIsPlainDigits() = assertEquals("42", SportFilterLogic.chipCount(42))
    @Test fun chipCountKeepsLargeNumbersUngrouped() = assertEquals("33735", SportFilterLogic.chipCount(33735))
    @Test fun chipCountIsAbsentForZeroOrLess() { assertNull(SportFilterLogic.chipCount(0)); assertNull(SportFilterLogic.chipCount(-1)) }

    // T-321a: Live row
    @Test fun cricketScoreIsLong() = assertTrue(SportFilterLogic.longScore("277/5 (63.4 ov)", null))
    @Test fun longScoreCountsTheLongerSide() { assertTrue(SportFilterLogic.longScore("–", "277/5 (63.4 ov)")); assertTrue(SportFilterLogic.longScore("151", "54/0 (17 ov)")) }
    @Test fun footballAndBasketballScoresAreShort() { assertFalse(SportFilterLogic.longScore("2", "0")); assertFalse(SportFilterLogic.longScore("58", "61")); assertFalse(SportFilterLogic.longScore("112", "108")) }
    @Test fun noScoreIsNotLong() = assertFalse(SportFilterLogic.longScore(null, null))
    @Test fun scoreOfExactlySixCharactersIsShort() { assertFalse(SportFilterLogic.longScore("123/10", null)); assertTrue(SportFilterLogic.longScore("123/10 ", "x")) }
    @Test fun shortStatusFillsTheBadge() { assertEquals("41'", SportFilterLogic.liveBadge("41'")); assertEquals("Q3", SportFilterLogic.liveBadge(" Q3 ")); assertEquals("45'+2'", SportFilterLogic.liveBadge("45'+2'")) }
    @Test fun longStatusBecomesLiveInTheBadge() = assertEquals("LIVE", SportFilterLogic.liveBadge("Stumps - Day 1"))
    @Test fun longStatusIsKeptAsNote() { assertEquals("Stumps - Day 1", SportFilterLogic.liveNote(" Stumps - Day 1 ")); assertNull(SportFilterLogic.liveNote("41'")) }
    @Test fun noStatusGivesNoBadgeTextAndNoNote() { assertEquals("", SportFilterLogic.liveBadge("")); assertNull(SportFilterLogic.liveNote("")) }

    // T-321c: Schedule row, first column and heading
    @Test fun upcomingGameHasNoBadge() = assertNull(SportFilterLogic.scheduleLead(0, "15:30"))
    @Test fun liveGameUsesTheLiveTabBadge() { val l = SportFilterLogic.scheduleLead(1, "41'")!!; assertEquals("41'", l.badge); assertNull(l.note) }
    @Test fun longLiveStatusBecomesLiveWithANote() { val l = SportFilterLogic.scheduleLead(1, "Centr Districts won the toss")!!; assertEquals("LIVE", l.badge); assertEquals("Centr Districts won the toss", l.note) }
    @Test fun shortFinalStatusFillsTheBadge() { val l = SportFilterLogic.scheduleLead(2, "Finished")!!; assertEquals("Finished", l.badge); assertNull(l.note) }
    @Test fun longFinalStatusBecomesFtWithANote() { val l = SportFilterLogic.scheduleLead(2, "Kuwait won by 5 runs")!!; assertEquals("FT", l.badge); assertEquals("Kuwait won by 5 runs", l.note) }
    @Test fun longPostponedAndCancelledGetCodes() { assertEquals("PPD", SportFilterLogic.scheduleLead(3, "Postponed - rain")!!.badge); assertEquals("CANC", SportFilterLogic.scheduleLead(4, "Cancelled - weather")!!.badge) }
    @Test fun statusOfExactlyEightCharactersFitsTheBadge() { assertNull(SportFilterLogic.scheduleLead(2, "Finished")!!.note); assertNotNull(SportFilterLogic.scheduleLead(2, "Finished!")!!.note) }
    @Test fun headingNamesYesterdayTodayAndTomorrow() {
        assertEquals("Today – Saturday, 19 April", SportFilterLogic.dayHeading(0, "Today", "Saturday, 19 April"))
        assertEquals("Yesterday – Friday, 18 April", SportFilterLogic.dayHeading(-1, "Yesterday", "Friday, 18 April"))
        assertEquals("Tomorrow – Sunday, 20 April", SportFilterLogic.dayHeading(1, "Tomorrow", "Sunday, 20 April"))
    }
    @Test fun headingOfAnotherDayIsTheDateOnly() = assertEquals("Monday, 21 April", SportFilterLogic.dayHeading(2, "", "Monday, 21 April"))

    // T-321d: Overview cards and tiles
    @Test fun cricketCardScoreLosesTheOvers() { assertEquals("240/4", SportFilterLogic.cardScore("240/4 (86 ov)")); assertEquals("282/3", SportFilterLogic.cardScore(" 282/3 (90 ov) ")) }
    @Test fun shortCardScoreStaysAsItIs() { assertEquals("2", SportFilterLogic.cardScore("2")); assertEquals("100/9d", SportFilterLogic.cardScore("100/9d")); assertEquals("151", SportFilterLogic.cardScore("151")) }
    @Test fun longScoreWithoutBracketsIsNotCut() = assertEquals("123/4 & 200/5", SportFilterLogic.cardScore("123/4 & 200/5"))
    @Test fun noCardScoreIsEmpty() { assertEquals("", SportFilterLogic.cardScore(null)); assertEquals("", SportFilterLogic.cardScore("  ")) }
    @Test fun scoreStartingWithBracketIsKept() = assertEquals("(86 ov) 240/4", SportFilterLogic.cardScore("(86 ov) 240/4"))
    @Test fun leagueAbbrUsesInitialsOfSeveralWords() { assertEquals("PL", SportFilterLogic.leagueAbbr("Premier League")); assertEquals("CL", SportFilterLogic.leagueAbbr("Champions League")); assertEquals("MLS", SportFilterLogic.leagueAbbr("Major League Soccer")) }
    @Test fun leagueAbbrOfOneWordIsItsFirstLetters() { assertEquals("BUN", SportFilterLogic.leagueAbbr("Bundesliga")); assertEquals("NBA", SportFilterLogic.leagueAbbr("nba")); assertEquals("LA", SportFilterLogic.leagueAbbr("La")) }
    @Test fun leagueAbbrNeverExceedsThreeAndHandlesBlank() { assertEquals(3, SportFilterLogic.leagueAbbr("A B C D E").length); assertEquals("", SportFilterLogic.leagueAbbr("   ")) }
    @Test fun leagueLineSplitsAtTheFirstDot() { assertEquals("2 live" to " · 9 today", SportFilterLogic.splitLeagueLine("2 live · 9 today")); assertEquals("1 live" to " · 6 today · x", SportFilterLogic.splitLeagueLine("1 live · 6 today · x")) }
    @Test fun leagueLineWithoutDotIsAllSecondPart() = assertEquals("" to "2 live", SportFilterLogic.splitLeagueLine("2 live"))

    // T-321e: Archive row
    @Test fun archiveScoreShowsTheResult() = assertEquals("2 – 1", SportFilterLogic.archiveScore(false, 2, "2", "1"))
    @Test fun archiveScoreIsHiddenWithHideResults() = assertEquals(SportFilterLogic.HIDDEN_SCORE, SportFilterLogic.archiveScore(true, 2, "2", "1"))
    @Test fun archiveGameWithoutScoreShowsThePlaceholder() = assertEquals("– : –", SportFilterLogic.archiveScore(false, 2, null, null))
    @Test fun archiveScoreWithOneSideMissingKeepsADash() = assertEquals("3 – –", SportFilterLogic.archiveScore(false, 2, "3", null))
    @Test fun archiveCricketScoreGoesUnderTheNames() = assertTrue(SportFilterLogic.archiveScoreBelow(false, 2, "277/5 (63.4 ov)", "220/9"))
    @Test fun archiveCricketScoreStaysHiddenWithHideResults() = assertFalse(SportFilterLogic.archiveScoreBelow(true, 2, "277/5 (63.4 ov)", "220/9"))
    @Test fun archiveShortScoreStaysInTheMiddle() = assertFalse(SportFilterLogic.archiveScoreBelow(false, 2, "2", "1"))
    @Test fun archiveBadgeIsInCapitals() { assertEquals("ARCHIVE", SportFilterLogic.archiveBadge("Archive")); assertEquals("ARCHIV", SportFilterLogic.archiveBadge(" Archiv ")) }

    // T-321f: Leagues table
    @Test fun standingsColumnsAreWiderWithFourOrFewer() { assertEquals(39, SportFilterLogic.standingsColDp(3)); assertEquals(39, SportFilterLogic.standingsColDp(4)) }
    @Test fun standingsColumnsGetNarrowerWithFiveOrMore() { assertEquals(34, SportFilterLogic.standingsColDp(5)); assertEquals(34, SportFilterLogic.standingsColDp(6)) }
    @Test fun standingsFontShrinksWithFiveOrMoreColumns() { assertEquals(15f, SportFilterLogic.standingsFontSp(4)); assertEquals(14f, SportFilterLogic.standingsFontSp(6)) }
    @Test fun singleGroupShowsNoGroupName() = assertFalse(SportFilterLogic.showGroupName(1, "2026-27 English Premier"))
    @Test fun severalGroupsShowTheGroupName() = assertTrue(SportFilterLogic.showGroupName(2, "Eastern Conference"))
    @Test fun blankGroupNameIsNeverShown() = assertFalse(SportFilterLogic.showGroupName(3, "  "))

    // T-321g: Favorites and Channels
    @Test fun favBadgeShowsTheMinuteAfterLive() = assertEquals("LIVE 34'", SportFilterLogic.favLiveBadge("34'"))
    @Test fun favBadgeOfALongStatusIsJustLive() = assertEquals("LIVE", SportFilterLogic.favLiveBadge("Second half extra time"))
    @Test fun favWhenTodayUsesTheWord() = assertEquals("Today 21:00", SportFilterLogic.favWhen(true, "Today", "Tue 22", "21:00", true))
    @Test fun favWhenOtherDayInAListHasADot() = assertEquals("Tue 22 · 21:00", SportFilterLogic.favWhen(false, "Today", "Tue 22", "21:00", true))
    @Test fun favWhenOtherDayOnACardHasNoDot() = assertEquals("Tue 21:00", SportFilterLogic.favWhen(false, "Today", "Tue", "21:00", false))
    @Test fun favSubIsHiddenWhenEveryTeamFits() { assertNull(SportFilterLogic.favSub(3, 3, "{0} of {1}", "Right: more")); assertNull(SportFilterLogic.favSub(3, 0, "{0} of {1}", "Right: more")) }
    @Test fun favSubNamesTheShownAndTheTotal() = assertEquals("3 of 5 · Right: more", SportFilterLogic.favSub(3, 5, "{0} of {1}", "Right: more"))
    @Test fun favCardWidthSharesTheRowBetweenThreeCards() = assertEquals(229f, SportFilterLogic.favCardWidth(804f, 90f, 9f), 0.01f)
    @Test fun favCardWidthHasAFloor() = assertEquals(120f, SportFilterLogic.favCardWidth(200f, 90f, 9f), 0.01f)

    // T-321i: Team Center
    @Test fun teamResultWinAsHomeTeam() = assertEquals('W', SportFilterLogic.teamResult("9", "9", "7", "2", "1"))
    @Test fun teamResultWinAsAwayTeam() = assertEquals('W', SportFilterLogic.teamResult("9", "7", "9", "0", "3"))
    @Test fun teamResultLoss() = assertEquals('L', SportFilterLogic.teamResult("9", "9", "7", "0", "1"))
    @Test fun teamResultDraw() = assertEquals('D', SportFilterLogic.teamResult("9", "7", "9", "2", "2"))
    @Test fun teamResultUnknownForCricketScoreOrMissingScore() {
        assertNull(SportFilterLogic.teamResult("9", "9", "7", "180/5", "170"))
        assertNull(SportFilterLogic.teamResult("9", "9", "7", null, "1"))
    }
    @Test fun teamResultUnknownWhenTheTeamIsNotInTheGame() = assertNull(SportFilterLogic.teamResult("5", "9", "7", "1", "0"))
    @Test fun formStripPutsTheNewestOnTheRight() = assertEquals(listOf('D', 'L', 'W'), SportFilterLogic.formStrip(listOf('W', 'L', 'D')))
    @Test fun formStripKeepsTheNewestFiveAndDropsUnknown() =
        assertEquals(listOf('W', 'D', 'L', 'W', 'W'), SportFilterLogic.formStrip(listOf('W', null, 'W', 'L', 'D', 'W', 'L', 'L')))
    @Test fun formStripOfNothingIsEmpty() = assertEquals(emptyList<Char>(), SportFilterLogic.formStrip(emptyList()))
    @Test fun recordNumbersOfThreeParts() = assertEquals(listOf(15, 6, 9), SportFilterLogic.recordNumbers("15 W · 6 D · 9 L"))
    @Test fun recordNumbersOfTwoParts() = assertEquals(listOf(41, 41), SportFilterLogic.recordNumbers("41 W · 41 L"))
    @Test fun recordNumbersOfNothingIsEmpty() = assertEquals(emptyList<Int>(), SportFilterLogic.recordNumbers(""))
    @Test fun headerPartsCutTheLeagueOffTheRank() =
        assertEquals(listOf("Bundesliga", "4th", "Signal Iduna Park"), SportFilterLogic.teamHeaderParts("Bundesliga", "4th in Bundesliga", "Signal Iduna Park"))
    @Test fun headerPartsDropBlanks() = assertEquals(listOf("NBA"), SportFilterLogic.teamHeaderParts("NBA", "", " "))
    @Test fun headerPartsKeepARankWithoutLeague() = assertEquals(listOf("NBA", "1st"), SportFilterLogic.teamHeaderParts("NBA", "1st", ""))
    @Test fun recordLabelFollowsTheNumberOfParts() {
        assertEquals("Record W · D · L", SportFilterLogic.recordLabel("Record", listOf("W", "D", "L"), 3))
        assertEquals("Record W · L", SportFilterLogic.recordLabel("Record", listOf("W", "L"), 2))
        assertEquals("Record", SportFilterLogic.recordLabel("Record", listOf("W", "D", "L"), 0))
    }
}
