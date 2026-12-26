package com.ipvio.stream

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.io.Reader
import java.io.StringReader
import java.io.StringWriter
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

/** T-541: updates of a Stalker portal in which one request fails, against a small local portal. */
class StalkerKeepTest {
    /** Answers by action: the HTTP status and the "js" part. [broken] = what this update answers instead, by a part of the address. */
    private class Portal {
        private val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        val src = StalkerLogic.source("http://127.0.0.1:${socket.localPort}/portal.php", "00:1A:79:00:00:01")!!
        @Volatile var broken: Map<String, String> = emptyMap()
        @Volatile var pagesOnly = false
        @Volatile var movies = listOf("1" to "Action", "2" to "Drama")

        init {
            thread(isDaemon = true) {
                while (!socket.isClosed) {
                    val s = runCatching { socket.accept() }.getOrNull() ?: break
                    thread(isDaemon = true) {
                        runCatching {
                            s.use {
                                val lines = it.getInputStream().bufferedReader().let { r -> generateSequence { r.readLine()?.takeIf { l -> l.isNotEmpty() } }.toList() }
                                val (status, body) = answer(lines.firstOrNull()?.split(' ')?.getOrNull(1) ?: return@use)
                                if (status == CUT) return@use   // closed without an answer
                                it.getOutputStream().apply {
                                    write("HTTP/1.1 $status x\r\nRetry-After: 1\r\nContent-Length: ${body.toByteArray().size}\r\nConnection: close\r\n\r\n$body".toByteArray()); flush()
                                }
                            }
                        }
                    }
                }
            }
        }

        private fun channel(i: Int) = """{"id":"$i","name":"Channel $i","cmd":"ffrt http://localhost/ch/$i","tv_genre_id":"${1 + i % 2}"}"""
        private fun page(rows: List<String>, total: Int, per: Int) = """{"total_items":$total,"max_page_items":$per,"data":[${rows.joinToString(",")}]}"""

        private fun answer(url: String): Pair<String, String> {
            broken.entries.firstOrNull { (k, _) -> k.split(' ').all { it in url } }?.let { return if (it.value.startsWith("{")) "200" to it.value else it.value to "error" }
            val p = Regex("[?&]p=(\\d+)").find(url)?.groupValues?.get(1)?.toInt() ?: 1
            val cat = Regex("category=(\\d+)").find(url)?.groupValues?.get(1)
            val js = when {
                "action=handshake" in url -> """{"token":"abc"}"""
                "action=get_profile" in url -> "{}"
                "action=get_genres" in url -> """[{"id":"*","title":"All"},{"id":"1","title":"News"},{"id":"2","title":"Sport"}]"""
                "action=get_all_channels" in url -> if (pagesOnly) "false" else """{"data":[${(1..6).joinToString(",") { channel(it) }}]}"""
                "type=itv" in url -> page(((p - 1) * 2 + 1..minOf(p * 2, 6)).map { channel(it) }, 6, 2)
                "type=vod&action=get_categories" in url -> movies.joinToString(",", "[", "]") { """{"id":"${it.first}","title":"${it.second}"}""" }
                "type=series&action=get_categories" in url -> """[{"id":"7","title":"Shows"}]"""
                "type=vod" in url -> page((1..2).map { """{"id":"$cat$it","name":"Movie $cat$it","cmd":"cmd$cat$it"}""" }, 30, 2)
                else -> page((1..2).map { """{"id":"9$it","name":"Show $it"}""" }, 2, 14)
            }
            return "200" to """{"js":$js}"""
        }

        fun stop() = socket.close()
    }

    private val portal = Portal()
    private var refs: List<StalkerLogic.CatRef> = emptyList()

    @After fun tidy() = portal.stop()

    private fun stored(text: String?, had: Boolean = true, refs: List<StalkerLogic.CatRef> = this.refs) =
        StalkerKeepLogic.Stored({ text?.let(::StringReader) }, { refs }, { had })

    private fun load(stored: StalkerKeepLogic.Stored? = null, broken: Map<String, String> = emptyMap()): String {
        portal.broken = broken
        val w = StringWriter()
        StalkerApi.write(portal.src, w, {}, {}, stored, cooldownMs = 0) { refs = it }
        return w.toString()
    }

    /** The entries without their order: a part that was kept can stand at another place. */
    private fun entries(m3u: String) = m3u.lines().filter { it.isNotEmpty() && it != "#EXTM3U" }.chunked(2).map { it.joinToString("\n") }.sorted()
    private fun count(m3u: String, kind: String) = m3u.lines().count { it.startsWith("stalker://") && "/$kind/" in it }

    @Test fun aCompleteLoadHasEveryPart() {
        val m = load()
        assertEquals(listOf(6, 4, 2), listOf("live", "movie", "series").map { count(m, it) })
        assertEquals(listOf("1", "2"), refs.map { it.id })
    }

    @Test fun aFailedPartStaysAsItIsInTheStoredList() {
        val full = load()
        val more = refs
        for (what in listOf("type=vod&action=get_categories", "type=series&action=get_categories", "type=vod category=2", "type=series category=7", "type=vod get_"))
            // "429" is asked again after a second, so it is tried with one part only
            for (status in listOf("503", "520", CUT, """{"js":"Authorization failed"}""") + listOf("429").filter { what.startsWith("type=series&") }) {
                val m = load(stored(full, refs = more), mapOf(what to status))
                assertEquals("$what $status", entries(full), entries(m))
                assertEquals("$what $status", more.toSet(), refs.toSet())
            }
    }

    @Test fun channelsThatFailStay() {
        val full = load()
        portal.pagesOnly = true
        assertEquals(entries(full), entries(load()))
        for (page in 1..3) {
            val m = load(stored(full), mapOf("type=itv get_ordered_list &p=$page&" to "502"))
            assertEquals("page $page", entries(full), entries(m))
            assertEquals("channels keep their order", full.lines().filter { "/live/" in it }, m.lines().filter { "/live/" in it })
        }
        // "All channels at once" is not answered, page by page is refused
        assertEquals(entries(full), entries(load(stored(full), mapOf("get_all_channels" to CUT, "type=itv get_ordered_list" to "404"))))
    }

    @Test fun channelsKeepTheirGroupsWhenTheGroupsFail() {
        val full = load()
        assertEquals(full, load(stored(full), mapOf("get_genres" to "503")))
        assertFalse("News" in load(null, mapOf("get_genres" to "503")))
    }

    @Test fun aRefusedPartLoadsAsBefore() {
        val full = load()
        // Never in the stored list: whatever the portal answers, the rest loads
        val noSeries = load(null, mapOf("type=series" to "503"))
        assertEquals(0, count(noSeries, "series"))
        for (status in listOf("503", "404", CUT)) assertEquals(noSeries, load(stored(noSeries), mapOf("type=series" to status)))
        // Refused or empty is an answer, not a failure
        for (status in listOf("404", "403", """{"js":false}""", """{"js":[]}"""))
            assertEquals(noSeries, load(stored(full), mapOf("type=series" to status)))
    }

    @Test fun titlesThePortalNoLongerHasDisappear() {
        val full = load()
        portal.movies = listOf("2" to "Drama")
        val m = load(stored(full), mapOf("type=series" to "503"))
        assertEquals(2, count(m, "movie"))
        assertEquals(2, count(m, "series"))
    }

    @Test fun aStoredListThatCannotBeReadIsNotReplacedByAShorterOne() {
        val full = load()
        val broken = object : Reader() {
            private val r = StringReader(full.take(full.length / 2))
            override fun read(b: CharArray, off: Int, len: Int) = r.read(b, off, len).also { if (it < 0) throw IOException("cut") }
            override fun close() = Unit
        }
        val fail = mapOf("type=vod&action=get_categories" to "503")
        for (s in listOf(stored(null), StalkerKeepLogic.Stored({ broken }, { emptyList() }, { it == "vod" }))) {
            val e = assertThrows(PlaylistError::class.java) { load(s, fail) }
            assertEquals(PlaylistStore.MSG_INCOMPLETE, e.message)
        }
        // The stored list had no movies either, or there is none: the load goes on
        assertEquals(0, count(load(stored(null, had = false), fail), "movie"))
        assertEquals(0, count(load(null, fail), "movie"))
    }

    @Test fun nothingAnsweredIsStillAnError() {
        val full = load()
        assertThrows(PlaylistError::class.java) { load(stored(full), mapOf("type=itv" to "503", "type=vod" to "503", "type=series" to "503")) }
    }

    @Test fun entriesOfAnotherLoginAreNotTakenOver() {
        val full = load().replace("stalker://${portal.src.key}/", "stalker://1/")
        assertEquals(0, count(load(stored(full), mapOf("type=series" to "503")), "series"))
    }

    @Test fun theAreaOfAnAddress() {
        assertEquals("itv", StalkerKeepLogic.typeOf(StalkerLogic.itemUrl(-5, "live", "c")))
        assertEquals("vod", StalkerKeepLogic.typeOf(StalkerLogic.itemUrl(5, "movie", "c")))
        assertEquals("vod", StalkerKeepLogic.typeOf(StalkerLogic.itemUrl(5, "mfile", "1")))
        assertEquals("series", StalkerKeepLogic.typeOf(StalkerLogic.seriesUrl(5, "1", "2", "s")))
        assertEquals("vod", StalkerKeepLogic.typeOf(StalkerLogic.seriesUrl(5, "1", "2", "v")))
        assertNull(StalkerKeepLogic.typeOf("http://host/x/live/1.ts"))
        assertTrue(listOf(408, 429, 500, 503, 520).all(StalkerKeepLogic::failed))
        assertTrue(listOf(200, 401, 403, 404).none(StalkerKeepLogic::failed))
    }

    private companion object { const val CUT = "cut" }
}
