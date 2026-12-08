package com.ipvio.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopUpdateLogicTest {
    private fun rel(tag: String, name: String = "IPVIO-Stream-Desktop.msi", draft: Boolean = false, host: String = "https://github.com/morphin88/IPVIO-Stream/releases/download/") =
        """{"tag_name":"$tag","draft":$draft,"assets":[{"name":"$name","size":42,"browser_download_url":"$host$tag/$name"}]}"""

    @Test fun `versions are read and compared as numbers`() {
        assertEquals(listOf(0, 8, 1), DesktopUpdateLogic.parse("desktop-v0.8.1"))
        assertNull(DesktopUpdateLogic.parse("v-next"))
        assertTrue(DesktopUpdateLogic.isNewer("0.10.0", "0.9.9"))
        assertFalse(DesktopUpdateLogic.isNewer("0.8.1", "0.8.1"))
        assertFalse(DesktopUpdateLogic.isNewer("0.8", "0.8.0"))
    }

    @Test fun `the newest installer wins and foreign or draft entries are skipped`() {
        val json = "[" + listOf(
            rel("desktop-v0.8.1"), rel("desktop-v0.9.0"), rel("desktop-v1.0.0", draft = true),
            rel("v2.0", "IPVIO-Stream.apk"), rel("desktop-v3.0.0", host = "https://evil.example/")
        ).joinToString(",") + "]"
        val r = DesktopUpdateLogic.latest(json)!!
        assertEquals("0.9.0", r.version)
        assertEquals(42L, r.size)
    }

    @Test fun `no usable release gives null`() {
        assertNull(DesktopUpdateLogic.latest("not json"))
        assertNull(DesktopUpdateLogic.latest("[" + rel("desktop-v0.1.0", "other.zip") + "]"))
    }
}
