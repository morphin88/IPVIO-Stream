package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-628 (#507): an own identifier per playlist. */
class CustomUaTest {
    private val own = PlayerUaLogic.Source("http://list.example/a.m3u", native = false, custom = "qqlive")
    private val plain = PlayerUaLogic.Source("http://other.example/b.m3u", native = false)

    @Test fun theOwnIdentifierWinsOverBothStandardOnes() {
        assertEquals("qqlive", PlaylistUaLogic.pick(true, "1.6", "qqlive"))
        assertEquals("IPVIOStream/1.6", PlaylistUaLogic.pick(true, "1.6"))
        assertEquals(PlaylistUaLogic.VLC, PlaylistUaLogic.pick(false, "1.6", ""))
    }

    @Test fun onlyWhatAHeaderCanCarryIsKept() {
        assertEquals("qqlive", PlaylistUaLogic.clean("  qqlive\n "))
        assertEquals("ab", PlaylistUaLogic.clean("a\r\nöb"))
        assertEquals(PlaylistUaLogic.MAX, PlaylistUaLogic.clean("x".repeat(500)).length)
        assertEquals("x".repeat(PlaylistUaLogic.MAX - 1), PlaylistUaLogic.clean("x".repeat(PlaylistUaLogic.MAX - 1) + " y"))
        assertEquals("", PlaylistUaLogic.clean(" öäü "))
    }

    @Test fun streamsOfThePlaylistAndOfItsCdnGetIt() {
        assertEquals("qqlive", PlayerUaLogic.forStream("http://list.example/1.ts", listOf(own, plain), "1.6"))
        assertEquals("qqlive", PlayerUaLogic.forStream("http://cdn.example/seg.ts", listOf(own), "1.6"))
        val same = own.copy(url = "http://third.example/c.m3u")
        assertEquals("qqlive", PlayerUaLogic.forStream("http://cdn.example/seg.ts", listOf(own, same), "1.6"))
    }

    @Test fun anotherPlaylistNeverGetsIt() {
        assertEquals(PlaylistUaLogic.VLC, PlayerUaLogic.forStream("http://other.example/1.ts", listOf(own, plain), "1.6"))
        // A host of none of the shown playlists, and they do not all have the same identifier: it may belong to the other one
        assertEquals(PlaylistUaLogic.VLC, PlayerUaLogic.forStream("http://cdn.example/seg.ts", listOf(own, plain), "1.6"))
        assertEquals(PlaylistUaLogic.VLC, PlayerUaLogic.forStream("http://cdn.example/seg.ts", listOf(own, own.copy(url = "http://x.example", custom = "abc")), "1.6"))
        assertEquals(PlaylistUaLogic.VLC, PlayerUaLogic.forStream("http://cdn.example/seg.ts", emptyList(), "1.6"))
    }

    @Test fun aLocalFileListGivesItsStreamsTheIdentifier() {
        val file = PlayerUaLogic.Source("file:///data/list.m3u", native = false, custom = "qqlive")
        assertEquals("qqlive", PlayerUaLogic.forStream("http://cdn.example/seg.ts", listOf(file), "1.6"))
    }

    @Test fun noOtherIdentifierReplacesItAfterARefusal() {
        DeviceUaLogic.clear()
        BrowserUa.clearAll()
        assertTrue(PlayerUaLogic.usesCustom("http://cdn.example/seg.ts", listOf(own)))
        assertFalse(PlayerUaLogic.usesCustom("http://other.example/1.ts", listOf(own, plain)))
        assertFalse(DeviceUaLogic.shouldTry(403, "list.example", null, false, listOf(own), 0L))
        assertFalse(DeviceUaLogic.shouldTry(403, "cdn.example", "list.example", false, listOf(own), 0L))
        assertTrue(DeviceUaLogic.shouldTry(403, "other.example", null, false, listOf(own, plain), 0L))
    }

    @Test fun backupServersAndProviderRequestsCarryIt() {
        val all = PlayerUaLogic.withBackups(listOf(own), listOf(listOf("http://list.example", "http://backup.example")))
        assertEquals("qqlive", all.last().custom)
        assertEquals("qqlive", ProviderUaLogic.uaFor("http://list.example/xmltv.php", all, "1.6"))
    }

    @Test fun theNewTextsAreTranslated() {
        loadT628Texts()
        for (line in DictT628.trim().lines()) {
            val cols = line.split('¦')
            assertEquals(cols[0], 16, cols.size)
            assertTrue(cols[0], cols.none { it.isBlank() })
        }
    }
}
