package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** T-592: what a move and a repeat may touch. The real engine: `docs/redesign/tools/DownloadMoveTest.kt.txt`. */
class DownloadKeepLogicTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun dir(name: String, vararg files: String): File = File(tmp.root, name).also { d ->
        d.mkdirs()
        files.forEach { File(d, it).apply { parentFile!!.mkdirs(); writeText(if (it.endsWith(".uid")) "" else it) } }
    }
    private fun names(d: File) = d.walkTopDown().filter { it.isFile }.map { it.relativeTo(d).path }.sorted().toList()

    @Test fun `a new or an empty target is fine`() {
        val from = dir("from", "aa.uid", "0/1.0.5.v3.exo")
        assertTrue(DownloadKeepLogic.prepareTarget(from, File(tmp.root, "none")))
        assertTrue(DownloadKeepLogic.prepareTarget(from, dir("empty")))
    }

    @Test fun `the id of an empty folder goes, so the copied one is the only one`() {
        val from = dir("from", "aa.uid", "0/1.0.5.v3.exo"); val to = dir("to", "bb.uid")
        assertTrue(DownloadKeepLogic.prepareTarget(from, to))
        assertEquals(emptyList<String>(), names(to))
    }

    @Test fun `other downloads at the target stay and stop the move`() {
        val from = dir("from", "aa.uid"); val to = dir("to", "bb.uid", "3/0.0.1.v3.exo")
        assertFalse(DownloadKeepLogic.prepareTarget(from, to))
        assertEquals(listOf("3/0.0.1.v3.exo", "bb.uid"), names(to))
    }

    @Test fun `the rest of a move that was cut off does not stop the next one`() {
        val from = dir("from", "aa.uid", "0/1.0.5.v3.exo")
        assertTrue(DownloadKeepLogic.prepareTarget(from, dir("noId", "0/1.0.5.v3.exo")))
        assertTrue(DownloadKeepLogic.prepareTarget(from, dir("sameId", "aa.uid", "0/1.0.5.v3.exo")))
    }

    @Test fun `without a readable source or with two ids nothing is moved`() {
        assertFalse(DownloadKeepLogic.prepareTarget(File(tmp.root, "gone"), dir("to")))
        assertFalse(DownloadKeepLogic.prepareTarget(dir("two", "aa.uid", "bb.uid"), dir("to")))
    }

    @Test fun `the id is copied last and dropped first`() {
        val from = dir("from", "0/1.0.5.v3.exo", "aa.uid", "zz.exi")
        assertEquals("aa.uid", DownloadKeepLogic.copyOrder(DownloadMoveLogic.filesOf(from)).last().name)
        assertEquals(3, DownloadKeepLogic.copyOrder(DownloadMoveLogic.filesOf(from)).size)
        DownloadKeepLogic.dropId(from)
        assertEquals(listOf("0/1.0.5.v3.exo", "zz.exi"), names(from))
    }

    @Test fun `a change during the copy is seen`() {
        val from = dir("from", "aa.uid", "0/1.exo", "1/2.exo")
        fun now() = DownloadKeepLogic.sizes(from, DownloadMoveLogic.filesOf(from))
        val before = now()
        assertEquals(before, now())
        File(from, "0/1.exo").appendText("x"); assertFalse(before == now())
        File(from, "0/1.exo").delete(); assertFalse(before == now())
    }

    @Test fun `only a single file goes on where it stopped`() {
        assertTrue(DownloadKeepLogic.keepsPart("http://x/movie/a/b/1.mkv", null))
        assertTrue(DownloadKeepLogic.keepsPart("http://x/movie/a/b/1.mkv", 503))
        assertFalse(DownloadKeepLogic.keepsPart("http://x/movie/a/b/1.mkv", 416))
        assertFalse(DownloadKeepLogic.keepsPart("http://x/1.m3u8", null))
        assertFalse(DownloadKeepLogic.keepsPart("http://x/1.mpd?t=1", null))
    }

    @Test fun `the own list gets all finished ones at once, the same as one by one`() {
        fun item(i: Int, bytes: Long = i.toLong()) = DoneListLogic.Item("vod:$i", "Title $i", "http://x/$i.mkv", bytes)
        val list = (1..300).map { item(it) }; val finished = (100..500 step 3).map { item(it, 7) }
        val once = DownloadKeepLogic.withFinished(list, finished)
        assertEquals(finished.fold(list) { l, i -> DoneListLogic.add(l, i) }, once)
        // the next start finds nothing to write
        assertEquals(once, DownloadKeepLogic.withFinished(once, finished))
        assertEquals(list, DownloadKeepLogic.withFinished(list, emptyList()))
    }
}
