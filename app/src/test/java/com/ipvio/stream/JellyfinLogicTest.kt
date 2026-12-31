package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-709 (#621, B-1119): addresses and answers of a Jellyfin server. */
class JellyfinLogicTest {
    @Test fun serverAddress() {
        assertEquals("http://192.168.1.10:8096", JellyfinLogic.base(" 192.168.1.10:8096/ "))
        assertEquals("https://media.example/jf", JellyfinLogic.base("https://media.example/jf"))
        listOf("", "http://", "a b", "http://h?x=1", "http:///x").forEach { assertNull(it, JellyfinLogic.base(it)) }
    }

    @Test fun theHeaderCannotBeBrokenByADeviceName() {
        val h = JellyfinLogic.authorization("id", "My \"TV\"\n", "1.0", "tok")
        assertTrue(h.startsWith("MediaBrowser Client=\"IPVIO Stream\", Device=\"My TV\""))
        assertTrue(h.endsWith(", Token=\"tok\""))
    }

    @Test fun signInAnswer() {
        assertEquals("t" to "u", JellyfinLogic.signedIn("""{"AccessToken":"t","User":{"Id":"u"}}"""))
        assertNull(JellyfinLogic.signedIn("""{"AccessToken":"t"}"""))
        assertNull(JellyfinLogic.signedIn("<html>"))
    }

    @Test fun listAnswer() {
        val l = JellyfinLogic.entries(
            """{"Items":[
              {"Id":"a1","Name":"Film","Type":"Movie","ProductionYear":2020,"UserData":{"PlaybackPositionTicks":600000000,"Played":false}},
              {"Id":"b2","Name":"Pilot","Type":"Episode","ParentIndexNumber":1,"IndexNumber":2},
              {"Id":"../x","Name":"bad"},{"Id":"c3"}]}"""
        )
        assertEquals(listOf("a1", "b2"), l.map { it.id })
        assertEquals(60_000L, l[0].positionMs)
        assertEquals("Film (2020)", JellyfinLogic.label(l[0]))
        assertEquals("S01E02 · Pilot", JellyfinLogic.label(l[1]))
        assertTrue(JellyfinLogic.entries("nonsense").isEmpty())
    }
}
