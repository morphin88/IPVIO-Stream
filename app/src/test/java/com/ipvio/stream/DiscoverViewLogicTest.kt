package com.ipvio.stream

import com.ipvio.stream.DiscoverViewLogic as V
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoverViewLogicTest {
    private val cards = listOf("a", "b", "c")

    @Test fun rowNeverHoldsTheShownTitle() {
        assertEquals(listOf("b", "c"), V.row(cards))
        assertEquals(emptyList<String>(), V.row(listOf("a")))
        assertEquals(emptyList<String>(), V.row(emptyList<String>()))
    }

    @Test fun chosenPosterSwapsWithTheShownTitle() {
        val after = V.pick(cards, 1)
        assertEquals(listOf("c", "b", "a"), after)
        assertFalse(after.first() in V.row(after))
        assertEquals(cards, V.pick(cards, 2))
        assertEquals(cards, V.pick(cards, -1))
    }

    @Test fun nextKeepsTheRowFreeOfTheShownTitle() {
        val after = DiscoverScreenLogic.replaceAt(cards, 0, "d")
        assertEquals(listOf("b", "c"), V.row(after))
        assertEquals(listOf("c"), V.row(DiscoverScreenLogic.replaceAt(cards, 0, null)))
    }

    @Test fun trailerButtonHoldsItsLookWhileTheAnswerIsOpen() {
        val yes = V.Trailer("abcdefghijk", "en", true)
        val no = V.Trailer(null, null, true)
        assertFalse(V.dimmed(null, yes))
        assertTrue(V.dimmed(null, no))
        assertTrue(V.dimmed(null, null))
        assertTrue(V.dimmed(no, yes))
        assertEquals(V.Press.WAIT, V.press(null))
        assertEquals(V.Press.TELL_NONE, V.press(no))
        assertEquals(V.Press.PLAY, V.press(yes))
    }

    @Test fun onlyAFinalAnswerIsNotAskedAgain() {
        assertTrue(V.needsLookup(null))
        assertTrue(V.needsLookup(V.Trailer(null, null, false)))
        assertFalse(V.needsLookup(V.Trailer(null, null, true)))
    }

    @Test fun cursorStaysOnTheResults() {
        assertFalse(V.movesToPlay(DiscoverScreenLogic.Stage.RESULTS))
        assertTrue(V.movesToPlay(DiscoverScreenLogic.Stage.PICKER))
        assertTrue(V.movesToPlay(DiscoverScreenLogic.Stage.WELCOME))
        assertTrue(V.leftWithoutCursor(shown = false, hadFocus = true))
        assertFalse(V.leftWithoutCursor(shown = false, hadFocus = false))
        assertFalse(V.leftWithoutCursor(shown = true, hadFocus = true))
    }

    @Test fun everyTextHasARowInAllLanguages() {
        val rows = DictT405.trim().lines().map { it.split('¦') }
        assertEquals(V.TEXTS.toSet(), rows.map { it[0] }.toSet())
        rows.forEach { assertEquals(it[0], I18nCore.CODES.size, it.size) }
    }
}
