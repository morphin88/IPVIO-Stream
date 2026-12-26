package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class FavCursorLogicTest {
    @Test fun removalHandsTheCursorOnFirst() {
        val log = mutableListOf<String>()
        toggleFavKeepingCursor(true, { log.add("cursor") }) { log.add("toggle") }
        assertEquals(listOf("cursor", "toggle"), log)
    }

    @Test fun addingMovesNothing() {
        val log = mutableListOf<String>()
        toggleFavKeepingCursor(false, { log.add("cursor") }) { log.add("toggle") }
        assertEquals(listOf("toggle"), log)
    }
}
