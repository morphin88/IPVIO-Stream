package com.ipvio.stream

import com.sun.net.httpserver.HttpServer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.net.InetSocketAddress
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.coroutines.cancellation.CancellationException

/** T-624: the copy of a recording to Google Drive as long-running work. */
class DriveRecUploadLogicTest {
    private val puts = AtomicInteger()
    private val release = CountDownLatch(1)
    private var hold = false
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        createContext("/") { x ->
            x.requestBody.readBytes()
            puts.incrementAndGet()
            if (hold) release.await(20, TimeUnit.SECONDS)
            val end = x.requestHeaders.getFirst("Content-Range").substringAfter('-').substringBefore('/')
            x.responseHeaders.add("Range", "bytes=0-$end")
            x.sendResponseHeaders(308, -1)
            x.close()
        }
        start()
    }
    private val url = "http://127.0.0.1:${server.address.port}/upload"
    private val file = File.createTempFile("rec", ".ts").apply { writeBytes(ByteArray(100) { it.toByte() }) }

    @After
    fun end() {
        release.countDown()
        server.stop(0)
        file.delete()
    }

    @Test
    fun stoppedUploadSendsNoFurtherPiece() {
        var stop = false
        val calls = StoppableCalls(OkHttpClient()) { stop }
        assertThrows(CancellationException::class.java) {
            DriveUploadLogic.send(calls, url, file, file.length(), chunk = 10) { _, _ -> stop = true }
        }
        assertEquals(1, puts.get())
    }

    @Test
    fun stoppedBeforeTheStartSendsNothing() {
        val calls = StoppableCalls(OkHttpClient()) { true }
        assertThrows(CancellationException::class.java) { calls.newCall(Request.Builder().url(url).build()) }
        assertEquals(0, puts.get())
    }

    @Test
    fun cancelBreaksOffTheRequestOnTheWay() {
        hold = true
        val calls = StoppableCalls(OkHttpClient()) { false }
        var failure: Throwable? = null
        val t = thread { failure = runCatching { DriveUploadLogic.send(calls, url, file, file.length()) }.exceptionOrNull() }
        while (puts.get() == 0 && t.isAlive) Thread.sleep(10)
        calls.cancel()
        t.join(10_000)
        assertFalse(t.isAlive)
        assertTrue(failure is IOException)
    }

    @Test
    fun onlyWithoutForegroundTheUploadStopsItselfOnAMeteredConnection() {
        assertTrue(DriveRecUploadLogic.stopForNetwork(foreground = false, metered = true))
        assertFalse(DriveRecUploadLogic.stopForNetwork(foreground = false, metered = false))
        assertFalse(DriveRecUploadLogic.stopForNetwork(foreground = true, metered = true))
    }

    @Test
    fun notificationIdIsStablePerFileAndNotTheRecordingOne() {
        assertEquals(DriveRecUploadLogic.notificationId("/a/x.ts"), DriveRecUploadLogic.notificationId("/a/x.ts"))
        assertNotEquals(DriveRecUploadLogic.notificationId("/a/x.ts"), DriveRecUploadLogic.notificationId("/a/y.ts"))
        assertNotEquals(4711, DriveRecUploadLogic.notificationId(""))
    }
}
