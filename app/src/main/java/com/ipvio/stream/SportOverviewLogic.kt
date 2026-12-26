package com.ipvio.stream

/**
 * T-336: rules of the Sports Hub Overview that need no Android (`SportOverviewLogicTest`).
 */
object SportOverviewLogic {
    /**
     * The model on screen was built from no games, but the feed has games now: the new build is still running. The Overview
     * shows "Loading games" then, not "No games found today" (that message stood there for about 15 s after a cold start).
     */
    fun waitingForBuild(modelSourceGames: Int, feedGames: Int): Boolean = modelSourceGames == 0 && feedGames > 0

    /**
     * T-336 (variant 1b): the featured game shown by a quick build (before channel matching was ready) stays when the full
     * build arrives, as long as it is still among [games] and has not ended. Null: no kept game, the normal choice applies.
     */
    fun <G> keptTop(pinKey: String?, games: List<G>, key: (G) -> String, ended: (G) -> Boolean): G? =
        if (pinKey == null) null else games.firstOrNull { key(it) == pinKey && !ended(it) }

    /** A game as the choice of the featured game sees it. [popularity]: lower is more popular. [solo] = no two teams (race, golf). */
    class Candidate<G>(val game: G, val state: Int, val scheduled: Boolean, val solo: Boolean, val fav: Boolean, val popularity: Int, val start: Long)

    /**
     * The featured game: one the user can watch comes first ([hasChannel]), in the order running favourite, running top competition, next
     * favourite, next top competition. Without any channel the same order over all games, then any running event, at last the latest result.
     */
    fun <G> featured(games: List<Candidate<G>>, hasChannel: (G) -> Boolean): G? {
        fun pick(live: List<Candidate<G>>, up: List<Candidate<G>>): Candidate<G>? =
            live.firstOrNull { it.fav } ?: live.minByOrNull { it.popularity }
                ?: up.firstOrNull { it.fav } ?: up.minWithOrNull(compareBy({ it.popularity }, { it.start }))
        val live = games.filter { it.state == 1 && !it.solo }
        val up = games.filter { it.state == 0 && it.scheduled && !it.solo }.sortedBy { it.start }
        return (pick(live.filter { hasChannel(it.game) }, up.filter { hasChannel(it.game) })
            ?: pick(live, up)
            ?: games.firstOrNull { it.state == 1 }
            ?: games.filter { it.state == 2 && !it.solo }.maxByOrNull { it.start })?.game
    }

    /** "Live now": the games on the user's channels first, then the others; the order inside both parts is kept. */
    fun <G> watchableFirst(live: List<G>, hasChannel: (G) -> Boolean): List<G> = live.partition(hasChannel).let { it.first + it.second }

    /**
     * T-336: the same channels as `items.filter { live && (re(group) || re(title)) }`, but the group test runs once per
     * distinct group (a playlist has tens of thousands of channels and only a few hundred or thousand groups).
     */
    fun <T> filterByGroup(items: List<T>, live: (T) -> Boolean, group: (T) -> String, title: (T) -> String, test: (String) -> Boolean): List<T> {
        val byGroup = HashMap<String, Boolean>()
        return items.filter { i -> live(i) && (byGroup.getOrPut(group(i)) { test(group(i)) } || test(title(i))) }
    }
}
