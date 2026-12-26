package com.ipvio.stream

import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * TheSportsDB (thesportsdb.com): addresses, parsing and the request limit (T-647). Ported from VesperTV
 * `lib/services/sports_db_source.dart` (https://github.com/NoXqc/VesperTV, GPL-3.0-only). Pure Kotlin.
 *
 * Free public key "123": no live minute, the top 5 of a table, at most [DAY_CAP] games per league and day (more come from
 * the round), and HTTP 429 after about ten quick requests (figures from VesperTV, not measured here).
 */
object SportsDbLogic {
    private const val BASE = "https://www.thesportsdb.com/api/v1/json/123"
    const val DAY_CAP = 3

    fun dayUrl(id: String, date: String) = "$BASE/eventsday.php?d=$date&l=$id"
    fun nextUrl(id: String) = "$BASE/eventsnextleague.php?id=$id"
    fun pastUrl(id: String) = "$BASE/eventspastleague.php?id=$id"
    fun tableUrl(id: String) = "$BASE/lookuptable.php?l=$id"
    fun teamUrls(teamId: String): List<String> =
        URLEncoder.encode(teamId, "UTF-8").let { listOf("$BASE/eventslast.php?id=$it", "$BASE/eventsnext.php?id=$it") }

    /** A token bucket: [BURST] requests at once, then one per [REFILL_MS]; a 429 blocks for the time the server names. */
    class Bucket(private var tokens: Double = BURST.toDouble()) {
        private var at = 0L
        private var blockedUntil = 0L

        /** 0 = go now (a token is taken), -1 = blocked by the server, else the milliseconds until the next token. */
        @Synchronized fun take(nowMs: Long): Long {
            if (nowMs < blockedUntil) return -1L
            if (at != 0L) tokens = minOf(BURST.toDouble(), tokens + (nowMs - at).coerceAtLeast(0) / REFILL_MS.toDouble())
            at = nowMs
            if (tokens >= 1) { tokens -= 1; return 0L }
            return Math.ceil((1 - tokens) * REFILL_MS).toLong().coerceAtLeast(1)
        }

        @Synchronized fun block(nowMs: Long, retryAfterSec: Long?) {
            blockedUntil = nowMs + (retryAfterSec?.coerceIn(1, 900) ?: 60) * 1000
            tokens = 0.0
        }

        companion object {
            const val BURST = 6
            const val REFILL_MS = 4000L
        }
    }

    private fun JSONObject.text(k: String): String = if (isNull(k)) "" else optString(k).trim()

    private fun list(body: String, vararg keys: String): List<JSONObject> {
        val o = try { JSONObject(body) } catch (_: Exception) { return emptyList() }
        val a: JSONArray = keys.firstNotNullOfOrNull { o.optJSONArray(it) } ?: return emptyList()
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }
    }

    /**
     * The addresses of the rounds the games of a `events` answer belong to (a whole round is not capped). For a day answer
     * only at [DAY_CAP] games; the league page asks from one game on, because last and next give one game each.
     */
    fun roundUrls(id: String, body: String, min: Int = DAY_CAP): List<String> {
        val events = list(body, "events")
        if (events.size < min) return emptyList()
        return events.mapNotNull { e ->
            val round = e.text("intRound")
            val season = e.text("strSeason")
            if (round.isEmpty() || round == "0" || season.isEmpty()) null
            else "$BASE/eventsround.php?id=$id&r=${URLEncoder.encode(round, "UTF-8")}&s=${URLEncoder.encode(season, "UTF-8")}"
        }.distinct()
    }

    /** Games of a `events` (day, round, next, past) or `results` (team's last) answer. Unusable entries are skipped. */
    fun parse(body: String, sport: String, kind: Int, nowSec: Long): List<SportExtraLogic.Game> =
        list(body, "events", "results").mapNotNull { e -> event(e, sport, kind, nowSec) }

    private fun status(s: String, postponed: Boolean, sport: String, kind: Int): Triple<Int, String, String> {
        if (postponed) return Triple(2, "Postponed", "STATUS_POSTPONED")
        val hockey = sport == "nhl"
        if (s == "FT" && (hockey || kind == SportSourceLogic.RACE)) return Triple(2, "Final", "")
        if (s == "AP" && hockey) return Triple(2, "Final/SO", "")
        return when (s) {
            "P1" -> Triple(1, "1st Period", "")
            "P2" -> Triple(1, "2nd Period", "")
            "P3" -> Triple(1, "3rd Period", "")
            "PT" -> Triple(1, "Shootout", "")
            "FT", "AET", "PEN", "AP", "AWD", "WO" -> Triple(2, s, "")
            "MATCH FINISHED" -> Triple(2, "FT", "")
            "PST", "POSTPONED" -> Triple(2, "Postponed", "STATUS_POSTPONED")
            "CANC", "ABD" -> Triple(2, "Canceled", "STATUS_CANCELED")
            "AOT" -> Triple(2, "Final/OT", "")
            "Q1" -> Triple(1, "1st Quarter", "")
            "Q2" -> Triple(1, "2nd Quarter", "")
            "Q3" -> Triple(1, "3rd Quarter", "")
            "Q4" -> Triple(1, "4th Quarter", "")
            "OT" -> Triple(1, "OT", "")
            "1H" -> Triple(1, "1st Half", "")
            "2H" -> Triple(1, "2nd Half", "")
            "HT" -> Triple(1, "HT", "")
            "ET", "BT" -> Triple(1, "Extra Time", "")
            "P" -> Triple(1, "Penalties", "")
            "LIVE", "INT" -> Triple(1, "", "")
            else -> Triple(0, "", "")
        }
    }

    private fun start(e: JSONObject): Long? {
        var raw = e.text("strTimestamp")
        if (raw.isEmpty()) {
            val date = e.text("dateEvent")
            if (date.isEmpty()) return null
            raw = date + "T" + e.text("strTime").ifEmpty { "00:00:00" }
        }
        return SportExtraLogic.epoch(raw)
    }

    private val CLUB_WORDS = setOf(
        "ac", "as", "bc", "bk", "cf", "fc", "kb", "kk", "sc", "sk", "rlfc", "arlfc",
        "basket", "basketball", "basketbol", "baloncesto", "pallacanestro"
    )

    /** The name without club-type words ("Hapoel Tel Aviv BC" -> "Hapoel Tel Aviv"), as TV guides write it. */
    fun shortName(name: String): String {
        val short = name.split(" ").filter { it.isNotEmpty() && it.lowercase(java.util.Locale.ROOT) !in CLUB_WORDS }.joinToString(" ")
        return if (short.length >= 4) short else name
    }

    /** Placeholder for the crest: the initials of up to three words, else the first three letters. */
    fun abbr(name: String): String {
        val words = name.split(" ").filter { w -> w.firstOrNull()?.isLetterOrDigit() == true }
        val a = if (words.size >= 2) words.take(3).joinToString("") { it.take(1) } else words.firstOrNull().orEmpty().take(3)
        return a.uppercase(java.util.Locale.ROOT)
    }

    private val VERSUS = Regex("""\s+(?:vs\.?|v\.)\s+""", RegexOption.IGNORE_CASE)
    private val BKFC_HEADLINE = Regex("""(\p{L}[\p{L}'.-]*)\s+vs\.?\s+(\p{L}[\p{L}'.-]*)\s*$""", RegexOption.IGNORE_CASE)

    private fun event(e: JSONObject, sport: String, kind: Int, nowSec: Long): SportExtraLogic.Game? {
        val id = e.text("idEvent")
        if (id.isEmpty()) return null
        var start = start(e) ?: return null
        val raw = e.text("strStatus").uppercase(java.util.Locale.ROOT)
        var (state, detail, statusName) = status(raw, e.text("strPostponed") == "yes", sport, kind)
        val venue = listOf(e.text("strVenue"), e.text("strCity"), e.text("strCountry")).filter { it.isNotEmpty() }.distinct().joinToString(", ")
        // MotoGP and darts come at 00:00 UTC when no session time is known: a date-only card (US-Eastern midnight)
        var end = 0L
        if ((sport == "motogp" || sport == "darts") && start % 86_400 == 0L) { start += 4 * 3600; end = start }
        return when (kind) {
            SportSourceLogic.FIGHT -> fight(e, sport, id, start, end, state, detail, statusName, venue)
            SportSourceLogic.RACE -> {
                val (place, session) = racingSession(e.text("strEvent")) ?: return null
                // Old MotoGP events keep an empty status: finished once well past the start (never "running" from the clock)
                if (state == 0 && raw.isEmpty() && nowSec > (if (end > 0) end + 86_400 else start + 4 * 3600)) { state = 2; detail = "Final" }
                val empty = SportExtraLogic.Team("", "", "")
                SportExtraLogic.Game(
                    id, start, state, detail, empty, empty, statusName, venue, session, solo = true, title = "$place Grand Prix", end = end,
                    entrants = if (state == 0) emptyList() else leaders(e.text("strResult"))
                )
            }
            else -> {
                fun team(side: String): SportExtraLogic.Team? {
                    val name = e.text("str${side}Team")
                    if (name.isEmpty()) return null
                    val score = e.text("int${side}Score").takeIf { state != 0 && it.isNotEmpty() }
                    return SportExtraLogic.Team(
                        e.text("id${side}Team").ifEmpty { name }, name, shortName(name), abbr(shortName(name)), score = score
                    )
                }
                val home = team("Home") ?: return null
                val away = team("Away") ?: return null
                SportExtraLogic.Game(id, start, state, detail, home, away, statusName, venue)
            }
        }
    }

    private fun fight(
        e: JSONObject, sport: String, id: String, start: Long, end: Long, state: Int, detail: String, status: String,
        venue: String
    ): SportExtraLogic.Game? {
        val title = e.text("strEvent")
        if (title.isEmpty()) return null
        if (!Regex("""T\d\d:\d\d""").containsMatchIn(e.text("strTimestamp")) && e.text("strTime").isEmpty()) return null
        var first = e.text("strHomeTeam")
        var second = e.text("strAwayTeam")
        if (first.isEmpty() || second.isEmpty()) {
            first = ""; second = ""
            if (sport == "boxing") {
                val bkfc = if (title.startsWith("BKFC", true)) BKFC_HEADLINE.find(title) else null
                val sides = title.substringAfterLast(": ").split(VERSUS)
                if (bkfc != null) { first = bkfc.groupValues[1]; second = bkfc.groupValues[2] }
                else if (!title.startsWith("BKFC", true) && sides.size == 2 && sides.all { s -> s.isNotBlank() && s.none { it.isDigit() } }) {
                    first = sides[0].trim(); second = sides[1].trim()
                }
            }
        }
        fun fighter(name: String) = SportExtraLogic.Team(if (name.isEmpty()) "" else "$sport:$name", name, name, abbr(name))
        return SportExtraLogic.Game(
            id, start, state, detail, fighter(first), fighter(second), status, venue,
            solo = first.isEmpty(), title = title, end = end
        )
    }

    private val SESSIONS = listOf(
        Regex("""\s+Qualifying\s+2$""", RegexOption.IGNORE_CASE) to "Qualifying",
        Regex("""\s+Sprint(?:\s+Race)?$""", RegexOption.IGNORE_CASE) to "Sprint",
        Regex("""\s+(?:GP|Grand\s+Prix)$""", RegexOption.IGNORE_CASE) to "Rennen"
    )

    /** Qualifying 2, Sprint and race only (place, session); practice and Qualifying 1 are left out. */
    fun racingSession(name: String): Pair<String, String>? {
        for ((re, session) in SESSIONS) {
            val m = re.find(name) ?: continue
            val place = name.substring(0, m.range.first).trim()
            return if (place.isEmpty()) null else place to session
        }
        return null
    }

    private val TIME_OR_GAP = Regex("""(?:\d{1,2}:\d\d(?::\d\d)?(?:\.\d+)?|\+\d+(?::\d\d)?(?:\.\d+)?s?|\+?\d+\s+Laps?)""", RegexOption.IGNORE_CASE)

    /** Top 5 (position, rider, time) of the slash-separated result rows; anything unreadable is skipped. */
    fun leaders(result: String): List<Triple<String, String, String>> {
        val out = ArrayList<Triple<String, String, String>>()
        for (line in result.split("\n")) {
            val t = line.trim()
            if (t.startsWith("---") || t.contains("championship standings", true)) break
            val parts = t.split("/").map { it.trim() }
            if (parts.size < 4) continue
            val pos = parts[0].toIntOrNull() ?: continue
            if (pos <= 0 || parts[1].isEmpty() || parts[1].all { it.isDigit() } || !TIME_OR_GAP.matches(parts.last())) continue
            out.add(Triple(pos.toString(), parts[1], parts.last()))
            if (out.size >= 5) break
        }
        return out
    }

    /** The table (only its top 5 on the free key). */
    fun table(body: String, leagueName: String): List<SportExtraLogic.Group> {
        val byGroup = LinkedHashMap<String, MutableList<SportExtraLogic.Row>>()
        for (r in list(body, "table")) {
            val name = r.text("strTeam")
            if (name.isEmpty()) continue
            val gd = r.text("intGoalDifference").toIntOrNull()
            val rank = r.text("intRank").toIntOrNull() ?: 0
            byGroup.getOrPut(r.text("strGroup")) { ArrayList() }.add(
                SportExtraLogic.Row(
                    SportExtraLogic.Team(r.text("idTeam").ifEmpty { name }, name, shortName(name), abbr(shortName(name))), rank,
                    mapOf(
                        "gamesPlayed" to r.text("intPlayed"), "wins" to r.text("intWin"), "ties" to r.text("intDraw"),
                        "losses" to r.text("intLoss"), "pointDifferential" to (if (gd == null) "" else if (gd > 0) "+$gd" else "$gd"),
                        "points" to r.text("intPoints")
                    )
                )
            )
        }
        return byGroup.map { (g, rows) ->
            SportExtraLogic.Group(if (byGroup.size == 1 || g.isEmpty()) leagueName else g, rows.sortedBy { it.rank })
        }
    }
}
