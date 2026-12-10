package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistListLogicTest {

    @Test fun parseKeepsEntriesAfterADamagedOne() {
        val json = """[{"name":"A","url":"http://a"},"oops",{"name":"C"},{"name":"D","url":"http://d"}]"""
        assertEquals(listOf(PlaylistListLogic.Entry("A", "http://a"), PlaylistListLogic.Entry("D", "http://d")), PlaylistListLogic.parse(json))
    }
    @Test fun parseOfGarbageOrNullIsEmpty() {
        assertTrue(PlaylistListLogic.parse(null).isEmpty())
        assertTrue(PlaylistListLogic.parse("not json").isEmpty())
    }
    @Test fun parseUsesTheAddressWhenTheNameIsMissing() {
        assertEquals("http://a", PlaylistListLogic.parse("""[{"url":"http://a"}]""").single().name)
    }
    @Test fun mergeAddsOnlyUnknownAddresses() {
        val cur = listOf(PlaylistListLogic.Entry("New", "http://a"))
        val rec = listOf(PlaylistListLogic.Entry("Old A", "http://a "), PlaylistListLogic.Entry("B", "http://b"))
        assertEquals(listOf("http://a", "http://b"), PlaylistListLogic.merge(cur, rec).map { it.url })
        assertEquals("New", PlaylistListLogic.merge(cur, rec).first().name)
    }
    @Test fun stashKeepsEveryCopyOnce() {
        var s: String? = null
        s = PlaylistListLogic.stashAdd(s, "t1")
        s = PlaylistListLogic.stashAdd(s, "t2")
        s = PlaylistListLogic.stashAdd(s, "t1")
        assertEquals(listOf("t1", "t2"), PlaylistListLogic.stashTokens(s))
    }
    @Test fun stashRemoveGivesNullWhenEmpty() {
        val s = PlaylistListLogic.stashAdd(null, "t1")
        assertNull(PlaylistListLogic.stashRemove(s, "t1"))
        assertEquals(listOf("t1"), PlaylistListLogic.stashTokens(PlaylistListLogic.stashRemove(PlaylistListLogic.stashAdd(s, "t2"), "t2")))
    }
    @Test fun stashOfGarbageIsEmpty() = assertTrue(PlaylistListLogic.stashTokens("x").isEmpty())
    @Test fun toJsonRoundTrips() {
        val l = listOf(PlaylistListLogic.Entry("A", "http://a?x=1&y=2"), PlaylistListLogic.Entry("B", "http://b"))
        assertEquals(l, PlaylistListLogic.parse(PlaylistListLogic.toJson(l)))
    }
}
