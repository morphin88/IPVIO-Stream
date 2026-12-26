package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-572 (S5-10): a series starts with room for what it normally holds; any number of episodes still comes out complete and in order. */
class ParserSeriesRoomTest {
    private fun url(ph: Boolean, s: Int, e: Int) = if (ph) "http://h/series/u/p/${s * 1000 + e}.xtser" else "http://h/series/u/p/${s * 1000 + e}.mkv"

    @Test fun everyNumberOfEpisodesIsKept() {
        for (ph in listOf(true, false)) for (moved in listOf(false, true)) {
            // Series s has s episodes; the lines of all series are mixed
            val lines = ArrayList<String>()
            for (e in 1..70) for (s in e..70) { lines.add("#EXTINF:-1 group-title=\"A\",Show $s S01E${e.toString().padStart(2, '0')}"); lines.add(url(ph, s, e)) }
            val spill = if (moved) SpillCtl { MemorySpill() } else null
            val p = M3uParser.parseLines(lines.asSequence(), check = { spill?.want = true }, spill = spill)
            assertEquals((1..70).map { "Show $it" }, p.items.map { it.title })
            for (s in 1..70) assertEquals((1..s).map { url(ph, s, it) }, p.items[s - 1].episodes.map { it.url })
        }
    }

    /** Placeholders of several seasons joined into one show (#151) and long or non-ASCII addresses. */
    @Test fun placeholdersCanGrow() {
        val urls = (1..9).map { "stalker://portal/series/" + "ü".repeat(it * 20) + it }
        val lines = urls.flatMapIndexed { i, u -> listOf("#EXTINF:-1,Show S0${i + 1}E01", u) }
        assertEquals(urls, M3uParser.parseLines(lines.asSequence()).items.single().episodes.map { it.url })
        val joined = (1..9).flatMap { listOf("#EXTINF:-1,Show S0$it S01E01", "http://h/series/u/p/$it.xtser") }
        val one = M3uParser.parseLines(joined.asSequence(), setOf(LangTagLogic.MERGE_SEASONS)).items.single()
        assertEquals((1..9).toList(), one.episodes.map { it.season })
    }
}
