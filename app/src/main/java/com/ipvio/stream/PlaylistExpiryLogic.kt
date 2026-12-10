package com.ipvio.stream

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

/**
 * T-210: end date of a playlist, reminder steps and day arithmetic. Pure Kotlin, no Android imports (JVM tests).
 *
 * Days are whole days counted from 1970-01-01 ("day numbers"). A stored end date is the day number of the date the user
 * sees; the reminder compares it with today's local day number.
 */
object PlaylistExpiryLogic {
    const val DAY_MS = 86_400_000L

    /** "No reminder sent yet" for a playlist. Larger than every step, so the first due reminder is always sent. */
    const val NONE = 100

    /** Sanity range for a stored day number (1997 to 2517); anything outside is treated as not set. */
    private const val MIN_DAY = 10_000L
    private const val MAX_DAY = 200_000L

    fun valid(day: Long): Boolean = day in MIN_DAY..MAX_DAY

    /** Local day number of [nowMs] for a zone offset in milliseconds. */
    fun dayOf(nowMs: Long, zoneOffsetMs: Long): Long = Math.floorDiv(nowMs + zoneOffsetMs, DAY_MS)

    /** Day number of a calendar date; [month] is zero-based, as in [Calendar]. */
    fun epochDay(year: Int, month: Int, day: Int): Long {
        val u = GregorianCalendar(TimeZone.getTimeZone("UTC"))
        u.clear()
        u.set(year, month, day)
        return Math.floorDiv(u.timeInMillis, DAY_MS)
    }

    fun addDays(fromDay: Long, days: Int): Long = fromDay + days

    /** [fromDay] moved by whole months with the usual [Calendar] rules (31 Jan + 1 month = end of February). */
    fun addMonths(fromDay: Long, months: Int): Long {
        val u = GregorianCalendar(TimeZone.getTimeZone("UTC"))
        u.timeInMillis = fromDay * DAY_MS
        u.add(Calendar.MONTH, months)
        return Math.floorDiv(u.timeInMillis, DAY_MS)
    }

    /** Whole days from [today] until [untilDay]; negative once the playlist has ended. */
    fun daysLeft(untilDay: Long, today: Long): Long = untilDay - today

    /**
     * Reminder step a number of days left belongs to: -1 = ended, 0 = ends today, 1 = ends tomorrow, 7 = within a week.
     * Null = more than a week away, nothing to remind.
     */
    fun step(daysLeft: Long): Int? = when {
        daysLeft < 0L -> -1
        daysLeft == 0L -> 0
        daysLeft == 1L -> 1
        daysLeft <= 7L -> 7
        else -> null
    }

    /** A reminder is due when the playlist is in a step closer to the end than the last reminder sent ([sent]). */
    fun due(daysLeft: Long, sent: Int): Boolean = step(daysLeft)?.let { it < sent } ?: false
}
