package com.ipvio.stream

import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.util.Collections
import kotlin.concurrent.thread

/** T-561: the resumable upload of a recording against a small local server that stores what it confirms, like Drive. */
class DriveUploadLogicTest {
    /** One answer: how many bytes of the piece are stored, whether a complete file is finished, or a fixed status or Range header. */
    private class Answer(val keep: Int = Int.MAX_VALUE, val finish: Boolean = true, val status: Int = 0, val range: String? = null, val forget: Boolean = false)

    private class FakeDrive(val total: Int, val plan: (Int) -> Answer) {
        private val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        val address = "http://127.0.0.1:${socket.localPort}/upload"
        val stored = ByteArrayOutputStream()
        val ranges: MutableList<String> = Collections.synchronizedList(ArrayList())
        @Volatile var gap = false
        @Volatile var finished = false

        init {
            thread(isDaemon = true) {
                while (!socket.isClosed) {
                    val s = runCatching { socket.accept() }.getOrNull() ?: break
                    runCatching { s.use { serve(DataInputStream(it.getInputStream().buffered()), it.getOutputStream()) } }
                }
            }
        }

        private fun serve(input: DataInputStream, out: java.io.OutputStream) {
            var length = 0
            var range = ""
            while (true) {
                @Suppress("DEPRECATION") val l = input.readLine()?.takeIf { it.isNotEmpty() } ?: break
                if (l.startsWith("Content-Length:", true)) length = l.substringAfter(':').trim().toInt()
                if (l.startsWith("Content-Range:", true)) range = l.substringAfter(':').trim()
            }
            val body = ByteArray(length).also { input.readFully(it) }
            val a = plan(ranges.size)
            ranges.add(range)
            if (a.forget) stored.reset()
            else if (length > 0) {
                val start = range.substringAfter("bytes ").substringBefore('-').toInt()
                if (start > stored.size()) gap = true
                else {
                    val skip = stored.size() - start   // bytes that are stored already
                    val end = minOf(length, a.keep)
                    if (end > skip) stored.write(body, skip, end - skip)
                }
            }
            finished = a.finish && a.status == 0 && stored.size() == total
            val status = if (a.status != 0) a.status else if (finished) 200 else 308
            val r = a.range ?: if (stored.size() > 0) "bytes=0-${stored.size() - 1}" else null
            val head = "HTTP/1.1 $status x\r\nContent-Length: 0\r\nConnection: close\r\n" + (if (status == 308 && r != null) "Range: $r\r\n" else "")
            out.write("$head\r\n".toByteArray()); out.flush()
        }

        fun stop() = socket.close()
    }

    private lateinit var file: File
    private val data = ByteArray(10_500) { (it * 31 + it / 256).toByte() }
    private val client = OkHttpClient()
    private var drive: FakeDrive? = null
    private val progress = ArrayList<Long>()

    @Before fun setUp() { file = File.createTempFile("recording", ".ts").apply { writeBytes(data) } }
    @After fun tearDown() { drive?.stop(); file.delete() }

    private fun upload(plan: (Int) -> Answer): FakeDrive {
        val d = FakeDrive(data.size, plan).also { drive = it }
        DriveUploadLogic.send(client, d.address, file, data.size.toLong(), chunk = 1000, pause = {}) { done, _ -> progress.add(done) }
        return d
    }

    private fun failure(plan: (Int) -> Answer): DriveSync.DriveException =
        assertThrows(DriveSync.DriveException::class.java) { upload(plan) }

    private fun assertWhole(d: FakeDrive) {
        assertFalse("a piece was sent behind a gap", d.gap)
        assertTrue("reported as done before Drive finished the file", d.finished)
        assertArrayEquals(data, d.stored.toByteArray())
    }

    @Test fun everyPieceStored_sendsEachByteOnce() {
        val d = upload { Answer() }
        assertWhole(d)
        assertEquals((0..10).map { "bytes ${it * 1000}-${minOf(it * 1000 + 999, 10_499)}/10500" }, d.ranges.toList())
        assertEquals((1..10).map { it * 1000L } + 10_500L, progress)
    }

    @Test fun partlyStoredPiece_continuesAtTheConfirmedByte() {
        val d = upload { if (it == 2) Answer(keep = 300) else Answer() }
        assertWhole(d)
        assertEquals("bytes 2300-3299/10500", d.ranges[3])
    }

    @Test fun partlyStoredLastPiece_isNotTheEnd() {
        val d = upload { if (it == 10) Answer(keep = 200) else Answer() }
        assertWhole(d)
        assertEquals("bytes 10200-10499/10500", d.ranges.last())
    }

    @Test fun everythingConfirmedButNotFinished_asksForTheStateUntilDone() {
        val d = upload { Answer(finish = it >= 12) }
        assertWhole(d)
        assertEquals(listOf("bytes */10500", "bytes */10500"), d.ranges.drop(11))
    }

    @Test fun nothingStored_sendsTheSamePieceAgain() {
        val d = upload { if (it < 2) Answer(keep = 0) else Answer() }
        assertWhole(d)
        assertEquals(List(3) { "bytes 0-999/10500" }, d.ranges.take(3))
    }

    @Test fun driveLostWhatItHad_startsAgainAtTheBeginning() {
        val d = upload { Answer(forget = it == 6) }
        assertWhole(d)
        assertEquals("bytes 0-999/10500", d.ranges[7])
    }

    @Test fun severalPauses_doNotAddUpWhileTheUploadGetsOn() {
        assertWhole(upload { if (it % 2 == 0) Answer(keep = 0) else Answer() })
    }

    @Test fun neverFinished_endsAsNetworkFailureAndNotAsDone() {
        val e = failure { Answer(finish = false) }
        assertEquals(DriveSync.Reason.NETWORK, e.reason)
        assertEquals(308, e.code)
        assertTrue(drive!!.ranges.size < 20)
    }

    @Test fun noProgress_ends() {
        assertEquals(DriveSync.Reason.NETWORK, failure { Answer(keep = 0) }.reason)
        assertTrue(drive!!.ranges.size < 10)
    }

    @Test fun driveForgetsAgainAndAgain_ends() {
        assertEquals(DriveSync.Reason.NETWORK, failure { Answer(forget = it % 3 == 2) }.reason)
        assertTrue(drive!!.ranges.size < 40)
    }

    @Test fun impossibleRange_isAnError() {
        for (range in listOf("bytes=0-1000", "bytes=5-900", "bytes=0-", "nonsense", "bytes=0-99999999999999999999")) {
            val e = failure { Answer(range = range) }
            assertEquals(range, DriveSync.Reason.GOOGLE, e.reason)
            assertEquals(1, drive!!.ranges.size)
            drive!!.stop()
        }
    }

    @Test fun refusedPiece_isAnError() {
        val e = failure { if (it == 3) Answer(status = 403) else Answer() }
        assertEquals(DriveSync.Reason.GOOGLE, e.reason)
        assertEquals(403, e.code)
    }
}
