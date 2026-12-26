package com.ipvio.stream

/**
 * T-618: whether the sports notifications ask for scores at all, and which leagues. Pure logic, no Android imports, covered by JVM tests.
 * It only reads the choices; nothing stored is changed.
 */
object SportAlertLeagueLogic {
    /** [resultsOn] = "Live results", [wanted] = team notifications or score window, then something has to be watched. */
    fun asks(resultsOn: Boolean, wanted: Boolean, hasFavs: Boolean, hasPicked: Boolean): Boolean =
        resultsOn && wanted && (hasFavs || hasPicked)

    /**
     * With favorite teams: every switched-on league of [all] and the own league of a favorite team ([isHome]); always the leagues
     * of the games picked by hand.
     */
    fun <L> leagues(all: List<L>, favOn: Boolean, isOn: (L) -> Boolean, isHome: (L) -> Boolean, picked: List<L>): List<L> =
        ((if (favOn) all.filter { isOn(it) || isHome(it) } else emptyList()) + picked).distinct()

    /**
     * Does a game of a favorite team count? In a switched-off league (asked for a picked game or another team) only when it is
     * the own league of one of the two teams. [homePath] / [awayPath] = own league of the team, null when it is no favorite.
     */
    fun favCounts(leagueOn: Boolean, leaguePath: String, homePath: String?, awayPath: String?): Boolean =
        leagueOn || homePath == leaguePath || awayPath == leaguePath
}
