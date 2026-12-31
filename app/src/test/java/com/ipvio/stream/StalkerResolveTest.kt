package com.ipvio.stream

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.util.Collections
import kotlin.concurrent.thread

/** T-542: the play address of a portal item when the portal refuses, limits or does not answer, against a small local portal. */
class StalkerResolveTest {
    private val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    private val src = StalkerLogic.source("http://127.0.0.1:${socket.localPort}/c/", "00:1A:79:00:00:02")!!
    private val asked = Collections.synchronizedList(ArrayList<String>())
    /** HTTP status and "js" part of a create_link or get_ordered_list request; null = the connection closes without an answer. */
    @Volatile private var link: (url: String, logins: Int) -> Pair<Int, String>? = { _, _ -> null }
    @Volatile private var down = false
    /** Requests whose address holds the first value are answered after this many milliseconds. */
    @Volatile private var slow: Pair<String, Long>? = null
    /** API addresses that never answer. */
    @Volatile private var silent: Set<String> = emptySet()

    init {
        thread(isDaemon = true) {
            while (!socket.isClosed) {
                val s = runCatching { socket.accept() }.getOrNull() ?: break
                thread(isDaemon = true) {
                    runCatching {
                        s.use {
                            val r = it.getInputStream().bufferedReader()
                            val url = generateSequence { r.readLine()?.takeIf { l -> l.isNotEmpty() } }.toList().firstOrNull()?.split(' ')?.getOrNull(1) ?: return@use
                            asked.add(url)
                            slow?.let { (part, ms) -> if (part in url) Thread.sleep(ms) }
                            val (status, js) = when {
                                down || silent.any { p -> url.startsWith(p) } -> null
                                "action=handshake" in url -> 200 to """{"token":"t0ken"}"""
                                "action=get_profile" in url -> 200 to "{}"
                                else -> link(url, count("handshake"))
                            } ?: return@use
                            val body = """{"js":$js}"""
                            it.getOutputStream().apply {
                                write("HTTP/1.1 $status x\r\nRetry-After: 1\r\nContent-Length: ${body.toByteArray().size}\r\nConnection: close\r\n\r\n$body".toByteArray()); flush()
                            }
                        }
                    }
                }
            }
        }
    }

    @After fun tidy() = socket.close()

    private fun count(action: String) = synchronized(asked) { asked.count { "action=$action" in it } }
    private fun resolve(kind: String, cmd: String, patienceMs: Long = 25_000L): String? {
        asked.clear()
        return runBlocking { StalkerApi.link(StalkerLogic.itemUrl(src.key, kind, cmd), { src.takeIf { s -> s.key == it } }, patienceMs) }
    }

    private val address = "http://s.example/1.ts?play_token=abc"
    private val ok = """{"cmd":"ffmpeg $address"}"""

    /** A session is known, as after the load of the list. */
    private fun loggedIn() { link = { _, _ -> 200 to ok }; assertEquals(address, resolve("live", "ffrt http://localhost/ch/1")) }

    @Test fun aLinkNeedsOneRequest() {
        loggedIn()
        assertEquals(address, resolve("live", "ffrt http://localhost/ch/1"))
        assertEquals(listOf(0, 1), listOf("handshake", "create_link").map(::count))
        assertEquals("", StalkerApi.lastDetail)
    }

    /** T-738: both choices for empty fields have the same key, but not the same login. */
    @Test fun anotherChoiceForEmptyFieldsLogsInAgain() {
        loggedIn()
        val empty = src.copy(sendEmpty = true)
        val url = StalkerLogic.itemUrl(src.key, "live", "ffrt http://localhost/ch/1")
        asked.clear()
        assertEquals(address, runBlocking { StalkerApi.link(url, { empty }) })
        assertEquals(1, count("handshake"))
        assertTrue(synchronized(asked) { asked.single { "action=get_profile" in it } }.contains("&device_id=&device_id2=&"))
        asked.clear()
        assertEquals(address, runBlocking { StalkerApi.link(url, { empty }) })
        assertEquals(0, count("handshake"))
    }

    @Test fun aRequestLimitIsNotAnsweredWithANewLogin() {
        loggedIn()
        var n = 0
        link = { _, _ -> if (++n <= 2) 429 to "null" else 200 to ok }
        assertEquals(address, resolve("live", "ffrt http://localhost/ch/1"))
        assertEquals(0, count("handshake"))
        // The limit stays: the address of the channel list is the last way, as before
        link = { _, _ -> 429 to "null" }
        assertEquals("http://s.example/live.ts", resolve("live", "ffmpeg http://s.example/live.ts"))
        assertEquals(0, count("handshake"))
    }

    @Test fun aStreamLimitOfAChannelIsTheAnswer() {
        loggedIn()
        link = { _, _ -> 200 to """{"error":"limit"}""" }
        assertNull(resolve("live", "ffrt http://localhost/ch/1"))
        assertEquals(listOf(0, 1), listOf("handshake", "create_link").map(::count))
    }

    @Test fun aChannelGetsOneNewLoginAfterAnyOtherFailure() {
        for (first in listOf(200 to """{"error":"nothing_to_play"}""", 500 to "null", 401 to "null", 200 to "\"Authorization failed\"", null)) {
            loggedIn()
            link = { _, logins -> if (logins == 0) first else 200 to ok }
            assertEquals("$first", address, resolve("live", "ffrt http://localhost/ch/1"))
            assertEquals("$first", 1, count("handshake"))
        }
    }

    @Test fun aTitleGetsANewLoginWhenThePortalAnswers401Or403() {
        for (status in listOf(401, 403)) {
            loggedIn()
            link = { _, logins -> if (logins == 0) status to "null" else 200 to ok }
            assertEquals(address, resolve("movie", "cmd1"))
            assertEquals(1, count("handshake"))
            // The same for the file of a movie
            link = { url, logins -> if (logins == 0) status to "null" else if ("get_ordered_list" in url) 200 to """{"data":[{"id":"5"}]}""" else 200 to ok }
            assertEquals(address, resolve("mfile", "77"))
            assertEquals(1, count("handshake"))
        }
    }

    @Test fun aTitleThePortalRefusesEndsAfterOneNewLogin() {
        loggedIn()
        link = { _, _ -> 403 to "null" }
        assertNull(resolve("movie", "cmd1"))
        assertEquals(1, count("handshake"))
        assertTrue(StalkerApi.lastDetail, "HTTP 403" in StalkerApi.lastDetail)
        // Other failures of a title: no new login, as before
        link = { _, _ -> 500 to "null" }
        assertNull(resolve("movie", "cmd1"))
        assertEquals(0, count("handshake"))
    }

    @Test fun oneRefusedFormDoesNotHideTheOther() {
        loggedIn()
        link = { url, _ -> if ("forced_storage=undefined" in url) 403 to "null" else 200 to ok }
        assertEquals(address, resolve("movie", "cmd1"))
        assertEquals(listOf(0, 2), listOf("handshake", "create_link").map(::count))
    }

    @Test fun aPortalThatIsGoneIsNotAskedForMinutes() {
        loggedIn()
        down = true
        // The time is up after the first request without a connection: no login follows
        assertNull(resolve("live", "ffrt http://localhost/ch/1", patienceMs = 0))
        assertEquals(1, asked.toSet().size)
        assertEquals(0, count("handshake"))
        // Fast failures (time left): every address of the portal is tried, as before
        assertNull(resolve("live", "ffrt http://localhost/ch/1"))
        assertTrue("${count("handshake")}", asked.filter { "handshake" in it }.toSet().size >= 6)
    }

    @Test fun aLoginToAPortalThatIsGoneEndsAfterOneRequest() {
        down = true
        assertNull(resolve("movie", "cmd1", patienceMs = 0))
        assertEquals(1, asked.toSet().size)
        assertTrue(StalkerApi.lastDetail, StalkerApi.lastDetail.startsWith("login failed"))
        // Not reachable is something else than slow: a portal that answers is asked to the end
        down = false
        link = { _, logins -> if (logins < 2) 500 to "null" else 200 to ok }
        assertEquals(address, resolve("live", "ffrt http://localhost/ch/1", patienceMs = 0))
    }

    /** S4-06: [n] callers at once, as player, preview and second picture. */
    private fun together(n: Int, kind: String, cmd: String): List<String?> {
        asked.clear()
        val url = StalkerLogic.itemUrl(src.key, kind, cmd)
        return runBlocking { (1..n).map { async(Dispatchers.IO) { StalkerApi.link(url, { src }) } }.awaitAll() }
    }

    @Test fun callersAtTheSameTimeShareOneLogin() {
        link = { _, _ -> 200 to ok }
        slow = "action=handshake" to 300L
        assertEquals(List(3) { address }, together(3, "live", "ffrt http://localhost/ch/1"))
        assertEquals(1, count("handshake"))
    }

    @Test fun callersWithARejectedSessionShareOneNewLogin() {
        loggedIn()
        // All three are refused before the first of them logs in again
        val refused = java.util.concurrent.CyclicBarrier(3)
        val n = java.util.concurrent.atomic.AtomicInteger()
        link = { _, _ -> if (n.incrementAndGet() <= 3) { refused.await(); 200 to "\"Authorization failed\"" } else 200 to ok }
        slow = "action=handshake" to 300L
        assertEquals(List(3) { address }, together(3, "live", "ffrt http://localhost/ch/1"))
        assertEquals(1, count("handshake"))
    }

    @Test fun aCancelledStartAsksNothingMore() {
        loggedIn()
        // A movie without an address: every request form would follow
        link = { _, _ -> 200 to "{}" }
        slow = "action=create_link" to 500L
        asked.clear()
        runBlocking {
            val job = launch(Dispatchers.IO) { StalkerApi.link(StalkerLogic.itemUrl(src.key, "movie", "cmd1"), { src }) }
            while (count("create_link") == 0) delay(10)
            job.cancelAndJoin()
        }
        assertEquals(1, count("create_link"))
    }

    @Test fun anApiAddressThatHangsDoesNotHideTheNextOne() {
        // "/portal.php" and "/server/load.php" never answer, the third address does: each try gets one further
        silent = setOf("/portal.php", "/server/load.php")
        link = { _, _ -> 200 to ok }
        val tries = (1..3).map { resolve("live", "ffrt http://localhost/ch/1", patienceMs = 0) }
        assertEquals(listOf(null, null, address), tries)
    }
}
