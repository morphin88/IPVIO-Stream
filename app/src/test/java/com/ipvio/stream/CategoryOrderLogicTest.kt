package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** T-549 (S2-13): a category request that fails does not take the stored order of the categories away. */
class CategoryOrderLogicTest {
    private val stored = linkedMapOf("Action" to 0, "Drama" to 1, "Crime" to 0, "News" to 0, "Sport" to 1)

    @Test fun nothingAnswered_keepsTheStoredOrder() {
        assertSame(stored, CategoryOrderLogic.keep(emptyMap(), stored))
    }

    @Test fun aPart_isTakenOver_theRestKeepsItsPlace() {
        // Movies came in a new order, the other two requests failed
        val got = CategoryOrderLogic.keep(linkedMapOf("Drama" to 0, "Comedy" to 1, "Action" to 2), stored)
        assertEquals(mapOf("Drama" to 0, "Comedy" to 1, "Action" to 2, "Crime" to 0, "News" to 0, "Sport" to 1), got)
        assertEquals(1, stored["Drama"])
    }

    @Test fun nothingStored_takesWhatCame() {
        val fresh = mapOf("Drama" to 0)
        assertSame(fresh, CategoryOrderLogic.keep(fresh, null))
        assertSame(fresh, CategoryOrderLogic.keep(fresh, emptyMap()))
        assertEquals(emptyMap<String, Int>(), CategoryOrderLogic.keep(emptyMap(), null))
    }
}
