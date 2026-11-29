package com.ipvio.desktop

import com.ipvio.stream.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlaylistSourceTest {
    private val sample = """
        #EXTM3U
        #EXTINF:-1 tvg-id="bnt1" group-title="News",BNT 1
        http://example.com/live/u/p/1.ts
        #EXTINF:-1 group-title="Movies",Some Film (2020)
        http://example.com/movie/u/p/2.mp4
    """.trimIndent()

    @Test
    fun m3uTextIsParsedWithTheSharedParser() {
        val items = PlaylistSource.parse(sample)
        assertEquals(2, items.size)
        assertEquals(1, PlaylistSource.filter(items, Kind.LIVE, "").size)
        assertEquals(1, PlaylistSource.filter(items, Kind.MOVIE, "").size)
    }

    @Test
    fun filterMatchesTitleIgnoringCaseAndKind() {
        val items = PlaylistSource.parse(sample)
        assertEquals(1, PlaylistSource.filter(items, Kind.LIVE, "bnt").size)
        assertEquals(0, PlaylistSource.filter(items, Kind.LIVE, "film").size)
        assertEquals(0, PlaylistSource.filter(items, Kind.LIVE, "nothing").size)
    }

    @Test
    fun addressesAreTellApartFromFilePaths() {
        assertTrue(PlaylistSource.isUrl(" https://x.example/list.m3u "))
        assertTrue(PlaylistSource.isUrl("HTTP://x.example/a"))
        assertTrue(!PlaylistSource.isUrl("C:\\lists\\a.m3u"))
    }

    @Test
    fun vlcFolderIsTheFirstOneWithLibvlc() {
        val a = File.createTempFile("vlc", "").let { it.delete(); it.mkdirs(); it }
        val b = File.createTempFile("vlc", "").let { it.delete(); it.mkdirs(); it }
        try {
            File(b, "libvlc.dll").writeText("x")
            assertEquals(b, VlcLocator.find(listOf(a, b)))
            assertNull(VlcLocator.find(listOf(a)))
            assertEquals(listOf(File("e"), File("r", "vlc"), File("u", "vlc")), VlcLocator.candidates("e", "r", "u"))
            assertEquals(emptyList<File>(), VlcLocator.candidates(null, " ", ""))
        } finally { a.deleteRecursively(); b.deleteRecursively() }
    }
}
