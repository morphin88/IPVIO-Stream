package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.util.zip.GZIPInputStream

/** T-572 (S5-06): a failed write of the portal title index loses no title and leaves nothing that hides later ones. */
class CatalogIndexFileLogicTest {
    @get:Rule val dir = TemporaryFolder()

    /** Storage with [room] bytes left: a write beyond it is cut off in the middle and fails, as on a full device. */
    private class Storage(var room: Int = Int.MAX_VALUE) {
        fun open(f: File): OutputStream = object : OutputStream() {
            val o = FileOutputStream(f, true)
            override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)
            override fun write(b: ByteArray, off: Int, len: Int) {
                val n = minOf(len, room)
                o.write(b, off, n); room -= n
                if (n < len) throw IOException("No space left on device")
            }
            override fun close() = o.close()
        }
    }

    private fun read(f: File) = GZIPInputStream(f.inputStream().buffered()).bufferedReader().readLines()
    private fun rows(from: Int, n: Int) = List(n) { "id${from + it}\tvod\t7\t\t\tTitle ${from + it}\t#EXTINF:-1,Title\thttp://h/${(from + it) * 7919}" }

    @Test fun failedWriteLeavesTheFileAndTheRepeatAddsEveryTitle() {
        for (room in listOf(0, 1, 9, 10, 11, 200, 1_000)) {
            val f = File(dir.root, "index$room.gz")
            val s = Storage()
            val x = CatalogIndexFileLogic(f, s::open)
            assertTrue(x.append(rows(0, 300).asSequence()))
            val before = f.readBytes()
            s.room = room
            repeat(3) {
                assertFalse(x.append(rows(300, 300).asSequence()))
                assertTrue(x.stuck)
                assertTrue("room $room: the file is as before", before.contentEquals(f.readBytes()))
                s.room = room
            }
            // The state saved last belongs to this length: a restart now keeps the file and reads the pages again
            assertEquals(CatalogIndexLogic.Recovery.KEEP, CatalogIndexLogic.recovery(f.length(), before.size.toLong()))
            s.room = Int.MAX_VALUE
            assertTrue(x.append(rows(300, 300).asSequence()))
            assertFalse(x.stuck)
            assertTrue(x.append(rows(600, 5).asSequence()))
            assertEquals(rows(0, 605), read(f))
        }
    }

    @Test fun leftoverOfAWriteThatCouldNotBeCutIsRemovedBeforeTheNext() {
        val f = File(dir.root, "index.gz")
        var fail = false
        val x = CatalogIndexFileLogic(f) { if (fail) throw IOException() else FileOutputStream(it, true) }
        assertTrue(x.append(rows(0, 10).asSequence()))
        fail = true
        assertFalse(x.append(rows(10, 10).asSequence()))
        f.appendBytes(byteArrayOf(31, -117, 8, 0))   // as if the cut had not worked
        fail = false
        assertTrue(x.append(rows(10, 10).asSequence()))
        assertEquals(rows(0, 20), read(f))
    }

    @Test fun firstWriteCreatesTheFileAndEmptyLinesAreLeftOut() {
        val f = File(dir.root, "new.gz")
        val full = CatalogIndexFileLogic(f, Storage(5)::open)
        assertFalse(full.append(rows(0, 3).asSequence()))
        assertEquals(0L, f.length())
        assertTrue(CatalogIndexFileLogic(f).append(sequenceOf("a", "", "ü")))
        assertEquals(listOf("a", "ü"), read(f))
    }
}
