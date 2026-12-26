package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class FilterCountLogicTest {
    @Test fun categoriesAreListedByNameWithoutEmptyOnes() {
        assertEquals(
            listOf("action" to 2, "Drama" to 7),
            FilterCountLogic.byName(listOf("Drama" to 3, "action" to 2, "Drama" to 4, "" to 9, "Gone" to 0))
        )
    }

    /** A large list: every title has to be counted as the pass over all of them in memory would count it. */
    @Test fun bundlesMatchAPassOverEveryTitle() {
        val tagIn = { s: String -> s.substringBefore('|', "").takeIf { it.isNotEmpty() } }
        val cats = List(600) { g -> (if (g % 3 == 0) "TR|Cat $g" else "Cat $g") to List(100) { t -> if (t % 5 == 0) "EN|Film $g $t" else "Film $g $t" } }
        val old = HashMap<String, Int>()
        for ((g, titles) in cats) for (t in titles) { val x = tagIn(g) ?: tagIn(t) ?: ""; old[x] = (old[x] ?: 0) + 1 }
        var read = 0
        val new = FilterCountLogic.bundles(cats, { it.first }, { it.second.size }, tagIn) { c, put -> c.second.forEach { read++; put(it) } }
        assertEquals(old, new)
        assertEquals("only categories without a tag are read", 400 * 100, read)
    }

    @Test fun bundlesAreRankedWithNoTagLastAndCapped() {
        val m = HashMap<String, Int>()
        for (i in 1..50) m["T$i"] = i
        m[""] = 1000
        val r = FilterCountLogic.ranked(m)
        assertEquals(40, r.size)
        assertEquals("T50" to 50, r.first())
        assertEquals("T11" to 11, r.last())
        assertEquals(listOf("A" to 1, "" to 5), FilterCountLogic.ranked(mapOf("" to 5, "A" to 1)))
    }
}
