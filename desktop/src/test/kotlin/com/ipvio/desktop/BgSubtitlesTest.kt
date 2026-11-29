package com.ipvio.desktop

import com.ipvio.stream.Item
import com.ipvio.stream.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BgSubtitlesTest {
    private fun movie(title: String, year: Int? = null, url: String = "http://x/1.mkv") = Item("1", Kind.MOVIE, title, year, url, null, "g")

    @Test
    fun queryTakesTitleAndYearFromThePlaylistEntry() {
        val q = BgSubtitles.query(movie("Some Film (2020) 2160p WEB-DL"))
        assertEquals("Some Film", q.title)
        assertEquals(2020, q.year)
        assertTrue(q.release.contains("2160p"))
        assertTrue("bg" in q.langs)
    }

    @Test
    fun queryFallsBackToTheYearOfTheList() {
        assertEquals(2019, BgSubtitles.query(movie("Some Film", 2019)).year)
        assertEquals(2020, BgSubtitles.query(movie("Some Film (2020)", 2019)).year)
    }

    @Test
    fun localNameIsStablePerAddressAndKeepsOnlyTextFormats() {
        assertEquals(BgSubtitles.localName("http://x/1.mkv", "sub.srt"), BgSubtitles.localName("http://x/1.mkv", "sub.srt"))
        assertNotEquals(BgSubtitles.localName("http://x/1.mkv", "sub.srt"), BgSubtitles.localName("http://x/2.mkv", "sub.srt"))
        assertTrue(BgSubtitles.localName("u", "movie.ASS").endsWith(".ass"))
        assertTrue(BgSubtitles.localName("u", "movie.exe").endsWith(".srt"))
    }
}
