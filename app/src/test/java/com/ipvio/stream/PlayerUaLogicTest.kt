package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-235: the player sends the same User-Agent the stream's playlist was loaded with (pure, no Android). */
class PlayerUaLogicTest {

    private val xtream = PlayerUaLogic.Source("http://line.example.com:8080/get.php?username=a&password=b&type=m3u_plus", native = false)
    private val nativeList = PlayerUaLogic.Source("https://other.example.org/list.m3u", native = true)
    private val stalker = PlayerUaLogic.Source("stalker:http://portal.example.net/c/#mac=00:1A:79:00:00:01", native = false)
    private val sources = listOf(xtream, nativeList, stalker)

    @Test
    fun streamOnPlaylistHost_getsVlcValue() {
        assertEquals(PlaylistUaLogic.VLC, PlayerUaLogic.forStream("http://line.example.com:8080/movie/a/b/12.mp4", sources, "1.5"))
    }

    @Test
    fun hostMatchIgnoresCaseAndPort() {
        assertEquals(PlaylistUaLogic.VLC, PlayerUaLogic.forStream("http://LINE.example.com/live/a/b/1.ts", listOf(nativeList, xtream), "1.5"))
    }

    @Test
    fun playlistThatOptedIn_getsAppIdentifier() {
        assertEquals("IPVIOStream/1.5", PlayerUaLogic.forStream("https://other.example.org/vod/x.mkv", sources, "1.5"))
    }

    @Test
    fun stalkerPortal_getsMagIdentifier() {
        assertEquals(StalkerLogic.UA, PlayerUaLogic.forStream("http://portal.example.net/play/live.php?stream=5", sources, "1.5"))
    }

    @Test
    fun unknownHost_getsVlcDefault() {
        assertEquals(PlaylistUaLogic.VLC, PlayerUaLogic.forStream("http://cdn.elsewhere.tv/seg1.ts", sources, "1.5"))
    }

    @Test
    fun noPlaylists_getsVlcDefault() {
        assertEquals(PlaylistUaLogic.VLC, PlayerUaLogic.forStream("http://line.example.com/x.ts", emptyList(), "1.5"))
    }

    @Test
    fun localOrMalformedAddress_getsVlcDefault() {
        assertEquals(PlaylistUaLogic.VLC, PlayerUaLogic.forStream("file:///data/rec.ts", sources, "1.5"))
        assertEquals(PlaylistUaLogic.VLC, PlayerUaLogic.forStream("not a url", sources, "1.5"))
        assertEquals(PlaylistUaLogic.VLC, PlayerUaLogic.forStream("", sources, "1.5"))
    }

    @Test
    fun userInfoInAddressIsNotTakenAsHost() {
        assertEquals("IPVIOStream/1.5", PlayerUaLogic.forStream("https://u:p@other.example.org/v.mp4", sources, "1.5"))
    }

    @Test
    fun backupServerOfAPlaylist_getsThatPlaylistsIdentifier() {
        // Review finding: after a failover the stream is on a backup host that no playlist address names
        val groups = listOf(listOf("https://other.example.org", "http://mirror.example.net:8000"), listOf("http://line.example.com:8080"))
        val all = PlayerUaLogic.withBackups(sources, groups)
        assertEquals("IPVIOStream/1.5", PlayerUaLogic.forStream("http://mirror.example.net:8000/movie/a/b/9.mp4", all, "1.5"))
        assertEquals(PlaylistUaLogic.VLC, PlayerUaLogic.forStream("http://line.example.com:8080/live/a/b/1.ts", all, "1.5"))
    }

    @Test
    fun backupGroupWithoutMatchingPlaylist_addsNothing() {
        val groups = listOf(listOf("http://unknown.example.io", "http://mirror2.example.io"))
        assertEquals(sources, PlayerUaLogic.withBackups(sources, groups))
    }

    @Test
    fun hostOf_readsPlainAndStalkerAddresses() {
        assertEquals("line.example.com", PlayerUaLogic.hostOf(xtream.url))
        assertEquals("portal.example.net", PlayerUaLogic.hostOf(stalker.url))
        assertEquals(null, PlayerUaLogic.hostOf("stalker:#mac=00"))
    }
}
