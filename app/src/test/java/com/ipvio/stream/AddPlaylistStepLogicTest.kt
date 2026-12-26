package com.ipvio.stream

import com.ipvio.stream.AddPlaylistStepLogic.Back
import com.ipvio.stream.AddPlaylistStepLogic.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AddPlaylistStepLogicTest {
    @Test fun interruptedEntryOpensManualStep() {
        assertTrue(AddPlaylistStepLogic.startsManual(true))
        assertFalse(AddPlaylistStepLogic.startsManual(false))
        assertEquals(Step.MANUAL, AddPlaylistStepLogic.start(true))
        assertEquals(Step.WAYS, AddPlaylistStepLogic.start(false))
        // T-633: "Restore backup" on the start page wins over an interrupted entry
        assertEquals(Step.RESTORE, AddPlaylistStepLogic.start(false, restore = true))
        assertEquals(Step.RESTORE, AddPlaylistStepLogic.start(true, restore = true))
    }

    @Test fun manualAndRestoreStepsGoBackToStepOne() {
        for (canCancel in listOf(false, true)) {
            assertEquals(Back.TO_STEP_ONE, AddPlaylistStepLogic.back(Step.MANUAL, canCancel))
            assertEquals(Back.TO_STEP_ONE, AddPlaylistStepLogic.back(Step.RESTORE, canCancel))
        }
    }

    @Test fun stepOneBackCancelsOnlyWithAnExistingPlaylist() {
        assertEquals(Back.CANCEL, AddPlaylistStepLogic.back(Step.WAYS, canCancel = true))
        assertEquals(Back.NONE, AddPlaylistStepLogic.back(Step.WAYS, canCancel = false))
    }

    @Test fun goesOnOnlyWithTheSavedPlaylist() {
        val url = "http://server.example.invalid/list.m3u"
        assertTrue(AddPlaylistStepLogic.goesOn(url, url))
        assertFalse("another load held the store, the old list is still the main one", AddPlaylistStepLogic.goesOn("http://old.example.invalid/a.m3u", url))
        assertFalse(AddPlaylistStepLogic.goesOn(null, url))
        assertFalse(AddPlaylistStepLogic.goesOn(null, null))
    }

    @Test fun noPageBetweenTheLoadAndTheApp() {
        val dir = File("src/main/java/com/ipvio/stream").takeIf { it.exists() } ?: error("source not found")
        val screen = File(dir, "AddPlaylistScreen.kt").readText()
        // Every way that loads hands the loaded address to loaded(), which leaves the screen
        assertTrue(Regex("""PlaylistStore\.load\(ctx""").findAll(screen).count() == Regex("""loaded\([\w.]+\) \}|\) loaded\([\w.]+\)""").findAll(screen).count())
        assertTrue(screen.contains("onDone(firstPlaylist)"))
    }
}
