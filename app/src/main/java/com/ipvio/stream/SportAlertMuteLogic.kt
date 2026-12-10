package com.ipvio.stream

/**
 * Mute rules for score alerts (T-151, issue #130). Pure Kotlin, no Android imports, so JVM tests can cover it.
 *
 * A game is muted when its own key is in the muted games, or when the key of its home or away team is in the
 * muted teams. Keys are the same keys the app already uses: a game key is "league|id", a team key is the
 * normalised team name (see SportFavs.key).
 */
object SportAlertMuteLogic {

    /** True when alerts for this game must not be shown. */
    fun isMuted(
        gameKey: String,
        homeKey: String?,
        awayKey: String?,
        mutedGames: Set<String>,
        mutedTeams: Set<String>,
    ): Boolean =
        gameKey in mutedGames ||
            (homeKey != null && homeKey in mutedTeams) ||
            (awayKey != null && awayKey in mutedTeams)

    /** Stores a key -> label map as lines "key<TAB>label". Labels must not contain tabs or line breaks. */
    fun encode(map: Map<String, String>): String =
        map.entries.joinToString("\n") { it.key + "\t" + it.value }

    /** Reads what [encode] wrote. Lines without a tab, or with an empty key, are skipped. */
    fun decode(raw: String): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        raw.split("\n").forEach { line ->
            val i = line.indexOf('\t')
            if (i > 0) out[line.substring(0, i)] = line.substring(i + 1)
        }
        return out
    }
}
