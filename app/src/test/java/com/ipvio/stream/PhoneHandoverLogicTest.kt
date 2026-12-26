package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.Socket

/** T-648: the waiting phone page after `/send` and the handover to the content choice. */
class PhoneHandoverLogicTest {
    private var now = 1_000L
    private var n = 0
    private fun handover() = PhoneHandover(ttlMs = 60_000, clock = { now }, newTicket = { "t${++n}" })

    private val url = "http://a/b.m3u"

    @Test fun waitsUntilTheTvAsksThenGivesTheAddressOnce() {
        val h = handover()
        val t = h.start(url)
        assertEquals(PhoneHandover.Answer.Wait, h.poll(t))
        assertTrue(h.offer(url, 8766, "1234"))
        assertFalse(h.delivered(8766))
        assertEquals(PhoneHandover.Answer.Go(8766, "1234"), h.poll(t))
        assertTrue(h.delivered(8766))
        assertEquals(PhoneHandover.Answer.Tv, h.poll(t))
    }

    @Test fun onlyForTheLoadThePhoneStarted() {
        val h = handover()
        val t = h.start(url)
        assertFalse(h.offer("http://other/list.m3u", 8766, "1234"))
        assertFalse(h.offer(null, 8766, "1234"))   // "Choose content" from the settings
        assertEquals(PhoneHandover.Answer.Wait, h.poll(t))
        assertEquals(PhoneHandover.Answer.Tv, h.poll("wrong"))
        assertEquals(PhoneHandover.Answer.Tv, h.poll(null))
        assertFalse(handover().offer(url, 8766, "1234"))
    }

    @Test fun endsWithTheLoadTheQuestionAndTheTimeLimit() {
        val h = handover()
        var t = h.start(url)
        h.finish(t)
        assertEquals(PhoneHandover.Answer.Tv, h.poll(t))
        assertNull(h.ticketFor(url))
        assertFalse(h.offer(url, 8766, "1234"))

        t = h.start(url)
        h.offer(url, 8766, "1234")
        h.withdraw(8766)   // answered on the TV before the phone asked
        assertEquals(PhoneHandover.Answer.Tv, h.poll(t))

        t = h.start(url)
        h.offer(url, 8766, "1234")
        now += 60_000
        assertEquals(PhoneHandover.Answer.Tv, h.poll(t))

        t = h.start(url)
        h.clear()
        assertEquals(PhoneHandover.Answer.Tv, h.poll(t))
    }

    @Test fun anOlderLoadDoesNotEndANewerHandover() {
        val h = handover()
        val old = h.start(url)
        val t = h.start(url)
        h.finish(old)
        assertEquals(PhoneHandover.Answer.Wait, h.poll(t))
        assertEquals(PhoneHandover.Answer.Tv, h.poll(old))
    }

    @Test fun answersAsJson() {
        assertEquals("{\"s\":\"wait\"}", PhoneHandover.json(PhoneHandover.Answer.Wait))
        assertEquals("{\"s\":\"tv\"}", PhoneHandover.json(PhoneHandover.Answer.Tv))
        assertEquals("{\"s\":\"go\",\"port\":8766,\"code\":\"1234\"}", PhoneHandover.json(PhoneHandover.Answer.Go(8766, "1234")))
    }

    private fun request(port: Int, line: String, body: String = ""): String = Socket("127.0.0.1", port).use { s ->
        s.getOutputStream().write(("$line HTTP/1.1\r\nHost: x\r\nContent-Length: ${body.length}\r\n\r\n$body").toByteArray())
        s.getOutputStream().flush()
        s.getInputStream().readBytes().toString(Charsets.UTF_8)
    }

    private val form = "url=http%3A%2F%2Fa%2Fb.m3u"

    private fun wrong(pi: PhoneImport) = if (pi.code == "1000") "1001" else "1000"

    private fun server(h: PhoneHandover, follow: Boolean): PhoneImport {
        val pi = PhoneImport { }
        pi.handover = h
        if (follow) pi.follow = { h.start(url) }
        assertTrue(pi.start())
        return pi
    }

    @Test fun sendServesTheWaitingPageAndStatusNamesTheSecondPort() {
        val h = handover()
        val pi = server(h, follow = true)
        val second = PhoneImport { }
        assertTrue(second.start())   // the first server still runs: another port
        try {
            assertTrue(second.port != pi.port)
            val page = request(pi.port, "POST /send", "code=${pi.code}&$form")
            assertTrue(page, page.startsWith("HTTP/1.1 200"))
            assertTrue(page, page.contains("/send/status?code=${pi.code}&t=t1"))
            assertTrue(request(pi.port, "GET /send/status?code=${pi.code}&t=t1").endsWith("{\"s\":\"wait\"}"))
            h.offer(url, second.port, second.code)
            val go = request(pi.port, "GET /send/status?code=${pi.code}&t=t1")
            assertTrue(go, go.endsWith("{\"s\":\"go\",\"port\":${second.port},\"code\":\"${second.code}\"}"))
            assertTrue(request(pi.port, "GET /send/status?code=${pi.code}&t=t1").endsWith("{\"s\":\"tv\"}"))
        } finally { pi.stop(); second.stop() }
    }

    @Test fun withoutAQuestionThePageSaysToLookAtTheTv() {
        val pi = server(handover(), follow = false)
        try {
            val page = request(pi.port, "POST /send", "code=${pi.code}&$form")
            assertTrue(page, page.contains("Sent. Now look at the TV."))
            assertFalse(page.contains("/send/status"))
        } finally { pi.stop() }
    }

    @Test fun statusNeedsTheCodeAndDoesNotLiftTheLock() {
        val h = handover()
        val pi = server(h, follow = true)
        try {
            request(pi.port, "POST /send", "code=${pi.code}&$form")
            h.offer(url, 8766, "4321")
            // wrong guesses with a right poll of the waiting page in between: the lock still comes
            repeat(5) {
                assertTrue(request(pi.port, "GET /send/status?code=${wrong(pi)}&t=t1").startsWith("HTTP/1.1 403"))
                if (it < 4) assertTrue(request(pi.port, "GET /send/status?code=${pi.code}&t=t1").startsWith("HTTP/1.1 200"))
            }
            val locked = request(pi.port, "GET /send/status?code=${pi.code}&t=t1")
            assertTrue(locked, locked.startsWith("HTTP/1.1 429"))
            assertFalse(locked.contains("4321"))
        } finally { pi.stop() }
    }
}
