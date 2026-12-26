package com.ipvio.stream

import org.junit.Assert.*
import org.junit.Test

class PlaylistShownBesideLogicTest {
    @Test fun onlyAShownPlaylistThatIsNotTheMainOneNeedsARebuild() {
        assertTrue(PlaylistListLogic.shownBesideMain(1, 0, "b", setOf("b")))
        assertFalse(PlaylistListLogic.shownBesideMain(1, 0, "b", emptySet()))
        assertFalse(PlaylistListLogic.shownBesideMain(0, 0, "a", setOf("a")))
    }
}
