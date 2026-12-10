package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class XtreamWithLoginTest {
    private val url = "http://old.example:8080/get.php?username=u1&password=p1&type=m3u_plus&output=ts"

    @Test fun changesServerUserAndPasswordAndKeepsTheOtherParameters() {
        assertEquals("http://new.example/get.php?username=u2&password=p2&type=m3u_plus&output=ts",
            XtreamLogic.withLogin(url, "http://new.example", "u2", "p2"))
    }
    @Test fun passwordWithSpecialCharactersIsEncoded() {
        val r = XtreamLogic.withLogin(url, "http://old.example:8080", "u1", "p@ss 2&x")!!
        assertEquals("p@ss 2&x", XtreamLogic.fromUrl(r)!!.pass)
        assertEquals("u1", XtreamLogic.fromUrl(r)!!.user)
    }
    @Test fun hostWithoutSchemeGetsHttp() {
        assertEquals("http://srv.tld:80", XtreamLogic.fromUrl(XtreamLogic.withLogin(url, "srv.tld:80/", "a", "b")!!)!!.base)
    }
    @Test fun keepsPlayerApiAndParameterOrder() {
        val u = "https://x.tld/player_api.php?action=get_live&password=p&username=u"
        assertEquals("https://y.tld/player_api.php?action=get_live&password=q&username=v", XtreamLogic.withLogin(u, "https://y.tld", "v", "q"))
    }
    @Test fun emptyValuesOrNonXtreamAddressGiveNull() {
        assertNull(XtreamLogic.withLogin(url, "", "u", "p"))
        assertNull(XtreamLogic.withLogin(url, "http://a.tld", " ", "p"))
        assertNull(XtreamLogic.withLogin("http://a.tld/list.m3u", "http://a.tld", "u", "p"))
    }
    @Test fun roundTripOfTheSameLoginKeepsTheLogin() {
        val a = XtreamLogic.fromUrl(url)!!
        assertEquals(a, XtreamLogic.fromUrl(XtreamLogic.withLogin(url, a.base, a.user, a.pass)!!))
    }
}
