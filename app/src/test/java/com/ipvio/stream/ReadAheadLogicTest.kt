package com.ipvio.stream

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer

/** T-719 step 2: when a ring is used, how large it is, and the ring arithmetic. */
class ReadAheadLogicTest {
    private val mb = 1024L * 1024
    private val movieHeaders = listOf("Icy-MetaData")

    @Test fun onlyTheLargestMemoryClassFromAndroid81() {
        assertTrue(ReadAheadLogic.supported(27, 2))
        assertTrue(ReadAheadLogic.supported(36, 2))
        assertFalse(ReadAheadLogic.supported(26, 2))
        assertFalse(ReadAheadLogic.supported(36, 1))
        assertFalse(ReadAheadLogic.supported(36, 0))
    }

    @Test fun onlyTheFileOfAMovieFromTheNetwork() {
        assertTrue(ReadAheadLogic.isMovieFile(true, "http", movieHeaders))
        assertTrue(ReadAheadLogic.isMovieFile(true, "HTTPS", listOf("If-Range", "icy-metadata")))
        assertFalse("live or archive", ReadAheadLogic.isMovieFile(false, "http", movieHeaders))
        assertFalse("download or recording", ReadAheadLogic.isMovieFile(true, "file", movieHeaders))
        assertFalse(ReadAheadLogic.isMovieFile(true, "content", movieHeaders))
        assertFalse("live buffer", ReadAheadLogic.isMovieFile(true, "tap", movieHeaders))
        assertFalse("HLS, DASH, subtitles", ReadAheadLogic.isMovieFile(true, "http", emptyList()))
        assertFalse(ReadAheadLogic.isMovieFile(true, null, movieHeaders))
    }

    @Test fun theRingIsAShareOfTheFreeMemoryUpTo128Mb() {
        assertEquals((128 * mb).toInt(), ReadAheadLogic.ringBytes(8_000 * mb, 4_000 * mb, false))
        assertEquals((50 * mb).toInt(), ReadAheadLogic.ringBytes(8_000 * mb, 400 * mb, false))
        assertEquals("too small to be worth it", 0, ReadAheadLogic.ringBytes(8_000 * mb, 200 * mb, false))
        assertEquals("less than the system's limit is free", 0, ReadAheadLogic.ringBytes(8_000 * mb, -5 * mb, false))
        assertEquals(0, ReadAheadLogic.ringBytes(8_000 * mb, 4_000 * mb, true))
    }

    @Test fun noLargerThanWhatIsStillToCome() {
        assertEquals((40 * mb).toInt(), ReadAheadLogic.ringBytes(40 * mb, 4_000 * mb, false))
        assertEquals("near the end of the file", 0, ReadAheadLogic.ringBytes(31 * mb, 4_000 * mb, false))
        assertEquals("length unknown", 0, ReadAheadLogic.ringBytes(-1L, 4_000 * mb, false))
        assertEquals(0, ReadAheadLogic.ringBytes(0L, 4_000 * mb, false))
    }

    private fun ring(capacity: Int) = ReadRing(ByteBuffer.allocate(capacity))
    private fun bytes(from: Int, n: Int) = ByteArray(n) { (from + it).toByte() }

    @Test fun writesOnlyWhatFits() {
        val r = ring(8)
        assertEquals(8, r.write(bytes(0, 12), 0, 12))
        assertEquals(0, r.write(bytes(0, 1), 0, 1))
        assertEquals(8, r.size)
        assertEquals(0, r.free)
    }

    @Test fun readsInOrderAcrossTheEndOfTheMemory() {
        val r = ring(8)
        r.write(bytes(0, 6), 0, 6)
        val out = ByteArray(5)
        assertEquals(5, r.read(out, 0, 5))
        assertArrayEquals(bytes(0, 5), out)
        assertEquals("wraps around", 7, r.write(bytes(6, 7), 0, 7))
        val rest = ByteArray(10)
        assertEquals(8, r.read(rest, 1, 9))
        assertArrayEquals(bytes(5, 8), rest.copyOfRange(1, 9))
        assertEquals(0, r.read(rest, 0, 10))
    }

    @Test fun manyUnevenStepsKeepEveryByte() {
        val r = ring(97)
        var written = 0
        var read = 0
        val out = ByteArray(64)
        while (read < 10_000) {
            val w = 1 + written % 41
            written += r.write(bytes(written, w), 0, w)
            val n = r.read(out, 0, 1 + read % 53)
            for (i in 0 until n) assertEquals("byte " + (read + i), (read + i).toByte(), out[i])
            read += n
        }
    }
}
