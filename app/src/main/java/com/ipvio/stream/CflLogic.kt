package com.ipvio.stream

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * The public feeds of the CFL scoreboard and stats pages (T-647). Ported from VesperTV `lib/services/cfl_source.dart`
 * (https://github.com/NoXqc/VesperTV, GPL-3.0-only). Pure Kotlin. The team id is the abbreviation: it is the same in both feeds.
 */
object CflLogic {
    const val ROUNDS_URL = "https://cflscoreboard.cfl.ca/json/scoreboard/rounds.json"
    const val TEAMS_URL = "https://api.stats.cfl.ca/teams"
    fun standingsUrl(year: Int) = "https://api.stats.cfl.ca/standings/$year"

    class Season(val year: Int, val games: List<SportExtraLogic.Game>, val teams: Map<String, SportExtraLogic.Team>)

    private fun JSONArray?.objs(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }
    private fun JSONObject.text(k: String): String = if (isNull(k)) "" else optString(k).trim()

    private val LIVE = mapOf(
        "first_quarter" to "1st", "second_quarter" to "2nd", "third_quarter" to "3rd", "fourth_quarter" to "4th",
        "half_time" to "Halftime", "overtime" to "OT", "playing" to "Live"
    )

    /** The season of the two feeds, or null when they hold no usable game. */
    fun season(roundsBody: String, teamsBody: String): Season? {
        val rounds: List<JSONObject>
        val info: Map<String, JSONObject>
        try {
            rounds = JSONArray(roundsBody).objs()
            info = JSONArray(teamsBody).objs().filter { it.text("abbreviation").isNotEmpty() }
                .associateBy { it.text("abbreviation").uppercase(Locale.ROOT) }
        } catch (_: Exception) {
            return null
        }
        val matches = LinkedHashMap<String, Pair<JSONObject, String>>()
        for (round in rounds) for (g in round.optJSONArray("tournaments").objs()) {
            val home = g.optJSONObject("homeSquad") ?: continue
            val away = g.optJSONObject("awaySquad") ?: continue
            // Playoff placeholders are not games yet
            if (g.text("id").isEmpty() || SportExtraLogic.epoch(g.text("date")) == null) continue
            if (home.optInt("id") == 0 || away.optInt("id") == 0) continue
            if (home.text("shortName").uppercase(Locale.ROOT) !in info || away.text("shortName").uppercase(Locale.ROOT) !in info) continue
            matches[g.text("id")] = g to round.text("type")
        }
        if (matches.isEmpty()) return null

        // Win-loss records from the finished regular-season games
        val records = HashMap<String, IntArray>()
        for ((g, type) in matches.values) {
            if (type != "REG" || g.text("status") != "complete") continue
            val home = g.getJSONObject("homeSquad")
            val away = g.getJSONObject("awaySquad")
            val h = home.text("score").toDoubleOrNull() ?: continue
            val a = away.text("score").toDoubleOrNull() ?: continue
            records.getOrPut(home.text("shortName").uppercase(Locale.ROOT)) { IntArray(3) }[if (h > a) 0 else if (h < a) 1 else 2]++
            records.getOrPut(away.text("shortName").uppercase(Locale.ROOT)) { IntArray(3) }[if (a > h) 0 else if (a < h) 1 else 2]++
        }

        val teams = LinkedHashMap<String, SportExtraLogic.Team>()
        fun team(side: JSONObject, score: String?): SportExtraLogic.Team {
            val id = side.text("shortName").uppercase(Locale.ROOT)
            val meta = info.getValue(id)
            val r = records[id] ?: IntArray(3)
            val record = "${r[0]}-${r[1]}" + if (r[2] > 0) "-${r[2]}" else ""
            val name = side.text("name")
            fun build(s: String?) = SportExtraLogic.Team(
                id, name, meta.text("name").ifEmpty { name }, id, "https://cflscoreboard.cfl.ca/media/squads/${side.optInt("id")}.png",
                s, record = record, color = meta.text("primary_color").removePrefix("#").ifEmpty { null }
            )
            teams[id] = build(null)
            return build(score)
        }

        val games = matches.values.map { (g, _) ->
            val status = g.text("status")
            val canceled = status == "canceled" || status == "cancelled"
            val state = if (status == "complete" || canceled) 2 else if (status in LIVE) 1 else 0
            val hidden = g.optBoolean("isHidden")
            val scored = !hidden && state != 0 && !canceled
            val home = g.getJSONObject("homeSquad")
            val away = g.getJSONObject("awaySquad")
            val period = LIVE[status] ?: when { status == "complete" -> "Final"; canceled -> "Canceled"; else -> "" }
            val clock = g.text("clock")
            SportExtraLogic.Game(
                g.text("id"), SportExtraLogic.epoch(g.text("date"))!!, state,
                if (state == 1 && clock.isNotEmpty() && status != "half_time") "$clock - $period" else period,
                team(home, if (scored) home.text("score").ifEmpty { null } else null),
                team(away, if (scored) away.text("score").ifEmpty { null } else null),
                status = if (canceled) "STATUS_CANCELED" else ""
            )
        }.sortedBy { it.start }
        return Season(SportExtraLogic.utcDate(games.last().start).take(4).toInt(), games, teams)
    }

    /** The division tables of the stats feed; the all-league table is left out when divisions exist. */
    fun standings(body: String, season: Season): List<SportExtraLogic.Group> {
        val divisions = try { JSONObject(body).optJSONObject("data")?.optJSONObject("divisions") } catch (_: Exception) { null }
            ?: return emptyList()
        val keys = divisions.keys().asSequence().toList()
        return keys.mapNotNull { key ->
            if (key == "unified" && ("east" in keys || "west" in keys)) return@mapNotNull null
            val division = divisions.optJSONObject(key) ?: return@mapNotNull null
            val rows = ArrayList<SportExtraLogic.Row>()
            for (r in division.optJSONArray("standings").objs()) {
                val team = season.teams[r.text("abbreviation").uppercase(Locale.ROOT)] ?: continue
                val diff = r.optDouble("points_for", 0.0).toInt() - r.optDouble("points_against", 0.0).toInt()
                val rank = r.text("place_override").toIntOrNull() ?: r.text("place").toIntOrNull() ?: (rows.size + 1)
                rows.add(
                    SportExtraLogic.Row(
                        team, rank, mapOf(
                            "gamesPlayed" to r.text("games_played"), "wins" to r.text("wins"), "losses" to r.text("losses"),
                            "ties" to r.text("ties"), "points" to r.text("points"),
                            "winPercent" to String.format(Locale.US, "%.3f", r.optDouble("winning_percentage", 0.0)),
                            "pointDifferential" to if (diff > 0) "+$diff" else "$diff"
                        )
                    )
                )
            }
            val name = when (key) {
                "east" -> "East Division"
                "west" -> "West Division"
                "unified" -> "CFL"
                else -> division.text("division_name").ifEmpty { key }
            }
            if (rows.isEmpty()) null else SportExtraLogic.Group(name, rows.sortedBy { it.rank })
        }
    }
}
