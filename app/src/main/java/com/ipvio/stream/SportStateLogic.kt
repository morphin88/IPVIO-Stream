package com.ipvio.stream

/** T-390: which state an area or a game of the Sports Hub shows (pure logic, no Android imports, covered by JVM tests). */
object SportStateLogic {
    /** Last answer and last failure of one league in milliseconds; 0 = never. */
    class LeagueState(val okAt: Long, val failedAt: Long) {
        val failing: Boolean get() = failedAt > okAt
    }

    /** OK = the data is current, STALE = games are shown but the service does not answer, FAILED = nothing to show. */
    enum class Feed { OK, STALE, FAILED }

    /**
     * State of the results service for the asked leagues. One league alone never counts as a broken service (some addresses are not verified):
     * it needs at least half of them. [games] = number of games there are to show.
     */
    fun feed(leagues: List<LeagueState>, games: Int): Feed {
        val failing = leagues.count { it.failing }
        return if (failing == 0 || failing * 2 < leagues.size) Feed.OK else if (games > 0) Feed.STALE else Feed.FAILED
    }

    /** Time of the oldest data on screen: the earliest last answer of a failing league (0 = none of them ever answered). */
    fun staleSince(leagues: List<LeagueState>): Long = leagues.filter { it.failing && it.okAt > 0 }.minOfOrNull { it.okAt } ?: 0L

    enum class Today { RESULTS_OFF, NO_LEAGUES, LOADING, FAILED, EMPTY, GAMES }

    /** What the area Today shows. Games that are there always win over a failure (the notice above them tells about it). */
    fun today(resultsOn: Boolean, leagues: Int, loading: Boolean, feed: Feed, games: Int): Today = when {
        !resultsOn -> Today.RESULTS_OFF
        leagues == 0 -> Today.NO_LEAGUES
        games > 0 -> Today.GAMES
        loading -> Today.LOADING
        feed == Feed.FAILED -> Today.FAILED
        else -> Today.EMPTY
    }

    enum class Channel { FOUND, SEARCHING, NONE }

    /** Channel line of a game: [hits] null = still being computed. */
    fun channel(hits: Int?, pending: Boolean): Channel = when {
        hits != null && hits > 0 -> Channel.FOUND
        hits == null || pending -> Channel.SEARCHING
        else -> Channel.NONE
    }

    /** Main button of the game page; NONE = the page has no main action (a finished game without an archive show). */
    enum class Main { WATCH, TUNE, ARCHIVE, SEARCHING, ASSIGN, NONE }

    /** [state] 0 upcoming, 1 running, 2 finished; [archive] = a channel has the show of the finished game in its archive. */
    fun main(state: Int, channel: Channel, archive: Boolean): Main = when {
        state == 2 -> if (archive) Main.ARCHIVE else Main.NONE
        channel == Channel.SEARCHING -> Main.SEARCHING
        channel == Channel.NONE -> Main.ASSIGN
        state == 1 -> Main.WATCH
        else -> Main.TUNE
    }

    /** Can the hub say which channel shows a game? Not for a finished one, and not beyond the 48 hours of the TV guide it reads. */
    fun knowsChannel(state: Int, start: Long, now: Long): Boolean = state != 2 && start - now < 48 * 3600L

    /** Should the games of day [day] be loaded again while they run? Today is refreshed by the feed of the hub. */
    fun reloads(day: Int, running: Int): Boolean = day != 0 && running > 0

    /** Are the archives of the channels searched? Always for past days, today only when the user asks for archived games (it reads many guides). */
    fun searchesArchive(day: Int, onlyArchive: Boolean): Boolean = day < 0 || (day == 0 && onlyArchive)
}
