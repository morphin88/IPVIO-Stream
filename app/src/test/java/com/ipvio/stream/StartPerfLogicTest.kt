package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class StartPerfLogicTest {
    @Test fun sinceGivesQuestionMarkForMissingProcessStart() {
        assertEquals("?", StartPerfLogic.since(0L, 5000L))
        assertEquals("?", StartPerfLogic.since(-1L, 5000L))
    }

    @Test fun sinceGivesQuestionMarkWhenTimeIsBeforeProcessStart() {
        assertEquals("?", StartPerfLogic.since(1000L, 900L))
    }

    @Test fun sinceGivesMilliseconds() {
        assertEquals("250", StartPerfLogic.since(1000L, 1250L))
    }

    @Test fun lineShowsDeltaOnlyWithAPreviousTime() {
        assertEquals("first-frame at=900", StartPerfLogic.line("first-frame", 100L, 1000L, 0L))
        assertEquals("first-frame at=900 +40", StartPerfLogic.line("first-frame", 100L, 1000L, 960L))
        assertEquals("x at=?", StartPerfLogic.line("x", 0L, 1000L, 0L))
    }

    @Test fun slowKeepsOrderAndDropsFastSteps() {
        val s = listOf("a" to 1L, "b" to 3L, "c" to 40L, "d" to 2L)
        assertEquals(listOf("b" to 3L, "c" to 40L), StartPerfLogic.slow(s))
    }

    @Test fun summaryHasSumOfAllAndListOfSlow() {
        val s = listOf("a" to 1L, "b" to 5L, "c" to 40L)
        assertEquals("onCreate steps: sum=46 slow: b=5 c=40", StartPerfLogic.summary(s))
        assertEquals("onCreate steps: sum=2", StartPerfLogic.summary(listOf("a" to 1L, "b" to 1L)))
    }

    @Test fun medianOfOddEvenAndEmpty() {
        assertEquals(5L, StartPerfLogic.median(listOf(9L, 1L, 5L)))
        assertEquals(6L, StartPerfLogic.median(listOf(4L, 8L, 100L, 1L)))
        assertEquals(-1L, StartPerfLogic.median(emptyList()))
    }
}
