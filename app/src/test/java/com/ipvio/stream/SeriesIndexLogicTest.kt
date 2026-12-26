package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import kotlin.random.Random

/** T-545: the index of the provider's series list gives the same information as the comparison of every name before. */
class SeriesIndexLogicTest {

    /** A stored list; the information of entry p says "p", so two entries of one name stay apart. */
    private class Stored(private val names: List<String?>, private val brokenAt: Int = -1) {
        var opened = 0
        var entriesRead = 0
        var infosBuilt = 0

        fun open(): SeriesIndexLogic.Source {
            opened++
            return object : SeriesIndexLogic.Source {
                private var p = 0
                private fun take(): Int {
                    if (p == brokenAt) throw IOException("broken")
                    return p++
                }
                override fun hasNext() = p < names.size
                override fun skip() { take() }
                override fun entry(): SeriesIndexLogic.Entry {
                    val at = take()
                    entriesRead++
                    return SeriesIndexLogic.Entry(names[at]) { infosBuilt++; info(at) }
                }
                override fun close() {}
            }
        }
    }

    /** The comparison used before T-545: the first entry of the list for which sameName holds. */
    private fun before(names: List<String?>, title: String): String? {
        for ((p, n) in names.withIndex()) if (ProviderLogic.sameName(title, n)) return "$p"
        return null
    }

    private fun SeriesIndexLogic.plot(s: Stored, title: String): String? = find(title) { s.open() }?.plot

    private val words = listOf(
        "Dark", "The", "Office", "Game", "of", "Thrones", "Łódź", "Café", "Straße", "Strasse", "Rick", "&", "and", "Morty", "24",
        "1923", "Us", "US", "IT", "Among", "Stranger", "Things", "مسلسل", "Сериал", "東京", "Spider-Man", "S.W.A.T.", "M*A*S*H"
    )
    private val heads = listOf("", "", "", "DE - ", "DE: ", "|EN| ", "[FR] ", "(GER) ", "US| ", "XY - ", "4K-DE - ", "  ")
    private val tails = listOf("", "", "", " (US)", " [UK]", " (2019)", " 2022", " DE", " EN", " IT", "!", " ...", " 🎬")
    private val odd = listOf(null, "", "   ", "★★★", "---", "DE - ", "DE", "|DE|", "(US)", "&", "and", "ß", "ss", "ＡＢＣ")

    private fun name(r: Random): String =
        heads.random(r) + List(1 + r.nextInt(3)) { words.random(r) }.joinToString(" ") + tails.random(r)

    private fun list(r: Random, size: Int): List<String?> {
        val names = ArrayList<String?>(size)
        repeat(size) {
            names.add(
                when (r.nextInt(12)) {
                    0 -> odd.random(r)
                    1 -> names.randomOrNull(r)                    // the same name again
                    2 -> names.randomOrNull(r)?.uppercase()
                    3 -> "Unique ${r.nextInt(size)}"
                    else -> name(r)
                }
            )
        }
        return names
    }

    private fun title(r: Random, names: List<String?>): String = when (r.nextInt(8)) {
        0 -> name(r)
        1 -> names.random(r).orEmpty().lowercase()
        2 -> heads.random(r) + names.random(r).orEmpty()
        3 -> names.random(r).orEmpty() + tails.random(r)
        4 -> MatchLogic.searchTitle(names.random(r).orEmpty())
        5 -> odd.random(r).orEmpty()
        6 -> "Unique ${r.nextInt(names.size * 2)}"
        else -> names.random(r).orEmpty()
    }

    @Test fun sameInformationAsBeforeForDuplicateAndOddNames() {
        var found = 0
        var missed = 0
        for (seed in 1..6) {
            val r = Random(seed)
            val names = list(r, 400)
            val stored = Stored(names)
            var index = SeriesIndexLogic()
            repeat(700) { q ->
                if (q % 250 == 249) index = SeriesIndexLogic()   // a new download or a memory shortage
                val t = title(r, names)
                val expected = before(names, t)
                assertEquals("seed $seed, title '$t'", expected, index.plot(stored, t))
                if (expected == null) missed++ else found++
            }
        }
        assertTrue("$found found, $missed missed", found > 1000 && missed > 300)
    }

    @Test fun sixtyThousandSeriesAreComparedOnce() {
        val names = List(60_000) { "DE - Show number $it" } + "Show number 7" + null
        val stored = Stored(names)
        val index = SeriesIndexLogic()
        assertEquals("30000", index.plot(stored, "Show number 30000"))
        assertEquals("one pass over the list up to the match", 1, stored.opened)
        assertEquals(30_001, stored.entriesRead)
        assertEquals("7", index.plot(stored, "Show number 7"))     // the first of two, out of the index
        assertEquals("30000", index.plot(stored, "de - show NUMBER 30000!"))
        assertEquals("out of the index only the matching entry is read", 30_003, stored.entriesRead)
        assertEquals("59999", index.plot(stored, "EN - Show number 59999"))
        assertNull(index.plot(stored, "Another show"))
        assertEquals("every entry once, plus the two out of the index", names.size + 2, stored.entriesRead)
        assertEquals(names.size, index.size)
        val opened = stored.opened
        assertNull(index.plot(stored, "Yet another show"))
        assertEquals("the whole list is known: not opened again", opened, stored.opened)
        assertEquals("information is built for the matches only", 4, stored.infosBuilt)

        // After a memory shortage (also every press of Home) the index is new: the next series costs one pass again
        assertEquals("30000", SeriesIndexLogic().plot(stored, "Show number 30000"))
        assertEquals(opened + 1, stored.opened)
    }

    @Test fun twoNamesWithTheSameNumberStayApart() {
        // Two different names with one hash, so the number in the index points at the wrong entry
        val chars = ('a'..'z') + ('0'..'9')   // digits and letters lie far enough apart for equal String hashes
        val (x, y) = sequence {
            for (a in chars) for (b in chars) for (c in chars) yield("$a$b$c")
        }.groupBy { it.hashCode() }.values.first { it.size >= 2 }
        assertEquals(MatchLogic.norm(x).hashCode(), MatchLogic.norm(y).hashCode())
        assertTrue(!ProviderLogic.sameName(x, y))
        val names = listOf<String?>("Filler", x, "Filler two", y)
        val stored = Stored(names)
        val index = SeriesIndexLogic()
        assertEquals("3", index.plot(stored, y))                   // read for the first time, past the wrong entry
        assertEquals("1", index.plot(stored, x))
        assertEquals("3", index.plot(stored, y))                   // out of the index, the hint is wrong
        // The number is there, the series is not
        val other = Stored(listOf("Filler", x))
        val small = SeriesIndexLogic()
        assertNull(small.plot(other, y))
        assertNull(small.plot(other, y))
    }

    @Test fun aTitleWithoutLettersMatchesNothing() {
        val stored = Stored(listOf("★★★", "", null))
        assertNull(SeriesIndexLogic().plot(stored, "★★★"))
        assertNull(SeriesIndexLogic().plot(stored, ""))
        assertEquals(0, stored.opened)
    }

    @Test fun aBrokenListAnswersAsBefore() {
        val stored = Stored(listOf("A one", "B two", "C three", "D four", "E five"), brokenAt = 3)
        val index = SeriesIndexLogic()
        repeat(2) {
            assertEquals("1", index.plot(stored, "B two"))
            assertTrue(runCatching { index.plot(stored, "E five") }.exceptionOrNull() is IOException)
            assertTrue(runCatching { index.plot(stored, "Unknown") }.exceptionOrNull() is IOException)
            assertEquals("2", index.plot(stored, "C three"))
        }
        assertEquals(3, index.size)
    }

    private companion object {
        fun info(p: Int) = ProviderLogic.Info("$p", null, null, null, emptyList(), null, null, null)
    }
}
