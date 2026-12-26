package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import kotlin.random.Random

/** T-581 (S5-09, S5-15, the state file): the portal title index gives the same answers with less memory, reading and writing. */
class CatalogIndexReadLogicTest {
    @get:Rule val dir = TemporaryFolder()

    private class Counting(i: InputStream) : FilterInputStream(i) {
        var bytes = 0L
        var closed = false
        override fun read() = super.read().also { if (it >= 0) bytes++ }
        override fun read(b: ByteArray, off: Int, len: Int) = super.read(b, off, len).also { if (it > 0) bytes += it }
        override fun close() { closed = true; super.close() }
    }

    private fun row(id: String, cat: String, name: String) =
        CatalogIndexLogic.Row(id, "vod", cat, "2020", "1", name, "#EXTINF:-1 group-title=\"C$cat\",$name\nhttp://h/$cat/$id/${id.hashCode() * 7919L}")

    /** An index of several blocks, as the app writes it; ids repeat across categories, some lines are broken. */
    private fun index(n: Int): File {
        val f = File(dir.root, "index$n.gz")
        val out = CatalogIndexFileLogic(f)
        val r = Random(7)
        (0 until n).chunked(280).forEach { part ->
            assertTrue(out.append(part.asSequence().map { i ->
                if (i % 97 == 0) "broken\tvod\t1\t\t\tThe broken $i" else
                    CatalogIndexLogic.encode(row((r.nextInt(n)).toString(), (i % 40).toString(), (if (i % 3 == 0) "The Title " else "Titel ") + i))
            }))
        }
        return f
    }

    /** The search as it was before T-581: it always went through the whole file. */
    private fun oldFind(f: File, text: String): String {
        val sb = StringBuilder(); val seen = HashSet<String>(); var n = 0
        CatalogIndexReadLogic.lines(f.inputStream()) { l ->
            if (n < CatalogIndexLogic.FIND_MAX && CatalogIndexLogic.matches(l.split('\t', limit = 7).getOrNull(5) ?: "", text)) {
                CatalogIndexLogic.decode(l)?.let { row -> if (seen.add(row.id)) { sb.append(row.entry).append('\n'); n++ } }
            }
            true
        }
        return sb.toString()
    }

    @Test fun findGivesTheSameTitlesAsBefore() {
        val f = index(30_000)
        for (q in listOf("the", "THE TITLE 2", "titel 29", "titel 29999", "xqzv", " ", "", "broken"))
            assertEquals("search \"$q\"", oldFind(f, q), CatalogIndexReadLogic.find(q) { CatalogIndexReadLogic.lines(f.inputStream(), it) })
    }

    @Test fun findStopsReadingAtTheLimit() {
        val f = index(30_000)
        val i = Counting(f.inputStream())
        val got = CatalogIndexReadLogic.find("title") { CatalogIndexReadLogic.lines(i, it) }
        assertEquals(CatalogIndexLogic.FIND_MAX * 2, got.trim().lines().size)
        assertTrue("${i.bytes} of ${f.length()} bytes read", i.bytes < f.length() / 2)
        assertTrue(i.closed)
    }

    @Test fun aReadErrorIsThrownAndTheFileIsClosed() {
        val f = File(dir.root, "no.gz").apply { writeText("no gzip file") }
        val i = Counting(f.inputStream())
        try { CatalogIndexReadLogic.lines(i) { true }; fail("no error") } catch (e: IOException) { }
        assertTrue(i.closed)
    }

    @Test fun knownIdsAnswerAsTheTextsDid() {
        val odd = listOf("", "0", "-0", "-5", "+5", "5", "007", "7", " 7", "7 ", "a1", "tt0111161", "1.0", "9223372036854775807", "9223372036854775808", "99999999999999999999", "\u0663", "3")
        val r = Random(3)
        val ids = CatalogIndexReadLogic.KnownIds()
        val texts = HashSet<String>()
        fun add(cat: String, id: String) { ids.add(cat, id); texts.add(cat + "\t" + id) }
        for (i in odd.indices step 2) add("vod\t1", odd[i])
        repeat(60_000) { add((if (it % 2 == 0) "vod\t" else "series\t") + r.nextInt(30), r.nextInt(80_000).toString()) }
        for (cat in listOf("vod\t1", "series\t1", "vod\t999", "vod")) for (id in odd) assertEquals("$cat $id", cat + "\t" + id in texts, ids.has(cat, id))
        repeat(20_000) {
            val cat = (if (it % 2 == 0) "vod\t" else "series\t") + r.nextInt(32); val id = r.nextInt(80_000).toString()
            assertEquals("$cat $id", cat + "\t" + id in texts, ids.has(cat, id))
        }
        ids.clear()
        assertFalse(ids.has("vod\t1", "0"))
    }

    private val cats = listOf(CatalogIndexLogic.CatState("vod", "1", "A", next = 4, pages = 9), CatalogIndexLogic.CatState("series", "2", "B", done = true))

    @Test fun theStateIsWrittenOnlyWhenItChanged() {
        val written = ArrayList<String>()
        val s = CatalogIndexReadLogic.StateFile { written += it }
        repeat(500) { s.save(cats, 100) }
        assertEquals(listOf(CatalogIndexLogic.encodeState(cats, 100)), written)
        repeat(5) { s.save(cats.map { it.copy() }, 100) }   // an equal list is no change
        assertEquals(1, written.size)
        s.save(cats, 200)
        val next = cats.map { if (it.id == "1") it.copy(next = 5) else it }
        s.save(next, 200); s.save(next, 200)
        s.save(cats, 200)   // back again is a change too
        assertEquals(listOf(100L to cats, 200L to cats, 200L to next, 200L to cats).map { CatalogIndexLogic.encodeState(it.second, it.first) }, written)
    }

    @Test fun aFailedWriteOfTheStateIsRepeated() {
        var room = false
        val written = ArrayList<String>()
        val s = CatalogIndexReadLogic.StateFile { if (!room) throw IOException("No space left on device"); written += it }
        repeat(2) { assertTrue(runCatching { s.save(cats, 100) }.isFailure) }
        room = true
        s.save(cats, 100)
        assertEquals(1, written.size)
        // The write of another state failed: what is in the file is not known, so the earlier one is written again as well
        room = false
        assertTrue(runCatching { s.save(cats, 200) }.isFailure)
        room = true
        s.save(cats, 100)
        assertEquals(2, written.size)
    }

    // T-645: trending titles in the names of the portal
    private fun hits(titles: Set<String>, vararg names: String) =
        CatalogIndexReadLogic.TitleNames(titles).let { t -> names.filter { t.anyIn(it) } }

    @Test fun aTrendingTitleIsFoundWithLanguageYearAndQualityAroundIt() {
        val names = arrayOf("EN - Dune: Part Two (2024) 4K", "|DE| DUNE PART TWO", "Dune.Part.Two", "Dune: Part Two")
        assertEquals(names.toList(), hits(setOf("duneparttwo"), *names))
        assertEquals(listOf("KR - \uAE30\uC0DD\uCDA9 (2019)"), hits(setOf("\uAE30\uC0DD\uCDA9"), "KR - \uAE30\uC0DD\uCDA9 (2019)", "Parasite"))
    }

    @Test fun aTrendingTitleInsideAWordIsNotFound() {
        assertEquals(listOf("It (2017)", "EN | It"), hits(setOf("it"), "It (2017)", "Titanic", "EN | It", "Exit", "Italy"))
        assertEquals(listOf("M (1931)"), hits(setOf("m"), "M (1931)", "Mandy", "Alarm"))
        assertEquals(emptyList<String>(), hits(setOf("dune"), "Dunes", "", "---", "Sand-dunen"))
        assertEquals(emptyList<String>(), hits(emptySet(), "Dune"))
        assertEquals(emptyList<String>(), hits(setOf(""), "Dune", ""))
    }

    @Test fun findTitlesGivesEachTitleOnceAndStopsAtTheLimit() {
        val f = File(dir.root, "trend.gz")
        val rows = listOf(row("1", "a", "EN - Dune (2021)"), row("1", "b", "EN - Dune (2021)"), row("2", "a", "Other"), row("3", "a", "Dune 4K"))
        assertTrue(CatalogIndexFileLogic(f).append(rows.asSequence().map(CatalogIndexLogic::encode)))
        fun find(max: Int) = CatalogIndexReadLogic.findTitles(CatalogIndexReadLogic.TitleNames(setOf("dune")), max) { CatalogIndexReadLogic.lines(f.inputStream(), it) }
        assertEquals(listOf(rows[0], rows[3]).joinToString("") { it.entry + "\n" }, find(100))
        assertEquals(rows[0].entry + "\n", find(1))
        assertEquals("", find(0))
    }
}
