package com.ipvio.stream

import java.io.File
import java.io.RandomAccessFile
import java.util.zip.CRC32

/**
 * T-303: tells whether a freshly downloaded playlist is the same text as the stored one, so a refresh can skip the parse and the
 * database rewrite. Pure Kotlin, no Android imports.
 *
 * No new stored value: the stored whole list (`pl_<key>.m3u.gz`) is written from the exact text that was parsed, and every gzip
 * file ends with the CRC32 and the length (modulo 2^32) of its uncompressed text. That trailer is the signature of the stored
 * list; the same CRC32 over the downloaded UTF-8 file is the signature of the new one. Equal CRC32 and length = same text.
 *
 * Idea from VesperTV (`PlaylistManager._unchanged` / `_noteSig`, https://github.com/NoXqc/VesperTV, GPL-3.0-only); VesperTV keeps
 * one signature per category, IPVIO loads the whole list at once, so one signature per list is enough.
 */
object ListSignatureLogic {
    /** CRC32 and length (modulo 2^32) of a text. */
    data class Sig(val crc: Long, val size: Long)

    private const val MASK = 0xFFFFFFFFL

    /** Signature from the gzip trailer of [gz]; null when the file is missing, too short or not gzip. */
    fun storedSig(gz: File): Sig? {
        if (!gz.isFile || gz.length() < 18L) return null
        return try {
            RandomAccessFile(gz, "r").use { f ->
                val head = ByteArray(2)
                f.readFully(head)
                if (head[0] != 0x1f.toByte() || head[1] != 0x8b.toByte()) return null
                f.seek(f.length() - 8)
                val t = ByteArray(8)
                f.readFully(t)
                Sig(le32(t, 0), le32(t, 4))
            }
        } catch (e: java.io.IOException) {
            null
        }
    }

    /**
     * Signature of the downloaded file [f]. [check] runs once per block (a cancelled load throws there). Reads the file once,
     * nothing is kept in memory.
     */
    fun fileSig(f: File, check: () -> Unit = {}): Sig {
        val crc = CRC32()
        val buf = ByteArray(1 shl 20)
        f.inputStream().use { ins ->
            while (true) {
                val n = ins.read(buf)
                if (n < 0) break
                crc.update(buf, 0, n)
                check()
            }
        }
        return Sig(crc.value, f.length() and MASK)
    }

    /**
     * @param stored signature of the stored list (null = none)
     * @param fresh signature of the downloaded list
     * @param shown the stored list is what the app shows now (loaded from the stored copy or already in memory)
     * @param sameLanguages the language selection (with the content mode) is the one the shown list was made with
     * @param utf8 the download is UTF-8 (the stored copy is always UTF-8, so only then the bytes are comparable)
     * @param questionOpen a language or content question is due (the full load must run)
     * @param sameRules the stored list was read with today's language detection ([LangTagLogic.RULES], T-531)
     */
    fun unchanged(stored: Sig?, fresh: Sig, shown: Boolean, sameLanguages: Boolean, utf8: Boolean, questionOpen: Boolean, sameRules: Boolean = true): Boolean =
        stored != null && stored == fresh && shown && sameLanguages && utf8 && !questionOpen && sameRules

    private fun le32(b: ByteArray, o: Int): Long =
        (b[o].toLong() and 0xFF) or ((b[o + 1].toLong() and 0xFF) shl 8) or
            ((b[o + 2].toLong() and 0xFF) shl 16) or ((b[o + 3].toLong() and 0xFF) shl 24)
}
