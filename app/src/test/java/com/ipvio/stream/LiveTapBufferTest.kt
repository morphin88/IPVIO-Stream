package com.ipvio.stream

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.file.Files

/** T-527a: the buffer itself with files (no network: data is appended directly). */
class LiveTapBufferTest {
    private val c = TapLogic.CHUNK
    private val dir = Files.createTempDirectory("tapbuf").toFile()

    private fun tap(rewindMin: Int = 0, room: (Long) -> Long) =
        LiveTap(1, "http://127.0.0.1:1/1.ts", File(dir, "t"), 100 * c, "x", rewindMin = rewindMin, room = room)

    private fun piece(i: Int) = ByteArray(c.toInt()) { i.toByte() }

    private fun readFirst(t: LiveTap, from: Long): Pair<Long, Byte> {
        val at = longArrayOf(from); val raf = arrayOfNulls<RandomAccessFile>(1); val idx = longArrayOf(-1)
        val buf = ByteArray(1)
        var n = 0
        var turns = 0
        while (n == 0 && turns++ < 10) n = t.read(at, buf, 0, 1, raf, idx)
        raf[0]?.close()
        assertEquals("no data after $turns reads", 1, n)
        return at[0] - 1 to buf[0]
    }

    @Test fun theBufferShrinksWithTheRoomAndGrowsAgain() {
        var room = 100 * c
        val t = tap(240) { room }
        for (i in 0 until 6) assertTrue(t.append(piece(i), c.toInt()))
        assertEquals(0L, t.start)
        room = 3 * c
        assertTrue(t.append(piece(6), c.toInt()))
        assertEquals(4 * c, t.start)
        assertTrue(t.spaceLimited)
        room = 100 * c
        for (i in 7 until 10) assertTrue(t.append(piece(i), c.toInt()))
        assertEquals(4 * c, t.start)
        assertTrue(!t.spaceLimited)
        t.close()
    }

    @Test fun missingPiecesAreSkippedWithoutSpinning() {
        val t = tap { 100 * c }
        for (i in 0 until 4) assertTrue(t.append(piece(i), c.toInt()))
        // the system cleared the first three pieces
        for (i in 0 until 3) assertTrue(File(dir, "t/c$i.ts").delete())
        assertEquals(3 * c to 3.toByte(), readFirst(t, 0))
        t.close()
    }

    /** A disk that fails [fails] times after taking half of the bytes. */
    private class FullDisk(private val out: OutputStream, private val left: IntArray) : OutputStream() {
        override fun write(b: Int) = out.write(b)
        override fun write(b: ByteArray, off: Int, len: Int) {
            if (left[0] > 0) { left[0]--; out.write(b, off, len / 2); throw IOException("ENOSPC") }
            out.write(b, off, len)
        }
        override fun close() = out.close()
    }

    @Test fun aFullDiskDeletesTheOldestPiecesAndKeepsEveryByte() {
        val t = tap(60) { 100 * c }
        val left = intArrayOf(0)
        t.openStream = { FullDisk(FileOutputStream(it, true), left) }
        for (i in 0 until 3) assertTrue(t.append(piece(i), c.toInt()))
        assertTrue(t.append(byteArrayOf(1, 2), 2))
        left[0] = 2
        assertTrue(t.append(byteArrayOf(3, 4, 5, 6), 4))
        assertArrayEquals(byteArrayOf(1, 2, 3, 4, 5, 6), File(dir, "t/c3.ts").readBytes())
        assertEquals(3 * c + 6, t.written)
        assertEquals(2 * c, t.start)
        assertTrue(t.spaceLimited)
        assertNull(t.failure)
        t.close()
    }

    @Test fun whenThePlaceDisappearsTheBufferFailsWithoutACrash() {
        val t = tap { 100 * c }
        assertTrue(t.append(piece(0), c.toInt()))
        // like a pulled stick: the folder is gone and cannot be made again
        assertTrue(File(dir, "t").deleteRecursively())
        assertTrue(File(dir, "t").createNewFile())
        assertFalse(t.append(byteArrayOf(1), 1))
        assertNotNull(t.failure)
        t.close()
    }

    @Test fun whenNothingCanBeDeletedTheBufferFails() {
        val t = tap { 100 * c }
        val left = intArrayOf(Int.MAX_VALUE)
        t.openStream = { FullDisk(FileOutputStream(it, true), left) }
        assertFalse(t.append(byteArrayOf(1, 2), 2))
        assertNotNull(t.failure)
        assertEquals(0L, t.written)
        t.close()
    }
}
