package com.ipvio.stream

import com.ipvio.stream.PlayerButtonEditLogic.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-716 (B-1133): arranging the buttons of the Live TV player in the picture. */
class PlayerButtonEditLogicTest {
    private val L = PlayerButtonEditLogic
    private val rec = PlayerButtonsLogic.REC
    private val fav = PlayerButtonsLogic.FAV
    private val tracks = PlayerButtonsLogic.TRACKS
    private val row = listOf(rec, fav, tracks)

    @Test fun pickMoveAndPutDown() {
        var s = L.ok(State(row), rec)
        assertEquals(rec, s.picked)
        s = L.move(s, -1); assertEquals("stays at the end", row, s.shown)
        s = L.move(L.move(L.move(s, 1), 1), 1); assertEquals(listOf(fav, tracks, rec), s.shown)
        assertEquals(State(listOf(fav, tracks, rec)), L.ok(s, rec))
        assertEquals("nothing picked", State(row), L.move(State(row), 1))
    }

    @Test fun everyButtonCanBeHiddenAndComesBack() {
        var s = State(PlayerButtonsLogic.ALL)
        for (id in PlayerButtonsLogic.ALL) s = L.hide(L.ok(s, id))
        assertEquals(State(emptyList()), s)
        assertEquals(PlayerButtonsLogic.ALL, L.hidden(s.shown))
        for (id in PlayerButtonsLogic.ALL) s = L.ok(s, id)
        assertEquals(State(PlayerButtonsLogic.ALL), s)
        assertEquals(State(row), L.hide(State(row))); assertEquals(State(row), L.ok(State(row), "what"))
    }

    @Test fun aButtonTheChannelCannotUseIsNotOffered() {
        assertFalse(PlayerButtonsLogic.offered(rec, canRec = false, archive = true, qualities = true))
        for (id in listOf(PlayerButtonsLogic.ARCHIVE, PlayerButtonsLogic.FROMSTART)) assertFalse(PlayerButtonsLogic.offered(id, canRec = true, archive = false, qualities = true))
        assertFalse(PlayerButtonsLogic.offered(PlayerButtonsLogic.QUALITY, canRec = true, archive = true, qualities = false))
        assertTrue(PlayerButtonsLogic.offered(fav, canRec = false, archive = false, qualities = false))
    }
}
