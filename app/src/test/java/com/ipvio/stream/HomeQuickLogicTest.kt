package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class HomeQuickLogicTest {
    @Test fun favLabelNamesTheAction() {
        assertEquals("Zu Favoriten hinzufügen", HomeQuickLogic.favLabel(false))
        assertEquals("Aus Favoriten entfernen", HomeQuickLogic.favLabel(true))
    }

    @Test fun listLabelMatchesDetailPage() {
        assertEquals("Meine Liste", HomeQuickLogic.listLabel(false))
        assertEquals("In Meiner Liste", HomeQuickLogic.listLabel(true))
    }

    @Test fun seenLabelForMovieAndSeries() {
        assertEquals("Als gesehen markieren", HomeQuickLogic.seenLabel(false, false))
        assertEquals("Als ungesehen markieren", HomeQuickLogic.seenLabel(false, true))
        assertEquals("Serie gesehen", HomeQuickLogic.seenLabel(true, false))
        assertEquals("Serie zurücksetzen", HomeQuickLogic.seenLabel(true, true))
    }

    @Test fun allSeenNeedsKeysAndAllDone() {
        val done = setOf(1L, 2L)
        assertFalse(HomeQuickLogic.allSeen(emptyList()) { it in done })
        assertFalse(HomeQuickLogic.allSeen(listOf(1L, 3L)) { it in done })
        assertEquals(true, HomeQuickLogic.allSeen(listOf(1L, 2L)) { it in done })
    }
}
