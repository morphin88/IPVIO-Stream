package com.ipvio.stream

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The four keys belong to adding a playlist; every other wait is the small circle, which appears only after a moment. */
class LoadingSignSourceTest {
    private val sources = File("src/main/java/com/ipvio/stream").listFiles { f -> f.name.endsWith(".kt") }!!.toList()

    @Test
    fun theKeysAreUsedOnlyWhileAPlaylistIsAdded() {
        assertTrue(sources.isNotEmpty())
        val direct = sources.filter { f -> f.name != "LoadKeys.kt" && f.readText().contains("KeyLoader(h") }.map { it.name }
        assertEquals(listOf("LoadingOverlay.kt"), direct)
    }

    @Test
    fun aShortWaitShowsNoSign() {
        assertTrue(LoadingWaitLogic.SHOW_AFTER_MS >= 250)
        assertTrue(LoadingWaitLogic.PLAYER_SHOW_AFTER_MS >= LoadingWaitLogic.SHOW_AFTER_MS)
    }
}
