package com.ipvio.stream

import kotlin.math.min

/**
 * T-585: the genre overlap of a title with the liked titles of the profile ([DiscoverLogic.similarShare]), for one ranking. Pure
 * logic, no Android imports, covered by `DiscoverRankingWorkTest`.
 *
 * Before, every title of the pool was compared with every liked title, with two new sets each time (up to 12,000 x 500). Many
 * titles have the same genres, so the different genre lists of the liked titles are prepared once and the result is remembered per
 * genre list of the pool. Used by one ranking on one thread.
 */
class LikedGenres(liked: List<List<Int>>) {
    private val sets: List<Set<Int>> = liked.mapNotNullTo(LinkedHashSet()) { g -> g.toSet().takeIf { it.isNotEmpty() } }.toList()
    private val known = HashMap<List<Int>, Double>()

    /** The best overlap (shared genres by all genres of both, 0.0 to 1.0) of [genres] with one liked title; 0.0 without any. */
    fun best(genres: List<Int>): Double {
        if (genres.isEmpty() || sets.isEmpty()) return 0.0
        return known.getOrPut(genres) { genres.toSet().let { own -> sets.maxOf { overlap(own, it) } } }
    }

    private fun overlap(a: Set<Int>, b: Set<Int>): Double {
        val inter = a.count { it in b }
        return min(1.0, inter.toDouble() / (a.size + b.size - inter))
    }
}
