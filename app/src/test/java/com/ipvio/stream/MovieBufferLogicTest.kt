package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-719 step 1: the report line about the buffer of a movie. */
class MovieBufferLogicTest {
    @Test fun aPlaybackWithoutInterruptions() {
        val log = MovieBufferLog()
        log.see(62_300_000L, 64L * 1024 * 1024, 12_400_000L)
        assertEquals("Movie buffer: 62.3 Mbit/s, limit 64 MB, at most 12.4 s, no interruption", log.line(0L, null))
    }

    @Test fun unknownValuesAreSaidAsSuch() {
        assertEquals("Movie buffer: bitrate ?, no app limit, at most 0.0 s, no interruption", MovieBufferLog().line(0L, null))
    }

    @Test fun eachInterruptionWithBufferAndWait() {
        val log = MovieBufferLog()
        log.began(1_000L, 100L)
        log.ended(4_200L, resumed = true)
        log.began(10_000L, 0L)
        log.ended(22_000L, resumed = false)   // jumped while waiting
        assertEquals(2, log.interruptions)
        assertTrue(log.line(30_000L, null).endsWith(", 2 stops (buffered/wait s): 0.1/3.2 0.0/12.0+"))
    }

    @Test fun anOpenInterruptionCountsUpToNow() {
        val log = MovieBufferLog()
        log.began(1_000L, 0L)
        assertTrue(log.line(8_500L, null).endsWith("1 stops (buffered/wait s): 0.0/7.5+"))
    }

    @Test fun aSecondEndDoesNotChangeTheWait() {
        val log = MovieBufferLog()
        log.ended(5L, resumed = true)   // nothing open
        log.began(1_000L, 0L)
        log.ended(3_000L, resumed = true)
        log.ended(9_000L, resumed = false)
        assertTrue(log.line(9_000L, null).endsWith("0.0/2.0"))
    }

    @Test fun onlyTheNewestAreListedButAllCounted() {
        val log = MovieBufferLog()
        for (i in 1..7) {
            log.began(i * 100_000L, 0L)
            log.ended(i * 100_000L + i * 1_000L, resumed = true)
        }
        val line = log.line(0L, null)
        assertTrue(line, line.endsWith("7 stops (buffered/wait s): 0.0/4.0 0.0/5.0 0.0/6.0 0.0/7.0"))
    }

    @Test fun aLaterZeroKeepsTheValueSeenBefore() {
        val log = MovieBufferLog()
        log.see(20_000_000L, 28L * 1024 * 1024, 8_000_000L)
        log.see(0L, 0L, 2_000_000L)
        assertEquals("Movie buffer: 20.0 Mbit/s, limit 28 MB, at most 8.0 s, no interruption", log.line(0L, null))
    }

    @Test fun theLineFitsTheDiagnosticsLog() {
        val log = MovieBufferLog()
        log.see(199_900_000L, 999L * 1024 * 1024, 600_000_000L)
        for (i in 1..200) log.began(0L, 99_900L)
        assertTrue(log.line(999_000L, "128 MB").length <= 160)
    }

    @Test fun resetStartsOver() {
        val log = MovieBufferLog()
        log.see(1_000_000L, 1024L * 1024, 1_000_000L)
        log.began(0L, 0L)
        log.reset()
        assertEquals(0, log.interruptions)
        assertEquals("Movie buffer: bitrate ?, no app limit, at most 0.0 s, no interruption", log.line(0L, null))
    }
}
