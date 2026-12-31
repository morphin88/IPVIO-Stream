package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.StringReader
import kotlin.random.Random

/**
 * T-572: the playlist parser gives exactly the same result as before ([OldM3uParser], a copy) on large generated playlists: every
 * title with id, name, year, address, order, grouping, episodes and sources, the guide addresses, archive details, counts and the
 * load report, also with hidden languages, in database mode and with episodes moved to device storage.
 */
class ParserSameOutputTest {
    private val groups = listOf(
        "DE | Serien", "EN | Series", "TR | Diziler", "DE | Kino", "EN | Movies 4K", "Sports HD", "Sport, live", "", " ", "VOD", "NETFLIX DE", "NETFLIX EN",
        "日本", "Kids \uD83D\uDE00"
    )
    private val quality = listOf("", "", "", " HD", " 4K", " FHD", " UHD HEVC", " 1080p", " GERMAN")
    private val brackets = listOf("", "", "", " (2004)", " [2019]", " (UK)", " (US)", " (abc)")
    private val prefixes = listOf("", "", "DE: ", "EN | ", "TR| ", "┃DE┃ ", "DE - ")
    private val words = listOf("Dark", "The Office", "Straße", "One Piece", "Show", "Amélie", "Ünal", "密码", "A.B-C", "S1", "Season", "x")
    private val oddLines = listOf(
        "", "   ", "#", "#EXTINF", "#EXTINF:-1", "#EXTM3U url-tvg=\"http://second/head.xml\"", "# comment", "no address", "\t", "<html>", "#EXTINF:-1,Without address",
        "http://h/alone.ts", "\uFEFF#EXTINF:-1,Mark inside the list", "\uFEFF", "http://h/x\uFEFF.ts", "#EXTGRP:", "#extgrp:Lower", "#KODIPROP:x=y"
    )
    private val headers = listOf(
        "#EXTM3U", "#EXTM3U url-tvg=\"http://g/a.xml,http://g/b.xml.gz\" x-tvg-url=\"http://g/c.xml\"",
        "  #EXTM3U catchup=\"append\" catchup-days=\"3\" catchup-source=\"?utc={utc}\"", "", "#EXTINF:-1,First without header\nhttp://h/live/u/p/0.ts", "http://h/first.ts"
    )

    /** About [n] entries, with every kind of line a list can have. */
    private fun playlist(seed: Int, n: Int, eol: String, placeholders: Boolean): String {
        val r = Random(seed)
        fun <T> pick(l: List<T>): T = l[r.nextInt(l.size)]
        val names = List(n / 10) { pick(prefixes) + pick(words) + " " + r.nextInt(n / 20) + pick(brackets) }
        val sb = StringBuilder(n * 130).append(headers[seed % headers.size]).append(eol)
        repeat(n) { i ->
            if (r.nextInt(25) == 0) sb.append(pick(oddLines)).append(eol)
            if (r.nextInt(12) == 0) sb.append("#EXTVLCOPT:http-user-agent=Agent ").append(r.nextInt(4)).append(eol)
            if (r.nextInt(30) == 0) sb.append("#EXTGRP:").append(pick(groups)).append(eol)
            sb.append("#EXTINF:-1")
            if (r.nextInt(8) != 0) sb.append(" group-title=\"").append(pick(groups)).append('"')
            if (r.nextInt(2) == 0) sb.append(" tvg-logo=\"http://img/").append(i).append(".jpg\"")
            if (r.nextInt(4) == 0) sb.append(" tvg-id=\"id.").append(i).append('"')
            if (r.nextInt(4) == 0) sb.append(" added=\"").append(1_700_000_000 + r.nextInt(9999)).append("\" tmdb=\"").append(r.nextInt(5000)).append('"')
            if (r.nextInt(9) == 0) sb.append(" catchup=\"xc\" catchup-days=\"").append(r.nextInt(9)).append('"')
            when (r.nextInt(10)) {
                0, 1 -> sb.append(',').append(pick(prefixes)).append("Channel ").append(i).append(pick(quality)).append(eol).append("http://h:80/live/u/p/").append(i).append(".ts")
                2 -> sb.append(",##### ").append(pick(groups)).append(" #####").append(eol).append("http://h/live/u/p/").append(i).append(".ts")
                3, 4 -> sb.append(',').append(pick(prefixes)).append("Movie, ").append(pick(words)).append(' ').append(i).append(pick(brackets)).append(pick(quality)).append(eol)
                    .append("http://h/movie/u/p/").append(i).append(".mp4").append(if (r.nextInt(9) == 0) "|User-Agent=x" else "")
                5 -> if (placeholders) sb.append(',').append(pick(names)).append(if (r.nextInt(5) == 0) " S0${1 + r.nextInt(4)}" else "").append(" S01E01").append(eol)
                    .append(if (r.nextBoolean()) "http://h/series/u/p/$i.xtser" else "stalker://portal/series/$i:ü")
                else sb.append(',').append(pick(names)).append(eol).append("http://h/series/u/p/").append(i).append(".mkv")
                else -> sb.append(',').append(pick(names)).append(" S").append(1 + r.nextInt(3)).append("E").append(1 + r.nextInt(12)).append(pick(quality)).append(eol)
                    .append(if (r.nextInt(20) == 0) "http://other$i/x/ü$i.mkv" else "http://h/series/u/p/$i.mkv")
            }
            sb.append(eol)
        }
        return sb.toString()
    }

    /** Everything [Item] and its episodes hold (also what their equality leaves out). */
    private fun text(i: Item): String = i.toString() + i.mk + i.episodes.javaClass.simpleName + seasonCount(i)

    private fun sameResult(what: String, old: ParsedPlaylist, new: ParsedPlaylist) {
        assertEquals(what, old.items.size, new.items.size)
        for (k in old.items.indices) assertEquals("$what, title $k", text(old.items[k]), text(new.items[k]))
        assertEquals(what, old.epgUrls, new.epgUrls)
        assertEquals(what, old.counts, new.counts)
        assertEquals(what, old.bytes, new.bytes)
        assertEquals(what, old.catchup, new.catchup)
        assertEquals(what, old.cross?.toSet(), new.cross?.toSet())
        fun r(p: ParseReport) = listOf(p.entries, p.separators, p.hiddenLang, p.hiddenMode + p.leftOut, p.episodes)
        assertEquals(what, r(old.report), r(new.report))
        assertEquals(what, OldM3uParser.lastSeasonJoins, M3uParser.lastSeasonJoins)
    }

    private fun compare(what: String, text: String, hidden: Set<String>, allLangs: Boolean, moveAt: Set<Int>?) {
        val oldSunk = ArrayList<Item>()
        val newSunk = ArrayList<Item>()
        val oldSpill = moveAt?.let { SpillCtl { MemorySpill() } }
        val newSpill = moveAt?.let { SpillCtl { MemorySpill() } }
        var oldChecks = 0
        var newChecks = 0
        val old = OldM3uParser.parseLines(text.lineSequence(), hidden, { if (++oldChecks in moveAt.orEmpty()) oldSpill!!.want = true }, null, allLangs, oldSpill) { oldSunk.add(it) }
        val new = M3uParser.parseLines(text.lineSequence(), hidden, { if (++newChecks in moveAt.orEmpty()) newSpill!!.want = true }, null, allLangs, newSpill) { newSunk.add(it) }
        sameResult(what, old, new)
        assertEquals(what, oldSunk.map(::text), newSunk.map(::text))
        assertEquals("$what: the check runs as often as before", oldChecks, newChecks)
        assertEquals(what, oldSpill?.moved, newSpill?.moved)
    }

    @Test fun largePlaylistsGiveTheSameTitles() {
        for (seed in 0..5) for (ph in listOf(false, true)) {
            val text = playlist(seed, 12_000, if (seed % 2 == 0) "\n" else "\r\n", ph)
            val what = "playlist $seed, placeholders $ph"
            compare(what, text, emptySet(), false, null)
            compare("$what, hidden", text, setOf("tr", "de", LangTagLogic.MERGE_SEASONS), false, null)
            compare("$what, database", text, setOf("en"), true, null)
            compare("$what, moved", text, setOf("en"), true, setOf(1, 2, 5))
        }
        compare("long playlist", playlist(7, 100_000, "\n", true), setOf("tr"), true, setOf(3, 20, 41))
    }

    @Test fun theQuickPassesCountTheSame() {
        for (seed in 0..5) {
            val text = playlist(seed, 20_000, "\n", seed % 2 == 0)
            var checks = 0
            val old = OldM3uParser.scanStream(StringReader(text)) { checks++ }
            val new = M3uParser.scanStream(StringReader(text)) { checks-- }
            assertEquals(old.counts, new.counts)
            assertEquals(old.bytes, new.bytes)
            assertEquals(old.entries, new.entries)
            assertEquals(OldM3uParser.scanCategories(StringReader(text)) { checks++ }.toString(), M3uParser.scanCategories(StringReader(text)) { checks-- }.toString())
            assertEquals(0, checks)
            assertTrue(old.entries > 19_000)
        }
    }
}
