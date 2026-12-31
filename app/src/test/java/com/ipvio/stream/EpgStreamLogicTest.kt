package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.tukaani.xz.LZMA2Options
import org.tukaani.xz.MemoryLimitException
import org.tukaani.xz.XZOutputStream
import java.io.ByteArrayOutputStream
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.util.Base64
import java.util.zip.CRC32
import java.util.zip.GZIPOutputStream

class EpgStreamLogicTest {
    private val xml = "<?xml version=\"1.0\"?><tv>" + "<channel id=\"a\"><display-name>Ärger TV</display-name></channel>".repeat(2_000) + "</tv>"
    private val heap = 256L shl 20

    private fun gz(s: String) = ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write(s.toByteArray()) } }.toByteArray()

    private fun xz(s: String) =
        ByteArrayOutputStream().also { o -> XZOutputStream(o, LZMA2Options()).use { it.write(s.toByteArray()) } }.toByteArray()

    /**
     * A file that names the 64 MiB dictionary of `xz -9`. Only the header is changed: really packing with `-9` needs about
     * 700 MiB, more than the test JVM has. The first block header starts at byte 12 and is 12 bytes long here; byte 16 is the
     * dictionary size, bytes 20 to 23 are its CRC32.
     */
    private fun xzWithLargeDictionary(s: String): ByteArray {
        val b = xz(s)
        assertEquals(2, b[12].toInt())
        assertEquals(0x21, b[14].toInt())
        b[16] = 0x1c
        val crc = CRC32().apply { update(b, 12, 8) }.value
        for (i in 0..3) b[20 + i] = (crc shr (8 * i)).toByte()
        return b
    }

    private fun read(b: ByteArray, maxHeap: Long = heap) = EpgStreamLogic.open(b.inputStream(), maxHeap).readBytes().decodeToString()

    @Test fun plain_gzip_and_xz_give_the_same_xml() {
        assertEquals(xml, read(xml.toByteArray()))
        assertEquals(xml, read(gz(xml)))
        assertEquals(xml, read(xz(xml)))
    }

    @Test fun a_file_of_the_xz_tool_is_read() {
        // printf '<tv><channel id="a"/></tv>\n' | xz -9
        val b = Base64.getDecoder().decode("/Td6WFoAAATm1rRGAgAhARwAAAAQz1jMAQAaPHR2PjxjaGFubmVsIGlkPSJhIi8+PC90dj4KAACYj8q5bx3vgAABMxv3GYheH7bzfQEAAAAABFla")
        assertEquals("<tv><channel id=\"a\"/></tv>\n", read(b))
    }

    @Test fun the_format_is_found_when_the_network_delivers_single_bytes() {
        val slow = object : FilterInputStream(xz(xml).inputStream()) {
            override fun read(b: ByteArray, off: Int, len: Int) = super.read(b, off, minOf(len, 1))
        }
        assertEquals(xml, EpgStreamLogic.open(slow as InputStream, heap).readBytes().decodeToString())
    }

    @Test fun joined_xz_files_are_read_to_the_end() {
        assertEquals("<tv></tv>", read(xz("<tv>") + xz("</tv>")))
    }

    @Test fun short_and_empty_answers_stay_as_they_are() {
        assertEquals("", read(ByteArray(0)))
        assertEquals("<tv/>", read("<tv/>".toByteArray()))
        assertEquals("<a", read("<a".toByteArray()))
    }

    @Test fun a_cut_off_xz_download_is_a_read_error() {
        val b = xz(xml)
        assertThrows(IOException::class.java) { read(b.copyOf(b.size / 2)) }
    }

    @Test fun a_dictionary_over_the_limit_is_refused() {
        val big = xzWithLargeDictionary(xml)   // 64 MiB
        assertThrows(MemoryLimitException::class.java) { read(big, 128L shl 20) }
        assertEquals(xml, read(xz(xml), 128L shl 20))   // the default preset fits
        assertEquals(xml, read(big, 256L shl 20))
    }

    @Test fun the_limit_follows_the_heap_within_its_bounds() {
        assertEquals(10 * 1024, EpgStreamLogic.xzLimitKiB(16L shl 20))
        assertEquals(32 * 1024, EpgStreamLogic.xzLimitKiB(96L shl 20))
        assertEquals(68 * 1024, EpgStreamLogic.xzLimitKiB(512L shl 20))
        assertTrue(EpgStreamLogic.xzLimitKiB(Long.MAX_VALUE) == 68 * 1024)
    }
}
