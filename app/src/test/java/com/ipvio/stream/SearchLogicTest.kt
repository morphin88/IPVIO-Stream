package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchLogicTest {
    private fun item(id: String, k: Kind, t: String) = Item(id, k, t, null, "u$id", null, "g")
    private val idx = SearchIndex(listOf(
        item("1", Kind.MOVIE, "Die fabelhafte Welt der Amélie"),
        item("2", Kind.SERIES, "Straße der Lieder"),
        item("3", Kind.LIVE, "ZDF HD"),
        item("4", Kind.MOVIE, "Amelie 2")
    ))

    @Test fun findetOhneAkzenteUndGrossKlein() {
        val (m, s, l) = idx.find("amelie")
        assertEquals(listOf("1", "4"), m.map { it.id })
        assertEquals(0, s.size + l.size)
    }

    @Test fun eszettUndArten() {
        assertEquals(listOf("2"), idx.find("strasse").second.map { it.id })
        assertEquals(listOf("3"), idx.find("zdf").third.map { it.id })
    }

    @Test fun leer() = assertEquals(0, idx.find("  ").first.size + idx.find("xyz").first.size)

    // T-368 (issue #427): punctuation, spacing and a few letters are folded in the key and in the typed text
    private fun hits(vararg titles: String, q: String): List<String> =
        SearchIndex(titles.mapIndexed { i, t -> item("$i", Kind.MOVIE, t) }).find(q).first.map { it.title }

    @Test fun punctuationAndSpacingDoNotMatter() {
        assertEquals(listOf("Spider-Man"), hits("Spider-Man", "Other", q = "spiderman"))
        assertEquals(listOf("Spider-Man"), hits("Spider-Man", "Other", q = "spider man"))
        assertEquals(listOf("Spider Man"), hits("Spider Man", "Other", q = "Spider-Man"))
        assertEquals(listOf("Mission: Impossible"), hits("Mission: Impossible", "Other", q = "mission impossible"))
        assertEquals(listOf("Schindler's List"), hits("Schindler's List", "Other", q = "schindlers list"))
        assertEquals(listOf("Schindler\u2019s List"), hits("Schindler\u2019s List", "Other", q = "schindler's list"))
        assertEquals(listOf("Tom & Jerry"), hits("Tom & Jerry", "Other", q = "tom and jerry"))
        assertEquals(listOf("Tom and Jerry"), hits("Tom and Jerry", "Other", q = "tom & jerry"))
        assertEquals(listOf("WALL\u00B7E"), hits("WALL\u00B7E", "Other", q = "wall e"))
        assertEquals(listOf("Twilight\u201A chapitre 2"), hits("Twilight\u201A chapitre 2", "Other", q = "twilight, chapitre"))
        assertEquals(listOf("A  B"), hits("A  B", "Other", q = "a b"))
    }

    @Test fun lettersThatNfdKeepsAreFolded() {
        assertEquals(listOf("\u0141\u00F3d\u017A"), hits("\u0141\u00F3d\u017A", "Other", q = "lodz"))
        assertEquals(listOf("M\u00F8bius"), hits("M\u00F8bius", "Other", q = "mobius"))
        assertEquals(listOf("C\u0153ur"), hits("C\u0153ur", "Other", q = "coeur"))
        assertEquals(listOf("Ae\u00E6"), hits("Ae\u00E6", "Other", q = "aeae"))
    }

    @Test fun titlesFoundBeforeAreStillFound() {
        assertEquals(listOf("Die fabelhafte Welt der Am\u00E9lie"), hits("Die fabelhafte Welt der Am\u00E9lie", "Other", q = "welt der amelie"))
        assertEquals(listOf("Stra\u00DFe der Lieder"), hits("Stra\u00DFe der Lieder", "Other", q = "strasse"))
        assertEquals(listOf("The Matrix Reloaded"), hits("The Matrix Reloaded", "Other", q = "matrix reloaded"))
        assertEquals(listOf("\u041C\u043E\u0441\u043A\u0432\u0430 \u0441\u043B\u0435\u0437\u0430\u043C"), hits("\u041C\u043E\u0441\u043A\u0432\u0430 \u0441\u043B\u0435\u0437\u0430\u043C", "Other", q = "\u043C\u043E\u0441\u043A\u0432\u0430"))
    }

    @Test fun textOfOnlyPunctuationFindsNothing() {
        assertEquals(emptyList<String>(), hits("Spider-Man", q = "-- !!"))
        assertEquals("", SearchIndex.norm(" - "))
    }
}
