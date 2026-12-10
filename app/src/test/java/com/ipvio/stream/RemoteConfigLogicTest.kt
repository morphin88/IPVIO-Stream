package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteConfigLogicTest {
    private val ok = """{"type":"xtream","xtream_server":"http://example.com","xtream_user":"user","xtream_pass":"pass"}"""

    @Test fun readsTheLoginFromTheFile() {
        val r = RemoteConfigLogic.parse(ok) as RemoteConfigLogic.Result.Ok
        assertEquals(XtreamLogic.Acct("http://example.com", "user", "pass"), r.login)
    }
    @Test fun typeIsOptionalButMustBeXtreamWhenGiven() {
        assertTrue(RemoteConfigLogic.parse("""{"xtream_server":"example.com","xtream_user":"u","xtream_pass":"p"}""") is RemoteConfigLogic.Result.Ok)
        assertTrue(RemoteConfigLogic.parse("""{"type":"m3u","xtream_server":"a.tld","xtream_user":"u","xtream_pass":"p"}""") is RemoteConfigLogic.Result.Bad)
    }
    @Test fun otherKeysAreIgnored() {
        val r = RemoteConfigLogic.parse("""{"xtream_server":"http://a.tld","xtream_user":"u","xtream_pass":"p","note":"x","m3u":"http://evil"}""")
        assertEquals(XtreamLogic.Acct("http://a.tld", "u", "p"), (r as RemoteConfigLogic.Result.Ok).login)
    }
    @Test fun missingEmptyOrBrokenInputIsRejected() {
        assertTrue(RemoteConfigLogic.parse(null) is RemoteConfigLogic.Result.Bad)
        assertTrue(RemoteConfigLogic.parse("") is RemoteConfigLogic.Result.Bad)
        assertTrue(RemoteConfigLogic.parse("<html>") is RemoteConfigLogic.Result.Bad)
        assertTrue(RemoteConfigLogic.parse("""{"xtream_server":"http://a.tld","xtream_user":"","xtream_pass":"p"}""") is RemoteConfigLogic.Result.Bad)
        assertTrue(RemoteConfigLogic.parse("""{"xtream_server":"ftp://a.tld","xtream_user":"u","xtream_pass":"p"}""") is RemoteConfigLogic.Result.Bad)
    }
    @Test fun oversizedFileIsRejected() {
        val big = """{"xtream_server":"http://a.tld","xtream_user":"u","xtream_pass":"p","x":"${"a".repeat(RemoteConfigLogic.MAX_BYTES)}"}"""
        assertTrue(RemoteConfigLogic.parse(big) is RemoteConfigLogic.Result.Bad)
    }
    @Test fun httpsIsAlwaysAllowed() {
        assertEquals(RemoteConfigLogic.Policy.OK, RemoteConfigLogic.policy("https://conf.example.com/c.json"))
        assertTrue(RemoteConfigLogic.mayRead("https://x.tld/c.json", allowedHttp = false))
    }
    @Test fun httpOnlyInTheHomeNetworkAndOnlyWhenAllowed() {
        for (u in listOf("http://192.168.1.5/conf.json", "http://10.0.0.2:8080/c", "http://172.20.1.1/c", "http://nas/c.json", "http://box.local/c", "http://localhost/c", "http://[::1]/c")) {
            assertEquals(u, RemoteConfigLogic.Policy.NEEDS_CONFIRM, RemoteConfigLogic.policy(u))
            assertFalse(RemoteConfigLogic.mayRead(u, allowedHttp = false))
            assertTrue(RemoteConfigLogic.mayRead(u, allowedHttp = true))
        }
    }
    @Test fun httpToPublicHostsAndOtherSchemesAreRefused() {
        for (u in listOf("http://example.com/c", "http://8.8.8.8/c", "http://172.32.0.1/c", "http://192.169.1.1/c", "ftp://192.168.1.5/c", "file:///sdcard/c.json", "192.168.1.5/c"))
            assertEquals(u, RemoteConfigLogic.Policy.REFUSED, RemoteConfigLogic.policy(u))
        assertFalse(RemoteConfigLogic.mayRead("http://example.com/c", allowedHttp = true))
    }
    @Test fun aPrivateLookingNameInTheUserInfoIsNotTheHost() {
        assertEquals("example.com", RemoteConfigLogic.hostOf("http://192.168.1.1@example.com/c"))
        assertEquals(RemoteConfigLogic.Policy.REFUSED, RemoteConfigLogic.policy("http://192.168.1.1@example.com/c"))
    }
    @Test fun changedAddressOnlyWhenTheLoginDiffers() {
        val cur = "http://old.tld/get.php?username=u&password=p&type=m3u_plus&output=ts"
        assertNull(RemoteConfigLogic.changedAddress(cur, XtreamLogic.Acct("http://old.tld", "u", "p")))
        assertEquals("http://old.tld/get.php?username=u&password=q&type=m3u_plus&output=ts",
            RemoteConfigLogic.changedAddress(cur, XtreamLogic.Acct("http://old.tld", "u", "q")))
        assertNull(RemoteConfigLogic.changedAddress("http://x.tld/list.m3u", XtreamLogic.Acct("http://old.tld", "u", "q")))
    }
    @Test fun settingRoundTripAndMask() {
        val s = RemoteConfigLogic.Setting("https://x.tld/c.json", true)
        assertEquals(s, RemoteConfigLogic.decode(RemoteConfigLogic.encode(s)))
        assertNull(RemoteConfigLogic.decode("nope"))
        assertEquals("••••", RemoteConfigLogic.mask("secret"))
    }
}
