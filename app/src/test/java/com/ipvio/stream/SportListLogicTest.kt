package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-490: data from outside that arrives twice must not give a lazy list the same key twice. */
class SportListLogicTest {
    @Test
    fun aHeadlineDeliveredTwiceIsShownOnce() {
        val news = listOf("A" to "Halvern extends", "A" to "Halvern extends ", "B" to "halvern extends", "B" to "Other")
        val once = SportListLogic.onceByHeadline(news) { it.second }
        assertEquals(listOf("A" to "Halvern extends", "B" to "Other"), once)
    }

    @Test
    fun rowsThatStartWithTheSameGameGetDifferentKeys() {
        val keys = SportListLogic.rowKeys(listOf(listOf("g1", "g2"), listOf("g1"), listOf("g3"))) { it }
        assertEquals(keys.size, keys.toSet().size)
        assertEquals("cells-g1", keys[0])
    }
}
