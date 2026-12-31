package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-710 (#623, B-1120): the network folder. */
class WebDavLogicTest {
    @Test fun folderAddress() {
        assertEquals("http://nas/dav/", WebDavLogic.folder(" http://nas/dav "))
        assertEquals("https://nas:5006/a/b/", WebDavLogic.folder("https://nas:5006/a/b/"))
        listOf("", "nas/dav", "smb://nas/x", "http://", "http://u:p@nas/x", "http://nas/x?a=1", "http://na s/").forEach { assertNull(it, WebDavLogic.folder(it)) }
    }

    @Test fun fileNamesAreEncoded() {
        assertEquals("http://n/A%20%231%3F.ts", WebDavLogic.fileUrl("http://n/", "A #1?.ts"))
    }

    @Test fun answers() {
        assertTrue(listOf(200, 201, 204).all { WebDavLogic.stored(it) })
        assertFalse(WebDavLogic.stored(207))
        assertTrue(WebDavLogic.reachable(207))
        assertTrue(WebDavLogic.retry(0, 0))
        assertTrue(WebDavLogic.retry(503, 3))
        assertFalse(WebDavLogic.retry(503, 4))
        assertFalse(WebDavLogic.retry(401, 0))
        assertFalse(WebDavLogic.retry(507, 0))
    }
}
