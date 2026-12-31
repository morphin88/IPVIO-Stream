package com.ipvio.stream

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

/**
 * T-700 (#613): event channels often have no guide; the provider writes the game and its start time into the channel name,
 * for example "NCAAB 001 | TEAM A @ TEAM B | 12.18 11:00 AM". This reads them. Pure logic.
 */
object EventNameLogic {
    /** [shortName] may be empty; [start] and [end] in seconds since 1970. */
    data class Event(val shortName: String, val title: String, val start: Long, val end: Long)

    /** A channel name carries no length, so every event is taken to last this long. */
    const val DURATION_SEC = 3 * 3600L
    private const val KEEP_PAST_SEC = 6 * 3600L
    private const val MAX_AHEAD_SEC = 45 * 86_400L

    private val ZONES = mapOf(
        "ET" to "America/New_York", "EST" to "America/New_York", "EDT" to "America/New_York",
        "CT" to "America/Chicago", "CST" to "America/Chicago", "CDT" to "America/Chicago",
        "MT" to "America/Denver", "MST" to "America/Denver", "MDT" to "America/Denver",
        "PT" to "America/Los_Angeles", "PST" to "America/Los_Angeles", "PDT" to "America/Los_Angeles",
        "GMT" to "UTC", "UTC" to "UTC", "UK" to "Europe/London", "BST" to "Europe/London",
        "CET" to "Europe/Berlin", "CEST" to "Europe/Berlin"
    )

    /** Month words of the languages the app speaks that write dates in Latin letters. */
    private val MONTHS: Map<String, Int> = listOf(
        "jan january januar janvier enero gennaio januari janeiro ocak",
        "feb february februar fevrier février febrero febbraio februari fevereiro şubat",
        "mar march märz marz mars marzo maart março mart",
        "apr april avril abril aprile nisan",
        "may mai mayo maggio mei maio mayıs",
        "jun june juni juin junio giugno junho haziran",
        "jul july juli juillet julio luglio julho temmuz",
        "aug august août aout agosto augustus ağustos",
        "sep sept september septembre septiembre settembre setembro eylül",
        "oct october okt oktober octobre octubre ottobre outubro ekim",
        "nov november novembre noviembre novembro kasım",
        "dec december dez dezember décembre decembre diciembre dicembre dezembro aralık"
    ).flatMapIndexed { i, words -> words.split(' ').map { it to i + 1 } }.toMap()

    private val MONTH_ALT = MONTHS.keys.sortedByDescending { it.length }.joinToString("|")

    private val TIME = Regex(
        """(?<![\d:.])(?:(\d{1,2})[:h](\d{2})(?:\s*([AaPp])\.?[Mm]\b\.?)?|(\d{1,2})\s*([AaPp])[Mm]\b)(?:\s*\(?(ET|EST|EDT|CT|CST|CDT|MT|MST|MDT|PT|PST|PDT|GMT|UTC|BST|UK|CET|CEST)\b\)?)?"""
    )
    private val NUM_DATE = Regex("""(?<![\d.,/:])(\d{1,2})([./-])(\d{1,2})(?:\2(\d{2}|\d{4}))?\.?(?![\d/:])""")
    private val DAY_MONTH = Regex("""(?i)(?<![\p{L}\d])(\d{1,2})(?:st|nd|rd|th|\.)?\s*(?:de\s+)?($MONTH_ALT)(?![\p{L}])\.?(?:\s+(20\d{2}))?""")
    private val MONTH_DAY = Regex("""(?i)(?<![\p{L}])($MONTH_ALT)(?![\p{L}])\.?\s*(\d{1,2})(?:st|nd|rd|th)?(?![\p{L}\d:])(?:,?\s+(20\d{2}))?""")
    private val WEEKDAY = Regex(
        """(?i)(?<![\p{L}])(mon|tue|tues|wed|thu|thur|thurs|fri|sat|sun|monday|tuesday|wednesday|thursday|friday|saturday|sunday)(?![\p{L}])\.?,?"""
    )
    private val VERSUS = Regex("""(?i)\s@\s|(?<![\p{L}])(vs\.?|v\.)(?![\p{L}])""")
    private val SPLIT = Regex("""\||\s[-–—]\s|:\s|\s:""")

    private class Date(val month: Int, val day: Int, val year: Int?, val range: IntRange)

    /** Cheap test before the patterns run over thousands of names: a time needs a digit next to ":", "h" or AM/PM. */
    private fun mayHaveTime(name: String): Boolean {
        for (i in 1 until name.length) {
            val c = name[i]
            if ((c == ':' || c == 'h') && name[i - 1].isDigit() && i + 1 < name.length && name[i + 1].isDigit()) return true
            if (c == 'M' || c == 'm') {
                val a = name[i - 1].lowercaseChar()
                if (a == 'a' || a == 'p' || a == '.') return true
            }
        }
        return false
    }

    /**
     * The event written in [name], or null. [zone] applies to names without a zone of their own. A time alone is not
     * enough: there must be a date, AM/PM, a zone or a pairing ("@", "vs") beside it.
     */
    fun parse(name: String, nowSec: Long, zone: TimeZone): Event? {
        if (!mayHaveTime(name)) return null
        val time = TIME.find(name) ?: return null
        val g = time.groupValues
        val meridiem = (g[3].ifEmpty { g[5] }).lowercase(Locale.ROOT)
        var hour = (g[1].ifEmpty { g[4] }).toInt()
        val minute = g[2].ifEmpty { "0" }.toInt()
        if (minute > 59) return null
        if (meridiem.isEmpty()) { if (hour > 23) return null }
        else {
            if (hour !in 1..12) return null
            hour = hour % 12 + if (meridiem == "p") 12 else 0
        }
        val named = ZONES[g[6]]
        val tz = if (named != null) TimeZone.getTimeZone(named) else zone
        // the time is blanked, not cut, so the positions of the date stay true
        val rest = name.replaceRange(time.range, " ".repeat(time.range.last - time.range.first + 1))
        val american = meridiem.isNotEmpty() || named?.startsWith("America/") == true
        val date = findDate(rest, american)
        if (date == null && meridiem.isEmpty() && named == null && !VERSUS.containsMatchIn(name)) return null

        val start = startOf(date, hour, minute, tz, nowSec) ?: return null
        val end = start + DURATION_SEC
        if (end < nowSec - KEEP_PAST_SEC || start > nowSec + MAX_AHEAD_SEC) return null

        var text = if (date == null) rest else rest.replaceRange(date.range, "|")
        text = WEEKDAY.replace(text, " ")
        var parts = SPLIT.split(text).map { clean(it) }.filter { p -> p.any { it.isLetter() } }
        // "US", "UK", "DE": a country tag in front is not part of the event
        if (parts.size > 1 && parts[0].length <= 3) parts = parts.drop(1)
        if (parts.isEmpty()) return null
        val pairing = parts.indexOfFirst { VERSUS.containsMatchIn(" $it ") }
        val title = when {
            parts.size == 1 -> parts[0]
            pairing >= 0 -> parts[pairing]
            else -> parts.drop(1).joinToString(" · ")
        }
        val shortName = if (parts.size > 1 && pairing != 0) parts[0] else ""
        return Event(shortName, title, start, end)
    }

    private fun clean(s: String): String =
        s.replace(Regex("""\(\s*\)|\[\s*]"""), " ").replace(Regex("""\s+"""), " ").trim().trim('-', '–', ',', '@', '/', '#', ' ', '.', '(', '[')
            .let { if (it.count { c -> c == '(' } > it.count { c -> c == ')' }) "$it)" else it }

    private fun findDate(text: String, american: Boolean): Date? {
        MONTH_DAY.find(text)?.let { m ->
            val month = MONTHS[m.groupValues[1].lowercase(Locale.ROOT)]
            val day = m.groupValues[2].toInt()
            if (month != null && day in 1..31) return Date(month, day, m.groupValues[3].toIntOrNull(), m.range)
        }
        DAY_MONTH.find(text)?.let { m ->
            val month = MONTHS[m.groupValues[2].lowercase(Locale.ROOT)]
            val day = m.groupValues[1].toInt()
            if (month != null && day in 1..31) return Date(month, day, m.groupValues[3].toIntOrNull(), m.range)
        }
        for (m in NUM_DATE.findAll(text)) {
            if (m.value == "24/7") continue
            val a = m.groupValues[1].toInt()
            val b = m.groupValues[3].toInt()
            // both readings possible: AM/PM or a US zone means month first, else day first (European)
            val monthFirst = when {
                a > 12 -> false
                b > 12 -> true
                else -> american
            }
            val month = if (monthFirst) a else b
            val day = if (monthFirst) b else a
            if (month !in 1..12 || day !in 1..31) continue
            val year = m.groupValues[4].toIntOrNull()?.let { if (it < 100) 2000 + it else it }
            return Date(month, day, year, m.range)
        }
        return null
    }

    /** Without a date: today in [tz]. Without a year: the year that puts the date closest to now. */
    private fun startOf(date: Date?, hour: Int, minute: Int, tz: TimeZone, nowSec: Long): Long? {
        val now = GregorianCalendar(tz, Locale.ROOT).apply { timeInMillis = nowSec * 1000 }
        fun at(year: Int, month: Int, day: Int): Long? {
            val c = GregorianCalendar(tz, Locale.ROOT)
            c.clear()
            c.set(year, month - 1, day, hour, minute)
            return if (c.get(Calendar.DAY_OF_MONTH) == day) c.timeInMillis / 1000 else null
        }
        if (date == null) return at(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH))
        if (date.year != null) return at(date.year, date.month, date.day)
        val y = now.get(Calendar.YEAR)
        return listOfNotNull(at(y - 1, date.month, date.day), at(y, date.month, date.day), at(y + 1, date.month, date.day))
            .minByOrNull { kotlin.math.abs(it - nowSec) }
    }

    /** The zones the setting offers for names without one; index 0 = the time zone of the app. */
    val ZONE_CHOICES = listOf("", "America/New_York", "America/Chicago", "America/Denver", "America/Los_Angeles",
        "Europe/London", "Europe/Berlin", "UTC")

    fun zoneFor(choice: Int, app: TimeZone): TimeZone {
        val id = ZONE_CHOICES.getOrElse(choice) { "" }
        return if (id.isEmpty()) app else TimeZone.getTimeZone(id)
    }

    /** "Events by time": events running or coming up, the soonest start first; equal starts keep the list order. */
    fun <T> byTime(list: List<T>, nowSec: Long, event: (T) -> Event?): List<T> =
        list.mapNotNull { item -> event(item)?.takeIf { it.end > nowSec }?.let { it.start to item } }
            .sortedBy { it.first }.map { it.second }
}
