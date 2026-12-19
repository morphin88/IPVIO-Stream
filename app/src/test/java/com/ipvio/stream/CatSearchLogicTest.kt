package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-330: category search matching. */
class CatSearchLogicTest {
    @Test fun blankQuery_matchesEverything() {
        assertTrue(CatSearchLogic.matches("EN Comedy", "  "))
        assertEquals(listOf("A", "B"), CatSearchLogic.filter(listOf("A", "B"), ""))
    }

    @Test fun query_isCaseInsensitive() {
        assertTrue(CatSearchLogic.matches("EN Comedy", "comedy"))
        assertTrue(CatSearchLogic.matches("EN Comedy", "COMEDY"))
    }

    @Test fun query_isTrimmed() {
        assertTrue(CatSearchLogic.matches("EN Comedy", " Comedy "))
    }

    @Test fun unrelatedQuery_doesNotMatch() {
        assertFalse(CatSearchLogic.matches("EN Comedy", "drama"))
    }

    @Test fun filter_keepsOrderAndDropsNonMatches() {
        assertEquals(listOf("EN Comedy", "FR Comedy"), CatSearchLogic.filter(listOf("EN Comedy", "EN Drama", "FR Comedy"), "comedy"))
    }

    @Test fun filter_keepsGroupWhenASubgroupMatches() {
        val subs = mapOf("EN  ›" to listOf("Comedy", "Drama"), "FR  ›" to listOf("Action"))
        val r = CatSearchLogic.filter(listOf("EN  ›", "FR  ›"), "comedy") { subs[it].orEmpty() }
        assertEquals(listOf("EN  ›"), r)
    }

    @Test fun filter_withNoMatch_returnsEmptyList() {
        assertTrue(CatSearchLogic.filter(listOf("A"), "zzz").isEmpty())
    }
}
