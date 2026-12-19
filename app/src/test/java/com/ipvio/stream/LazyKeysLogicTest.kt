package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LazyKeysLogicTest {

    @Test fun distinctValuesKeepTheirOwnKey() {
        assertEquals(listOf("a", "b", "c"), LazyKeysLogic.unique(listOf("a", "b", "c")))
    }

    @Test fun duplicatesGetAnOccurrenceSuffixAndStayUnique() {
        val keys = LazyKeysLogic.unique(listOf("a", "b", "a", "a", "b"))
        assertEquals(5, keys.toSet().size)
        assertEquals("a", keys[0])
        assertEquals("b", keys[1])
    }

    @Test fun emptyListGivesNoKeys() {
        assertTrue(LazyKeysLogic.unique(emptyList()).isEmpty())
    }

    @Test fun sameInputGivesSameKeys() {
        val v = listOf("x", "y", "x", "z", "x")
        assertEquals(LazyKeysLogic.unique(v), LazyKeysLogic.unique(v.toList()))
    }

    @Test fun appendingKeepsEarlierKeys() {
        val a = LazyKeysLogic.unique(listOf("x", "y", "x"))
        val b = LazyKeysLogic.unique(listOf("x", "y", "x", "x", "q"))
        assertEquals(a, b.take(3))
    }

    @Test fun generatedKeyNeverCollidesWithARealValue() {
        val keys = LazyKeysLogic.unique(listOf("a", "a", "a~#1"))
        assertEquals(3, keys.toSet().size)
        assertEquals("a~#1", keys[2])
    }

    @Test fun manyDuplicatesStayUnique() {
        val keys = LazyKeysLogic.unique(List(500) { "same" })
        assertEquals(500, keys.toSet().size)
    }

    @Test fun uniqueByReadsTheId() {
        data class It(val id: String)
        assertEquals(listOf("1", "1~#1"), LazyKeysLogic.uniqueBy(listOf(It("1"), It("1"))) { it.id })
    }

    @Test fun favouriteCategoryRows_duplicateNameGivesOneRow() {
        val rows = LazyKeysLogic.favouriteCategoryRows(listOf("Sport", "News", "Sport", "Gone"), setOf("Sport", "News"))
        assertEquals(listOf("Sport", "News"), rows)
        // the row keys built from the names are unique
        assertEquals(rows.size, rows.map { "fc:$it" }.toSet().size)
    }

    @Test fun favouriteCategoryRows_emptyAndUnknown() {
        assertEquals(emptyList<String>(), LazyKeysLogic.favouriteCategoryRows(emptyList(), setOf("a")))
        assertEquals(emptyList<String>(), LazyKeysLogic.favouriteCategoryRows(listOf("x", "x"), setOf("a")))
    }
}
