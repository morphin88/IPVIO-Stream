package com.ipvio.stream

import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

class LiveTapStorageTest {
    /** A server that sends data to every request. */
    private val server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))

    @After fun tidy() { server.close() }

    @Test fun aBufferThatCannotBeWrittenEndsWithAMessage() {
        thread(isDaemon = true) {
            while (!server.isClosed) {
                val s = runCatching { server.accept() }.getOrNull() ?: break
                runCatching {
                    s.use {
                        val r = it.getInputStream().bufferedReader()
                        while (!r.readLine().isNullOrEmpty()) { }
                        it.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: 4\r\nConnection: close\r\n\r\ndata".toByteArray())
                    }
                }
            }
        }
        // A plain file where the buffer folder should be: nothing can be written into it
        val notAFolder = File.createTempFile("tap", ".bin").apply { deleteOnExit() }
        val tap = LiveTap(1, "http://127.0.0.1:${server.localPort}/live/1.ts", notAFolder, 1_000_000, "VLC/3.0.21")
        tap.begin()
        val end = System.currentTimeMillis() + 3000
        while (tap.failure == null && System.currentTimeMillis() < end) Thread.sleep(20)
        tap.close()
        assertNotNull(tap.failure)
    }
}
