package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-276d: moving a block in Settings > Customize home. */
class BlockOrderLogicTest {
    private val o = listOf("hero", "a", "b", "c")

    @Test
    fun oneStepAsBefore() {
        assertEquals(listOf("hero", "b", "a", "c"), BlockOrderLogic.move(o, "a", 1, 1))
        assertEquals(listOf("hero", "a", "c", "b"), BlockOrderLogic.move(o, "c", -1, 1))
        assertNull(BlockOrderLogic.move(o, "a", -1, 1))      // the fixed block stays first
        assertNull(BlockOrderLogic.move(o, "hero", 1, 1))
        assertNull(BlockOrderLogic.move(o, "c", 1, 1))
        assertNull(BlockOrderLogic.move(o, "x", 1, 0))
        assertEquals(listOf("a", "hero", "b", "c"), BlockOrderLogic.move(o, "a", -1, 0))
    }

    @Test
    fun aBlockThatIsNotListedIsJumpedOver() {
        assertEquals(listOf("hero", "b", "c", "a"), BlockOrderLogic.move(o, "a", 1, 1) { it != "b" })
        assertNull(BlockOrderLogic.move(o, "b", 1, 1) { it != "c" })
    }
}
