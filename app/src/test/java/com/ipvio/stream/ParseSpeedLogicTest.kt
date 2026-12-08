package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

/**
 * T-108 (F58): the faster season/episode match, video file check and cross-language record of the playlist parser give
 * exactly the results of the forms they replace (kept here as the reference).
 */
class ParseSpeedLogicTest {
    private val oldSe = Regex("""^(.*?)[\s._-]*[Ss](\d{1,2})[\s._-]*[Ee](\d{1,4})""")

    private fun oldIsVideoFile(url: String): Boolean {
        var i = url.indexOf('.')
        while (i >= 0) {
            val end = i + 4
            if (end <= url.length && (end == url.length || url[end] == '?') &&
                (url.regionMatches(i + 1, "mp4", 0, 3, ignoreCase = true) ||
                    url.regionMatches(i + 1, "mkv", 0, 3, ignoreCase = true) ||
                    url.regionMatches(i + 1, "avi", 0, 3, ignoreCase = true))) return true
            i = url.indexOf('.', i + 1)
        }
        return false
    }

    private fun same(name: String) {
        val old = oldSe.find(name)?.groupValues
        assertEquals("'$name'", old, M3uParser.seMatch(name)?.groupValues)
    }

    @Test
    fun episodeMatchEqualsTheOldPattern() {
        val names = listOf(
            "DE: The Show S01 E05", "Show S01E05", "show s1e1", "Show.S01.E02.German", "Show_S01_E02", "Show - S01 - E002",
            "S01E01 Pilot", "s01e01", "SS01E01", "Show S123E01", "Show S12 E12345", "Show S1E", "Show S E1", "Show S01 x E02",
            "Show S01  -  E1050", "Show\tS01\tE01", "Show\u00A0S01\u00A0E01", "Show\u2003S01E01", "Show S٠١E٠٢", "Show S0١ E02",
            "Sons S01E01", "Season 1 S02E03", "Mars 2 S1 E2", "S", "S1", "S1E", "", "  S01E01", "-._S01E01", "Show S01. E02",
            "Show S01E01 S02E03", "Show 1S01E01", "Sx1 S2E3", "S01\u0085E02", "Show S𝟎1E1", "Show S01E𝟏", "x s9e9999 y",
            // a line break character before the numbers: the old pattern's `.` stops there (no match); after them it matches
            "Sh\u2028ow S01E01", "Show\u2028S01E01", "Show\u0085 S01E01", "Show S01E01\u2029x", "A\nB S1E1", "\rS01E01"
        )
        for (n in names) same(n)
        val r = Random(4)
        // (no \u000B or \u000C: Java's `.` takes them, Android's does not, and the new match follows Android)
        val alphabet = "SsEe0123456789 ._-ab\tx\u00A0\u0663\u2028\n"
        repeat(20_000) { same(String(CharArray(r.nextInt(14)) { alphabet[r.nextInt(alphabet.length)] })) }
    }

    @Test
    fun videoFileCheckEqualsTheOldLoop() {
        val urls = listOf(
            "http://h.example:8080/movie/u/p/1.mkv", "http://h.example/series/u/p/2.MP4", "http://h.example/a.avi?token=1",
            "http://h.example/a.mkv?x?y", "http://h.example/a.mkv.ts", "http://h.example/live/u/p/3.ts", "http://h.example/3",
            ".mp4", "mp4", "a.mp", ".mkv?", "?.mkv", "a.Mkv?b.mp4", "http://h.example/a.mp4/b", "a.avix", "", "?", "...."
        )
        for (u in urls) assertEquals(u, oldIsVideoFile(u), M3uParser.isVideoFile(u))
        val r = Random(8)
        val parts = listOf(".", "?", "mp4", "MKV", "avi", "a", "/", "x.y")
        repeat(20_000) {
            val u = List(r.nextInt(7)) { parts[r.nextInt(parts.size)] }.joinToString("")
            assertEquals(u, oldIsVideoFile(u), M3uParser.isVideoFile(u))
        }
    }

    @Test
    fun crossLanguageRecordIgnoresOnlyRepeatedPairs() {
        // F58: the same name and language again (episode lines of one series) changes nothing; every other pair counts
        val r = Random(2)
        val names = listOf("dark", "lost", "king", "star")
        val langs = listOf("DE", "EN", "AR")
        val pairs = List(5_000) { names[r.nextInt(names.size)] to langs[r.nextInt(langs.size)] }
        val fast = CatalogModeLogic.Cross()
        val reference = CatalogModeLogic.Cross()
        for (p in pairs) {
            fast.add(p.first, p.second)
            reference.add(String(p.first.toCharArray()), String(p.second.toCharArray()))   // new objects every time: no shortcut
        }
        assertEquals(reference.sets()?.toSet(), fast.sets()?.toSet())
        // a repeat of an earlier pair after another one is still recorded once (no change)
        val c = CatalogModeLogic.Cross()
        c.add("dark", "DE"); c.add("dark", "DE"); c.add("dark", "EN"); c.add("dark", "DE")
        assertEquals(setOf(setOf("DE", "EN")), c.sets()?.toSet())
    }
}
