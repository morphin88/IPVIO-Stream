package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * T-108 (F22): a parse that moves its episodes to an [EpisodeSpill] (from the start, or in the middle when the memory guard
 * asks) gives exactly the same titles, in the same order, with the same episodes and variants as a parse in memory.
 */
class EpisodeSpillTest {
    private fun gen(seed: Int, n: Int, placeholders: Boolean): String {
        val rnd = Random(seed)
        val names = (1..n / 8).map { "Show " + ('a' + rnd.nextInt(26)) + rnd.nextInt(30) }
        val groups = listOf("DE | Serien", "EN | Series", "TR | Diziler", "DE | Kids")
        val q = listOf("", " HD", " 4K", " FHD")
        val sb = StringBuilder("#EXTM3U\n")
        repeat(n) { i ->
            val g = groups[rnd.nextInt(groups.size)]
            when (rnd.nextInt(6)) {
                0 -> sb.append("#EXTINF:-1 group-title=\"$g\",Channel $i\nhttp://h/live/u/p/$i.ts\n")
                1 -> sb.append("#EXTINF:-1 group-title=\"$g\",Movie $i (2012)\nhttp://h/movie/u/p/$i.mp4\n")
                else -> {
                    val name = names[rnd.nextInt(names.size)] + (if (rnd.nextInt(10) == 0) " (2004)" else "")
                    val ext = if (placeholders) "xtser" else "mkv"
                    sb.append("#EXTINF:-1 tvg-logo=\"http://img/$i.jpg\" group-title=\"$g\",$name S0${1 + rnd.nextInt(3)}E0${1 + rnd.nextInt(9)}${q[rnd.nextInt(q.size)]}\nhttp://h/series/u/p/$i.$ext\n")
                }
            }
        }
        return sb.toString()
    }

    private fun sig(i: Item) = listOf(i.id, i.kind, i.title, i.year, i.url, i.logo, i.group, i.lang, i.quality,
        i.episodes.map { e -> "${e.season}x${e.num} ${e.title} ${e.url} ${e.quality} " + e.variants.joinToString { "${it.url}|${it.label}|${it.quality}|${it.lang}" } }).toString()

    private fun parse(text: String, hidden: Set<String>, allLangs: Boolean, spill: SpillCtl?, flushAt: Set<Int> = emptySet()): List<String> {
        val got = ArrayList<Item>()
        var calls = 0
        val check: () -> Unit = { if (spill != null && ++calls in flushAt) spill.want = true }
        M3uParser.parseLines(text.lineSequence(), hidden, check, keep = { false }, allLangs = allLangs, spill = spill, sink = { got.add(it) })
        return got.map(::sig)
    }

    @Test
    fun spilledParseEqualsParseInMemory() {
        for (seed in 1..6) for (ph in listOf(false, true)) {
            val text = gen(seed, 9_000, ph)
            for ((hidden, all) in listOf(emptySet<String>() to false, setOf("tr") to true, setOf("de") to false)) {
                val want = parse(text, hidden, all, null)
                // once (the check runs every 2,000 entries)
                val s1 = MemorySpill()
                val c1 = SpillCtl { s1 }
                assertEquals("$seed $ph $hidden once", want, parse(text, hidden, all, c1, setOf(1)))
                assertTrue(s1.closed)
                assertEquals(1, c1.flushes)
                // several times, with episodes collected in between
                val s2 = MemorySpill()
                val c2 = SpillCtl { s2 }
                assertEquals("$seed $ph $hidden several", want, parse(text, hidden, all, c2, setOf(1, 2, 4)))
                assertTrue(c2.moved > 0)
                assertEquals(3, c2.flushes)
                assertTrue(s2.closed)
                // F23: also while the series are built at the end (the guard runs every 200 series there)
                val s3 = MemorySpill()
                val c3 = SpillCtl { s3 }
                assertEquals("$seed $ph $hidden end", want, parse(text, hidden, all, c3, (1..400).toSet()))
                assertTrue(c3.flushes > 4)
            }
        }
    }

    @Test
    fun blockCodecRoundTrip() {
        val eps = listOf(EpisodeSpill.Ep(1, 2, "http://h/ü/1.mkv", "DE · HD", "HD", "DE"), EpisodeSpill.Ep(300, 70000, "", "", null, null))
        val out = ArrayList<EpisodeSpill.Ep>()
        EpisodeSpill.decode(EpisodeSpill.encode(eps), out)
        assertEquals(eps.map { listOf(it.season, it.num, it.url, it.label, it.q, it.lang) }, out.map { listOf(it.season, it.num, it.url, it.label, it.q, it.lang) })
    }

    @Test
    fun withoutSpillNothingChanges() {
        val text = gen(3, 3_000, false)
        val a = M3uParser.parseLines(text.lineSequence()).items.map(::sig)
        val c = SpillCtl { MemorySpill() }   // never asked for
        val b = ArrayList<Item>()
        M3uParser.parseLines(text.lineSequence(), emptySet(), null, keep = { false }, spill = c, sink = { b.add(it) })
        assertEquals(a, b.map(::sig))
        assertEquals(0L, c.moved)
    }
}
