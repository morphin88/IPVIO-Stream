package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test

class RootListLogicTest {
    private fun memo() = IdentityMemo<List<Int>, List<Int>> { l -> l.filter { it % 2 == 0 } }

    @Test fun sameListObjectIsComputedOnce() {
        val m = memo()
        val l = listOf(1, 2, 3, 4)
        val a = m.get(l)
        val b = m.get(l)
        assertSame(a, b)
        assertEquals(1, m.computed)
        assertEquals(listOf(2, 4), a)
    }

    @Test fun anEqualButNewListIsComputedAgain() {
        // As with remember(list) before: a rebuilt list is a new key even when its content is equal
        val m = memo()
        val a = m.get(listOf(1, 2))
        val b = m.get(listOf(1, 2))
        assertEquals(a, b)
        assertNotSame(a, b)
        assertEquals(2, m.computed)
    }

    @Test fun anotherListGivesItsOwnResult() {
        val m = memo()
        assertEquals(listOf(2), m.get(listOf(1, 2)))
        assertEquals(listOf(4, 6), m.get(listOf(3, 4, 5, 6)))
    }

    @Test fun emptyListIsAValidKey() {
        val m = memo()
        val e = emptyList<Int>()
        assertEquals(emptyList<Int>(), m.get(e))
        m.get(e)
        assertEquals(1, m.computed)
    }

    @Test fun clearForcesANewComputation() {
        val m = memo()
        val l = listOf(2)
        m.get(l)
        m.clear()
        m.get(l)
        assertEquals(2, m.computed)
    }
}
