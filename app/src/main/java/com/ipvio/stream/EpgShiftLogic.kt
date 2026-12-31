package com.ipvio.stream

/**
 * T-702 (#615): some Xtream providers write the full guide (XMLTV) in their server's local time but mark it as UTC. The short
 * guide of a channel carries real timestamps; comparing both gives the shift. Pure logic.
 */
object EpgShiftLogic {
    private const val STEP = 900L          // time zones are whole quarter hours
    private const val TOLERANCE = 120L
    const val MAX_SHIFT = 14 * 3600L
    /** At least this many channels must agree. */
    const val MIN_CHANNELS = 2
    /** At most this many short guides are asked per provider. */
    const val MAX_ASKED = 8

    /**
     * How far the shows of [full] have to move so that they stand where [short] has them, in seconds (0 = right), or null when
     * the channel says nothing clear: at least two shows of the short guide must agree, more than on any other shift.
     */
    fun channelShift(short: List<EpgEntry>, full: List<EpgEntry>): Long? {
        val byTitle = full.groupBy { key(it.title) }
        val votes = HashMap<Long, Int>()
        for (s in short) {
            val title = key(s.title)
            if (title.isEmpty()) continue
            val shifts = HashSet<Long>()
            for (f in byTitle[title].orEmpty()) {
                val d = s.start - f.start
                val rounded = Math.floorDiv(d + STEP / 2, STEP) * STEP
                if (kotlin.math.abs(d - rounded) <= TOLERANCE && kotlin.math.abs(rounded) <= MAX_SHIFT) shifts.add(rounded)
            }
            for (d in shifts) votes.merge(d, 1, Int::plus)
        }
        val best = votes.entries.maxByOrNull { it.value } ?: return null
        if (best.value < 2 || votes.entries.count { it.value == best.value } > 1) return null
        return best.key
    }

    /** The shift [MIN_CHANNELS] channels or more agree on, more than half of those that said something; else null. */
    fun agreed(channels: List<Long>): Long? {
        val best = channels.groupingBy { it }.eachCount().maxByOrNull { it.value } ?: return null
        return best.key.takeIf { best.value >= MIN_CHANNELS && best.value * 2 > channels.size }
    }

    /**
     * The new correction, or null to keep the current one. [found] is measured on the guide on screen, so it adds to [current],
     * what that guide was moved by ([applied], not the stored correction: a reload with it may have failed); a provider that repaired its guide gives -current and the correction goes back to 0.
     */
    fun next(current: Long, found: Long?): Long? {
        if (found == null || found == 0L) return null
        val sum = current + found
        return sum.takeIf { kotlin.math.abs(it) <= MAX_SHIFT }
    }

    /** The guide mixes shows read with different corrections: nothing can be measured on it. */
    const val UNKNOWN = Long.MIN_VALUE

    /**
     * What the shows on screen were moved by, per provider host, after a load that used [used]. [filled] = a file failed and gaps
     * were filled from the guide before, which was moved by [before]: where both differ the guide is a mixture.
     */
    fun applied(used: Map<String, Long>, before: Map<String, Long>, filled: Boolean): Map<String, Long> =
        used.mapValues { (host, shift) -> if (filled && (before[host] ?: 0L) != shift) UNKNOWN else shift }

    private fun key(title: String) = WatchListLogic.tokens(title).joinToString(" ")

    fun encode(shifts: Map<String, Long>): String = shifts.entries.filter { it.value != 0L }.joinToString(";") { it.key + "=" + it.value }

    fun decode(s: String?): Map<String, Long> = s.orEmpty().split(';').mapNotNull { part ->
        val i = part.lastIndexOf('=')
        val v = if (i > 0) part.substring(i + 1).toLongOrNull() else null
        if (v == null || (v != UNKNOWN && kotlin.math.abs(v) > MAX_SHIFT)) null else part.substring(0, i) to v
    }.toMap()

    /** "+2 h", "-1:30 h". */
    fun label(seconds: Long): String {
        val a = kotlin.math.abs(seconds)
        val minutes = a / 60 % 60
        return (if (seconds < 0) "-" else "+") + a / 3600 + (if (minutes == 0L) "" else ":" + minutes.toString().padStart(2, '0')) + " h"
    }
}
