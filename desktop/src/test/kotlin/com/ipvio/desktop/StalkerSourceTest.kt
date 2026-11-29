package com.ipvio.desktop

import com.ipvio.stream.PlaylistStore
import com.ipvio.stream.StalkerLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StalkerSourceTest {
    @Test
    fun formNeedsPortalAndValidMac() {
        assertNotNull(StalkerSource.source("http://portal.example/c/", "00:1A:79:12:34:56"))
        assertNull(StalkerSource.source("", "00:1A:79:12:34:56"))
        assertNull(StalkerSource.source("http://portal.example/c/", "not a mac"))
    }

    @Test
    fun loginIsStoredAsTheAndroidAppStoresIt() {
        val src = StalkerSource.source("http://portal.example/c/", "00:1a:79:12:34:56")!!
        assertTrue(src.encode().startsWith("stalker:"))
        // the login survives a round trip through its stored form, so the shared StalkerApi finds it again by key
        assertEquals(src.key, StalkerLogic.parse(src.encode())?.key)
    }

    @Test
    fun registeringTheSameLoginTwiceKeepsOneEntry() {
        val url = "stalker:http://portal.example/c/#mac=00:1A:79:12:34:56"
        PlaylistStore.register(url)
        PlaylistStore.register(url)
        assertEquals(1, PlaylistStore.lists.count { it.url == url })
    }

    @Test
    fun onlyPortalEntriesNeedResolving() {
        assertTrue(StalkerSource.isPortalAddress("stalker://123/live/abc"))
        assertFalse(StalkerSource.isPortalAddress("http://example.com/live/1.ts"))
    }

    @Test
    fun aLostFirstLetterOfThePortalAddressIsRestored() {
        assertEquals("http://p.example/c/", StalkerSource.fixPortal(" ttp://p.example/c/ "))
        assertEquals("https://p.example/c/", StalkerSource.fixPortal("ttps://p.example/c/"))
        assertNotNull(StalkerSource.source("ttp://watch.example.io/stalker_portal/c/", "00:1A:79:00:00:32"))
    }

    @Test
    fun problemNamesTheWrongInput() {
        assertNull(StalkerSource.problem("http://p.example/c/", "00:1A:79:12:34:56"))
        assertTrue(StalkerSource.problem("http://", "00:1A:79:12:34:56")!!.contains("portal"))
        assertTrue(StalkerSource.problem("http://p.example/c/", "xyz")!!.contains("MAC"))
    }
}
