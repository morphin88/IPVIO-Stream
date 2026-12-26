package com.ipvio.stream

import com.ipvio.stream.SmartCatDbLogic.Stmt
import com.ipvio.stream.SmartCatLogic.ListState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-276b: the statements of `smartcat.db`. They were also run once against a real SQLite (plan T-276, section 14). */
class SmartCatDbLogicTest {
    private val day = 24L * 3600 * 1000
    private fun save(page: Int, total: Int, ids: List<Int>, old: ListState?, version: Int = 1) =
        SmartCatDbLogic.savePage("slasher", false, version, page, total, ids, old, 77L)

    private fun List<Stmt>.deletes() = filter { it.sql.startsWith("DELETE") }

    @Test
    fun everyStatementHasItsValues() {
        val all = save(1, 1, listOf(5, 6), null) + save(2, 9, listOf(7), ListState("slasher", false, 1, 1, 9, 0)) +
            SmartCatDbLogic.saveAge(true, 1, "DE", 6, 0) + SmartCatDbLogic.prune(listOf(ListState("gone", true, 1)), emptySet())
        for (s in all) {
            assertEquals(s.sql, s.sql.count { it == '?' }, s.args.size)
            assertTrue(s.args.all { it is Int || it is Long || it is String })
        }
    }

    @Test
    fun aNewListOrAChangedRuleRemovesEverythingOld() {
        assertEquals(listOf("slasher", 0), save(1, 9, listOf(5), null).deletes().single().args)
        assertEquals(listOf("slasher", 0), save(1, 9, listOf(5), ListState("slasher", false, 1, 9, 9, 0), version = 2).deletes().single().args)
    }

    @Test
    fun aRefreshReplacesOnlyThePlaceOfThePage() {
        val d = save(2, 9, listOf(5), ListState("slasher", false, 1, 9, 9, 0)).deletes().single()
        assertEquals(listOf("slasher", 0, 200, 300), d.args)
    }

    @Test
    fun theLastPageRemovesTheRest() {
        val old = ListState("slasher", false, 1, 2, 3, 0)
        assertEquals(listOf("slasher", 0, 400), save(3, 3, listOf(5), old).deletes().last().args)
        assertEquals(1, save(2, 3, listOf(5), old).deletes().size)
        // TMDB may have more pages than are loaded, or none
        assertEquals(2, save(SmartCatLogic.MAX_PAGES, 400, listOf(5), old).deletes().size)
        assertEquals(2, save(1, 0, emptyList(), old).deletes().size)
    }

    @Test
    fun theStateIsStoredLast() {
        val s = save(2, 9, listOf(5, 5, 6), ListState("slasher", false, 1, 1, 9, 0))
        assertEquals(listOf<Any>("slasher", 0, 1, 2, 9, 77L), s.last().args)
        assertEquals(2, s.count { "INTO coll_title" in it.sql })   // each title once
    }

    @Test
    fun pruneKeepsKnownLists() {
        val st = listOf(ListState("slasher", false, 1), ListState("gone", false, 1), ListState("gone", true, 1))
        val p = SmartCatDbLogic.prune(st, setOf("slasher"))
        assertEquals(2, p.size)
        assertTrue(p.all { it.args == listOf("gone") })
    }

    @Test
    fun ratingsAreAskedAgainAfterATime() {
        assertNull(SmartCatDbLogic.ageOf(SmartCatDbLogic.AGE_UNKNOWN, 0).age)
        assertEquals(0, SmartCatDbLogic.ageOf(0, 0).age)
        assertFalse(SmartCatDbLogic.ageOf(6, 0).due(179 * day))
        assertTrue(SmartCatDbLogic.ageOf(6, 0).due(180 * day))
        assertTrue(SmartCatDbLogic.ageOf(-1, 0).due(30 * day))
        assertEquals(-1, SmartCatDbLogic.saveAge(true, 1, "DE", null, 0).args[3])
    }
}
