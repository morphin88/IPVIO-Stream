package com.ipvio.stream

import com.ipvio.stream.PortalRetryLogic.Buffer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-543 (#504): a portal address is valid only briefly, so every automatic reconnect of a portal item asks for a new one. */
class PortalRetryLogicTest {
    private val item = "stalker://123/live/66.ts"
    private val portalList = listOf(PlayerUaLogic.Source("stalker:http://portal.example/c/#mac=00:1A:79:00:00:01", false))

    // ---------------------------------------------------------------- when a new address is asked for

    @Test fun `other streams never ask`() {
        for (b in Buffer.entries) for (r in 1..60) assertFalse(PortalRetryLogic.renew(portal = false, buffer = b, round = r))
    }

    @Test fun `a portal stream asks in every round`() {
        for (r in 1..60) assertTrue(PortalRetryLogic.renew(portal = true, buffer = Buffer.NONE, round = r))
    }

    @Test fun `the live buffer survives the first round, a recording always keeps its connection`() {
        assertFalse(PortalRetryLogic.renew(true, Buffer.OWN, 1))
        assertTrue(PortalRetryLogic.renew(true, Buffer.OWN, 2))
        for (r in 1..60) assertFalse(PortalRetryLogic.renew(true, Buffer.SHARED, r))
    }

    // ---------------------------------------------------------------- how an error of a portal stream is judged

    @Test fun `a portal stream is judged by the address the portal gave`() {
        assertEquals("http://cdn.example/play/1.ts", PortalRetryLogic.judged(item, "http://cdn.example/play/1.ts"))
        assertEquals("http://list.example/1.ts", PortalRetryLogic.judged("http://list.example/1.ts", "http://cdn.example/play/1.ts"))
    }

    @Test fun `a portal stream counts as the own provider, on every host`() {
        assertTrue(PortalRetryLogic.ownProvider(item, portalList))
        assertTrue(PortalRetryLogic.ownProvider(item, emptyList()))
        // other streams: the host decides, as before; the header suffix of a playlist does not count
        val m3u = listOf(PlayerUaLogic.Source("http://list.example/get.php", false))
        assertTrue(PortalRetryLogic.ownProvider("http://list.example/1.ts", m3u))
        assertFalse(PortalRetryLogic.ownProvider("http://other.example/1.ts", m3u))
    }

    @Test fun `a live 403 of a portal gets the quiet tries, not the browser retry of a public list`() {
        val own = PortalRetryLogic.ownProvider(item, portalList)
        val host = PlayerUaLogic.hostOf(PortalRetryLogic.judged(item, "http://cdn.example/play/1.ts"))
        assertEquals("cdn.example", host)
        for (status in listOf(401, 403)) {
            assertFalse(StreamAccessLogic.shouldBrowserRetry(status, own, listHasUserAgent = false, host = host, alreadyTried = false))
            assertEquals(listOf(true, true, true, true, false), (0..4).map { LiveRecoverLogic.limitRetry(true, status, it, own) })
        }
    }

    // ---------------------------------------------------------------- one request per round

    /** A portal whose answers the test gives by hand. */
    private class Portal(scope: CoroutineScope) {
        val asked = ArrayList<CompletableDeferred<String?>>()
        val renewal = PortalRenewal(scope) { CompletableDeferred<String?>().also { asked += it }.await() }
        val opened = ArrayList<String?>()
        var wanted = true
        suspend fun ask(restart: Boolean = false) { renewal.ask("x", restart, { wanted }) { opened += it }; settle() }
        suspend fun answer(i: Int, url: String?) { asked[i].complete(url); settle() }
        private suspend fun settle() { repeat(5) { yield() } }
    }

    @Test fun `each round opens the address it asked for`() = runBlocking {
        val p = Portal(this)
        p.ask(); assertTrue(p.renewal.running); assertEquals(emptyList<String?>(), p.opened)
        p.answer(0, "http://a/1"); assertFalse(p.renewal.running)
        p.ask(); p.answer(1, "http://a/2")
        assertEquals(listOf<String?>("http://a/1", "http://a/2"), p.opened)
    }

    @Test fun `no address is reported, so the round counts as failed`() = runBlocking {
        val p = Portal(this)
        p.ask(); p.answer(0, null)
        assertEquals(listOf<String?>(null), p.opened)
        assertFalse(p.renewal.running)
    }

    @Test fun `nothing happens when the viewer has moved on`() = runBlocking {
        val p = Portal(this)
        p.ask(); p.wanted = false; p.answer(0, "http://a/1")
        p.wanted = true; p.ask(); p.wanted = false; p.answer(1, null)
        assertEquals(emptyList<String?>(), p.opened)
    }

    @Test fun `a round that starts while the portal is still asked sends no second request`() = runBlocking {
        val p = Portal(this)
        p.ask(); p.ask(); p.ask()
        assertEquals(1, p.asked.size)
        p.answer(0, "http://a/1")
        assertEquals(listOf<String?>("http://a/1"), p.opened)
    }

    @Test fun `a stall that turns into an error while the portal is asked still gets the answer`() = runBlocking {
        val asked = CompletableDeferred<String?>()
        val r = PortalRenewal(this) { asked.await() }
        val stall = ArrayList<String?>(); val error = ArrayList<String?>()
        var stalled = true
        r.ask("x", false, { stalled }) { stall += it }
        repeat(5) { yield() }
        stalled = false                              // the old connection ends with an error now
        r.ask("x", false, { true }) { error += it }  // its first retry
        asked.complete("http://a/1"); repeat(5) { yield() }
        assertEquals(emptyList<String?>(), stall)
        assertEquals(listOf<String?>("http://a/1"), error)
    }

    @Test fun `another title is asked for itself`() = runBlocking {
        val asked = ArrayList<String>()
        val r = PortalRenewal(this) { asked += it; it + "/1" }
        val got = ArrayList<String?>()
        r.ask("a", false, { true }) { got += it }
        r.ask("b", false, { true }) { got += it }
        repeat(5) { yield() }
        assertEquals(listOf<String?>("b/1"), got)
        assertEquals("b", asked.last())
    }

    @Test fun `a new network asks anew and the old answer is dropped`() = runBlocking {
        val p = Portal(this)
        p.ask(); p.ask(restart = true)
        assertEquals(2, p.asked.size)
        p.answer(0, "http://old/1"); assertTrue(p.renewal.running)
        p.answer(1, "http://new/1")
        assertEquals(listOf<String?>("http://new/1"), p.opened)
    }

    @Test fun `cancel ends the round`() = runBlocking {
        val p = Portal(this)
        p.ask(); p.renewal.cancel(); assertFalse(p.renewal.running)
        p.answer(0, "http://a/1")
        assertEquals(emptyList<String?>(), p.opened)
        p.ask(); p.answer(1, "http://a/2")
        assertEquals(listOf<String?>("http://a/2"), p.opened)
    }

    @Test fun `an error while asking is a round without an address`() = runBlocking {
        val got = ArrayList<String?>()
        val r = PortalRenewal(this) { throw IllegalStateException("portal") }
        r.ask("x", false, { true }) { got += it }
        repeat(5) { yield() }
        assertEquals(listOf<String?>(null), got)
        assertFalse(r.running)
    }
}
