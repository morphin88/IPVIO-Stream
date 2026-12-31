package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-062: the stored button list of the Live TV player (pure, no Android). */
class PlayerButtonsLogicTest {

    @Test
    fun neverChanged_isDefault_andDefaultHasNoMenuButtons() {
        assertEquals(PlayerButtonsLogic.DEFAULT, PlayerButtonsLogic.decode(null))
        assertTrue(PlayerButtonsLogic.ASPECT !in PlayerButtonsLogic.DEFAULT)
        assertTrue(PlayerButtonsLogic.SECOND !in PlayerButtonsLogic.DEFAULT)
        assertTrue(PlayerButtonsLogic.EXTERNAL !in PlayerButtonsLogic.DEFAULT)
        assertTrue(PlayerButtonsLogic.DEFAULT.all { it in PlayerButtonsLogic.ALL })
    }

    @Test
    fun emptyText_meansNoButtons() {
        assertEquals(emptyList<String>(), PlayerButtonsLogic.decode(""))
    }

    @Test
    fun brokenText_dropsUnknownIdsAndRepeats() {
        assertEquals(listOf("fav", "rec"), PlayerButtonsLogic.decode(" fav, nonsense ,rec,fav,,"))
        assertEquals(emptyList<String>(), PlayerButtonsLogic.decode("???"))
    }

    @Test
    fun encodeThenDecode_keepsTheOrder() {
        val l = listOf("tracks", "backlive", "fav")
        assertEquals(l, PlayerButtonsLogic.decode(PlayerButtonsLogic.encode(l)))
    }

    @Test
    fun toggle_hidesAndShowsAtTheEnd() {
        val l = listOf("rec", "fav")
        assertEquals(listOf("fav"), PlayerButtonsLogic.toggle(l, "rec"))
        assertEquals(listOf("rec", "fav", "tracks"), PlayerButtonsLogic.toggle(l, "tracks"))
        assertEquals(l, PlayerButtonsLogic.toggle(l, "unknown"))
    }

    @Test
    fun move_putsTheButtonAtThePosition() {
        val l = listOf("a", "rec", "fav", "tracks").filter { it != "a" }
        assertEquals(listOf("tracks", "rec", "fav"), PlayerButtonsLogic.move(l, "tracks", 0))
        assertEquals(listOf("fav", "tracks", "rec"), PlayerButtonsLogic.move(l, "rec", 99))
        assertEquals(l, PlayerButtonsLogic.move(l, "backlive", 0))   // hidden: unchanged
    }

    @Test
    fun scoreOverlay_isOffUntilAdded() {
        assertTrue(PlayerButtonsLogic.SCORE !in PlayerButtonsLogic.DEFAULT)
        assertTrue(PlayerButtonsLogic.SCORE in PlayerButtonsLogic.ALL)
        assertEquals(listOf("fav", "score"), PlayerButtonsLogic.toggle(listOf("fav"), PlayerButtonsLogic.SCORE))
    }

    @Test
    fun resolve_keepsTheFormerChoiceWithoutTheScoreOverlay() {
        assertEquals(PlayerButtonsLogic.DEFAULT, PlayerButtonsLogic.resolve(null, null))
        assertEquals(listOf("tracks", "fav"), PlayerButtonsLogic.resolve(null, "tracks,score,fav"))
        assertEquals(emptyList<String>(), PlayerButtonsLogic.resolve(null, ""))
        // once stored under the new key, the former one no longer counts and the score overlay stays
        assertEquals(listOf("score", "rec"), PlayerButtonsLogic.resolve("score,rec", "fav"))
        assertEquals(emptyList<String>(), PlayerButtonsLogic.resolve("", "fav"))
    }

    // T-714
    @Test fun buttonsStandOnTheLeftUntilAnotherSideIsChosen() {
        assertEquals(listOf(0, 1, 2), listOf(0, 1, 2).map { PlayerButtonsLogic.side(it) })
        assertEquals(PlayerButtonsLogic.START, PlayerButtonsLogic.side(-1))
        assertEquals(PlayerButtonsLogic.START, PlayerButtonsLogic.side(3))
        // The row moves outwards by its margin on the left and on the right, not in the middle
        assertEquals(listOf(-1, 0, 1), listOf(PlayerButtonsLogic.START, PlayerButtonsLogic.CENTER, PlayerButtonsLogic.END).map { PlayerButtonsLogic.shift(it) })
    }

    /** T-725 */
    @Test fun afterRewindingTheWayBackIsAlwaysThere() {
        val L = PlayerButtonsLogic
        assertEquals(listOf(L.BACKLIVE, L.FAV), L.withLive(listOf(L.FAV), rewound = true))
        assertEquals(listOf(L.FAV), L.withLive(listOf(L.FAV), rewound = false))
        assertEquals(listOf(L.FAV, L.BACKLIVE), L.withLive(listOf(L.FAV, L.BACKLIVE), rewound = true))
    }
}
