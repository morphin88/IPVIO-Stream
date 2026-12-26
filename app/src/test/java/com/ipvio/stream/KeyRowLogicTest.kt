package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class KeyRowLogicTest {
    @Test fun aNameThatFitsIsNotMoved() {
        assertEquals(0, KeyRowLogic.labelShift(100f, 200, 800f))
    }

    @Test fun aNameAtTheEndIsSetBackByTheOverhang() {
        assertEquals(-60, KeyRowLogic.labelShift(700f, 160, 800f))
    }

    @Test fun outsideARowNothingMoves() {
        assertEquals(0, KeyRowLogic.labelShift(700f, 160, null))
    }
}
