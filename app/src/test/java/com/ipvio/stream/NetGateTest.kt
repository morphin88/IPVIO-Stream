package com.ipvio.stream

import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.net.InetAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.ServerSocket
import java.net.SocketAddress
import java.net.URI
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

class NetGateTest {
    private val answer = listOf(Proxy.NO_PROXY)
    private val asked = mutableListOf<URI?>()
    private val previous = object : ProxySelector() {
        override fun select(uri: URI?): List<Proxy> { asked.add(uri); return answer }
        override fun connectFailed(uri: URI?, address: SocketAddress?, failure: IOException?) = Unit
    }
    private lateinit var before: ProxySelector
    private val changes = mutableListOf<NetGate.Change>()

    @Before fun setUp() {
        before = ProxySelector.getDefault()
        ProxySelector.setDefault(previous)
        NetGate.reset()
        NetGate.background = { it() }
        NetGate.observe { changes.add(it) }
    }

    @After fun tearDown() {
        NetGate.reset()
        ProxySelector.setDefault(before)
    }

    private fun client() = OkHttpClient.Builder().proxySelector(NetGate.selector)
        .addInterceptor(NetGate.interceptor).addNetworkInterceptor(NetGate.interceptor)
        .connectTimeout(5, TimeUnit.SECONDS).readTimeout(5, TimeUnit.SECONDS).build()

    private fun get(c: OkHttpClient, url: String) = c.newCall(Request.Builder().url(url).build()).execute()

    @Test fun switchOffGivesExactlyThePreviousAnswer() {
        NetGate.configure(switchOn = false, stored = true)
        NetGate.tunnel(false)
        val uri = URI("http://example.com/a")
        assertSame(answer, NetGate.selector.select(uri))
        assertEquals(listOf<URI?>(uri), asked)
        assertEquals(0, NetGate.epoch)
        assertTrue(changes.isEmpty())
    }

    @Test fun blockedSendsNamesToTheClosedPortAndKeepsPrivateNumbers() {
        NetGate.configure(switchOn = true, stored = true)
        assertTrue(NetGate.blocked)
        assertEquals(listOf(NetGate.sink), NetGate.selector.select(URI("https://example.com/")))
        assertEquals(listOf(NetGate.sink), NetGate.selector.select(URI("http://8.8.8.8/")))
        assertSame(answer, NetGate.selector.select(URI("http://192.168.1.2:8080/")))
        assertSame(answer, NetGate.selector.select(URI("socket://127.0.0.1:9")))
    }

    @Test fun tunnelLiftAndSwitch() {
        NetGate.configure(switchOn = true, stored = true)
        NetGate.tunnel(true)
        assertFalse(NetGate.blocked)
        NetGate.tunnel(false)
        assertTrue(NetGate.blocked)
        NetGate.lift()
        assertFalse(NetGate.blocked)
        // The lift holds while the tunnel stays down, and ends with the next connection
        NetGate.tunnel(false)
        assertFalse(NetGate.blocked)
        val epoch = NetGate.epoch
        NetGate.tunnel(true)
        assertEquals(NetGate.Change(blocked = false, cut = true), changes.last())
        assertEquals(epoch + 1, NetGate.epoch)
        NetGate.tunnel(false)
        assertTrue(NetGate.blocked)
        NetGate.configure(switchOn = false, stored = true)
        assertFalse(NetGate.blocked)
    }

    @Test fun withoutAConfigurationNothingIsBlocked() {
        NetGate.configure(switchOn = true, stored = false)
        assertFalse(NetGate.blocked)
    }

    @Test fun interceptorRefusesBeforeAnythingIsSent() {
        NetGate.configure(switchOn = true, stored = true)
        assertThrows(NetBlockedException::class.java) { get(client(), "http://example.invalid/") }
        assertTrue(asked.isEmpty())
    }

    /** A redirect from the own network to a name outside is followed below the application interceptor. */
    @Test fun redirectFromTheOwnNetworkToANameIsRefused() {
        NetGate.configure(switchOn = true, stored = true)
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
            val t = thread {
                runCatching {
                    server.accept().use { s ->
                        val r = s.getInputStream().bufferedReader()
                        while (!r.readLine().isNullOrEmpty()) Unit
                        s.getOutputStream().write("HTTP/1.1 302 Found\r\nLocation: http://example.invalid/x\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
                    }
                }
            }
            val e = assertThrows(IOException::class.java) { get(client(), "http://127.0.0.1:${server.localPort}/") }
            assertFalse(e.toString(), e is java.net.UnknownHostException)
            t.join(5000)
        }
    }

    @Test fun theOwnNetworkStaysReachableWhileBlocked() {
        NetGate.configure(switchOn = true, stored = true)
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
            val t = thread {
                runCatching {
                    server.accept().use { s ->
                        val r = s.getInputStream().bufferedReader()
                        while (!r.readLine().isNullOrEmpty()) Unit
                        s.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok".toByteArray())
                    }
                }
            }
            assertEquals("ok", get(client(), "http://127.0.0.1:${server.localPort}/").use { it.body!!.string() })
            t.join(5000)
        }
    }
}
