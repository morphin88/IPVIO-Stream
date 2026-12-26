package com.ipvio.stream

/**
 * Plain results of the extra sports sources (T-647); [SportExtraSources] turns them into the hub's types. Pure Kotlin.
 * [state] as in the hub: 0 = not started, 1 = running, 2 = finished.
 */
object SportExtraLogic {
    class Team(
        val id: String, val name: String, val short: String, val abbr: String = "", val logo: String? = null,
        val score: String? = null, val winner: Boolean = false, val record: String? = null, val color: String? = null
    )

    /** [status] is an ESPN-like name (STATUS_POSTPONED, STATUS_CANCELED) or empty. [solo]: a show without two sides. */
    class Game(
        val id: String, val start: Long, val state: Int, val detail: String, val home: Team, val away: Team,
        val status: String = "", val venue: String = "", val note: String = "", val solo: Boolean = false, val title: String = "",
        val end: Long = 0L, val entrants: List<Triple<String, String, String>> = emptyList()
    )

    /** One table row; [stats] uses the ESPN stat names, so the hub's columns read them unchanged. */
    class Row(val team: Team, val rank: Int, val stats: Map<String, String>)

    class Group(val name: String, val rows: List<Row>)

    /** Days since 1970-01-01 of a calendar date (proleptic Gregorian). */
    private fun days(y: Int, m: Int, d: Int): Long {
        val yy = if (m <= 2) y - 1 else y
        val era = (if (yy >= 0) yy else yy - 399) / 400
        val yoe = yy - era * 400
        val doy = (153 * (if (m > 2) m - 3 else m + 9) + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097L + doe - 719468L
    }

    private val ISO = Regex("""(\d{4})-(\d\d)-(\d\d)(?:[T ](\d\d):(\d\d)(?::(\d\d)(?:\.\d+)?)?)?\s*(Z|[+-]\d\d:?\d\d)?""")

    /** Epoch seconds of an ISO date or date-time; without a zone it is UTC. Null when unreadable. */
    fun epoch(text: String): Long? {
        val m = ISO.matchEntire(text.trim()) ?: return null
        val (y, mo, d, h, mi, s, zone) = m.destructured
        if (mo.toInt() !in 1..12 || d.toInt() !in 1..31) return null
        var t = days(y.toInt(), mo.toInt(), d.toInt()) * 86_400 +
            (h.toIntOrNull() ?: 0) * 3600L + (mi.toIntOrNull() ?: 0) * 60L + (s.toIntOrNull() ?: 0)
        if (zone.length > 1) {
            val digits = zone.drop(1).replace(":", "")
            val off = digits.take(2).toInt() * 3600 + digits.drop(2).toInt() * 60
            t += if (zone[0] == '+') -off else off
        }
        return t
    }

    /** UTC date "yyyy-MM-dd" of an epoch second. */
    fun utcDate(sec: Long): String {
        val z = Math.floorDiv(sec, 86_400L) + 719468
        val era = Math.floorDiv(z, 146097L)
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = if (mp < 10) mp + 3 else mp - 9
        val y = yoe + era * 400 + (if (m <= 2) 1 else 0)
        return "$y-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
    }

    /** The UTC dates the span [from, until) (epoch seconds) touches: one or two for a local day. */
    fun utcDates(from: Long, until: Long): List<String> = listOf(utcDate(from), utcDate(until - 1)).distinct()
}
