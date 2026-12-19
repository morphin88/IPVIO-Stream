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

    /**
     * T-336: the same channels as `items.filter { live && (re(group) || re(title)) }`, but the group test runs once per
     * distinct group (a playlist has tens of thousands of channels and only a few hundred or thousand groups).
     */
    fun <T> filterByGroup(items: List<T>, live: (T) -> Boolean, group: (T) -> String, title: (T) -> String, test: (String) -> Boolean): List<T> {
        val byGroup = HashMap<String, Boolean>()
        return items.filter { i -> live(i) && (byGroup.getOrPut(group(i)) { test(group(i)) } || test(title(i))) }
    }
}
