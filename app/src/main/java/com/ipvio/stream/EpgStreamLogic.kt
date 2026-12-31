package com.ipvio.stream

import org.tukaani.xz.XZInputStream
import java.io.BufferedInputStream
import java.io.InputStream
import java.util.zip.GZIPInputStream

/**
 * T-678: unpacks a downloaded TV guide. The format is read from the first bytes of the file, not from the address or the
 * content type: gzip, XZ, or else plain XML.
 */
object EpgStreamLogic {
    private val XZ_MAGIC = intArrayOf(0xFD, 0x37, 0x7A, 0x58, 0x5A, 0x00)

    /**
     * Most memory the XZ decoder may take, in KiB. An XZ file states how large a dictionary it needs (`xz -6`, the default:
     * 8 MiB; `xz -9`: 64 MiB), and the decoder takes that much at once. A third of the heap, at most 68 MiB (enough for
     * `-9`), at least 10 MiB (enough for the default). A file that needs more is refused with a
     * [org.tukaani.xz.MemoryLimitException] before the memory is taken.
     */
    fun xzLimitKiB(maxHeapBytes: Long): Int = (maxHeapBytes / 3 / 1024).coerceIn(10L * 1024, 68L * 1024).toInt()

    /** [raw] as readable XML. */
    fun open(raw: InputStream, maxHeapBytes: Long): InputStream {
        val ins = BufferedInputStream(raw, 1 shl 16)
        ins.mark(XZ_MAGIC.size)
        val head = IntArray(XZ_MAGIC.size) { ins.read() }
        ins.reset()
        return when {
            head[0] == 0x1f && head[1] == 0x8b -> GZIPInputStream(ins)
            head.contentEquals(XZ_MAGIC) -> XZInputStream(ins, xzLimitKiB(maxHeapBytes))
            else -> ins
        }
    }
}
