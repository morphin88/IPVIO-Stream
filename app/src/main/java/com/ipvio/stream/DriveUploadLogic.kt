package com.ipvio.stream

import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.RandomAccessFile

/**
 * Sends the pieces of a resumable upload to Google Drive (#280, T-561). No Android here.
 *
 * Drive answers 308 while the file is not finished and names the bytes it has stored in the `Range` header. That can be less than was
 * sent, so the next piece starts at the confirmed byte. Only 200 or 201 means that the file is complete in Drive.
 */
object DriveUploadLogic {
    /** Answers in a row that bring the upload no further, before it is given up. */
    const val MAX_STALLS = 5
    private const val PAUSE_MS = 1000L
    private val STORED = Regex("bytes=0-[0-9]{1,18}")

    /** Next byte to send after a 308: 0 = nothing stored, null = the header cannot be right ([sent] = end of what was sent so far). */
    fun confirmed(range: String?, sent: Long): Long? = when {
        range == null -> 0L
        !STORED.matches(range.trim()) -> null
        else -> DriveLogic.nextOffset(range).takeIf { it <= sent }
    }

    /** Uploads [total] bytes of [file] to the upload [address]; returns only when Drive has finished the file, otherwise it throws. */
    fun send(
        client: Call.Factory, address: String, file: File, total: Long, chunk: Int = DriveLogic.CHUNK,
        pause: (Long) -> Unit = Thread::sleep, onProgress: (Long, Long) -> Unit = { _, _ -> }
    ) {
        var offset = 0L
        var best = 0L   // the most Drive has confirmed so far
        var stalls = 0
        RandomAccessFile(file, "r").use { raf ->
            val buf = ByteArray(chunk)
            while (true) {
                val n = minOf(buf.size.toLong(), total - offset).toInt()
                raf.seek(offset); raf.readFully(buf, 0, n)
                // Everything is confirmed but the file is not finished: an empty request asks for the state
                val range = if (n > 0) DriveLogic.contentRange(offset, offset + n - 1, total) else "bytes */$total"
                val put = Request.Builder().url(address)
                    .put(buf.toRequestBody("video/mp2t".toMediaType(), 0, n))
                    .header("Content-Range", range).build()
                val next = client.newCall(put).execute().use { r ->
                    when (r.code) {
                        200, 201 -> null
                        308 -> confirmed(r.header("Range"), offset + n)
                            ?: throw DriveSync.DriveException(DriveSync.Reason.GOOGLE, r.code, "range")
                        else -> throw DriveSync.DriveException(DriveSync.Reason.GOOGLE, r.code)
                    }
                }
                if (next == null) { onProgress(total, total); return }
                if (next > best) { best = next; stalls = 0 }
                else if (next <= offset) {
                    if (++stalls >= MAX_STALLS) throw DriveSync.DriveException(DriveSync.Reason.NETWORK, 308, "no progress")
                    pause(PAUSE_MS * stalls)
                }
                offset = next
                onProgress(offset, total)
            }
        }
    }
}
