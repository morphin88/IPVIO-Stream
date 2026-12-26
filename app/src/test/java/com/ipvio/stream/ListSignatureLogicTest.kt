package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.GZIPOutputStream

/** T-303: signature of a stored and a downloaded list. Pure JVM (temporary files only). */
class ListSignatureLogicTest {
    private fun tmp(name: String): File = File.createTempFile(name, ".tmp").also { it.deleteOnExit() }
    private fun text(n: Int) = buildString { repeat(n) { append("#EXTINF:-1,Channel $it\nhttp://h/$it.ts\n") } }
    private fun gz(s: String): File = tmp("gzfile").also { f -> GZIPOutputStream(f.outputStream()).use { it.write(s.toByteArray(Charsets.UTF_8)) } }
    private fun raw(s: String): File = tmp("rawfile").also { it.writeBytes(s.toByteArray(Charsets.UTF_8)) }

    @Test fun same_text_gives_same_signature_in_gzip_and_file() {
        val t = text(5000)
        assertEquals(ListSignatureLogic.storedSig(gz(t)), ListSignatureLogic.fileSig(raw(t)))
    }

    @Test fun one_changed_character_changes_the_signature() {
        val t = text(300)
        val other = t.replaceFirst("Channel 7", "Channel 8")
        assertFalse(ListSignatureLogic.storedSig(gz(t)) == ListSignatureLogic.fileSig(raw(other)))
    }

    @Test fun different_length_changes_the_signature() {
        val t = text(300)
        assertFalse(ListSignatureLogic.storedSig(gz(t)) == ListSignatureLogic.fileSig(raw(t + "x")))
    }

    @Test fun missing_short_or_foreign_file_has_no_stored_signature() {
        assertNull(ListSignatureLogic.storedSig(File("/nonexistent/none.gz")))
        assertNull(ListSignatureLogic.storedSig(raw("short")))
        assertNull(ListSignatureLogic.storedSig(raw(text(50))))   // long enough, but plain text
    }

    @Test fun check_runs_while_the_file_is_read_and_can_stop_it() {
        var calls = 0
        ListSignatureLogic.fileSig(raw(text(100))) { calls++ }
        assertTrue(calls >= 1)
        try {
            ListSignatureLogic.fileSig(raw(text(100))) { throw IllegalStateException("cancel") }
            org.junit.Assert.fail("expected the check to stop the read")
        } catch (e: IllegalStateException) {
            assertEquals("cancel", e.message)
        }
    }

    @Test fun unchanged_needs_every_condition() {
        val s = ListSignatureLogic.Sig(1L, 2L)
        assertTrue(ListSignatureLogic.unchanged(s, s, shown = true, sameLanguages = true, utf8 = true, questionOpen = false))
        assertFalse(ListSignatureLogic.unchanged(null, s, true, true, true, false))
        assertFalse(ListSignatureLogic.unchanged(s, ListSignatureLogic.Sig(1L, 3L), true, true, true, false))
        assertFalse(ListSignatureLogic.unchanged(s, s, shown = false, sameLanguages = true, utf8 = true, questionOpen = false))
        assertFalse(ListSignatureLogic.unchanged(s, s, shown = true, sameLanguages = false, utf8 = true, questionOpen = false))
        assertFalse(ListSignatureLogic.unchanged(s, s, shown = true, sameLanguages = true, utf8 = false, questionOpen = false))
        assertFalse(ListSignatureLogic.unchanged(s, s, shown = true, sameLanguages = true, utf8 = true, questionOpen = true))
        // T-531: read with an older language detection: the list has to be read again once
        assertFalse(ListSignatureLogic.unchanged(s, s, shown = true, sameLanguages = true, utf8 = true, questionOpen = false, sameRules = false))
    }

    @Test fun signature_of_a_large_text_is_stable() {
        val t = text(60000)
        val a = ListSignatureLogic.fileSig(raw(t))
        assertNotNull(a)
        assertEquals(a, ListSignatureLogic.storedSig(gz(t)))
    }
}
