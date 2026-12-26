package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-589 (S11-10, S11-23): a list added during a refresh waits for it, a removed list is not written back. */
class MdbListQueueLogicTest {
    private val a = MdbListListsLogic.parseListRef("1")!!
    private val b = MdbListListsLogic.parseListRef("2")!!
    private val c = MdbListListsLogic.parseListRef("user/third")!!

    @Test fun listAddedDuringARunIsReadAfterIt() {
        val q = MdbListQueueLogic()
        assertTrue(q.start(a))
        assertFalse(q.start(b))
        assertEquals(listOf(b), q.next(listOf(a, b)))
        assertNull(q.next(listOf(a, b)))
    }

    @Test fun severalWaitingListsAreReadTogetherAndOnce() {
        val q = MdbListQueueLogic()
        assertTrue(q.start(null))
        assertFalse(q.start(b))
        assertFalse(q.start(c))
        assertFalse(q.start(b))
        assertEquals(listOf(b, c), q.next(listOf(a, b, c)))
        // added while the waiting ones are read
        assertFalse(q.start(a))
        assertEquals(listOf(a), q.next(listOf(a, b, c)))
    }

    @Test fun refreshOfAllListsDuringARunIsNotRepeated() {
        val q = MdbListQueueLogic()
        assertTrue(q.start(null))
        assertFalse(q.start(null))
        assertNull(q.next(listOf(a)))
        assertTrue(q.start(null))
    }

    @Test fun waitingListThatWasRemovedIsNotRead() {
        val q = MdbListQueueLogic()
        assertTrue(q.start(a))
        assertFalse(q.start(b))
        assertNull(q.next(listOf(a)))
        assertTrue(q.start(c))
    }

    @Test fun resetFreesTheQueue() {
        val q = MdbListQueueLogic()
        assertTrue(q.start(a))
        assertFalse(q.start(b))
        q.reset()
        assertTrue(q.start(c))
        assertNull(q.next(listOf(a, b, c)))
    }

    @Test fun titlesOfARemovedListAreNotWritten() {
        val found = linkedMapOf(a to listOf("x"), b to listOf("y"), c to emptyList<String>())
        val named = b.copy(name = "Renamed")
        assertEquals(listOf(b, c), MdbListQueueLogic.stillStored(found, listOf(c, named)).keys.toList())
        assertTrue(MdbListQueueLogic.stillStored(found, emptyList()).isEmpty())
    }
}
