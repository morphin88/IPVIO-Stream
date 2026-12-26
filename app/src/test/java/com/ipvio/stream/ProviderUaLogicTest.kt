package com.ipvio.stream

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test

class ProviderUaLogicTest {
    private val a = "http://one.example/get.php?username=u&password=p&type=m3u_plus"
    private val b = "http://two.example/get.php?username=x&password=y&type=m3u_plus"
    private val sources = listOf(PlayerUaLogic.Source(a, false), PlayerUaLogic.Source(b, true))
    private val app = PlaylistUaLogic.pick(true, "9")

    /** Sends [url] through the interceptor; returns the identifiers that reached the server, which answers [codes] in turn. */
    private fun send(url: String, vararg codes: Int, own: String? = null): Pair<List<String?>, Int> {
        val seen = ArrayList<String?>()
        val server = Interceptor { chain ->
            seen.add(chain.request().header("User-Agent"))
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).message("m")
                .code(codes.getOrElse(seen.size - 1) { codes.last() }).body("".toResponseBody()).build()
        }
        val client = OkHttpClient.Builder().addInterceptor(ProviderUaLogic.Identify("9") { sources }).addInterceptor(server).build()
        val request = Request.Builder().url(url).apply { if (own != null) header("User-Agent", own) }.build()
        val code = client.newCall(request).execute().use { it.code }
        return seen to code
    }

    @Test fun eachRequestCarriesTheIdentifierOfItsPlaylist() {
        assertEquals(listOf(PlaylistUaLogic.VLC), send("http://one.example/player_api.php?username=u&password=p", 200).first)
        assertEquals(listOf(app), send("http://two.example/player_api.php?username=x&password=y&action=get_short_epg", 200).first)
        assertEquals(listOf(app), send("http://two.example/xmltv.php", 200).first)
    }

    @Test fun anAddressOfNoPlaylistAndAnOwnIdentifierStayAsTheyAre() {
        assertEquals(listOf<String?>(null), send("http://guide.example/epg.xml", 200).first)
        assertEquals(listOf<String?>("own"), send("http://one.example/x", 200, own = "own").first)
    }

    @Test fun aRefusalIsAskedOnceMoreAsBefore() {
        val (seen, code) = send("http://one.example/x", 403, 200)
        assertEquals(listOf(PlaylistUaLogic.VLC, null), seen)
        assertEquals(200, code)
        assertEquals(1, send("http://one.example/x", 429).first.size)
        assertEquals(1, send("http://one.example/x", 500).first.size)
    }
}
