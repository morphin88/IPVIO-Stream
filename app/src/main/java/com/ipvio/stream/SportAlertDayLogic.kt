package com.ipvio.stream

/**
 * T-593: a game stays on the score list of the day it started. The sports notifications asked for today only, so after midnight a running
 * game was lost. This is the memory of which leagues are asked for yesterday as well. Pure logic, no Android imports, covered by JVM tests.
 */
object SportAlertDayLogic {
    /** One game of your teams or one picked game on a score list; [state] and [start] as in [SportAlertPlanLogic.Watched]. */
    class Seen(val key: String, val state: Int, val start: Long)

    class Memory<L> {
        /** League to the days whose list holds a game that is not over. Only today and yesterday are kept. */
        private val open = HashMap<L, MutableSet<String>>()
        /** Picked games that were looked for on yesterday's list, with the day of the search. */
        private val looked = HashSet<String>()

        /**
         * Ask [league] for [yesterday] too? Yes while a game of that day runs, and once a day for each game of [picked] (the picked games of
         * this league) that is not in [today]'s list ([onToday]): it may have ended after midnight or while the app was closed. The second
         * reason only when the league has answered for today ([todayOk]).
         */
        fun asksYesterday(league: L, today: String, yesterday: String, picked: Collection<String>, onToday: Collection<String>, todayOk: Boolean): Boolean =
            open[league]?.contains(yesterday) == true || todayOk && picked.any { it !in onToday && "$it|$today" !in looked }

        /** The answer of [league] for [day]; [ok] = false (no answer) changes nothing. */
        fun note(league: L, day: String, today: String, yesterday: String, games: List<Seen>, picked: Collection<String>, ok: Boolean, nowSec: Long) {
            if (!ok) return
            val days = open.getOrPut(league) { HashSet() }
            days.retainAll(setOf(today, yesterday))
            if (games.any { (it.key in picked && it.state != 2) || SportAlertPlanLogic.isDue(SportAlertPlanLogic.Watched(it.state, it.start), nowSec) }) days.add(day)
            else days.remove(day)
            if (day == yesterday) {
                looked.removeAll { !it.endsWith("|$today") }
                picked.forEach { looked.add("$it|$today") }
            }
        }

        fun reset() { open.clear(); looked.clear() }
    }
}
