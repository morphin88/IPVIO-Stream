package com.ipvio.stream

import org.junit.Assert.*
import org.junit.Test
import java.net.Socket

class PhoneImportTest {
    @Test fun formWirdZerlegtUndDekodiert() {
        val f = PhoneImportLogic.parseForm("code=1234&url=http%3A%2F%2Fa.tld%2Fx.m3u%3Fu%3D1%26p%3D2")
        assertEquals("1234", f["code"])
        assertEquals("http://a.tld/x.m3u?u=1&p=2", f["url"])
    }

    @Test fun eingabePruefung() {
        assertNotNull(PhoneImportLogic.toInput(mapOf("url" to " http://a/b.m3u ")))
        assertNull(PhoneImportLogic.toInput(mapOf("url" to "ftp://a")))
        assertTrue(PhoneImportLogic.toInput(mapOf("host" to "h", "user" to "u", "pass" to "p"))!!.isXtream)
        assertNull(PhoneImportLogic.toInput(mapOf("host" to "h", "user" to "u")))
        assertNull(PhoneImportLogic.toInput(emptyMap()))
    }

    @Test fun pairingCodeHasSixDigits() {
        repeat(50) { assertEquals(6, PhoneImportLogic.newCode(java.util.Random(it.toLong())).length) }
    }

    @Test fun requestsOfAnotherPageAreRecognised() {
        val code = mapOf("code" to "123456")
        val tv = "192.168.1.5:8765"
        fun foreign(method: String, path: String, query: Map<String, String> = emptyMap(), origin: String? = null, site: String? = null) =
            PhoneImportLogic.foreignRequest(method, path, query, tv, origin, site)
        assertTrue(foreign("POST", "/keys", origin = "https://evil.example"))
        assertTrue(foreign("POST", "/keys", origin = "null"))
        assertTrue(foreign("POST", "/send", origin = "http://192.168.1.5:8766"))
        assertTrue(foreign("GET", "/api/search", code, site = "cross-site"))
        assertFalse(foreign("POST", "/keys", origin = "http://$tv", site = "same-origin"))
        assertFalse(foreign("POST", "/send"))
        // T-648: the waiting page moves to `/choose` on another port of the TV
        assertFalse(foreign("GET", "/choose", code, site = "same-site"))
        assertFalse(foreign("GET", "/", site = "cross-site"))
    }

    @Test fun aForeignPostNeitherReachesTheAppNorCountsAsAnAttempt() {
        var got: PhoneInput? = null
        val pi = PhoneImport { got = it }
        assertTrue(pi.start())
        try {
            val body = "code=${pi.code}&url=http%3A%2F%2Fa%2Fb.m3u".toByteArray()
            repeat(6) {
                val answer = Socket("127.0.0.1", pi.port).use { s ->
                    val head = "POST /send HTTP/1.1\r\nHost: x\r\nOrigin: https://evil.example\r\nContent-Length: ${body.size}\r\n\r\n"
                    s.getOutputStream().write(head.toByteArray() + body)
                    s.getOutputStream().flush()
                    s.getInputStream().readBytes().toString(Charsets.UTF_8)
                }
                assertTrue(answer.startsWith("HTTP/1.1 403"))
            }
            assertNull(got)
            assertTrue(post(pi.port, "code=${pi.code}&url=http%3A%2F%2Fa%2Fb.m3u").startsWith("HTTP/1.1 200"))
        } finally { pi.stop() }
    }

    private fun post(port: Int, body: String): String {
        Socket("127.0.0.1", port).use { s ->
            val b = body.toByteArray()
            s.getOutputStream().write(("POST /send HTTP/1.1\r\nHost: x\r\nContent-Length: ${b.size}\r\n\r\n").toByteArray() + b)
            s.getOutputStream().flush()
            return s.getInputStream().readBytes().toString(Charsets.UTF_8)
        }
    }

    @Test fun serverNimmtNurMitRichtigemCodeAn() {
        var got: PhoneInput? = null
        val pi = PhoneImport { got = it }
        assertTrue(pi.start())
        try {
            assertTrue(post(pi.port, "code=0000&url=http%3A%2F%2Fa%2Fb.m3u").startsWith("HTTP/1.1 403"))
            assertNull(got)
            assertTrue(post(pi.port, "code=${pi.code}&url=http%3A%2F%2Fa%2Fb.m3u").startsWith("HTTP/1.1 200"))
            assertEquals("http://a/b.m3u", got?.url)
        } finally { pi.stop() }
    }

    @Test fun sperreNachFuenfFehlversuchen() {
        val pi = PhoneImport { }
        assertTrue(pi.start())
        try {
            repeat(5) { post(pi.port, "code=x&url=http%3A%2F%2Fa") }
            assertTrue(post(pi.port, "code=${pi.code}&url=http%3A%2F%2Fa").startsWith("HTTP/1.1 429"))
        } finally { pi.stop() }
    }

    /** Sends one request and returns the raw response; [declaredLength] overrides Content-Length (to test limits without sending the data). */
    private fun rawRequest(port: Int, requestLine: String, body: ByteArray, declaredLength: Long = body.size.toLong()): String {
        Socket("127.0.0.1", port).use { s ->
            s.getOutputStream().write(("$requestLine HTTP/1.1\r\nHost: x\r\nContent-Length: $declaredLength\r\n\r\n").toByteArray() + body)
            s.getOutputStream().flush()
            return s.getInputStream().readBytes().toString(Charsets.UTF_8)
        }
    }

    /** Server like the phone search: [PhoneImport.api] is set, which must not bypass the code any more. */
    private fun listServer(received: MutableList<Pair<String, ByteArray>>): PhoneImport {
        val pi = PhoneImport { }
        pi.onList = { name, bytes -> received.add(name to bytes) }
        pi.api = { _, _ -> null }
        return pi
    }

    @Test fun listImportWithoutCodeIsRejectedEvenWhenPhoneSearchIsActive() {
        val received = mutableListOf<Pair<String, ByteArray>>()
        val pi = listServer(received)
        assertTrue(pi.start())
        try {
            assertTrue(rawRequest(pi.port, "POST /listimport?name=a.csv", "Name,Year\nX,2000".toByteArray()).startsWith("HTTP/1.1 403"))
            assertTrue(rawRequest(pi.port, "POST /listimport?name=a.csv&code=0000x", "Name,Year\nX,2000".toByteArray()).startsWith("HTTP/1.1 403"))
            assertTrue(received.isEmpty())
        } finally { pi.stop() }
    }

    @Test fun listImportWithCodeDeliversExactlyTheSentBytes() {
        val received = mutableListOf<Pair<String, ByteArray>>()
        val pi = listServer(received)
        assertTrue(pi.start())
        try {
            // larger than one read chunk (64 KiB) so that the chunked reading is covered
            val data = ByteArray(200_000) { (it % 251).toByte() }
            assertTrue(rawRequest(pi.port, "POST /listimport?name=w.csv&code=${pi.code}", data).startsWith("HTTP/1.1 200"))
            assertEquals(1, received.size)
            assertEquals("w.csv", received[0].first)
            assertArrayEquals(data, received[0].second)
        } finally { pi.stop() }
    }

    @Test fun listImportRejectsTooLargeUploadWithoutReadingIt() {
        val received = mutableListOf<Pair<String, ByteArray>>()
        val pi = listServer(received)
        assertTrue(pi.start())
        try {
            val r = rawRequest(pi.port, "POST /listimport?name=big.json&code=${pi.code}", ByteArray(0), PhoneImport.MAX_LIST_UPLOAD + 1)
            assertTrue(r.startsWith("HTTP/1.1 413"))
            assertTrue(received.isEmpty())
        } finally { pi.stop() }
    }

    @Test fun listImportRejectsEmptyBody() {
        val received = mutableListOf<Pair<String, ByteArray>>()
        val pi = listServer(received)
        assertTrue(pi.start())
        try {
            assertTrue(rawRequest(pi.port, "POST /listimport?name=e.csv&code=${pi.code}", ByteArray(0)).startsWith("HTTP/1.1 400"))
            assertTrue(received.isEmpty())
        } finally { pi.stop() }
    }

    @Test fun handySeiteInDerSpracheDesHandys() {
        assertEquals(0, PhoneImportLogic.langIndex("de-AT,de;q=0.9,en;q=0.8"))
        assertEquals(2, PhoneImportLogic.langIndex("tr-TR,tr;q=0.9"))
        assertEquals(5, PhoneImportLogic.langIndex("sr-Latn-RS"))
        assertEquals(9, PhoneImportLogic.langIndex("ja-JP,nl;q=0.5"))
        assertEquals(1, PhoneImportLogic.langIndex(""))
        I18nCore.load(DictA, DictB, DictC, DictD, DictE, DictF, DictG, DictH, DictI)
        assertTrue(PhoneImportLogic.page(2).contains("Televizyona gönder"))
        assertTrue(PhoneImportLogic.page(0).contains("An den Fernseher senden"))
        assertTrue(PhoneImportLogic.page(1).contains("Send to TV"))
        assertTrue(PhoneImportLogic.message(7, "ok").contains("Envoyé"))
    }

    @Test fun vpnSectionOnlyWhenTheTvOffersIt() {
        assertFalse(PhoneImportLogic.page(1).contains("id=\"vf\""))
        val withVpn = PhoneImportLogic.page(1, PhoneImportLogic.Features(vpn = true))
        assertTrue(withVpn.contains("id=\"vf\""))
        assertTrue(withVpn.contains("fetch('/vpn?code="))
        assertTrue(withVpn.contains("WireGuard configuration (VPN)"))
    }

    @Test fun uploadScriptsAreClosed() {
        // A missing closing brace left the upload functions undefined: tapping "Upload" did nothing (playlist file, list, VPN)
        val page = PhoneImportLogic.page(1, PhoneImportLogic.Features(true, true, true, true, true, true, true))
        val scripts = Regex("<script>(.*?)</script>", RegexOption.DOT_MATCHES_ALL).findAll(page).map { it.groupValues[1] }.toList()
        assertTrue(scripts.isNotEmpty())
        for (js in scripts) assertEquals(js.count { it == '{' }, js.count { it == '}' })
    }

    /** T-134: the Diagnostics server (only the report set) opens the report page at the address the TV shows. */
    @Test fun diagnosticsAddressOpensTheReportPage() {
        val pi = PhoneImport { }
        pi.crash = { "report line" }
        assertTrue(pi.start())
        try {
            val form = rawRequest(pi.port, "GET " + PhoneImportLogic.DIAG_PATH, ByteArray(0))
            assertTrue(form, form.startsWith("HTTP/1.1 200"))
            assertTrue(form.contains("name=\"code\""))
            val report = rawRequest(pi.port, "GET " + PhoneImportLogic.DIAG_PATH + "?code=" + pi.code, ByteArray(0))
            assertTrue(report.startsWith("HTTP/1.1 200"))
            assertTrue(report.contains("report line"))
            // the old address: this server has no transfer page
            assertTrue(rawRequest(pi.port, "GET /transfer", ByteArray(0)).startsWith("HTTP/1.1 404"))
        } finally { pi.stop() }
    }

    @Test fun restoreOnlyPage_linkedOnlyWithoutTransfer() {
        // T-140: the Add playlist screen can restore a backup but not offer one for download
        val onlyRestore = PhoneImportLogic.page(1, PhoneImportLogic.Features(restore = true))
        assertTrue(onlyRestore.contains("href=\"/restore\""))
        assertFalse(PhoneImportLogic.page(1).contains("href=\"/restore\""))
        // with the full transfer page the link to it is enough
        assertFalse(PhoneImportLogic.page(1, PhoneImportLogic.Features(transfer = true, restore = true)).contains("href=\"/restore\""))
        val p = PhoneImportLogic.restorePage(1)
        assertTrue(p.contains("/restore?code="))
        assertFalse(p.contains("action=\"/backup\""))   // no download of the backup (it holds the logins)
    }

    // T-219: API keys from the phone remote
    @Test fun mergeKeys_keepsStoredKeysThePhoneDidNotSend() {
        val stored = mapOf("tmdb" to "T1", "omdb" to "O1", "os" to "S1", "sd" to "D1")
        assertEquals(mapOf("tmdb" to "T2", "omdb" to "O1", "os" to "S1", "sd" to "D1"), PhoneImportLogic.mergeKeys(stored, mapOf("tmdb" to "T2")))
    }

    @Test fun mergeKeys_ignoresBlankAndUnknownFields() {
        val stored = mapOf("tmdb" to "T1", "omdb" to "", "os" to "", "sd" to "")
        val m = PhoneImportLogic.mergeKeys(stored, mapOf("tmdb" to "", "omdb" to "O2", "code" to "1234", "x" to "y"))
        assertEquals(mapOf("tmdb" to "T1", "omdb" to "O2", "os" to "", "sd" to ""), m)
    }

    // T-354: the MDBList key comes with the other keys from the phone (letters and digits only)
    @Test fun toKeys_takesTheMdbListKeyTrimmedAndCleaned() {
        val k = PhoneImportLogic.toKeys(mapOf("tmdb" to " T1 ", "mdb" to " ab-12 ", "code" to "1234"))
        assertEquals(mapOf("tmdb" to "T1", "mdb" to "ab12"), k)
    }

    @Test fun mergeKeys_keepsStoredMdbListKeyWhenPhoneSendsNone() {
        val m = PhoneImportLogic.mergeKeys(mapOf("tmdb" to "T1", "mdb" to "M1"), mapOf("tmdb" to "T2"))
        assertEquals(mapOf("tmdb" to "T2", "mdb" to "M1"), m)
    }

    // T-326a: the keys form is served only after the code was typed on the phone
    @Test fun keysLoginPage_showsOnlyTheCodeField() {
        val p = PhoneImportLogic.keysLoginPage(1)
        assertTrue(p.contains("action=\"/keys/open\""))
        assertTrue(p.contains("name=\"code\""))
        assertFalse(p.contains("name=\"tmdb\""))
        assertFalse(p.contains("sessionStorage"))
    }

    @Test fun keysPage_hasNoPrefillAndCarriesTheVerifiedCode() {
        val p = PhoneImportLogic.keysPage(1, "1234")
        assertTrue(p.contains("<input type=\"hidden\" name=\"code\" value=\"1234\">"))
        assertTrue(p.contains("name=\"tmdb\""))
        assertTrue(p.contains("action=\"/keys\""))
        assertFalse(p.contains("sessionStorage"))
    }

    @Test fun keysPage_hiddenCodeKeepsOnlyDigits() {
        val p = PhoneImportLogic.keysPage(1, "1<b>2")
        assertTrue(p.contains("value=\"12\""))
        assertFalse(p.contains("<b>"))
    }

    @Test fun keysRoute_needsTheCodeBeforeTheForm() {
        val got = mutableListOf<Map<String, String>>()
        val pi = PhoneImport { }
        pi.onKeys = { got.add(it) }
        assertTrue(pi.start())
        try {
            val first = rawRequest(pi.port, "GET /keys", ByteArray(0))
            assertTrue(first.startsWith("HTTP/1.1 200"))
            assertFalse(first.contains("name=\"tmdb\""))
            assertTrue(rawRequest(pi.port, "POST /keys/open", "code=x".toByteArray()).startsWith("HTTP/1.1 403"))
            val good = rawRequest(pi.port, "POST /keys/open", "code=${pi.code}".toByteArray())
            assertTrue(good.startsWith("HTTP/1.1 200"))
            assertTrue(good.contains("name=\"tmdb\""))
            assertTrue(good.contains("value=\"${pi.code}\""))
            assertTrue(rawRequest(pi.port, "POST /keys", "code=${pi.code}&tmdb=T9".toByteArray()).startsWith("HTTP/1.1 200"))
            assertEquals("T9", got.single()["tmdb"])
        } finally { pi.stop() }
    }

    @Test fun keysOpenRoute_locksAfterFiveWrongCodes() {
        val pi = PhoneImport { }
        pi.onKeys = { }
        assertTrue(pi.start())
        try {
            repeat(5) { rawRequest(pi.port, "POST /keys/open", "code=x".toByteArray()) }
            assertTrue(rawRequest(pi.port, "POST /keys/open", "code=${pi.code}".toByteArray()).startsWith("HTTP/1.1 429"))
        } finally { pi.stop() }
    }

    @Test fun aBackupWithPlaylistsIsServedOnlyAfterAPasswordOnTheDevice() {
        var locked = true
        val asked = mutableListOf<Boolean>()
        val pi = PhoneImport { }
        pi.backup = { pl -> asked.add(pl); "{}" }
        pi.playlistsLocked = { locked }
        assertTrue(pi.start())
        try {
            assertTrue(rawRequest(pi.port, "GET /backup?code=${pi.code}&pl=1", ByteArray(0)).startsWith("HTTP/1.1 409"))
            assertTrue(asked.isEmpty())
            assertTrue(rawRequest(pi.port, "GET /backup?code=${pi.code}", ByteArray(0)).startsWith("HTTP/1.1 200"))
            locked = false
            assertTrue(rawRequest(pi.port, "GET /backup?code=${pi.code}&pl=1", ByteArray(0)).startsWith("HTTP/1.1 200"))
            assertEquals(listOf(false, true), asked)
        } finally { pi.stop() }
    }

    @Test fun anEncryptedUploadIsLeftToTheDevice() {
        val restored = mutableListOf<String>()
        val pi = PhoneImport { }
        pi.restoreOnDevice = { it.contains("secure") }
        pi.restore = { restored.add(it); true }
        assertTrue(pi.start())
        try {
            assertTrue(rawRequest(pi.port, "POST /restore?code=${pi.code}", "{\"secure\":{}}".toByteArray()).startsWith("HTTP/1.1 200"))
            assertTrue(restored.isEmpty())
            rawRequest(pi.port, "POST /restore?code=${pi.code}", "{}".toByteArray())
            assertEquals(listOf("{}"), restored)
        } finally { pi.stop() }
    }
}
