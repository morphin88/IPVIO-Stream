package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneLoginLogicTest {
    private val url = "http://old.example:8080/get.php?username=u1&password=p1&type=m3u_plus&output=ts"

    @Test fun emptyPasswordKeepsThePassword() {
        val r = PhoneLoginLogic.newAddress(url, "http://old.example:8080", "u2", "")!!
        assertEquals("u2", XtreamLogic.fromUrl(r)!!.user)
        assertEquals("p1", XtreamLogic.fromUrl(r)!!.pass)
    }
    @Test fun emptyServerAndUserKeepThem() {
        val r = PhoneLoginLogic.newAddress(url, "", "", "p2")!!
        assertEquals("http://old.example:8080", XtreamLogic.fromUrl(r)!!.base)
        assertEquals("u1", XtreamLogic.fromUrl(r)!!.user)
        assertEquals("p2", XtreamLogic.fromUrl(r)!!.pass)
    }
    @Test fun newServerKeepsTheOtherParameters() {
        assertEquals("http://new.example/get.php?username=u1&password=p1&type=m3u_plus&output=ts",
            PhoneLoginLogic.newAddress(url, "http://new.example", "u1", "p1"))
    }
    @Test fun nothingChangedReturnsTheOldAddress() {
        val r = PhoneLoginLogic.newAddress(url, "", "", "")!!
        assertEquals(url, r)
        assertFalse(PhoneLoginLogic.isChange(url, r))
    }
    @Test fun changedPasswordIsAChange() {
        assertTrue(PhoneLoginLogic.isChange(url, PhoneLoginLogic.newAddress(url, "", "", "other")!!))
    }
    @Test fun notAnXtreamAddressIsRefused() {
        assertNull(PhoneLoginLogic.newAddress("http://x.tld/list.m3u", "", "u", "p"))
    }
    @Test fun invalidServerIsRefused() {
        assertNull(PhoneLoginLogic.newAddress(url, "not a host", "u", "p"))
    }
}
