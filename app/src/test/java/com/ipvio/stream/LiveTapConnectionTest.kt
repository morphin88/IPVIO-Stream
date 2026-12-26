package com.ipvio.stream

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.file.Files
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

/** T-546: how the live buffer gets and keeps its one connection, against a small local server. */
class LiveTapConnectionTest {
    private class Req(val path: String, val headers: Map<String, String>)

    private val server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    private val base = "http://127.0.0.1:${server.localPort}"
    private val requests = CopyOnWriteArrayList<Req>()
    /** Connections that are open right now, and the most there ever were at the same time. */
    private val open = AtomicInteger()
    private val most = AtomicInteger()
    private val taps = ArrayList<LiveTap>()
    private val mac = "00:1A:79:00:00:01"

    @After fun tidy() {
        taps.forEach { it.close() }
        server.close()
        BrowserUa.clearAll()
        DeviceUaLogic.clear()
    }

    private val refuse = "HTTP/1.1 403 Forbidden\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
    private val short = "HTTP/1.1 200 OK\r\nContent-Length: 4\r\nConnection: close\r\n\r\ndata"
    /** 200 and data every 50 ms until the other side hangs up. */
    private val stream = "stream"

    private fun serve(reply: (Int, Req) -> String) = thread(isDaemon = true) {
        while (!server.isClosed) {
            val s = runCatching { server.accept() }.getOrNull() ?: break
            thread(isDaemon = true) {
                runCatching {
                    s.use {
                        val r = it.getInputStream().bufferedReader()
                        val head = generateSequence { r.readLine()?.takeIf { l -> l.isNotEmpty() } }.toList()
                        if (head.isEmpty()) return@use
                        val now = open.incrementAndGet()
                        most.accumulateAndGet(now, ::maxOf)
                        try {
                            val req = Req(head[0].split(' ')[1], head.drop(1).associate { l -> l.substringBefore(':').lowercase() to l.substringAfter(':').trim() })
                            requests.add(req)
                            val answer = reply(requests.size, req)
                            val o = it.getOutputStream()
                            if (answer != stream) { o.write(answer.toByteArray()); o.flush(); return@use }
                            o.write("HTTP/1.1 200 OK\r\nConnection: close\r\n\r\n".toByteArray())
                            while (true) { o.write(ByteArray(188)); o.flush(); Thread.sleep(50) }
                        } finally { open.decrementAndGet() }
                    }
                }
            }
        }
    }

    private fun dir() = Files.createTempDirectory("tap").toFile()

    private fun waitFor(ms: Long, done: () -> Boolean): Boolean {
        val end = System.nanoTime() + ms * 1_000_000
        while (System.nanoTime() < end) { if (done()) return true; Thread.sleep(20) }
        return done()
    }

    private fun portal(m: String = mac) = PlayerUaLogic.Source("stalker:$base/c/#mac=$m", false)
    private fun xtream() = PlayerUaLogic.Source("$base/get.php?username=a&password=b", false)

    @Test fun thePortalGetsItsCookieButNoOtherHost() {
        val other = "http://localhost:${server.localPort}/cdn/1.ts"
        serve { _, r -> if (r.path.startsWith("/play")) "HTTP/1.1 302 Found\r\nLocation: $other\r\nContent-Length: 0\r\nConnection: close\r\n\r\n" else stream }
        val t = LiveTap(1, "$base/play/1.ts", dir(), 1_000_000, "MAG") { listOf(portal()) }.also { taps.add(it) }
        t.begin()
        assertTrue("data", waitFor(5_000) { t.written > 0 })
        assertEquals(listOf("/play/1.ts", "/cdn/1.ts"), requests.map { it.path }.take(2))
        assertEquals(StalkerLogic.cookie(mac), requests[0].headers["cookie"])
        assertNull("cookie on another host", requests[1].headers["cookie"])
    }

    @Test fun aRefusalWhileTheOldConnectionStillCountsIsNotTheEnd() {
        serve { n, _ -> if (n <= 1) refuse else stream }
        val t = LiveTap(1, "$base/live/1.ts", dir(), 1_000_000, "VLC") { listOf(xtream()) }.also { taps.add(it) }
        t.begin()
        assertTrue("requests ${requests.size}, failure ${t.failure}", waitFor(6_000) { t.written > 0 })
        assertNull(t.failure)
        assertEquals("connections at once", 1, most.get())
    }

    @Test fun aServerThatClosesAtOnceIsAskedLessAndLessOften() {
        serve { _, _ -> short }
        val t = LiveTap(1, "$base/live/1.ts", dir(), 1_000_000, "VLC") { listOf(xtream()) }.also { taps.add(it) }
        t.begin()
        Thread.sleep(2_700)   // pauses of 1 and 2 s: requests at 0, 1 and 3 s; before at 0, 1 and 2 s
        assertTrue("${requests.size} requests in 2.7 s", requests.size in 1..2)
    }

    @Test fun anAddressThatCannotBeAskedEndsTheBufferNotTheApp() {
        val crash = CopyOnWriteArrayList<Throwable>()
        val before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, e -> crash.add(e) }
        try {
            val t = LiveTap(1, "http://127.0.0.1:99999/live/1.ts", dir(), 1_000_000, "VLC") { emptyList() }.also { taps.add(it) }
            t.begin()
            assertTrue("failure", waitFor(2_000) { t.failure != null || crash.isNotEmpty() })
            assertEquals(emptyList<Throwable>(), crash)
        } finally { Thread.setDefaultUncaughtExceptionHandler(before) }
    }

    private val failing = "HTTP/1.1 520 Error\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
    private val channel = StalkerLogic.itemUrl(StalkerLogic.parse(portal().url)!!.key, "live", "ffrt http://localhost/ch/1")

    private fun portalTap(path: String, fresh: (String) -> String? = { null }) =
        LiveTap(1, base + path, dir(), 1_000_000, "MAG", channel, fresh) { listOf(portal()) }.also { taps.add(it) }

    @Test fun aRefusedPortalChannelGoesOnAtANewAddress() {
        val asked = CopyOnWriteArrayList<String>()
        serve { _, r -> if (r.path == "/play/1") refuse else stream }
        val t = portalTap("/play/1") { asked.add(it); "$base/play/2" }
        t.begin()
        assertTrue("data", waitFor(6_000) { t.written > 0 })
        assertEquals(listOf("/play/1", "/play/2"), requests.map { it.path })
        assertEquals(listOf(channel), asked)
        assertNull(t.failure)
        assertEquals("$base/play/2", t.url)
        assertEquals("connections at once", 1, most.get())
    }

    @Test fun aLoginThatIsAlwaysRefusedEndsTheBuffer() {
        serve { _, _ -> refuse }
        val t = LiveTap(1, "$base/live/1.ts", dir(), 1_000_000, "VLC") { listOf(xtream()) }.also { taps.add(it) }
        t.begin()
        assertTrue("failure", waitFor(12_000) { t.failure != null })
        assertEquals(PlaylistLogic.httpError(403), t.failure)
        assertEquals("first request, then after 3 and 5 s", 3, requests.size)
    }

    @Test fun aRefusalOfAnotherServerEndsTheBufferAtOnce() {
        serve { _, _ -> refuse }
        val t = LiveTap(1, "$base/live/1.ts", dir(), 1_000_000, "VLC") { listOf(PlayerUaLogic.Source("http://provider.example/get.php", false)) }.also { taps.add(it) }
        t.begin()
        assertTrue("failure", waitFor(2_000) { t.failure != null })
        assertEquals(1, requests.size)
    }

    @Test fun aNewAddressReplacesTheOneThatFailsAtOnce() {
        serve { _, r -> if (r.path == "/play/1") failing else stream }
        val t = portalTap("/play/1")
        t.begin()
        assertTrue("three failed rounds", waitFor(6_000) { requests.size == 3 })   // the next one is 4 s away
        t.renew("$base/play/2")
        assertTrue("data", waitFor(1_500) { t.written > 0 })
        assertEquals("/play/2", requests.last().path)
        assertEquals("connections at once", 1, most.get())
    }

    @Test fun aNewAddressLeavesAWorkingConnectionAlone() {
        serve { _, _ -> stream }
        val t = portalTap("/play/1")
        t.begin()
        assertTrue("data", waitFor(3_000) { t.written > 0 })
        t.renew("$base/play/2")
        val n = t.written
        assertTrue("goes on", waitFor(2_000) { t.written > n + 1_000 })
        assertEquals("one request, one connection", listOf("/play/1"), requests.map { it.path })
        // Only the next connection uses it
        t.kick()
        assertTrue("next connection", waitFor(3_000) { requests.size == 2 })
        assertEquals("/play/2", requests.last().path)
        assertEquals("connections at once", 1, most.get())
    }

    @Test fun aBufferServesItsAddressAndItsPortalChannelUntilItEnds() {
        val other = StalkerLogic.itemUrl(1, "live", "ffrt http://localhost/ch/2")
        val t = portalTap("/play/1")
        assertTrue("same channel, new address", LiveTaps.serves(t, "$base/play/9", channel))
        assertTrue("same address", LiveTaps.serves(t, "$base/play/1", null))
        assertFalse("other channel", LiveTaps.serves(t, "$base/play/9", other))
        assertFalse("no portal", LiveTaps.serves(t, "$base/play/9", null))
        val direct = LiveTap(2, "$base/live/1.ts", dir(), 1_000_000, "VLC").also { taps.add(it) }
        assertFalse("no portal on both sides", LiveTaps.serves(direct, "$base/live/2.ts", null))
        t.close()
        assertFalse("closed", LiveTaps.serves(t, "$base/play/9", channel))
    }

    @Test fun aFailedBufferIsNotSharedAgain() {
        serve { _, _ -> "HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n" }
        val t = portalTap("/play/1") { "$base/play/2" }
        t.begin()
        assertTrue("failure", waitFor(2_000) { t.failure != null })
        assertFalse("a new address needs a new buffer", LiveTaps.serves(t, "$base/play/2", channel))
    }

    @Test fun aBufferClosedBeforeItsRequestOpensNoConnection() {
        serve { _, _ -> stream }
        val t = portalTap("/play/1")
        t.close()
        t.begin()
        Thread.sleep(300)
        assertEquals(0, requests.size)
    }
}
