package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.ref.WeakReference

/** T-585: results of the smart categories do not hold the Home data of an earlier playlist. */
class SmartCatKeepLogicTest {
    private class Data(val titles: List<String>)

    private fun gone(ref: WeakReference<*>): Boolean {
        repeat(100) { if (ref.get() == null) return true; System.gc(); Thread.sleep(20) }
        return ref.get() == null
    }

    /** In its own function, so no variable of the test holds the data. */
    private fun made(): Pair<SmartCatKeepLogic.MadeFor, WeakReference<Data>> =
        Data(List(1_000) { "t$it" }).let { SmartCatKeepLogic.MadeFor(it) to WeakReference(it) }

    @Test fun aResultDoesNotHoldItsHomeData() {
        val (madeFor, ref) = made()
        assertTrue(gone(ref))
        assertFalse(madeFor.isFor(Data(emptyList())))
    }

    @Test fun aResultIsFoundOnlyWithTheSameObject() {
        val data = Data(listOf("a"))
        val madeFor = SmartCatKeepLogic.MadeFor(data)
        System.gc()
        assertTrue(madeFor.isFor(data))
        assertFalse(madeFor.isFor(Data(data.titles)))
    }

    @Test fun onlyResultsOfAnotherListGo() {
        val db = Any(); val other = Any()
        fun titles(list: Any, m: Long = 0) = SmartCatKeepLogic.Titles(list, m)
        assertTrue(SmartCatKeepLogic.outdated(current = false, titles(db), titles(other)))
        assertTrue(SmartCatKeepLogic.outdated(current = false, null, titles(other)))
        // Home was built again from the same list: the result is taken over
        assertFalse(SmartCatKeepLogic.outdated(current = false, titles(db), titles(db)))
        // The rows and a hub take other parts of one list
        assertFalse(SmartCatKeepLogic.outdated(current = false, titles(7, 1), titles(7, 2)))
        // Shown right now: it stays, also when the next list is already there
        assertFalse(SmartCatKeepLogic.outdated(current = true, titles(db), titles(other)))
    }

    @Test fun aResultOfAnotherListNeverHasTheSameInputs() {
        val a = SmartCatKeepLogic.Titles(Any(), 1, 2)
        assertEquals(a, a.copy())
        assertFalse(a == a.copy(list = Any()))
        assertFalse(a == a.copy(movies = 3))
        assertNull(listOf<Any?>().firstOrNull() as? SmartCatKeepLogic.Titles)
    }
}
