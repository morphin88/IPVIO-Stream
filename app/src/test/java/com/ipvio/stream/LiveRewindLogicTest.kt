package com.ipvio.stream

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.IOException

/** T-527a: rules of the live buffer with a rewind time (size, trim by time, disk full, missing pieces). */
class LiveRewindLogicTest {
    private val mb = 1024L * 1024
    private val gb = 1024 * mb
    private val c = TapLogic.CHUNK

    @Test fun unknownStoredRewindTimeMeansBySize() {
        TapLogic.REWIND_MIN.forEach { assertEquals(it, TapLogic.rewindMin(it)) }
        listOf(-1, 1, 45, 241, Int.MAX_VALUE).forEach { assertEquals(0, TapLogic.rewindMin(it)) }
    }

    @Test fun bySizeTheRoomIsTheBudgetAsBefore() {
        listOf(420 * mb, 1000 * mb, 4 * gb).forEach {
            TapLogic.room(0, 2048, 0, it).let { r -> assertEquals(TapLogic.budget(2048, it), r) }
        }
    }

    @Test fun freeSpaceShrinksAndGrowsAgain() {
        // The same 1000 MB of free and held space: what the buffer wrote does not count against it
        assertEquals(TapLogic.room(0, 2048, 0, 1000 * mb), TapLogic.room(0, 2048, 300 * mb, 700 * mb))
        val before = TapLogic.room(240, 512, 2 * gb, 6 * gb)
        val shrunk = TapLogic.room(240, 512, 2 * gb, 1 * gb)
        val grown = TapLogic.room(240, 512, 2 * gb, 20 * gb)
        assertEquals(7 * gb, before)
        assertEquals(2 * gb, shrunk)
        assertEquals(21 * gb, grown)
    }

    @Test fun byTimeOneGigabyteStaysFreeButNeverLessThanTheSmallBuffer() {
        assertEquals(3 * gb, TapLogic.room(60, 256, 0, 4 * gb))
        assertEquals(512 * mb, TapLogic.room(60, 256, 0, 1100 * mb))
        assertEquals(200 * mb, TapLogic.room(60, 256, 0, 600 * mb))
        assertEquals(0L, TapLogic.room(60, 256, 0, 420 * mb))
    }

    @Test fun trimByTimeDropsWholePiecesOlderThanTheChosenTime() {
        val t = TapLogic.TimeIndex()
        // one piece per ten minutes
        for (i in 0..12) t.add(i * 600_000L, i * c)
        assertEquals(0L, TapLogic.keepFromTime(t, 7_200_000, 0))
        assertEquals(0L, TapLogic.keepFromTime(t, 1_000_000, 30))
        assertEquals(9 * c, TapLogic.keepFromTime(t, 7_200_000, 30))
        // the piece in which the chosen time begins stays
        assertEquals(9 * c, TapLogic.keepFromTime(t, 7_500_000, 30))
    }

    @Test fun spaceLimitedOnlyWhenSpaceAndNotTheTimeCuts() {
        assertFalse(TapLogic.spaceLimited(true, 0, 5 * c, 0, 0, 5 * c, 3 * c))          // by size
        assertTrue(TapLogic.spaceLimited(false, 60, 2 * c, 0, c, 5 * c, 4 * c))         // space cuts
        assertFalse(TapLogic.spaceLimited(true, 60, c, 3 * c, c, 5 * c, 8 * c))         // time cuts
        assertTrue(TapLogic.spaceLimited(true, 60, c, 0, c, 4 * c, 4 * c))              // nothing dropped: stays
        assertFalse(TapLogic.spaceLimited(true, 60, c, 0, c, 4 * c, 9 * c))             // room to grow again
    }

    @Test fun diskFullWritesTheSameBytesAgainWithoutLossOrDuplication() {
        val stored = ByteArrayOutputStream()
        val data = byteArrayOf(1, 2, 3, 4, 5, 6)
        var fails = 2
        var freed = 0
        var good = ByteArray(0)
        val ok = TapLogic.writeRetrying(
            write = {
                if (fails > 0) { stored.write(data, 0, 3); throw IOException("ENOSPC") }   // only part arrives
                stored.write(data)
            },
            cut = { stored.reset(); stored.write(good) },
            free = { fails--; freed++; true }
        )
        assertTrue(ok)
        assertEquals(2, freed)
        assertArrayEquals(data, stored.toByteArray())
    }

    @Test fun diskFullWithNothingLeftToDeleteGivesUp() {
        var tries = 0
        var left = 3
        assertFalse(TapLogic.writeRetrying({ tries++; throw IOException("ENOSPC") }, {}, { left-- > 0 }))
        assertEquals(4, tries)
        assertFalse(TapLogic.writeRetrying({ throw IOException() }, { throw IOException() }, { true }))
    }

    @Test fun aMissingOrUnknownPlaceMeansInternalStorage() {
        assertEquals(1, TapLogic.pickDir(1, 2) { true })
        assertEquals(0, TapLogic.pickDir(0, 2) { true })
        assertEquals(0, TapLogic.pickDir(2, 2) { true })      // stick pulled out
        assertEquals(0, TapLogic.pickDir(-1, 2) { true })
        assertEquals(0, TapLogic.pickDir(99, 1) { true })
        assertEquals(0, TapLogic.pickDir(1, 2) { false })     // cannot be written
    }

    @Test fun onlyFoldersOfEarlierRunsAreLeftovers() {
        assertFalse(TapLogic.isLeftover("t1000-3", 1000))
        assertTrue(TapLogic.isLeftover("t999-3", 1000))
        assertTrue(TapLogic.isLeftover("t1700000000000", 1000))   // name of older app versions
        assertTrue(TapLogic.isLeftover("t10001-1", 1000))
    }

    @Test fun withRewindingOffABufferForARecordingNeverGrowsByTime() {
        assertEquals(0, TapLogic.effectiveRewindMin(false, 240))
        assertEquals(240, TapLogic.effectiveRewindMin(true, 240))
        assertEquals(0, TapLogic.effectiveRewindMin(true, 45))
    }

    @Test fun severalMissingPiecesInARowAreSkipped() {
        val there = setOf(5L, 6L)
        assertEquals(5 * c, TapLogic.nextPiece(c + 7, 6 * c + 100) { it in there })
        assertNull(TapLogic.nextPiece(c, 4 * c) { false })
        assertNull(TapLogic.nextPiece(6 * c, 6 * c + 100) { it in there })
    }
}
