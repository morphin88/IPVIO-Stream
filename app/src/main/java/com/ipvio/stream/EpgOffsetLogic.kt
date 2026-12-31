package com.ipvio.stream

import kotlin.math.abs

/** T-728 (#555, point 4): own time offset of the TV guide for single channels, in minutes. Pure logic. */
object EpgOffsetLogic {
    const val MAX_MIN = 180

    /** Choices from early to late, small steps near zero. */
    val STEPS: List<Int> = listOf(5, 10, 15, 20, 25, 30, 45, 60, 90, 120, 150, 180).let { up -> up.reversed().map { -it } + 0 + up }

    /** Stored like the manual guide choice: "channel ID TAB minutes" per line. Values that make no sense are dropped. */
    fun decode(s: String?): Map<String, Int> {
        val out = HashMap<String, Int>()
        for ((id, v) in EpgOverrideLogic.decode(s)) v.toIntOrNull()?.takeIf { it != 0 && abs(it) <= MAX_MIN }?.let { out[id] = it }
        return out
    }

    fun encode(m: Map<String, Int>): String = EpgOverrideLogic.encode(m.filterValues { it != 0 }.mapValues { it.value.toString() })

    /** Sets the offset of [ids]; 0 removes it. */
    fun with(m: Map<String, Int>, ids: Collection<String>, min: Int): Map<String, Int> {
        val out = HashMap(m)
        for (id in ids) if (min == 0) out.remove(id) else out[id] = min.coerceIn(-MAX_MIN, MAX_MIN)
        return out
    }

    /** The shows [min] minutes later (negative = earlier); the same list for 0. */
    fun shift(list: List<EpgEntry>, min: Int): List<EpgEntry> =
        if (min == 0 || list.isEmpty()) list else list.map { it.copy(start = it.start + min * 60L, end = it.end + min * 60L) }

    /** The show that would run at [nowSec] with an offset of [min], as preview of a choice. */
    fun runningAt(list: List<EpgEntry>, min: Int, nowSec: Long): EpgEntry? {
        val t = nowSec - min * 60L
        return list.firstOrNull { t >= it.start && t < it.end }
    }

    fun label(min: Int): String = (if (min > 0) "+" else "") + min + " min"
}
