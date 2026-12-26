package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** T-460: "Customize Sports Hub" shows a marked value like the other studio pages (T-430). */
class SportHubPreviewTest {
    @Test fun previewSetsTheWholeArrangementAndGivesItBack() {
        val before = SportHubPrefs.layout()
        val trial = before.copy(density = SportHubLogic.Density.LARGE.id, start = SportHubLogic.Tab.LIVE.index, hidden = setOf(SportHubLogic.Tab.LEAGUES.index))
        SportHubPrefs.preview(trial)
        assertEquals(trial, SportHubPrefs.layout())
        SportHubPrefs.preview(before)
        assertEquals(before, SportHubPrefs.layout())
    }

    @Test fun densityAndStartTabOfferATrial() {
        val src = File("src/main/java/com/ipvio/stream/SportCustomize.kt").readText()
        assertEquals(2, Regex("trial = \\{ v, i -> v\\.copy\\(hub = ").findAll(src).count())
        assert(File("src/main/java/com/ipvio/stream/StudioValues.kt").readText().contains("SportHubPrefs.preview(hub)"))
    }
}
