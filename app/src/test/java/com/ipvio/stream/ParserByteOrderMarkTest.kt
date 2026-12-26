package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.InputStreamReader

/** T-572 (S5-07): a playlist file that begins with a byte order mark (U+FEFF) is read like the same file without it. */
class ParserByteOrderMarkTest {
    private val head = "#EXTM3U url-tvg=\"http://g/guide.xml\" catchup=\"append\" catchup-days=\"3\" catchup-source=\"?utc={utc}\""
    private val list = "#EXTINF:-1 group-title=\"News\",One\nhttp://h/live/u/p/1.ts\n#EXTINF:-1 group-title=\"Films\",Two (2001)\nhttp://h/movie/u/p/2.mp4\n"

    private fun read(text: String): ParsedPlaylist =
        M3uParser.parseStream(InputStreamReader(ByteArrayInputStream(text.toByteArray(Charsets.UTF_8)), Charsets.UTF_8))

    private fun same(plain: String, marked: String) {
        val a = read(plain)
        val b = read(marked)
        assertEquals(a.items, b.items)
        assertEquals(a.epgUrls, b.epgUrls)
        assertEquals(a.catchup, b.catchup)
        assertEquals(a.report.entries, b.report.entries)
    }

    @Test fun headerBehindTheMarkGivesGuideAndArchive() {
        val p = read("\uFEFF$head\n$list")
        assertEquals(listOf("http://g/guide.xml"), p.epgUrls)
        assertEquals(1, p.catchup.size)
        assertEquals(2, p.items.size)
        for (eol in listOf("\n", "\r\n")) same("$head\n$list".replace("\n", eol), "\uFEFF$head\n$list".replace("\n", eol))
        same("  $head\n$list", "\uFEFF  $head\n$list")
    }

    @Test fun firstChannelOfAListWithoutHeaderIsKept() {
        assertEquals(listOf("One", "Two"), read("\uFEFF$list").items.map { it.title })
        same(list, "\uFEFF$list")
        assertEquals(2, M3uParser.scanStream("\uFEFF$list".reader()).entries)
        assertEquals(2, M3uParser.scanCategories("\uFEFF$list".reader()).size)
    }

    @Test fun onlyTheVeryFirstCharacterCounts() {
        assertTrue(read("\n\uFEFF$head\n$list").epgUrls.isEmpty())
        val inside = "$head\n\uFEFF$list"
        assertEquals(OldM3uParser.parseLines(inside.lineSequence()).items, read(inside).items)
        assertTrue(read("\uFEFF").items.isEmpty())
        assertTrue(read("").items.isEmpty())
    }
}
