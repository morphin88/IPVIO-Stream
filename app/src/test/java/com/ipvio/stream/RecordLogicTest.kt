package com.ipvio.stream

import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

/** T-575: the copying of a recording out of the live buffer. The buffer is filled by the test, without a connection. */
class RecordLogicTest {
    private class Rec(@Volatile override var endAtMs: Long = Long.MAX_VALUE) : RecordLogic.State {
        @Volatile override var running = true
        @Volatile override var bytes = 0L
        @Volatile override var stopByte = 0L
        @Volatile override var deleted = false
        fun stop(at: Long) { stopByte = at; running = false }
    }
    private val plenty = { Long.MAX_VALUE }

    private val taps = ArrayList<LiveTap>()
    @After fun tidy() { taps.forEach { it.close() } }

    private fun tap(max: Long = 1L shl 40) =
        LiveTap(1, "http://127.0.0.1/1.ts", Files.createTempDirectory("tap").toFile(), max, "VLC").also { taps.add(it) }

    private fun data(n: Int, seed: Int = 1) = ByteArray(n) { (it * 31 + seed).toByte() }

    /** Runs [work] in its own thread; the result, or a failure when it does not come back within [ms]. */
    private fun <T> within(ms: Long, work: () -> T): T {
        val r = AtomicReference<Result<T>>()
        val t = thread(isDaemon = true) { r.set(runCatching(work)) }
        t.join(ms)
        assertFalse("still running after $ms ms", t.isAlive)
        return r.get().getOrThrow()
    }

    @Test fun aRecordingWithoutDataEndsAtItsEndTime() {
        val tap = tap()
        val old = data(1000)
        tap.append(old, old.size)
        val out = ByteArrayOutputStream()
        val rec = Rec(System.currentTimeMillis() + 300)
        assertNull(within(3_000) { RecordLogic.copy(tap, 0, out, rec, plenty) })
        assertArrayEquals(old, out.toByteArray())
        assertEquals(1000L, rec.bytes)
    }

    @Test fun aRecordingWithoutDataEndsWhenItIsStopped() {
        val rec = Rec()
        thread(isDaemon = true) { Thread.sleep(200); rec.running = false }
        assertNull(within(3_000) { RecordLogic.copy(tap(), 0, ByteArrayOutputStream(), rec, plenty) })
    }

    @Test fun aReadWithoutALimitWaitsForData() {
        val tap = tap()
        val got = AtomicReference<Int>()
        val t = thread(isDaemon = true) { got.set(tap.read(longArrayOf(0), ByteArray(100), 0, 100, arrayOfNulls(1), longArrayOf(-1))) }
        t.join(1_500)
        assertTrue("the player's read came back without data", t.isAlive)
        tap.append(data(10), 10)
        t.join(1_000)
        assertEquals(10, got.get())
    }

    @Test fun aReadWithALimitReturnsNothingAfterIt() {
        val tap = tap()
        val since = System.nanoTime()
        val n = within(3_000) { tap.read(longArrayOf(0), ByteArray(100), 0, 100, arrayOfNulls(1), longArrayOf(-1), 200) }
        assertEquals(0, n)
        assertTrue((System.nanoTime() - since) / 1_000_000 >= 190)
    }

    /** Hands on what it gets and tells the test after every write. */
    private class Told(val to: ByteArrayOutputStream = ByteArrayOutputStream(), val told: (Int) -> Unit) : OutputStream() {
        override fun write(b: Int) = error("not used")
        override fun write(b: ByteArray, off: Int, len: Int) { to.write(b, off, len); told(to.size()) }
    }

    @Test fun stopWhileItCatchesUpKeepsEverythingUpToThatMoment() {
        val tap = tap()
        val old = data(1_000_000)
        tap.append(old, old.size)
        val rec = Rec()
        // Stopped after the first piece; what the channel sends afterwards does not belong to the recording
        val out = Told { size -> if (size <= 64 * 1024) { rec.stop(tap.written); tap.append(data(200_000, 7), 200_000) } }
        assertNull(within(5_000) { RecordLogic.copy(tap, 0, out, rec, plenty) })
        assertArrayEquals(old, out.to.toByteArray())
    }

    @Test fun theEndTimeWhileItCatchesUpKeepsEverythingUpToThatMoment() {
        val tap = tap()
        val old = data(1_000_000)
        tap.append(old, old.size)
        var clock = 0L
        val out = Told { clock = 100 }
        assertNull(within(5_000) { RecordLogic.copy(tap, 0, out, Rec(50), plenty, now = { clock }) })
        assertArrayEquals(old, out.to.toByteArray())
    }

    @Test fun afterStopASlowStorageIsNotWaitedForWithoutEnd() {
        val tap = tap()
        val old = data(40 * 64 * 1024)
        tap.append(old, old.size)
        val rec = Rec()
        val out = Told { rec.stop(tap.written); Thread.sleep(100) }   // 4 s for everything
        assertNull(within(2_500) { RecordLogic.copy(tap, 0, out, rec, plenty, finishMs = 1_000) })
        assertTrue("${out.to.size()} bytes", out.to.size() in 64 * 1024 until old.size)
        assertArrayEquals(old.copyOf(out.to.size()), out.to.toByteArray())
    }

    @Test fun aRecordingEndsWhenOnlyTheReserveIsLeft() {
        val tap = tap()
        val piece = data(1024 * 1024)
        repeat(40) { tap.append(piece, piece.size) }
        var asked = 0
        val rec = Rec()
        val out = Told { }
        val why = within(20_000) { RecordLogic.copy(tap, 0, out, rec, free = { asked++; if (asked <= 2) RecordLogic.RESERVE else RecordLogic.RESERVE - 1 }) }
        assertEquals(RecordLogic.NO_SPACE, why)
        assertEquals("asked every 16 MB", 3, asked)
        assertEquals(2 * RecordLogic.SPACE_EVERY, rec.bytes)
        assertArrayEquals("whole up to its end", piece, out.to.toByteArray().copyOfRange(31 * piece.size, 32 * piece.size))
    }

    @Test fun aDeletedRecordingStopsAtOnce() {
        val tap = tap()
        tap.append(data(1_000_000), 1_000_000)
        val rec = Rec()
        val out = Told { rec.deleted = true; rec.stop(tap.written) }
        assertNull(within(3_000) { RecordLogic.copy(tap, 0, out, rec, plenty) })
        assertEquals(64 * 1024, out.to.size())
    }

    @Test fun aBufferThatEndedIsAnErrorOnlyWhileItRecords() {
        val tap = tap().also { it.close() }
        assertEquals(RecordLogic.ENDED, within(3_000) { RecordLogic.copy(tap, 0, ByteArrayOutputStream(), Rec(), plenty) })
        assertNull(within(3_000) { RecordLogic.copy(tap, 0, ByteArrayOutputStream(), Rec().apply { stop(100) }, plenty) })
    }

    @Test fun theDeviceStaysAwakeUntilJustAfterTheLastRecording() {
        val rest = RecordLogic.FINISH_MS + 60_000L
        assertEquals("nothing records", 0L, RecordLogic.awakeMs(emptyList(), 1_000))
        assertEquals(5_000 + rest, RecordLogic.awakeMs(listOf(3_000L, 6_000L), 1_000))
        assertEquals("over, only the last part is copied", rest, RecordLogic.awakeMs(listOf(500L), 1_000))
        assertEquals("no sensible end", RecordLogic.AWAKE_MAX_MS + rest, RecordLogic.awakeMs(listOf(Long.MAX_VALUE), 1_000))
    }

    @Test fun aSecondFileOfTheSameNameGetsANumber() {
        assertEquals("A 2026-12-24 2015.ts", RecordLogic.freeName("A 2026-12-24 2015.ts") { false })
        val there = mutableSetOf("A 2026-12-24 2015.ts")
        assertEquals("A 2026-12-24 2015 (2).ts", RecordLogic.freeName("A 2026-12-24 2015.ts") { it in there })
        there += "A 2026-12-24 2015 (2).ts"
        assertEquals("A 2026-12-24 2015 (3).ts", RecordLogic.freeName("A 2026-12-24 2015.ts") { it in there })
    }

    @Test fun aBufferStopsGrowingWhenTheStorageRunsLow() {
        val reserve = 400L * 1024 * 1024
        val max = 100 * TapLogic.CHUNK
        assertEquals("enough space: the size from the setting", max, TapLogic.limit(max, 50 * TapLogic.CHUNK, reserve))
        assertEquals("low: what it holds", 50 * TapLogic.CHUNK, TapLogic.limit(max, 50 * TapLogic.CHUNK, reserve - 1))
        assertEquals("never more than the setting", max, TapLogic.limit(max, 101 * TapLogic.CHUNK, 0))
        assertEquals("never less than three pieces", 3 * TapLogic.CHUNK, TapLogic.limit(max, TapLogic.CHUNK, 0))
        assertEquals("a small setting stays", 1_000_000, TapLogic.limit(1_000_000, 0, 0))
        // With this limit at the start of every piece it keeps the same number of pieces
        var written = 50 * TapLogic.CHUNK
        var start = 0L
        repeat(20) {
            val limit = TapLogic.limit(max, written - start, 0)
            written += TapLogic.CHUNK
            start = maxOf(start, TapLogic.keepFrom(written, limit))
            assertEquals(50 * TapLogic.CHUNK, written - start)
        }
    }

    @Test fun aRealBufferStopsGrowingWhateverTheSizeOfTheDataPieces() {
        // Storage that always reports to be full; data pieces that do not end where a file of the buffer ends, as from a connection
        val dir = object : java.io.File(Files.createTempDirectory("full").toFile().path) {
            override fun getUsableSpace() = 0L
        }
        val tap = LiveTap(1, "http://127.0.0.1/1.ts", dir, 1L shl 40, "VLC").also { taps.add(it) }
        val piece = data(60_000)
        fun fill(bytes: Long) { while (tap.written < bytes) tap.append(piece, piece.size) }
        fill(5 * TapLogic.CHUNK)
        val held = tap.written - tap.start
        fill(12 * TapLogic.CHUNK)
        assertTrue("grew from $held to ${tap.written - tap.start}", tap.written - tap.start <= held + TapLogic.CHUNK)
    }

    // T-612 (S7-13, S7-03)

    @Test fun aFailedWriteNamesItsReason() {
        assertEquals(RecordLogic.FILE_LIMIT, RecordLogic.failReason("write failed: EFBIG (File too large)", 100))
        assertEquals(RecordLogic.FILE_LIMIT, RecordLogic.failReason("write failed: EIO", RecordLogic.FAT32_MAX))
        assertEquals(RecordLogic.NO_SPACE, RecordLogic.failReason("write failed: ENOSPC (No space left on device)", 100))
        assertEquals(RecordLogic.WRITE_FAILED, RecordLogic.failReason(null, 100))
    }

    @Test fun onlyKnownReasonsAreStored() {
        assertEquals(RecordLogic.TIME_LIMIT, RecordLogic.storedReason(RecordLogic.TIME_LIMIT))
        assertEquals(RecordLogic.ENDED, RecordLogic.storedReason("Invalid address"))
    }

    @Test fun olderInfoFilesStillReadAsComplete() {
        assertNull(RecordLogic.brokenReason("", 1_000L, active = false))
        assertNull(RecordLogic.brokenReason(null, null, active = false))   // no info file
        assertEquals(RecordLogic.NO_SPACE, RecordLogic.brokenReason(RecordLogic.NO_SPACE, 1_000L, active = false))
    }

    @Test fun aRecordingWithoutAnEndBrokeOffUnlessItStillRuns() {
        assertEquals(RecordLogic.UNFINISHED, RecordLogic.brokenReason("", 0L, active = false))
        assertNull(RecordLogic.brokenReason("", 0L, active = true))
    }

    @Test fun everyReasonHasItsOwnText() {
        val all = listOf(RecordLogic.NO_SPACE, RecordLogic.TIME_LIMIT, RecordLogic.ENDED, RecordLogic.FILE_LIMIT, RecordLogic.WRITE_FAILED, RecordLogic.UNFINISHED)
        assertEquals(all.size, all.map { RecordLogic.reasonText(it) }.toSet().size)
    }

    /** T-707 (B-1117): two planned shows in a row on one channel overlap by their extra minutes; both are recorded. */
    @Test fun aPlannedRecordingDoesNotTakeOverTheOneBefore() {
        assertTrue(RecordLogic.sameRecording("ch", 1_000L, "ch", null))      // by hand: one per channel, as before
        assertTrue(RecordLogic.sameRecording("ch", 1_000L, "ch", 1_000L))    // the same plan again
        assertFalse(RecordLogic.sameRecording("ch", 1_000L, "ch", 9_000L))   // the next show
        assertFalse(RecordLogic.sameRecording("other", 1_000L, "ch", null))
    }
}
