package com.ipvio.desktop

import com.ipvio.stream.Kind
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SeriesAndSavedTest {
    private val sample = """
        #EXTM3U
        #EXTINF:-1 group-title="Series",My Show S01E02
        http://example.com/series/u/p/11.mkv
        #EXTINF:-1 group-title="Series",My Show S01E01
        http://example.com/series/u/p/10.mkv
        #EXTINF:-1 group-title="Series",My Show S02E01
        http://example.com/series/u/p/12.mkv
    """.trimIndent()

    @Test
    fun episodesOfAListSeriesComeInOrder() {
        val series = PlaylistSource.parse(sample).filter { it.kind == Kind.SERIES }
        assertEquals(1, series.size)
        assertEquals(1, PlaylistSource.filter(PlaylistSource.parse(sample), Kind.SERIES, "my show").size)
        val eps = runBlocking { SeriesSource.episodes(series[0]) }!!
        assertEquals(listOf(1 to 1, 1 to 2, 2 to 1), eps.map { it.season to it.num })
        assertEquals("S01E02", SeriesSource.label(eps[1]).take(6))
    }

    /** Stand-in for Windows DPAPI: reverses the bytes, so a file written with it is not readable as text. */
    private object Reverse : SavedLists.Protector {
        override fun protect(data: ByteArray) = data.reversedArray()
        override fun unprotect(data: ByteArray) = data.reversedArray()
    }

    @Test
    fun savedLoginsSurviveAProtectedRoundTrip() {
        val f = File.createTempFile("lists", ".dat")
        try {
            val l = listOf(SavedLists.Saved("a", SavedLists.M3U, "http://x/a.m3u?pass=secret"), SavedLists.Saved("b", SavedLists.STALKER, "stalker:http://p/c/#mac=00:1A:79:12:34:56"))
            assertTrue(SavedLists.write(l, f, Reverse))
            assertFalse(f.readText().contains("secret"))
            assertEquals(l, SavedLists.read(f, Reverse))
        } finally { f.delete() }
    }

    @Test
    fun nothingIsWrittenWithoutProtection() {
        val f = File.createTempFile("lists", ".dat"); f.delete()
        assertFalse(SavedLists.write(listOf(SavedLists.Saved("a", SavedLists.M3U, "http://x")), f, null))
        assertFalse(f.exists())
        assertTrue(SavedLists.read(f, null).isEmpty())
    }

    @Test
    fun upsertKeepsTheNewestFirstWithoutDuplicates() {
        val a = SavedLists.Saved("a", SavedLists.M3U, "http://x/a")
        val b = SavedLists.Saved("b", SavedLists.M3U, "http://x/b")
        assertEquals(listOf(a, b), SavedLists.upsert(listOf(b), a))
        assertEquals(listOf("other", "a"), SavedLists.upsert(listOf(b, a), b.copy(name = "other")).map { it.name })
        assertEquals(2, SavedLists.upsert(listOf(a, b), a).size)
        assertEquals("host.example (Stalker)", SavedLists.nameFor(SavedLists.STALKER, "stalker:http://host.example/c/#mac=00:1A:79:12:34:56"))
        assertEquals("host.example", SavedLists.nameFor(SavedLists.M3U, "http://host.example/list.m3u"))
    }

    @Test
    fun brokenSavedDataGivesAnEmptyList() {
        assertTrue(SavedLists.decode("not json").isEmpty())
        assertTrue(SavedLists.decode("[{\"n\":\"x\",\"k\":\"m3u\",\"v\":\"\"}]").isEmpty())
    }
}
