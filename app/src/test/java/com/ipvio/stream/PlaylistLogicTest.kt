package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistLogicTest {
    @Test fun adressen() {
        assertEquals("http://a.tv/get.php?x=1", PlaylistLogic.normalizeUrl("  http://a.tv/get.php?x=1 "))
        assertEquals("https://a.tv:8080/list.m3u", PlaylistLogic.normalizeUrl("https://a.tv:8080/list.m3u"))
        assertEquals("http://u:p@a.tv/x", PlaylistLogic.normalizeUrl("http://u:p@a.tv/x"))
        assertNull(PlaylistLogic.normalizeUrl(""))
        assertNull(PlaylistLogic.normalizeUrl("a.tv/list.m3u"))
        assertNull(PlaylistLogic.normalizeUrl("file:///sdcard/x.m3u"))
        assertNull(PlaylistLogic.normalizeUrl("javascript:alert(1)"))
        assertNull(PlaylistLogic.normalizeUrl("http://"))
        assertNull(PlaylistLogic.normalizeUrl("http://a b.tv/x"))
    }

    @Test fun xtreamKodiertSonderzeichen() {
        val u = PlaylistLogic.xtreamUrl("server.tv:8080/", " max ", "p&ss#1+2")!!
        assertEquals("http://server.tv:8080/get.php?username=max&password=p%26ss%231%2B2&type=m3u_plus&output=ts", u)
        assertTrue(PlaylistLogic.xtreamUrl("https://s.tv", "a", "b")!!.startsWith("https://s.tv/get.php"))
        assertNull(PlaylistLogic.xtreamUrl("", "a", "b"))
        assertNull(PlaylistLogic.xtreamUrl("s.tv", "", "b"))
        assertNull(PlaylistLogic.xtreamUrl("s.tv", "a", " "))
    }

    @Test fun fehlertexteZeigenNieDieAdresse() {
        val secret = "http://s.tv/get.php?username=max&password=geheim"
        val list = listOf(
            IllegalArgumentException("Expected URL scheme but was $secret"),
            java.net.UnknownHostException("Unable to resolve host s.tv"),
            java.net.SocketTimeoutException("timeout $secret"),
            java.io.IOException("unexpected end of stream on $secret"),
            RuntimeException(secret)
        )
        for (e in list) assertFalse(PlaylistLogic.friendlyError(e).contains("geheim"))
        assertEquals("Keine Sender in der Playlist gefunden.", PlaylistLogic.friendlyError(PlaylistError("Keine Sender in der Playlist gefunden.")))
        // Out of memory must show the text the add screen recognises (it then offers "Sprachen wählen")
        assertEquals(PlaylistLogic.TOO_BIG_HINT, PlaylistLogic.friendlyError(OutOfMemoryError()))
        assertTrue(PlaylistLogic.httpError(403).contains("403"))
    }

    @Test fun pinSperreNachFuenfFehlversuchen() {
        val g = PinGuard(maxFails = 5, lockMs = 60_000)
        var now = 1_000_000L
        repeat(4) { assertFalse(g.record(false, now)) }
        assertEquals(0L, g.waitSec(now))
        assertTrue(g.record(false, now))          // 5th failed attempt locks
        assertEquals(60L, g.waitSec(now))
        now += 30_000; assertEquals(30L, g.waitSec(now))
        now += 30_000; assertEquals(0L, g.waitSec(now))
        assertFalse(g.record(true, now))
    }
}

/** Titles from the playlist: HTML characters and the "|EN|" tag (round 12). */
class TitleTextTest {
    @Test fun htmlZeichen() {
        assertEquals("Asterix & Obelix: The Big Fight", TitleText.decode("Asterix &amp; Obelix: The Big Fight"))
        assertEquals("Agatha Christie's Seven Dials", TitleText.decode("Agatha Christie&#039;s Seven Dials"))
        assertEquals("Agatha Christie's", TitleText.decode("Agatha Christie&amp;#039;s"))     // double-encoded
        assertEquals("Café \"Größe\"", TitleText.decode("Caf&eacute; &quot;Gr&ouml;&szlig;e&quot;"))
        assertEquals("A'B", TitleText.decode("A&#x27;B"))
        assertEquals("Tom & Jerry", TitleText.decode("Tom & Jerry"))                             // no entry: stays
        assertEquals("a &foo; b", TitleText.decode("a &foo; b"))
        assertEquals("x &#0; y", TitleText.decode("x &#0; y"))                                   // do not insert control characters
    }

    @Test fun kennungAmAnfang() {
        assertEquals("When The War Is Over", TitleText.title("|EN| When The War Is Over"))
        assertEquals("When The War Is Over", TitleText.title("EN| When The War Is Over"))
        assertEquals("Agatha Christie's Seven Dials", TitleText.title("EN| Agatha Christie&#039;s Seven Dials"))
        assertEquals("Dark", TitleText.title("[DE] Dark"))
        assertEquals("CSI: Miami", TitleText.title("CSI: Miami"))                                 // colon stays
        assertEquals("EN|", TitleText.title("EN|"))                                               // nothing left: unchanged
        assertEquals("Rock | Pop", TitleText.title("Rock | Pop"))
    }

    @Test fun serieBehaeltIdUndBekommtSchoenenTitel() {
        val m3u = """#EXTM3U
#EXTINF:-1 group-title="|EN| NEW SERIES 2026",|EN| When The War Is Over S01 E01
http://h/series/u/p/1.mkv
#EXTINF:-1 group-title="|EN| NEW SERIES 2026",|EN| When The War Is Over S01 E02
http://h/series/u/p/2.mkv
#EXTINF:-1 group-title="|EN| MOVIES",|EN| Asterix &amp; Obelix (2025)
http://h/movie/u/p/9.mkv
"""
        val items = M3uParser.parseStream(java.io.StringReader(m3u)).items
        val s = items.single { it.kind == Kind.SERIES }
        assertEquals("When The War Is Over", s.title)
        assertEquals(2, s.episodes.size)
        assertTrue(s.id.startsWith("s_"))
        assertEquals("Asterix & Obelix", items.single { it.kind == Kind.MOVIE }.title)
    }
}

/** Round 14: duplicate titles and short version of the description. */
class Runde14ListTest {
    @Test fun ersterJeSchluessel() {
        assertEquals(listOf("a1", "b1", "c1"), PlaylistLogic.firstPerKey(listOf("a1", "b1", "a2", "c1", "b2")) { it.take(1) })
        assertEquals(emptyList<String>(), PlaylistLogic.firstPerKey(emptyList<String>()) { it })
    }

    @Test fun kurzfassung() {
        assertEquals("Kurz.", TitleText.short("  Kurz.  "))
        val long = (1..80).joinToString(" ") { "Wort$it" }
        val s = TitleText.short(long)
        assertTrue(s.length <= 250)
        assertTrue(s.endsWith("…"))
        assertFalse(s.contains("  "))
        // shortened at a word boundary
        assertTrue(s.removeSuffix("…").split(" ").all { it.startsWith("Wort") && it.length > 4 })
    }

    @Test fun unexpectedLoadError_namesThePlaceInTheApp() {
        val e = runCatching { error("boom") }.exceptionOrNull()!!
        val msg = PlaylistLogic.friendlyError(e)
        assertTrue(msg, msg.startsWith("Laden fehlgeschlagen (IllegalStateException, PlaylistLogicTest.kt:"))
    }

    @Test fun apiIsTriedWhenGetPhpDeliversNothing() {
        val tried = { e: java.io.IOException -> PlaylistLogic.apiAfterNoData(e, hasData = false) }
        assertTrue(tried(java.net.SocketException("Connection reset")))
        assertTrue(tried(java.io.IOException("unexpected end of stream on http://s.tv/...")))
        assertTrue(tried(java.net.SocketTimeoutException("timeout")))
        assertFalse(tried(java.net.UnknownHostException("s.tv")))
        assertFalse(tried(java.net.ConnectException("refused")))
        assertFalse(tried(javax.net.ssl.SSLHandshakeException("bad certificate")))
        assertFalse(tried(java.io.IOException("write failed: ENOSPC (No space left on device)")))
        // Cut off in the middle of the list: the retry with resume stays
        assertFalse(PlaylistLogic.apiAfterNoData(java.net.SocketException("Connection reset"), hasData = true))
    }

    /** #282 against a real socket: the server reads the request and resets the connection, as the provider does. */
    @Test fun resetFromARealSocketLeadsToTheApi() {
        java.net.ServerSocket(0, 5, java.net.InetAddress.getByName("127.0.0.1")).use { server ->
            val t = Thread {
                runCatching {
                    while (true) server.accept().use { s ->
                        s.getInputStream().read(ByteArray(4096))
                        s.setSoLinger(true, 0)   // close with a TCP reset
                    }
                }
            }.apply { isDaemon = true; start() }
            val request = okhttp3.Request.Builder().url("http://127.0.0.1:" + server.localPort + "/get.php").build()
            val error = runCatching { okhttp3.OkHttpClient().newCall(request).execute().close() }.exceptionOrNull()
            assertTrue("expected an IOException, got $error", error is java.io.IOException)
            assertTrue(PlaylistLogic.apiAfterNoData(error as java.io.IOException, hasData = false))
        }
    }
}
