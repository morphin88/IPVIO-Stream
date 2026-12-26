package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class LiveChanReturnLogicTest {
    private val ids = listOf("a", "b", "c", "d")

    @Test
    fun `returns to the channel last focused in the category`() {
        assertEquals(2, LiveChanReturnLogic.target(mapOf("Sports" to "c"), "Sports", ids))
    }

    @Test
    fun `first row when nothing was focused in the category yet`() {
        assertEquals(0, LiveChanReturnLogic.target(mapOf("News" to "c"), "Sports", ids))
    }

    @Test
    fun `first row when the remembered channel is no longer in the list`() {
        assertEquals(0, LiveChanReturnLogic.target(mapOf("Sports" to "x"), "Sports", ids))
    }

    @Test
    fun `minus one for an empty list`() {
        assertEquals(-1, LiveChanReturnLogic.target(mapOf("Sports" to "c"), "Sports", emptyList()))
    }

    @Test
    fun `each category keeps its own channel`() {
        val memo = mapOf("Sports" to "b", "News" to "d")
        assertEquals(1, LiveChanReturnLogic.target(memo, "Sports", ids))
        assertEquals(3, LiveChanReturnLogic.target(memo, "News", ids))
    }
}
