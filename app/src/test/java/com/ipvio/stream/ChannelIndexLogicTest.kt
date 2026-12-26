package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelIndexLogicTest {
    private fun ch(id: String, group: String, title: String = id) = Item(id, Kind.LIVE, title, null, "u", null, group)
    private val list = listOf(ch("a", "News"), ch("b", "Sport"), ch("c", "News"), ch("a", "Other", "second a"))

    private fun check(x: ChannelIndex) {
        // find and firstKnown take the first channel of an id, as the former search did; lookup the last, as the former maps did
        assertEquals("a", x.find("a")?.title)
        assertEquals("a", x.firstKnown(listOf("a"))?.title)
        assertEquals("second a", x.lookup(listOf("a"))["a"]?.title)
        assertNull(x.find("zz"))
        assertEquals("c", x.firstKnown(listOf("zz", "c", "b"))?.id)
        assertNull(x.firstKnown(emptyList()))
        assertEquals(listOf("a", "c"), x.group("News").map { it.id })
        assertTrue(x.group("nothing").isEmpty())
    }

    @Test fun answersAreTheSameBeforeAndAfterWarming() {
        val x = ChannelIndex(list)
        check(x)
        x.warm()
        check(x)
    }

    @Test fun theMapsMatchTheFormerOnes() {
        val x = ChannelIndex(list)
        assertEquals(list.associateBy { it.id }, x.byId())
        assertEquals(list.groupBy { it.group }, x.byGroup())
        assertEquals(list.groupBy { it.group }.keys.toList(), x.byGroup().keys.toList())
        assertSame(x.byId(), x.byId())
    }

    @Test fun oneIndexPerListObject() {
        ChannelIndexes.clear()
        val a = ChannelIndexes.of(list)
        assertSame(a, ChannelIndexes.of(list))
        assertTrue(a !== ChannelIndexes.of(ArrayList(list)))
    }
}
