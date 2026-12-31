package com.ipvio.stream

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** T-684: two index pages at once against a small local portal: one login, one token, page order kept, 429 reported. */
class StalkerIndexPagesTest {
    private val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    private val src = StalkerLogic.source("http://127.0.0.1:${socket.localPort}/c/", "00:1A:79:00:00:03")!!
    private val asked = Collections.synchronizedList(ArrayList<String>())
    private val tokens = Collections.synchronizedList(ArrayList<String>())
    /** Both page requests must be open at the same time before one is answered. */
    private val both = CountDownLatch(2)
    @Volatile private var limited: String? = null

    init {
        thread(isDaemon = true) {
            while (!socket.isClosed) {
                val s = runCatching { socket.accept() }.getOrNull() ?: break
                thread(isDaemon = true) {
                    runCatching {
                        s.use {
                            val r = it.getInputStream().bufferedReader()
                            val head = generateSequence { r.readLine()?.takeIf { l -> l.isNotEmpty() } }.toList()
                            val url = head.first().split(' ')[1]
                            asked.add(url)
                            var status = 200
                            val js = when {
                                "action=handshake" in url -> """{"token":"t${asked.size}"}"""
                                "action=get_profile" in url -> "{}"
                                else -> {
                                    head.firstOrNull { h -> h.startsWith("Authorization", true) }?.let(tokens::add)
                                    both.countDown()
                                    val together = both.await(5, TimeUnit.SECONDS)
                                    val p = url.substringAfter("&p=").substringBefore('&')
                                    if (p == limited || !together) status = 429
                                    """{"total_items":140,"max_page_items":14,"data":[{"id":"$p","name":"Film $p","cmd":"/media/$p.mpg"}]}"""
                                }
                            }
                            val body = """{"js":$js}"""
                            it.getOutputStream().apply {
                                write("HTTP/1.1 $status x\r\nContent-Length: ${body.toByteArray().size}\r\nConnection: close\r\n\r\n$body".toByteArray()); flush()
                            }
                        }
                    }
                }
            }
        }
    }

    @After fun tidy() = socket.close()

    private fun read() = runBlocking { StalkerApi.indexPages(src, "vod", "7", "Films", listOf(2, 3)) }

    @Test fun bothRequestsShareOneLoginAndComeBackInPageOrder() {
        val got = read()
        assertEquals(listOf("2", "3"), got.map { it.rows!!.single().id })
        assertEquals(1, asked.count { "action=handshake" in it })
        assertEquals(1, tokens.toSet().size)
    }

    @Test fun aRequestLimitIsReportedForItsPageWithoutANewLogin() {
        limited = "3"
        val got = read()
        assertEquals("2", got[0].rows!!.single().id)
        assertNull(got[1].rows)
        assertTrue(got[1].limited)
        assertEquals(1, asked.count { "action=handshake" in it })
    }
}
