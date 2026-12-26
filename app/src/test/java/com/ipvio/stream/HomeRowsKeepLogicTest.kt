package com.ipvio.stream

import com.ipvio.stream.HomeRowsKeepLogic.Groups
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-574: row maps of the Home data that did not change keep their object (pure, no Android). */
class HomeRowsKeepLogicTest {
    private data class T(val id: Int, val group: String, val added: Long = 0)

    private val list = (0 until 30_000).map { T(it, "Category ${it * 7 % 90}", if (it % 3 == 0) (it * 7919L) % 100_003 else 0) }
    private fun groups(l: List<T>) = GroupIndexLogic.byGroup(l, { it.group }, emptyMap())

    /** What the screen shows: the provider rows follow an order of their own, other rows stay as they are. */
    private fun shown(g: Groups<T>): Map<String, List<T>> =
        if (g.rows !== g.provider) g.rows else g.rows.keys.sorted().associateWith { g.rows.getValue(it) }

    @Test fun rebuildOfTheSameList_keepsBothMaps() {
        val old = Groups(groups(list), groups(list)); val new = Groups(groups(list), groups(list))
        val k = HomeRowsKeepLogic.keep(new, old)
        assertSame(old.rows, k.rows); assertSame(old.provider, k.provider)
    }

    /** Old and new way show the same rows in the same order, for every mix of changed and unchanged, shared and separate maps. */
    @Test fun keptMaps_showTheSameAsTheNewOnes() {
        val shorter = list.drop(1)
        val variants = listOf(list, shorter).flatMap { l ->
            val p = groups(l)
            listOf(Groups(p, p), Groups(groups(l), p), Groups(groups(l.filter { it.id % 2 == 0 }), p))
        }
        for (old in variants) for (new in variants) {
            val k = HomeRowsKeepLogic.keep(new, old)
            assertEquals(shown(new).toList(), shown(k).toList())
            assertEquals(new.provider.toList(), k.provider.toList())
            assertEquals(new.rows === new.provider, k.rows === k.provider)
        }
    }

    @Test fun equalButOtherTitles_areTaken() {
        val copy = list.map { it.copy() }
        val new = Groups(groups(copy), groups(copy))
        val k = HomeRowsKeepLogic.keep(new, Groups(groups(list), groups(list)))
        assertSame(new.rows, k.rows); assertSame(new.provider, k.provider)
    }

    @Test fun otherOrder_isAChange() {
        val g = groups(list)
        val turned = g.entries.reversed().associate { it.key to it.value }
        assertEquals(g, turned)   // equal as maps: the order of the rows is what differs
        assertFalse(HomeRowsKeepLogic.sameGroups(g, turned))
        assertTrue(HomeRowsKeepLogic.sameGroups(g, groups(list)))
        assertFalse(HomeRowsKeepLogic.sameEntries(list, list.asReversed()))
        assertFalse(HomeRowsKeepLogic.sameEntries(list, null))
    }

    /** The lookup by id is kept for the same list object only. */
    @Test fun lookupById_isKeptPerList() {
        val cache = LastResults<Map<Int, T>>(max = 1)
        val get = { l: List<T> -> cache.get(l) { l.associateBy { it.id } } }
        val first = get(list)
        assertSame(first, get(list)); assertEquals(list.associateBy { it.id }, first)
        assertNotSame(first, get(list.toList()))
    }
}
