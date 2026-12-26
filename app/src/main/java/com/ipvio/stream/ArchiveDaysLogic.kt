package com.ipvio.stream

import java.util.Calendar
import java.util.TimeZone

/**
 * T-577 (S7-22): the shows of an archive by day, for the archive panel of the player. Before, the day text of every show was
 * formatted three times and once more at each change of day; now it is formatted once per day. No Android imports.
 */
object ArchiveDaysLogic {
    /**
     * Day text to the shows of that day, sorted by time; the days in the order in which they come in [shows]. [label] gives the
     * day text of a start time in [zone].
     */
    fun group(shows: List<EpgEntry>, zone: TimeZone, label: (Long) -> String): Map<String, List<EpgEntry>> {
        val out = LinkedHashMap<String, ArrayList<EpgEntry>>()
        val cal = Calendar.getInstance(zone)
        var from = 0L
        var to = 0L   // the day of the show before: from (included) to (not included), seconds
        var day = ArrayList<EpgEntry>()
        for (e in shows) {
            if (e.start < from || e.start >= to) {
                cal.timeInMillis = e.start * 1000
                cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
                from = cal.timeInMillis / 1000
                cal.add(Calendar.DAY_OF_MONTH, 1)
                to = cal.timeInMillis / 1000
                day = out.getOrPut(label(e.start)) { ArrayList() }
            }
            day.add(e)
        }
        return out.mapValues { (_, l) -> l.sortedBy { it.start } }
    }
}
