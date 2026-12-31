package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GuideStepLogicTest {
    @Test fun aNewGuideShowsOnlyInAPauseAndNotUnderTheCursor() {
        assertTrue(GuideStepLogic.mayFollow(calm = true, held = false))
        assertFalse(GuideStepLogic.mayFollow(calm = false, held = false))
        assertFalse(GuideStepLogic.mayFollow(calm = true, held = true))
    }

    @Test fun anEmptyRowIsFilled() {
        assertEquals(listOf("News"), GuideStepLogic.keep(emptyList(), listOf("News")))
        assertEquals(listOf("News"), GuideStepLogic.keep(null, listOf("News")))
        assertEquals(emptyList<String>(), GuideStepLogic.keep(null, emptyList<String>()))
    }

    @Test fun aProgrammeIsReplacedButNeverByNothing() {
        assertEquals(listOf("New"), GuideStepLogic.keep(listOf("Old"), listOf("New")))
        assertEquals(listOf("Old"), GuideStepLogic.keep(listOf("Old"), emptyList()))
    }
}
