package com.ipvio.stream

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.Socket

/** T-655: one code for the phone remote and the pages opened while it runs; the code check and the lock stay. */
class PhoneGateLogicTest {
    @After fun off() { PhoneGate.remote = null }

    @Test fun onlyTheCodeOpensTheGate() {
        val g = PhoneGate("1234")
        assertEquals(200, g.check("1234"))
        assertEquals(200, g.check(" 1234 "))
        assertEquals(403, g.check("1235"))
        assertEquals(403, g.check(null))
    }

    @Test fun lockAfterFiveWrongCodesEndsAfterOneMinute() {
        var t = 1_000_000L
        val g = PhoneGate("1234") { t }
        repeat(5) { assertEquals(403, g.check("0000")) }
        assertEquals(429, g.check("1234"))
        t += PhoneGate.LOCK_MS
        assertEquals(200, g.check("1234"))
    }

    @Test fun newServersTakeTheGateOfTheRunningRemoteOnly() {
        val remote = PhoneGate("1234")
        PhoneGate.remote = remote
        assertTrue(PhoneGate.forNewServer() === remote)
        PhoneGate.remote = null
        assertTrue(PhoneGate.forNewServer() !== remote)
    }

    private fun post(port: Int, path: String, body: String): String {
        Socket("127.0.0.1", port).use { s ->
            val b = body.toByteArray()
            s.getOutputStream().write(("POST $path HTTP/1.1\r\nHost: x\r\nContent-Length: ${b.size}\r\n\r\n").toByteArray() + b)
            s.getOutputStream().flush()
            return s.getInputStream().readBytes().toString(Charsets.UTF_8)
        }
    }

    /** The reported bug: the code on the TV's "API keys" page was refused by the remote's page on the phone. */
    @Test fun codeOfTheKeysPageWorksOnTheRemotesPortAndTheLockIsShared() {
        var opened = 0
        val remote = PhoneImport { }.apply { onKeys = { }; onKeysOpened = { opened++ } }
        assertTrue(remote.start())
        PhoneGate.remote = remote.gate
        val keys = PhoneImport { }.apply { onKeys = { } }
        assertTrue(keys.start())
        try {
            assertNotEquals(remote.port, keys.port)
            assertEquals(remote.code, keys.code)
            assertTrue(post(remote.port, "/keys/open", "code=${keys.code}").startsWith("HTTP/1.1 200"))
            assertEquals(1, opened)
            val wrong = if (keys.code == "0000") "0001" else "0000"
            assertTrue(post(remote.port, "/keys/open", "code=$wrong").startsWith("HTTP/1.1 403"))
            assertEquals(1, opened)
            repeat(4) { post(keys.port, "/keys/open", "code=$wrong") }
            assertTrue(post(remote.port, "/keys/open", "code=${remote.code}").startsWith("HTTP/1.1 429"))
            assertEquals(1, opened)
        } finally { remote.stop(); keys.stop() }
    }

    @Test fun noKeysCallbackWithoutTheCode() {
        var got: Map<String, String>? = null
        val pi = PhoneImport { }.apply { onKeys = { got = it } }
        assertTrue(pi.start())
        try {
            assertTrue(post(pi.port, "/keys", "tmdb=abc").startsWith("HTTP/1.1 403"))
            assertNull(got)
        } finally { pi.stop() }
    }

    @Test fun aServerWithItsOwnGateNeverCarriesTheRemotesGate() {
        // the content choice screen puts its code into the QR code, so it must not be the remote's
        val remote = PhoneGate("1234")
        PhoneGate.remote = remote
        val own = PhoneImport(gate = PhoneGate("5678")) { }
        assertEquals("5678", own.code)
    }

    @Test fun remotePageKeepsAnAcceptedCodeOnThePhone() {
        val page = RemoteLogic.page(1)
        assertTrue(page.contains("{okCode=c;keepCode(c)}"))
        assertTrue(page.contains("localStorage.getItem('ipvio_code')||sessionStorage"))
    }

    @Test fun remotePageSendsItsCodeToTheKeysForm() {
        val page = RemoteLogic.page(1)
        assertTrue(page.contains("f.action='/keys/open'"))
        assertTrue(page.contains("i.name='code';i.value=code"))
        assertTrue(page.contains("api('state').then(openKeys)"))
        // T-326a stays: the code field of the keys page is not filled from the browser
        assertTrue(!PhoneImportLogic.keysLoginPage(1).contains("sessionStorage"))
    }
}
