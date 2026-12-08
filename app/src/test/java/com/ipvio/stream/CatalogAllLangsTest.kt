package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * T-108 (F10): every language in the database. A parse with `allLangs` hands on the titles of hidden languages too; for every
 * language choice [CatalogModeLogic.servesChoice] accepts, the titles of the shown languages are exactly those of a normal
 * parse with that choice (same ids, titles, categories, episodes, order). The series grouping is the risky part: names that
 * exist in several languages.
 */
class CatalogAllLangsTest {
    private val groupsByLang = mapOf(
        "DE" to listOf("DE | Filme", "DE | Serien", "DE | Kids"),
        "EN" to listOf("EN | Movies", "EN | Series"),
        "TR" to listOf("TR | Filmler"),
        "FR" to listOf("FR | Films", "FR | Séries")
    )

    private fun gen(seed: Int, n: Int, placeholders: Boolean): String {
        val rnd = Random(seed)
        val names = (1..n / 6).map { "Show " + ('a' + rnd.nextInt(26)) + rnd.nextInt(9) }
        val langs = groupsByLang.keys.toList()
        val sb = StringBuilder("#EXTM3U\n")
        repeat(n) { i ->
            val lang = langs[rnd.nextInt(langs.size)]
            val g = groupsByLang.getValue(lang).let { it[rnd.nextInt(it.size)] }
            when (rnd.nextInt(5)) {
                0 -> sb.append("#EXTINF:-1 tvg-id=\"c$i\" group-title=\"$g\",Channel $i\nhttp://h/live/u/p/$i.ts\n")
                1 -> sb.append("#EXTINF:-1 group-title=\"$g\",Movie ${rnd.nextInt(n / 3)} (20${10 + rnd.nextInt(5)})\nhttp://h/movie/u/p/$i.mp4\n")
                else -> {
                    val name = names[rnd.nextInt(names.size)] + (if (rnd.nextInt(8) == 0) " (UK)" else "")
                    if (placeholders) sb.append("#EXTINF:-1 group-title=\"$g\",$name S01E01\nhttp://h/series/u/p/$i.xtser\n")
                    else sb.append("#EXTINF:-1 group-title=\"$g\",$name S0${1 + rnd.nextInt(3)}E0${1 + rnd.nextInt(9)}\nhttp://h/series/u/p/$i.mkv\n")
                }
            }
        }
        return sb.toString()
    }

    private fun parse(text: String, hidden: Set<String>): List<Item> = M3uParser.parseLines(text.lineSequence(), hidden).items

    private fun parseAll(text: String, hidden: Set<String>): Pair<List<Item>, List<Set<String>>?> {
        val got = ArrayList<Item>()
        val p = M3uParser.parseLines(text.lineSequence(), hidden, keep = { false }, sink = { got.add(it) }, allLangs = true)
        assertTrue(p.items.isEmpty())
        return got to p.cross
    }

    private fun sig(i: Item) = listOf(i.id, i.kind, i.title, i.year, i.url, i.group, i.lang, i.quality,
        i.episodes.map { "${it.season}x${it.num} ${it.url} ${it.variants.size}" }).toString()

    private fun <T> subsets(l: List<T>): List<Set<T>> = (0 until (1 shl l.size)).map { m -> l.filterIndexed { i, _ -> m and (1 shl i) != 0 }.toSet() }

    private fun checkAll(text: String) {
        val langs = parse(text, emptySet()).map { it.lang }.distinct()
        assertTrue("languages detected: $langs", langs.size >= 3)
        var served = 0
        var refused = 0
        for (written in subsets(langs)) {
            if (written.size == langs.size) continue
            val (all, cross) = parseAll(text, written)
            for (now in subsets(langs)) {
                if (now.size == langs.size) continue
                if (!CatalogModeLogic.servesChoice(written, true, cross, now)) { refused++; continue }
                served++
                val want = parse(text, now).map(::sig)
                val got = all.filter { it.lang !in now }.map(::sig)
                assertEquals("written $written, now $now", want, got)
            }
            // the choice the database was written for is always served
            assertTrue(CatalogModeLogic.servesChoice(written, true, cross, written))
        }
        assertTrue("some changes served without a parse", served > langs.size * 2)
        assertTrue("some changes need a parse", refused > 0)
    }

    @Test
    fun placeholderListsGiveTheSameTitlesForEveryServedChoice() {
        for (seed in 1..4) checkAll(gen(seed, 400, placeholders = true))
    }

    @Test
    fun episodeListsGiveTheSameTitlesForEveryServedChoice() {
        for (seed in 11..14) checkAll(gen(seed, 400, placeholders = false))
    }

    @Test
    fun withoutAllLangsNothingChanges() {
        val text = gen(5, 300, placeholders = true)
        val hidden = setOf(parse(text, emptySet()).first().lang)
        val p = M3uParser.parseLines(text.lineSequence(), hidden)
        assertNull(p.cross)
        assertTrue(p.items.none { it.lang in hidden })
    }

    @Test
    fun contentModeStaysAHardFilter() {
        val text = gen(6, 200, placeholders = true)
        val (all, _) = parseAll(text, setOf(LangTagLogic.NO_VOD))
        assertTrue(all.all { it.kind == Kind.LIVE })
        assertFalse(CatalogModeLogic.servesChoice(setOf(LangTagLogic.NO_VOD), true, emptyList(), emptySet()))
    }

    @Test
    fun servesChoiceRules() {
        val cross = listOf(setOf("de", "en"))
        // name in de and en: written with de shown only
        assertTrue(CatalogModeLogic.servesChoice(setOf("en"), true, cross, setOf("de")))      // de only: same
        assertTrue(CatalogModeLogic.servesChoice(setOf("en"), true, cross, setOf("de", "en"))) // neither shown
        assertTrue(CatalogModeLogic.servesChoice(setOf("en"), true, cross, setOf("de", "tr")))  // en only: its own grouping
        assertFalse(CatalogModeLogic.servesChoice(setOf("en"), true, cross, emptySet()))       // both shown: joint grouping needed
        // written with both shown: one of them alone needs a new grouping
        assertFalse(CatalogModeLogic.servesChoice(emptySet(), true, cross, setOf("en")))
        assertTrue(CatalogModeLogic.servesChoice(setOf("tr"), true, cross, emptySet()))
        // unknown crossing or a file with the shown languages only: only the same choice
        assertFalse(CatalogModeLogic.servesChoice(setOf("en"), true, null, setOf("de")))
        assertFalse(CatalogModeLogic.servesChoice(setOf("en"), false, emptyList(), setOf("de")))
        assertTrue(CatalogModeLogic.servesChoice(setOf("en"), false, null, setOf("en")))
    }

    @Test
    fun crossSetsAndEncoding() {
        val c = CatalogModeLogic.Cross()
        c.add("dark", "de"); c.add("dark", "en"); c.add("dark", "de"); c.add("solo", "tr"); c.add("x", "en"); c.add("x", "de")
        assertEquals(listOf(setOf("de", "en")), c.sets())
        val enc = CatalogModeLogic.encodeCross(c.sets())
        assertEquals(c.sets(), CatalogModeLogic.decodeCross(enc))
        assertNull(CatalogModeLogic.decodeCross(CatalogModeLogic.encodeCross(null)))
        assertEquals(emptyList<Set<String>>(), CatalogModeLogic.decodeCross(""))
        assertEquals("dark", CatalogModeLogic.keyOf(CatalogModeLogic.partOf("en") + "dark"))
        assertEquals("dark~uk", CatalogModeLogic.keyOf("dark~uk"))
    }

    @Test
    fun windowFromRowsEqualsWindowFromItems() {
        val rnd = Random(3)
        val items = (0 until 6_000).map { i ->
            when (i % 7) {
                0 -> Item("l$i", Kind.LIVE, "C$i", null, "http://h/l$i", null, "L", lang = "de")
                1, 2 -> Item("s_$i", Kind.SERIES, "S$i", null, "", null, "S", lang = if (i % 3 == 0) "en" else "de", added = rnd.nextLong(0, 50))
                else -> Item("m$i", Kind.MOVIE, "M$i", null, "http://h/m$i", null, "M", lang = if (i % 5 == 0) "en" else "de", added = rnd.nextLong(0, 50))
            }
        }
        val refs = setOf("m10", "s_15", "m2000")
        val hidden = setOf("en")
        val a = CatalogModeLogic.Window(400_000L, refs, hidden)
        items.forEach { a.offer(it) }
        val b = CatalogModeLogic.Window(400_000L, emptySet())
        items.forEachIndexed { n, it -> if (it.lang !in hidden) b.offerRow(n + 1L, it.kind, it.added, it.episodes.size, it.id in refs) }
        assertEquals(a.items().map { items.indexOf(it) + 1L }, b.rows().toList())
        assertEquals(a.total.toList(), b.total.toList())
        assertEquals(a.dropped, b.dropped)
        assertTrue(a.items().none { it.lang in hidden })
    }

    @Test
    fun windowSqlFiltersLanguagesAsText() {
        assertFalse(CatalogModeLogic.windowSql(0).contains("WHERE"))
        assertTrue(CatalogModeLogic.windowSql(2).contains("i.lang NOT IN (?,?)"))
        assertTrue(CatalogModeLogic.refRowsSql(3).endsWith("IN (?,?,?)"))
        assertTrue(CatalogModeLogic.onlyLangHidden(setOf("de"), "de", Kind.MOVIE))
        assertFalse(CatalogModeLogic.onlyLangHidden(setOf("de", LangTagLogic.NO_VOD), "de", Kind.MOVIE))
        assertTrue(CatalogModeLogic.onlyLangHidden(setOf("de", LangTagLogic.NO_VOD), "de", Kind.LIVE))
    }
}
