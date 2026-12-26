package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

/** T-590 (S13-07, S13-10): the label width of the sidebar and the deep accent are worked out once per input. */
class LastValueLogicTest {
    @Test fun builtOncePerKey() {
        var built = 0
        val last = LastValueLogic<String, Int>()
        repeat(10) { assertEquals(2, last.get("de") { built++; 2 }) }
        assertEquals(1, built)
        assertEquals(3, last.get("fr") { built++; 3 })
        assertEquals(2, last.get("de") { built++; 2 })
        assertEquals(3, built)
    }

    @Test fun theDeepAccentIsTheSameAsWorkedOutEachTime() {
        val last = LastValueLogic<Int, Int>()
        val rnd = Random(590)
        repeat(300) {
            val rgb = rnd.nextInt(0x1000000)
            repeat(2) { assertEquals(ThemeMath.focusFillRgb(rgb), last.get(rgb) { ThemeMath.focusFillRgb(rgb) }) }
        }
    }
}
