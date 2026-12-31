package com.ipvio.stream

/**
 * T-664: the ESPN addresses of the Sports Hub in one place (public but unofficial). Pure logic, no Android, covered by EspnLogicTest.
 * `site.api.espn.com` answers "403 Access Denied" on some networks since December 2026; this host has the same paths and answers.
 */
object EspnLogic {
    private const val BASE = "https://site.web.api.espn.com/apis"

    const val CRICKET = "$BASE/v2/scoreboard/header?sport=cricket"

    /** [rest] of the league [path], for example "news" or "teams/6/roster". */
    fun site(path: String, rest: String): String = "$BASE/site/v2/sports/$path/$rest"

    /** [ymd] null = the current events. */
    fun scoreboard(path: String, ymd: String? = null): String = site(path, "scoreboard" + if (ymd != null) "?dates=$ymd" else "")

    fun standings(path: String): String = "$BASE/v2/sports/$path/standings"

    fun athlete(path: String, id: String): String = "$BASE/common/v3/sports/$path/athletes/$id"

    /**
     * Does "statistics" have the lists of leaders the league page reads? Only for soccer: for the NFL, the NHL and college football
     * the answer is 12 to 28 MB in another form, too much for the memory of a TV and of no use here.
     */
    fun hasLeaders(path: String): Boolean = path.startsWith("soccer/")
}
