package com.ipvio.stream

/** T-711 (#624): where the ball is on an American football field. Pure logic; 0 = the home team's goal line, 100 = the away team's. */
object PlayingFieldLogic {
    /** The state of play as ESPN's scoreboard names it. */
    data class Situation(
        val spot: String, val distance: Int, val possession: String, val downText: String, val lastPlay: String
    )

    /**
     * The yard line [spot] ("KC 35", "50") as a position, or null when it names neither team. A team's own yard line counts
     * from its own goal.
     */
    fun position(spot: String, homeAbbr: String, awayAbbr: String): Int? {
        val parts = spot.trim().split(' ').filter { it.isNotEmpty() }
        val yard = parts.lastOrNull()?.toIntOrNull()?.takeIf { it in 0..50 } ?: return null
        if (parts.size == 1) return yard.takeIf { it == 50 }
        return when {
            parts[0].equals(homeAbbr, true) -> yard
            parts[0].equals(awayAbbr, true) -> 100 - yard
            else -> null
        }
    }

    /** The line to gain: the home team goes towards 100, the away team towards 0; null without a distance. */
    fun toGain(position: Int, distance: Int, homeHasBall: Boolean): Int? =
        if (distance <= 0) null else (position + if (homeHasBall) distance else -distance).coerceIn(0, 100)

    /**
     * What may be shown [delayMs] behind: the newest of [history] (time seen, value; oldest first) that is old enough,
     * null while nothing is.
     */
    fun <T> delayed(history: List<Pair<Long, T>>, nowMs: Long, delayMs: Long): T? =
        history.lastOrNull { nowMs - it.first >= delayMs }?.second

    /** [history] with [value] added when it differs from the last one, short enough for the longest delay. */
    fun <T> seen(history: List<Pair<Long, T>>, value: T, nowMs: Long): List<Pair<Long, T>> =
        if (history.lastOrNull()?.second == value) history else (history + (nowMs to value)).takeLast(20)
}
