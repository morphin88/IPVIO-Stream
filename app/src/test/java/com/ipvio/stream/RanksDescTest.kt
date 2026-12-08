package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

/**
 * T-108 (F32): the NEW and YEAR ranks computed in memory equal the order of [CatalogLogic.rankQuery]: kind 1 before 2, the
 * larger key first, ties and unknown years (0) by row number, live rows without a rank.
 */
class RanksDescTest {
    @Test
    fun smallExample() {
        // rows 1..6: live, movie(added 5), series(9), movie(5), movie(7), series(0)
        val kind = byteArrayOf(0, 0, 1, 2, 1, 1, 2)
        val added = longArrayOf(0, 0, 5, 9, 5, 7, 0)
        val r = CatalogLogic.ranksDesc(kind, added, 6)
        // movies: row 5 (7), row 2 (5), row 4 (5, later row) → 1, 2, 3; series: row 3 (9), row 6 (0) → 4, 5
        assertEquals(listOf(0, 0, 2, 4, 3, 1, 5), r.toList())
        assertEquals(0L, CatalogLogic.yearKey(null))
        assertEquals(0L, CatalogLogic.yearKey(-3))
        assertEquals(2010L, CatalogLogic.yearKey(2010))
    }

    @Test
    fun equalsASortByKindKeyDescRowid() {
        val rnd = Random(9)
        val n = 5_000
        val kind = ByteArray(n + 1) { if (it == 0) 0 else rnd.nextInt(3).toByte() }
        val key = LongArray(n + 1) { rnd.nextLong(0, 40) }
        val want = IntArray(n + 1)
        (1..n).filter { kind[it] > 0 }.sortedWith(compareBy<Int>({ kind[it] }, { -key[it] }, { it })).forEachIndexed { i, row -> want[row] = i + 1 }
        assertEquals(want.toList(), CatalogLogic.ranksDesc(kind, key, n).toList())
    }
}
