package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-534: text of a kept place, and what "Watch now" on Home starts. */
class ResumeTextLogicTest {
    private fun item(id: String, kind: Kind = Kind.MOVIE) = Item(id, kind, "Movie $id", 2024, "http://x/$id", null, "Movies")
    private fun entry(id: String, pos: Long) = Entry(itemId = id, title = "Movie $id", url = "http://x/$id", pos = pos, dur = 600_000L, ts = 1L)

    @Test fun underAMinuteTheSecondsAreShown() {
        assertEquals("bei 31 Sek.", ResumeTextLogic.card(31_000))
        assertEquals("bei 59 Sek.", ResumeTextLogic.card(59_999))
        assertEquals("Fortsetzen · 35 Sek.", ResumeTextLogic.button(35_000))
        assertEquals("Fortsetzen · 0 Sek.", ResumeTextLogic.button(-5))
    }

    @Test fun fromAMinuteOnTheMinutesAreShownAsBefore() {
        assertEquals("bei 1 Min", ResumeTextLogic.card(60_000))
        assertEquals("Fortsetzen · 10 Min", ResumeTextLogic.button(10 * 60_000L + 59_000))
    }

    @Test fun watchNowGoesOnWithAStartedMovie() {
        val list = listOf(entry("a", 90_000), entry("b", 600_000))
        assertEquals(600_000L, ResumeTextLogic.startEntry(item("b"), list)?.pos)
    }

    @Test fun watchNowStartsAnythingElseAsBefore() {
        val list = listOf(entry("a", 90_000), entry("s", 90_000), entry("rec:1", 90_000), entry("z", 0))
        assertNull(ResumeTextLogic.startEntry(item("new"), list))
        assertNull(ResumeTextLogic.startEntry(item("s", Kind.SERIES), list))
        assertNull(ResumeTextLogic.startEntry(item("rec:1"), list))
        assertNull(ResumeTextLogic.startEntry(item("z"), list))
    }

    @Test fun theShortPlacesAreTranslated() {
        loadT534Texts()
        val i = I18nCore.CODES.indexOf("en")
        assertEquals("at 35 sec", I18nCore.translate("bei 35 Sek.", i))
        assertEquals("Resume · 35 sec", I18nCore.translate("Fortsetzen · 35 Sek.", i))
    }
}
