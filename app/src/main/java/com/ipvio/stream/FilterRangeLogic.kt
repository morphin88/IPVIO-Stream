package com.ipvio.stream

/**
 * T-400: rules of the year and rating filters of the title lists. Pure, no Android imports. A year range is stored as
 * before: from / to, 0 = open. Labels are German dictionary keys.
 */
object FilterRangeLogic {
    /** Oldest year the "From" / "To" controls offer. */
    const val MIN_YEAR = 1950

    /** Period keys of the year window: label key and range. */
    val PERIODS: List<Pair<String, Pair<Int, Int>>> = listOf(
        "2020s" to (2020 to 2029), "2010s" to (2010 to 2019), "2000s" to (2000 to 2009), "1990s" to (1990 to 1999), "vor 1990" to (0 to 1989),
    )

    /** How many single years the window offers as keys, newest first. */
    const val SINGLE_YEARS = 6

    fun singleYears(now: Int): List<Int> = List(SINGLE_YEARS) { now - it }

    /** Label of the year filter. An open end reads "From 2001" / "To 2001" with the translated words [fromWord] / [toWord]. */
    fun label(from: Int, to: Int, fromWord: String, toWord: String): String {
        if (from == 0 && to == 0) return "Alle Jahre"
        PERIODS.firstOrNull { it.second.first == from && it.second.second == to }?.let { return it.first }
        return when {
            from == to -> "$from"
            from == 0 -> "$toWord $to"
            to == 0 -> "$fromWord $from"
            else -> "$from – $to"
        }
    }

    /** Years per step of a held Left or Right key ([repeat] = key repeat count): precise first, then fast. */
    fun stepSize(repeat: Int): Int = if (repeat >= 16) 10 else if (repeat >= 6) 5 else 1

    /**
     * One end of the range after Left ([delta] < 0) or Right. An open end starts at the current year, or at the other end
     * of the range when that is set. Past [MIN_YEAR] or past [now] the end is open again (0).
     */
    fun step(value: Int, other: Int, delta: Int, now: Int): Int {
        if (value == 0) return if (other != 0) other.coerceIn(MIN_YEAR, now) else now
        // A period such as the 2020s ends in the future: the first step comes back from the current year
        val start = if (value > now && delta < 0) now else value
        val next = start + delta
        return if (next < MIN_YEAR || next > now) 0 else next
    }

    /** New range after "From" changed: "To" never lies before it. */
    fun withFrom(from: Int, to: Int): Pair<Int, Int> = from to (if (from != 0 && to != 0 && to < from) from else to)

    /** New range after "To" changed: "From" never lies after it. */
    fun withTo(from: Int, to: Int): Pair<Int, Int> = (if (to != 0 && from != 0 && from > to) to else from) to to

    /** A title with the year [y] (0 = unknown) passes the range. */
    fun inRange(from: Int, to: Int, y: Int): Boolean = if (from == 0 && to == 0) true else y > 0 && (from == 0 || y >= from) && (to == 0 || y <= to)
}
