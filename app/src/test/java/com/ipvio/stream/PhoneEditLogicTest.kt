package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneEditLogicTest {
    private val valid = "code=1234&i=2&name=Mein+Server&url=http%3A%2F%2Fserver.tld%2Fplaylist.m3u&mode=1" +
        "&b=http%3A%2F%2Fbackup.tld%3A8080&b="

    @Test
    fun parsesValidSaveRequest() {
        val s = PhoneEditLogic.parseSave(valid)
        assertNotNull(s)
        assertEquals(2, s!!.index)
        assertEquals("Mein Server", s.name)
        assertEquals(1, s.mode)
        assertEquals(1, s.backups.size)
    }

    @Test
    fun emptyBackupFieldsAreIgnored() {
        val s = PhoneEditLogic.parseSave("i=0&name=A&url=http%3A%2F%2Fa.tld%2Fp&mode=0&b=&b=")
        assertNotNull(s)
        assertTrue(s!!.backups.isEmpty())
    }

    @Test
    fun rejectsMissingName() {
        assertNull(PhoneEditLogic.parseSave("i=0&name=&url=http%3A%2F%2Fa.tld%2Fp&mode=0"))
    }

    @Test
    fun rejectsContentModeOutOfRange() {
        assertNull(PhoneEditLogic.parseSave("i=0&name=A&url=http%3A%2F%2Fa.tld%2Fp&mode=3"))
        assertNull(PhoneEditLogic.parseSave("i=0&name=A&url=http%3A%2F%2Fa.tld%2Fp&mode=-1"))
    }

    @Test
    fun rejectsAddressWithoutHttp() {
        assertNull(PhoneEditLogic.parseSave("i=0&name=A&url=ftp%3A%2F%2Fa.tld%2Fp&mode=0"))
        assertNull(PhoneEditLogic.parseSave("i=0&name=A&url=&mode=0"))
    }

    @Test
    fun rejectsInvalidBackupServer() {
        assertNull(PhoneEditLogic.parseSave("i=0&name=A&url=http%3A%2F%2Fa.tld%2Fp&mode=0&b=not+a+server"))
    }

    @Test
    fun rejectsMissingIndex() {
        assertNull(PhoneEditLogic.parseSave("name=A&url=http%3A%2F%2Fa.tld%2Fp&mode=0"))
    }

    @Test
    fun readsCodeField() {
        assertEquals("1234", PhoneEditLogic.field(valid, "code"))
        assertEquals("", PhoneEditLogic.field("i=0", "code"))
    }

    @Test
    fun editPageEscapesNamesAndKeepsCode() {
        val row = PhoneEditLogic.Row(0, "<b>x</b>", "http://a.tld/p", 0, emptyList(), PhoneEditLogic.KIND_M3U)
        val html = PhoneEditLogic.editPage(listOf(row), "4321", listOf("All", "Live only", "Movies only"))
        assertFalse(html.contains("<b>x</b>"))
        assertTrue(html.contains("&lt;b&gt;x&lt;/b&gt;"))
        assertTrue(html.contains("name=\"code\" value=\"4321\""))
    }

    @Test
    fun backupFieldsOnlyForXtreamPlaylists() {
        val m3u = PhoneEditLogic.Row(0, "A", "http://a.tld/p", 0, emptyList(), PhoneEditLogic.KIND_M3U)
        assertFalse(PhoneEditLogic.editPage(listOf(m3u), "1", listOf("a", "b", "c")).contains("Backup servers"))
        val xt = m3u.copy(kind = PhoneEditLogic.KIND_XTREAM)
        assertTrue(PhoneEditLogic.editPage(listOf(xt), "1", listOf("a", "b", "c")).contains("Backup servers"))
    }

    private val stalkerForm = mapOf(
        "portal" to "http://portal.tld:8080/c/", "mac" to "00:1a:79:12:34:56", "sn" to "", "id1" to "", "id2" to "", "model" to ""
    )

    @Test
    fun buildsStalkerAddressFromFields() {
        val url = PhoneEditLogic.stalkerUrl(stalkerForm)
        assertNotNull(url)
        assertTrue(url!!.startsWith("stalker:"))
        assertTrue(url.contains("#mac=00:1A:79:12:34:56"))
    }

    @Test
    fun rejectsStalkerWithInvalidMac() {
        assertNull(PhoneEditLogic.stalkerUrl(stalkerForm + ("mac" to "not-a-mac")))
    }

    @Test
    fun parsesStalkerSaveWithoutUrlField() {
        val body = "i=1&name=Portal&kind=stalker&mode=0&portal=http%3A%2F%2Fportal.tld%3A8080%2Fc%2F" +
            "&mac=00%3A1A%3A79%3A12%3A34%3A56&sn=&id1=&id2=&model="
        val s = PhoneEditLogic.parseSave(body)
        assertNotNull(s)
        assertTrue(s!!.url.startsWith("stalker:"))
        assertEquals("Portal", s.name)
    }

    @Test
    fun editPageShowsStalkerFieldsInsteadOfAddress() {
        val row = PhoneEditLogic.Row(0, "Portal", "stalker:http://portal.tld:8080/c/#mac=00:1A:79:12:34:56", 0, emptyList(), PhoneEditLogic.KIND_STALKER)
        val html = PhoneEditLogic.editPage(listOf(row), "1", listOf("a", "b", "c"))
        assertTrue(html.contains("name=\"portal\""))
        assertTrue(html.contains("00:1A:79:12:34:56"))
        assertFalse(html.contains("name=\"url\""))
    }

    // ───── T-619: delete on the /edit page

    private val two = listOf(
        PhoneEditLogic.Row(7, "A <1>", "http://a.tld/get.php?username=u&password=secret", 0, emptyList(), PhoneEditLogic.KIND_XTREAM),
        PhoneEditLogic.Row(8, "B", "http://user:secret@b.tld:8080/p.m3u", 0, emptyList(), PhoneEditLogic.KIND_M3U),
    )

    @Test
    fun everyPlaylistHasItsOwnDeleteForm() {
        val html = PhoneEditLogic.editPage(two, "4321", listOf("a", "b", "c"))
        assertEquals(2, Regex("action=\"/edit/delete\"").findAll(html).count())
        assertFalse(html.contains("name=\"confirm\""))
    }

    @Test
    fun deleteAsksFirstAndDeletesOnlyWithConfirmation() {
        val ask = PhoneEditLogic.deleteStep("code=4321&i=8", two)
        assertEquals(PhoneEditLogic.DeleteStep.Ask(two[1]), ask)
        assertEquals(PhoneEditLogic.DeleteStep.Ask(two[1]), PhoneEditLogic.deleteStep("code=4321&i=8&confirm=0", two))
        assertEquals(PhoneEditLogic.DeleteStep.Delete(8), PhoneEditLogic.deleteStep("code=4321&i=8&confirm=1", two))
    }

    @Test
    fun deleteOfAnUnknownPlaylistDoesNothing() {
        assertEquals(PhoneEditLogic.DeleteStep.Gone, PhoneEditLogic.deleteStep("code=4321&confirm=1", two))
        assertEquals(PhoneEditLogic.DeleteStep.Gone, PhoneEditLogic.deleteStep("code=4321&i=9&confirm=1", two))
        assertEquals(PhoneEditLogic.DeleteStep.Gone, PhoneEditLogic.deleteStep("code=4321&i=x&confirm=1", two))
    }

    @Test
    fun questionPageNamesThePlaylistWithoutItsLogin() {
        val html = PhoneEditLogic.confirmDeletePage(two[0], "4321")
        assertTrue(html.contains("A &lt;1&gt;"))
        assertTrue(html.contains("a.tld"))
        assertFalse(html.contains("secret"))
        assertTrue(html.contains("name=\"confirm\" value=\"1\""))
        assertTrue(html.contains("Cancel"))
        assertEquals("b.tld:8080", PhoneEditLogic.hostLabel(two[1]))
    }
}
