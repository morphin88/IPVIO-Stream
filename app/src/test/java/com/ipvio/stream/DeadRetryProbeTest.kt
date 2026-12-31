package com.ipvio.stream

import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.util.Collections
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** T-684: what counts as an answering channel, against a small local provider with dead channels that come back. */
class DeadRetryProbeTest {
    private class Reply(val status: Int, val body: String, val type: String = "application/octet-stream")

    private val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    private val base = "http://127.0.0.1:${socket.localPort}"
    private val asked = Collections.synchronizedList(ArrayList<String>())
    @Volatile private var reply: (String) -> Reply = { Reply(404, "") }
    @Volatile private var slowMs = 0L
    private val probe = DeadRetryProbe(OkHttpClient.Builder().readTimeout(10, TimeUnit.SECONDS).build())

    init {
        thread(isDaemon = true) {
            while (!socket.isClosed) {
                val s = runCatching { socket.accept() }.getOrNull() ?: break
                thread(isDaemon = true) {
                    runCatching {
                        s.use {
                            val r = it.getInputStream().bufferedReader()
                            val path = generateSequence { r.readLine()?.takeIf { l -> l.isNotEmpty() } }.toList().first().split(' ')[1]
                            asked.add(path)
                            Thread.sleep(slowMs)
                            val a = reply(path)
                            val body = a.body.toByteArray()
                            it.getOutputStream().apply {
                                write("HTTP/1.1 ${a.status} x\r\nContent-Type: ${a.type}\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n".toByteArray())
                                write(body); flush()
                            }
                        }
                    }
                }
            }
        }
    }

    @After fun tidy() = socket.close()

    private fun ask(path: String) = probe.probe(base + path, mapOf("User-Agent" to "test"))

    @Test fun aDeadChannelThatComesBackAnswers() {
        assertFalse(ask("/1.ts").alive)
        assertEquals(404, ask("/1.ts").status)
        reply = { Reply(200, "G" + "x".repeat(4000)) }
        assertTrue(ask("/1.ts").alive)
    }

    @Test fun refusalsKeepTheirStatusAndAnErrorPageIsNoStream() {
        for (code in listOf(401, 403, 429, 503)) {
            reply = { Reply(code, "no") }
            assertEquals(DeadRetryLogic.Answer(false, code), ask("/1.ts"))
        }
        reply = { Reply(200, "<html>offline</html>", "text/html") }
        assertFalse(ask("/1.ts").alive)
        reply = { Reply(200, """{"error":"expired"}""") }
        assertFalse(ask("/1.ts").alive)
        reply = { Reply(200, "") }
        assertFalse(ask("/1.ts").alive)
    }

    @Test fun aPlaylistIsFollowedToItsNewestPart() {
        reply = { p ->
            when (p) {
                "/a.m3u8" -> Reply(200, "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=1\nlow/b.m3u8\n")
                "/low/b.m3u8" -> Reply(200, "#EXTM3U\n#EXTINF:4,\n1.ts\n#EXTINF:4,\n2.ts\n")
                "/low/2.ts" -> Reply(200, "G data")
                else -> Reply(404, "")
            }
        }
        assertTrue(ask("/a.m3u8").alive)
        assertEquals(listOf("/a.m3u8", "/low/b.m3u8", "/low/2.ts"), asked.toList())
    }

    @Test fun aPlaylistWithGonePartsOrNoPartsDoesNotCount() {
        reply = { p -> if (p == "/a.m3u8") Reply(200, "#EXTM3U\n#EXTINF:4,\ngone.ts\n") else Reply(404, "") }
        assertEquals(DeadRetryLogic.Answer(false, 404), ask("/a.m3u8"))
        reply = { Reply(200, "#EXTM3U\n#EXT-X-TARGETDURATION:4\n") }
        assertFalse(ask("/a.m3u8").alive)
    }

    @Test fun noServerIsNoAnswer() {
        socket.close()
        assertEquals(DeadRetryLogic.Answer(false, 0), ask("/1.ts"))
    }

    @Test fun cancelEndsARunningRequest() {
        slowMs = 20_000
        thread { Thread.sleep(300); probe.cancel() }
        val start = System.currentTimeMillis()
        val result = runCatching { ask("/1.ts") }
        assertTrue(result.exceptionOrNull() is DeadRetryLogic.Interrupted)
        assertTrue(System.currentTimeMillis() - start < 5_000)
    }
}
