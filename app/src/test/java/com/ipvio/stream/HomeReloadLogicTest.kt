package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeReloadLogicTest {
    @Test fun startsWhenAPlaylistExistsAndNothingLoads() = assertTrue(HomeReloadLogic.canStart(hasPlaylist = true, loadRunning = false))
    @Test fun doesNotStartDuringALoad() = assertFalse(HomeReloadLogic.canStart(hasPlaylist = true, loadRunning = true))
    @Test fun doesNotStartWithoutAPlaylist() = assertFalse(HomeReloadLogic.canStart(hasPlaylist = false, loadRunning = false))
}
