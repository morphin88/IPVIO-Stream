package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-553: the filter choices of a title list are made again only when something they are made from has changed. */
class BrowseFacetsLogicTest {
    private fun meta(genres: List<Int> = emptyList(), countries: List<String> = emptyList(), lang: String? = null, votes: Int = 0) =
        Meta(1, false, null, null, null, null, "2000", genreIds = genres, countries = countries, lang = lang, votes = votes)

    @Test fun onlyGenresAndCountriesCount() {
        val m = MetaMap()
        assertNull(m.put("a", meta())); assertEquals(0, m.changes)                      // a title without choices
        m.put("a", meta(listOf(18))); assertEquals(1, m.changes)                        // genres arrive
        m.put("a", meta(listOf(18), votes = 900)); assertEquals(1, m.changes)           // only the votes changed
        m.put("a", meta(listOf(18), listOf("DE"))); assertEquals(2, m.changes)          // a detail page brings the country
        m.put("a", meta(listOf(18), listOf("AT"))); assertEquals(3, m.changes)
        m.put("a", meta(listOf(18), listOf("AT"), lang = "ja")); assertEquals(4, m.changes)
        m.put("b", meta(listOf(35))); assertEquals(5, m.changes)                        // a new title with a genre
    }

    @Test fun removingCountsOnlyWhenChoicesGo() {
        val m = MetaMap()
        m.put("a", meta()); m.put("b", meta(listOf(18)))
        val before = m.changes
        m.remove("a"); m.remove("unknown"); assertEquals(before, m.changes)
        m.remove("b"); assertEquals(before + 1, m.changes)
        assertTrue(m.isEmpty())
    }

    /** With the counter as the key the kept choices are always the ones a new pass would give. */
    @Test fun keptChoicesEqualANewPass() {
        val r = java.util.Random(553)
        val m = MetaMap()
        val ids = listOf(16, 18, 28, 35, 80, 99, 878)
        fun pass() = m.values.flatMapTo(HashSet()) { Genres.categoriesOf(it) } to m.values.flatMapTo(HashSet()) { it.countries }
        var at = m.changes; var kept = pass(); var skipped = 0
        repeat(5_000) {
            val k = "t" + r.nextInt(60)
            if (r.nextInt(5) == 0) m.remove(k)
            else m.put(k, meta(List(r.nextInt(3)) { ids[r.nextInt(ids.size)] }, List(r.nextInt(2)) { "C" + r.nextInt(9) }, if (r.nextInt(4) == 0) "ja" else "en", r.nextInt(9)))
            if (m.changes == at) skipped++ else { at = m.changes; kept = pass() }
            assertEquals(pass(), kept)
        }
        assertTrue(skipped > 0)
    }

    @Test fun severalThreadsLoseNoChange() {
        val m = MetaMap()
        val t = (0 until 4).map { n -> kotlin.concurrent.thread { for (i in 0 until 5_000) m.put("$n-$i", meta(listOf(18))) } }
        t.forEach { it.join() }
        assertEquals(20_000, m.changes)
    }

    @Test fun sameRequestAndInputs() {
        val req = Any(); val db = Any()
        fun made(r: Any = req, inputs: List<Any?> = listOf(1, 2), d: Any? = db) = FacetsMade(r, inputs, d)
        assertTrue(made().sameAs(made()))
        assertTrue(made(d = null).sameAs(made(d = null)))
        assertFalse(made().sameAs(made(r = Any())))
        assertFalse(made().sameAs(made(inputs = listOf(1, 3))))
        assertFalse(made().sameAs(made(d = Any())))      // the playlist was loaded again
        assertFalse(made().sameAs(made(d = null)))
    }
}
