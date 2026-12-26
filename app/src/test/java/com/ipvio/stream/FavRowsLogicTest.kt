package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FavRowsLogicTest {
    private val ids = (0 until 20).map { "c$it" }

    @Test
    fun rowsHoldEveryCardOnceInOrder() {
        for (per in 1..5) for (n in 0..23) {
            val list = (0 until n).toList()
            val rows = (0 until FavRowsLogic.rows(n, per)).map { r -> list.subList(r * per, minOf(n, (r + 1) * per)) }
            assertEquals("$n cards, $per per row", list.chunked(per), rows)
        }
    }

    @Test
    fun aCardMovedToTheStartIsScrolledTo() {
        assertEquals(FavRowsLogic.BEFORE, FavRowsLogic.scrollTo(ids, "c0", 3, listOf(5, 6, 7)))
        assertEquals(FavRowsLogic.BEFORE + 6, FavRowsLogic.scrollTo(ids, "c19", 3, listOf(2, 3, 4)))
    }

    @Test
    fun aCardOnTheScreenDoesNotMoveThePage() {
        assertNull(FavRowsLogic.scrollTo(ids, "c4", 3, listOf(2, 3, 4)))
        // the first row starts after the header and the row title
        assertNull(FavRowsLogic.scrollTo(ids, "c0", 3, listOf(0, 1, 2)))
    }

    @Test
    fun anotherEntryOrNoneDoesNothing() {
        assertNull(FavRowsLogic.scrollTo(ids, "movie", 3, emptyList()))
        assertNull(FavRowsLogic.scrollTo(ids, null, 3, emptyList()))
    }
}
