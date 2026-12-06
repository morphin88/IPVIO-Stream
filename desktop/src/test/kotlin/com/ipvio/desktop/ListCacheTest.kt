package com.ipvio.desktop

import com.ipvio.stream.Item
import com.ipvio.stream.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class ListCacheTest {
    private val items = listOf(
        Item(id = "1", kind = Kind.LIVE, title = "RTP 1", year = null, url = "stalker://3/live/abc.m3u8", logo = null, group = "Portuguese", tvgId = "rtp1"),
        Item(id = "2", kind = Kind.MOVIE, title = "Ghosts", year = 2026, url = "http://h/movie.mp4", logo = "http://h/p.jpg", group = "Movies", quality = "HD", added = 5L, tmdb = 77)
    )
    private val xor = object : SavedLists.Protector {
        override fun protect(data: ByteArray) = data.map { (it.toInt() xor 0x5A).toByte() }.toByteArray()
        override fun unprotect(data: ByteArray) = protect(data)
    }

    @Test fun `encode and decode keep the fields`() {
        val back = ListCache.decode(ListCache.encode(items))!!
        assertEquals(items.map { it.copy() }, back)
    }

    @Test fun `broken text gives null and unknown kinds are skipped`() {
        assertNull(ListCache.decode("not json"))
        assertEquals(0, ListCache.decode("""[{"i":"1","k":"NOPE","t":"x"}]""")!!.size)
    }

    @Test fun `written file is read back and is not plain text`() {
        val dir = File(System.getProperty("java.io.tmpdir"), "ipvio-cache-test-" + System.nanoTime())
        val s = SavedLists.Saved("n", SavedLists.M3U, "http://x/list.m3u")
        assertEquals(true, ListCache.write(s, items, dir, xor))
        assertEquals(items, ListCache.read(s, dir, xor))
        assertEquals(false, String(ListCache.file(s, dir).readBytes()).contains("RTP 1"))
        ListCache.delete(s, dir)
        assertNull(ListCache.read(s, dir, xor))
        dir.deleteRecursively()
    }

    @Test fun `different addresses use different files and no protector means no cache`() {
        val a = SavedLists.Saved("a", SavedLists.M3U, "http://x/a.m3u")
        val b = SavedLists.Saved("b", SavedLists.M3U, "http://x/b.m3u")
        assertNotEquals(ListCache.key(a), ListCache.key(b))
        assertEquals(false, ListCache.write(a, items, File("."), null))
    }
}
