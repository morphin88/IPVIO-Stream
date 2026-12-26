package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

/** T-547 (#367): a stored file is replaced in one step; the old one is never deleted before the new one is in place. */
class StoredFileLogicTest {
    @get:Rule val folder = TemporaryFolder()

    private fun file(name: String, text: String? = null) = File(folder.root, name).also { if (text != null) it.writeText(text) }
    private fun names() = folder.root.list()!!.sorted()

    @Test
    fun writesANewFileAndReplacesAnOldOne() {
        val f = file("pl_1.bin")
        assertTrue(StoredFileLogic.write(f) { it.write("one".toByteArray()) })
        assertEquals("one", f.readText())
        assertTrue(StoredFileLogic.write(f) { it.write("a longer text".toByteArray()) })
        assertEquals("a longer text", f.readText())
        assertTrue(StoredFileLogic.write(f, sync = false) { it.write("two".toByteArray()) })
        assertEquals("two", f.readText())
        assertEquals(listOf("pl_1.bin"), names())
    }

    @Test
    fun aFailedWriteKeepsTheOldFileAndLeavesNothingBehind() {
        val f = file("pl_1.bin", "old")
        try {
            StoredFileLogic.write(f) { it.write(ByteArray(200_000)); throw IOException("no space") }
            fail("the error has to reach the caller")
        } catch (e: IOException) {
            assertEquals("no space", e.message)
        }
        assertEquals("old", f.readText())
        assertEquals(listOf("pl_1.bin"), names())
    }

    /** What delete-then-rename got wrong: at every moment the file is there, whole, with the old or the new content. */
    @Test
    fun theFileIsWholeAtEveryMoment() {
        val f = file("pl_1.m3u.gz", "0".repeat(5_000))
        val stop = AtomicBoolean(false)
        val missing = AtomicInteger()
        val broken = AtomicInteger()
        val reads = AtomicInteger()
        val reader = thread {
            while (!stop.get()) {
                try {
                    val t = f.readText()
                    if (t.length != 5_000 || t.any { it != t[0] }) broken.incrementAndGet()
                } catch (e: FileNotFoundException) {
                    missing.incrementAndGet()
                }
                reads.incrementAndGet()
            }
        }
        try {
            var n = 0
            while (n < 3_000 || (reads.get() < 1_000 && n < 100_000)) {
                n++
                val tmp = file("pl_1.m3u.gz.tmp", ('0' + n % 10).toString().repeat(5_000))
                assertTrue(StoredFileLogic.replace(tmp, f, sync = false))
            }
        } finally {
            stop.set(true)
            reader.join()
        }
        assertEquals(0, missing.get())
        assertEquals(0, broken.get())
    }

    /** Two writers of the same file: the slower one finds its temporary file already moved and must not take the target away. */
    @Test
    fun withoutATemporaryFileTheTargetStays() {
        val f = file("pl_1.cu", "old")
        for (sync in listOf(true, false)) {
            assertFalse(StoredFileLogic.replace(file("pl_1.cu.tmp"), f, sync))
            assertEquals("old", f.readText())
            assertEquals(listOf("pl_1.cu"), names())
        }
    }

    /** A plain file cannot be renamed over a folder: stands in for a storage that refuses to replace a file. */
    @Test
    fun deletesTheTargetOnlyWhenTheRenameIsRefused() {
        val f = file("pl_1.bin").also { it.mkdir() }
        assertTrue(StoredFileLogic.replace(file("pl_1.bin.tmp", "new"), f))
        assertEquals("new", f.readText())
        assertEquals(listOf("pl_1.bin"), names())
    }

    @Test
    fun whenNothingWorksTheTargetIsAsItWas() {
        val f = file("pl_1.bin").also { it.mkdir() }
        File(f, "inside").writeText("x")
        assertFalse(StoredFileLogic.replace(file("pl_1.bin.tmp", "new"), f))
        assertEquals("x", File(f, "inside").readText())
        assertEquals(listOf("pl_1.bin"), names())
    }

    @Test
    fun leftoversOfAStoppedLoadAreKnown() {
        for (n in listOf("pl_-12.m3u", "pl_-12.part", "pl_-12.info", "pl_-12.bin.tmp", "pl_-12.m3u.gz.tmp", "pl_-12.db.tmp", "pl_-12.m3u.liveonly"))
            assertTrue(n, StoredFileLogic.isLeftover(n))
        for (n in listOf("pl_-12.bin", "pl_-12.m3u.gz", "pl_-12.cu", "pl_-12.db", "pl_-12.keys", "pl_-12.home", "pl_-12_p2.home", "smod_-12.tsv", "stalker_more_-12.tsv", "x.liveonly"))
            assertFalse(n, StoredFileLogic.isLeftover(n))
    }
}
