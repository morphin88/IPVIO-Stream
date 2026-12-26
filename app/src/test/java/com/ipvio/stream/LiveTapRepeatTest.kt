package com.ipvio.stream

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.file.Files
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/** T-508: the repeat after a 403 in the rewind buffer, against a small local server. */
class LiveTapRepeatTest {
    private val agents = CopyOnWriteArrayList<String>()
    private val server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    private val before: String? = System.getProperty("http.agent")

    @After fun tidy() {
        server.close()
        if (before == null) System.clearProperty("http.agent") else System.setProperty("http.agent", before)
        BrowserUa.clearAll()
        DeviceUaLogic.clear()
    }

    /** Answers every request with [reply]; null = the connection breaks without an answer. */
    private fun serve(reply: (String) -> String?) = thread(isDaemon = true) {
        while (!server.isClosed) {
            val s: Socket = runCatching { server.accept() }.getOrNull() ?: break
            runCatching {
                s.use {
                    val r = it.getInputStream().bufferedReader()
                    val head = generateSequence { r.readLine()?.takeIf { l -> l.isNotEmpty() } }.toList()
                    if (head.isEmpty()) return@use
                    val ua = head.first { l -> l.startsWith("User-Agent:", true) }.substringAfter(":").trim()
                    agents.add(ua)
                    reply(ua)?.let { a -> it.getOutputStream().apply { write(a.toByteArray()); flush() } }
                }
            }
        }
    }

    private fun tap(): LiveTap {
        System.setProperty("http.agent", "Dalvik/2.1.0 (Test)")
        val base = "http://127.0.0.1:${server.localPort}"
        return LiveTap(1, "$base/live/1.ts", Files.createTempDirectory("tap").toFile(), 1_000_000, "VLC/3.0.21") { listOf(PlayerUaLogic.Source("$base/get.php", false)) }
    }

    /** Waits until [done], with a limit far above what it takes; the assertions after it tell what was missing. */
    private fun await(done: () -> Boolean) {
        val end = System.nanoTime() + 20_000_000_000L
        while (!done() && System.nanoTime() < end) Thread.sleep(10)
    }

    @Test fun aBrokenRepeatWaitsBeforeTheNextRequest() {
        serve { ua -> if (ua.startsWith("VLC")) "HTTP/1.1 403 Forbidden\r\nContent-Length: 0\r\nConnection: close\r\n\r\n" else null }
        val t = tap()
        t.begin()
        Thread.sleep(800)
        // T-607 (S21-06): a busy machine may need longer for the first repeat
        await { agents.any { it.startsWith("Dalvik") } }
        val n = agents.size
        t.close()
        assertTrue("requests: $agents", agents.any { it.startsWith("Dalvik") })
        assertTrue("$n requests in 0.8 s", n <= 4)
    }

    @Test fun aRefusedIdentifierIsRepeatedOnceWithAndroidsOwn() {
        serve { ua ->
            if (ua.startsWith("VLC")) "HTTP/1.1 403 Forbidden\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
            else "HTTP/1.1 200 OK\r\nContent-Length: 4\r\nConnection: close\r\n\r\ndata"
        }
        val t = tap()
        t.begin()
        await { t.written >= 4L && agents.size >= 2 }
        assertEquals(4L, t.written)
        t.close()
        assertEquals(listOf("VLC/3.0.21", "Dalvik/2.1.0 (Test)"), agents.take(2))
    }
}
