package com.ipvio.stream

import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

/** T-580: which playlist a provider request belongs to, and which running requests "Cancel" ends. */
class ProviderCallLogicTest {
    private val one = "http://p.example:8080/get.php?username=u&password=12&type=m3u_plus"
    private val two = "http://p.example:8080/get.php?username=u&password=123"
    private val list = "https://other.example/list.m3u"
    private val portal = "stalker:http://box.example/c/#mac=00:1A:79:00:00:01"

    private fun api(url: String) = XtreamLogic.api(XtreamLogic.fromUrl(url)!!, "get_series_info", "&series_id=5")

    @Test
    fun theLoginDecidesBeforeTheServer() {
        assertEquals(two, ProviderCallLogic.playlistOf(api(two), listOf(portal, one, two)))
        assertEquals(one, ProviderCallLogic.playlistOf(api(one), listOf(two, one)))
    }

    @Test
    fun aLoginNobodyHasGoesByTheServer() {
        val old = "http://P.example:8080/player_api.php?username=old&password=old"
        assertEquals(one, ProviderCallLogic.playlistOf(old, listOf(list, one, two)))
        assertEquals(list, ProviderCallLogic.playlistOf("https://other.example/x", listOf(one, list)))
    }

    @Test
    fun anotherServerAPortalAndNoAddressGiveNone() {
        assertNull(ProviderCallLogic.playlistOf("http://box.example/player_api.php?username=u&password=p", listOf(portal, one)))
        assertNull(ProviderCallLogic.playlistOf("http://new.example/player_api.php?username=u&password=p", listOf(one, two)))
        assertNull(ProviderCallLogic.playlistOf("", listOf(one)))
    }

    @Test
    fun anotherIdentifierIsTriedOnlyAfterARefusal() {
        for (s in listOf(401, 403, 404, 406)) assertTrue(ProviderCallLogic.refused(s))
        for (s in listOf(200, 302, 429, 500, 503, 520, 884)) assertFalse(ProviderCallLogic.refused(s))
    }

    @Test
    fun onlyTheRequestsOfThePortalLoadAreEnded() {
        ServerSocket(0, 50, InetAddress.getByName("127.0.0.1")).use { silent ->
            val base = "http://127.0.0.1:${silent.localPort}"
            val client = OkHttpClient()
            fun call(url: String, box: Boolean) = client.newCall(Request.Builder().url(url).apply { if (box) header("X-User-Agent", "Model: MAG250") }.build())
            val calls = listOf(
                call("$base/portal.php?type=vod&action=get_ordered_list", true),   // the load
                call("$base/portal.php?type=itv&action=create_link", true),        // a title that is being started
                call("$base/live/1.ts", false),                                     // a stream
                call("http://localhost:${silent.localPort}/portal.php?action=get_genres", true)   // another portal
            )
            val threads = calls.map { thread(isDaemon = true) { runCatching { it.execute().close() } } }
            try {
                val end = System.nanoTime() + 5_000_000_000
                while (client.dispatcher.runningCalls().size < calls.size && System.nanoTime() < end) Thread.sleep(5)
                assertEquals(0, ProviderCallLogic.endPortalCalls(client.dispatcher, listOf("$base/get.php")))
                assertEquals(1, ProviderCallLogic.endPortalCalls(client.dispatcher, listOf("stalker:$base/portal.php#mac=00:1A:79:00:00:01")))
                assertEquals(listOf(true, false, false, false), calls.map { it.isCanceled() })
            } finally {
                calls.forEach { it.cancel() }
                threads.forEach { it.join(2_000) }
            }
        }
    }
}
