package com.ipvio.stream

/**
 * Pure rules of the Archive page (T-178, no Android imports): shows of one channel grouped by day, day names, durations.
 * The shows come from [CatchupLogic.archived] (past shows inside the archive window, newest first).
 */
object ArchiveLogic {
    /** One calendar day of the archive: [index] = days since 1970 in the chosen time zone, [shows] oldest first. */
    class Day(val index: Long, val shows: List<EpgEntry>) {
        /** Row key of each show: its start time, unique also when the guide lists a start twice (T-565; an equal key crashes a lazy list). */
        val keys: List<String> = FocusSwapLogic.uniqueKeys(shows.map { it.start.toString() })
    }

    /** Row key of each channel: its id, unique also when the playlist lists an address twice (T-565). */
    fun channelKeys(ids: List<String>): List<String> = FocusSwapLogic.uniqueKeys(ids)

    /** Row of the channel to show: the remembered one if it is still there, else the first. */
    fun startChannel(keys: List<String>, remembered: String?): Int = keys.indexOf(remembered).coerceAtLeast(0)

    /** Calendar day of [sec] (epoch seconds) in a time zone with the given offset to UTC in seconds. */
    fun dayIndex(sec: Long, offsetSec: Int): Long = Math.floorDiv(sec + offsetSec, 86400L)

    /**
     * Days newest first, the shows of a day by start time. Shows without a duration are dropped. [offsetAt] = offset to UTC in
     * seconds at a given time (epoch seconds): the days before a clock change have another one than today (T-565).
     */
    fun days(shows: List<EpgEntry>, offsetAt: (Long) -> Int): List<Day> =
        shows.filter { it.end > it.start }
            .groupBy { dayIndex(it.start, offsetAt(it.start)) }
            .map { (d, l) -> Day(d, l.sortedBy { it.start }) }
            .sortedByDescending { it.index }

    /** How a day is named: 0 = today, 1 = yesterday, 2 = by its date. */
    fun nameKind(day: Long, today: Long): Int = when (today - day) { 0L -> 0; 1L -> 1; else -> 2 }

    /** Length of a show in whole minutes (never negative). */
    fun minutes(e: EpgEntry): Int = ((e.end - e.start) / 60).toInt().coerceAtLeast(0)

    /** Index of the day to open first: the remembered one if it is still there, else the newest. */
    fun startDay(days: List<Day>, remembered: Long?): Int =
        days.indexOfFirst { it.index == remembered }.takeIf { it >= 0 } ?: 0
}
