package com.ipvio.stream

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

/** T-540: a playlist with backup servers, against small local servers. The refusals carry a body, as real servers send one. */
class HostFailoverInterceptorTest {
    private val loopback = InetAddress.getByName("127.0.0.1")
    private val servers = ArrayList<Server>()
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(HostFailover.Interceptor).build()

    /** Answers every request with [head] and [body], then closes the connection, or keeps it open when [hold] is set. */
    private inner class Server(val head: String, val body: String, val hold: Boolean = false) {
        private val socket = ServerSocket(0, 50, loopback)
        val base = "http://127.0.0.1:${socket.localPort}"
        val requests = AtomicInteger()
        val answered = CountDownLatch(1)
        /** Counted down when the client has closed the connection of a [hold] answer. */
        val hungUp = CountDownLatch(1)

        init {
            servers.add(this)
            thread(isDaemon = true) {
                while (!socket.isClosed) {
                    val s = runCatching { socket.accept() }.getOrNull() ?: break
                    thread(isDaemon = true) {
                        runCatching {
                            s.use {
                                val r = it.getInputStream().bufferedReader()
                                if (generateSequence { r.readLine()?.takeIf { l -> l.isNotEmpty() } }.toList().isEmpty()) return@use
                                requests.incrementAndGet()
                                it.getOutputStream().apply { write("$head\r\nConnection: close\r\n\r\n$body".toByteArray()); flush() }
                                answered.countDown()
                                if (hold) { runCatching { r.read() }; hungUp.countDown() }
                            }
                        }
                    }
                }
            }
        }

        fun stop() = socket.close()
    }

    private fun server(status: String, body: String, type: String = "text/html") =
        Server("HTTP/1.1 $status\r\nContent-Type: $type\r\nContent-Length: ${body.toByteArray().size}", body)

    /** Sends the headers and the start of the body, then nothing more. */
    private fun stalling(status: String) = Server("HTTP/1.1 $status\r\nContent-Type: text/html\r\nContent-Length: 1000", "start", hold = true)

    /** A server that is switched off. */
    private fun dead() = server("200 OK", "never").also { it.stop() }

    private fun group(vararg s: Server) = HostFailover.setGroups(listOf(s.map { it.base }))

    private fun call(s: Server) = client.newCall(Request.Builder().url(s.base + "/player_api.php?username=u").build())

    private fun <T> ask(s: Server, read: (Response) -> T): T = call(s).execute().use(read)

    /** No connection is held by an answer that nobody closed. */
    private fun assertNothingOpen() =
        assertEquals("connections in use", 0, client.connectionPool.connectionCount() - client.connectionPool.idleConnectionCount())

    @After fun tidy() {
        HostFailover.setGroups(emptyList())
        servers.forEach { it.stop() }
        client.dispatcher.executorService.shutdown()
        client.connectionPool.evictAll()
    }

    @Test fun aRefusalWithABodyMovesOnToTheBackupServer() {
        for (status in listOf("401 Unauthorized", "403 Forbidden", "404 Not Found", "500 Internal Server Error", "503 Service Unavailable")) {
            val main = server(status, "<html>refused</html>")
            val backup = server("200 OK", "list")
            group(main, backup)
            assertEquals(status, "200 list", ask(main) { "${it.code} ${it.body!!.string()}" })
            assertEquals(status, 1, main.requests.get())
            assertEquals(status, 1, backup.requests.get())
            assertEquals(status, false, HostFailover.health(main.base)?.ok)
            assertEquals(status, true, HostFailover.health(backup.base)?.ok)
            // The next request goes to the working server at once
            assertEquals(status, "list", ask(main) { it.body!!.string() })
            assertEquals(status, 1, main.requests.get())
        }
        assertNothingOpen()
    }

    @Test fun twoRefusalsMoveOnToTheThirdServer() {
        val main = server("403 Forbidden", "first")
        val second = server("502 Bad Gateway", "second")
        val third = server("200 OK", "list")
        group(main, second, third)
        assertEquals("list", ask(main) { it.body!!.string() })
        assertNothingOpen()
    }

    @Test fun theRefusalComesBackWhenNoOtherServerAnswers() {
        val main = server("403 Forbidden", "<html>blocked: ü</html>", "text/html; charset=utf-8")
        group(main, dead(), dead())
        ask(main) {
            assertEquals(403, it.code)
            assertEquals("Forbidden", it.message)
            assertEquals("text/html; charset=utf-8", it.header("Content-Type"))
            assertEquals("text/html; charset=utf-8", it.body!!.contentType().toString())
            assertEquals("<html>blocked: ü</html>", it.body!!.string())
        }
        assertNothingOpen()
    }

    @Test fun theLastServersOwnRefusalIsReturnedWhenAllRefuse() {
        val main = server("403 Forbidden", "first")
        val backup = server("404 Not Found", "second")
        group(main, backup)
        assertEquals("404 second", ask(main) { "${it.code} ${it.body!!.string()}" })
        assertNothingOpen()
    }

    @Test fun aVeryLongRefusalIsKeptOnlyInPart() {
        val main = server("500 Internal Server Error", "x".repeat(3_000_000))
        group(main, dead())
        ask(main) {
            assertEquals(500, it.code)
            val n = it.body!!.string().length
            assertTrue("$n characters", n in 1..100_000)
        }
        assertNothingOpen()
    }

    @Test fun aRefusalWhoseBodyNeverEndsDoesNotHoldUpTheBackupServer() {
        val main = stalling("403 Forbidden")
        val backup = server("200 OK", "list")
        group(main, backup)
        val t = System.nanoTime()
        assertEquals("list", ask(main) { it.body!!.string() })
        val ms = (System.nanoTime() - t) / 1_000_000
        assertTrue("$ms ms", ms < 10_000)
        assertTrue("connection closed", main.hungUp.await(5, TimeUnit.SECONDS))
        assertNothingOpen()
    }

    @Test fun aCancelledCallClosesTheRefusalAndAsksNoOtherServer() {
        val main = stalling("403 Forbidden")
        val backup = server("200 OK", "list")
        group(main, backup)
        val c = call(main)
        var error: Throwable? = null
        val t = thread { error = runCatching { c.execute().close() }.exceptionOrNull() }
        assertTrue(main.answered.await(5, TimeUnit.SECONDS))
        Thread.sleep(200)   // the client is now reading the refusal
        c.cancel()
        t.join(5_000)
        assertFalse("call ended", t.isAlive)
        assertTrue("$error", error is IOException)
        assertEquals(0, backup.requests.get())
        assertTrue("connection closed", main.hungUp.await(5, TimeUnit.SECONDS))
        assertNothingOpen()
    }

    @Test fun theLiveBufferRecordsFromTheBackupServer() {
        val main = server("403 Forbidden", "<html>refused</html>")
        val backup = server("200 OK", "data", "video/mp2t")
        group(main, backup)
        val tap = LiveTap(1, main.base + "/live/1.ts", Files.createTempDirectory("tap").toFile(), 1_000_000, "VLC/3.0.21") { emptyList() }
        tap.begin()
        val end = System.nanoTime() + 5_000_000_000L
        while (tap.written < 4 && System.nanoTime() < end) Thread.sleep(20)
        val n = tap.written
        tap.close()
        assertTrue("$n bytes", n >= 4)
    }
}
