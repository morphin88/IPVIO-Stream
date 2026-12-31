package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-738: empty serial number and device IDs of a Stalker portal: from the MAC ("Automatic") or sent empty. */
class StalkerSendEmptyTest {
    private val portal = "http://p.example/c/"
    private val mac = "00:1A:79:AB:CD:EF"
    private val plain = "stalker:$portal#mac=$mac"
    private val full = "$plain#sn=SN1#id1=A1#id2=B2#stb=MAG424"
    // Fixed values: MD5 (13 characters) and SHA-256 of the MAC address
    private val autoSn = "FA30BAAEA4EE0"
    private val autoId = "A446559A63A6A489959198534E649760C6A9A6474DEE7C20314C2F1903B36422"

    private fun src(sn: String = "", id1: String = "", id2: String = "", empty: Boolean = false) =
        StalkerLogic.source(portal, mac, sn, id1, id2, sendEmpty = empty)!!

    /** Parameters as the portal gets them; a parameter that is missing is not in the map. */
    private fun sent(s: StalkerLogic.Source) =
        StalkerLogic.profileExtra(s).trimStart('&').split('&').associate { it.substringBefore('=') to it.substringAfter('=') }
    private fun ids(s: StalkerLogic.Source) = sent(s).let { listOf(it["sn"], it["device_id"], it["device_id2"]) }

    @Test fun automaticKeepsAddressAndKey() {
        assertEquals(plain, src().encode())
        assertEquals(-363814773, src().key)
        assertEquals(plain.hashCode(), src().key)
        val f = StalkerLogic.source(portal, mac, "SN1", "A1", "B2", "MAG424")!!
        assertEquals(full, f.encode())
        assertEquals(-738407881, f.key)
    }

    @Test fun automaticSendsTheSameRequestAsBefore() {
        val ver = "ImageDescription%3A+0.2.18-r23-250%3B+ImageDate%3A+Thu+Sep+13+11%3A31%3A16+EEST+2018%3B+PORTAL+version%3A+5.6.1%3B+" +
            "API+Version%3A+JS+API+version%3A+343%3B+STB+API+version%3A+146%3B+Player+Engine+version%3A+0x58c"
        assertEquals(
            "&hd=1&ver=$ver&num_banks=2&sn=$autoSn&stb_type=MAG250&client_type=STB&image_version=218&video_out=hdmi" +
                "&device_id=$autoId&device_id2=$autoId&auth_second_step=1&hw_version=1.7-BD-00&not_valid_token=0&api_signature=262",
            StalkerLogic.profileExtra(src())
        )
        assertEquals(StalkerLogic.profileExtra(src()), StalkerLogic.profileExtra(mac))
        assertEquals(listOf(autoSn, "A1", "A1"), ids(src(id1 = "A1")))
    }

    @Test fun allFieldsEmptyAreSentEmpty() {
        val s = src(empty = true)
        assertEquals(listOf("", "", ""), ids(s))
        assertTrue("&sn=&" in StalkerLogic.profileExtra(s))
        assertTrue("&device_id=&device_id2=&" in StalkerLogic.profileExtra(s))
        // Nothing else of the request changes
        val three = setOf("sn", "device_id", "device_id2")
        assertEquals(sent(src()) - three, sent(s) - three)
        assertEquals(sent(src()).keys, sent(s).keys)
    }

    @Test fun eachFieldIsLookedAtOnItsOwn() {
        assertEquals(listOf("", "A1", "B2"), ids(src("", "A1", "B2", true)))
        assertEquals(listOf("SN1", "", "B2"), ids(src("SN1", "", "B2", true)))
        assertEquals(listOf("SN1", "A1", ""), ids(src("SN1", "A1", "", true)))
    }

    @Test fun filledFieldsAreSentUnchangedWithBothChoices() {
        assertEquals(listOf("SN1", "A1", "B2"), ids(src("SN1", "A1", "B2", true)))
        assertEquals(StalkerLogic.profileExtra(src("SN1", "A1", "B2")), StalkerLogic.profileExtra(src("SN1", "A1", "B2", true)))
    }

    @Test fun theChoiceIsStoredAtTheEndAndReadBack() {
        assertEquals("$plain#ids=empty", src(empty = true).encode())
        val f = StalkerLogic.source(portal, mac, "SN1", "A1", "B2", "MAG424", true)!!
        assertEquals("$full#ids=empty", f.encode())
        for (s in listOf(src(), src(empty = true), f, f.copy(sendEmpty = false))) assertEquals(s, StalkerLogic.parse(s.encode()))
        // The way every address takes when it is stored, restored or synced
        assertEquals("$full#ids=empty", PlaylistLogic.normalizeUrl("$full#ids=empty"))
    }

    @Test fun oldAddressesAndUnknownValuesAreAutomatic() {
        for (u in listOf(plain, full)) {
            assertFalse(StalkerLogic.parse(u)!!.sendEmpty)
            assertEquals(u, PlaylistLogic.normalizeUrl(u))
            for (v in listOf("", "auto", "EMPTY", "random", "1")) assertEquals(StalkerLogic.parse(u), StalkerLogic.parse("$u#ids=$v"))
        }
    }

    @Test fun switchingKeepsTheIdsOfChannelsAndMovies() {
        val a = src("SN1"); val b = a.copy(sendEmpty = true)
        assertEquals(a.key, b.key)
        assertNotEquals(a, b)
        fun ids(s: StalkerLogic.Source) = M3uParser.parseStream(java.io.StringReader(
            "#EXTM3U\n" + StalkerLogic.liveEntry(s, mapOf("cmd" to "ffrt http://localhost/ch/1", "name" to "One"), emptyMap()) + "\n" +
                StalkerLogic.movieEntry(s, mapOf("cmd" to "/media/1.mpg", "name" to "Dune", "year" to "2021"), "Films"))).items.map { it.id }
        assertEquals(2, ids(a).size)
        assertEquals(ids(a), ids(b))
        // The other settings of the playlist move along, as with a new serial number
        assertTrue(PlaylistFormLogic.samePlaylist(a.encode(), b.encode(), false))
    }

    @Test fun aPortalStoredWithBothChoicesUsesTheMainPlaylist() {
        val a = src().encode(); val b = src(empty = true).encode()
        val key = src().key
        assertFalse(StalkerLogic.sourceOf(key, listOf(a, b), a)!!.sendEmpty)
        assertTrue(StalkerLogic.sourceOf(key, listOf(a, b), b)!!.sendEmpty)
        assertFalse(StalkerLogic.sourceOf(key, listOf(a, b), "http://other.example/list.m3u")!!.sendEmpty)
        assertNull(StalkerLogic.sourceOf(key + 1, listOf(a, b), a))
    }

    // ------------------------------------------------------------------ Phone

    private val form = mapOf("portal" to portal, "mac" to mac)

    @Test fun phoneAddForm() {
        assertEquals(plain, PhoneImportLogic.toInput(form)!!.url)
        assertEquals(plain, PhoneImportLogic.toInput(form + ("ids" to ""))!!.url)
        assertEquals(plain, PhoneImportLogic.toInput(form + ("ids" to "other"))!!.url)
        assertEquals("$plain#ids=empty", PhoneImportLogic.toInput(form + ("ids" to "empty"))!!.url)
        val page = PhoneImportLogic.page(1)
        assertTrue("<select name=\"ids\"" in page)
        assertTrue("<option value=\"\" selected>Empty fields: Automatic</option>" in page)
    }

    @Test fun phoneEditForm() {
        val body = "i=1&name=Portal&kind=stalker&mode=0&portal=http%3A%2F%2Fp.example%2Fc%2F&mac=00%3A1A%3A79%3AAB%3ACD%3AEF&sn=&id1=&id2=&model="
        assertEquals(plain, PhoneEditLogic.parseSave(body)!!.url)
        assertEquals("$plain#ids=empty", PhoneEditLogic.parseSave("$body&ids=empty")!!.url)
        fun page(u: String) = PhoneEditLogic.editPage(listOf(PhoneEditLogic.Row(1, "P", u, 0, emptyList(), PhoneEditLogic.KIND_STALKER)), "1", emptyList())
        assertTrue("<option value=\"empty\" selected>" in page("$plain#ids=empty"))
        assertTrue("<option value=\"\" selected>" in page(plain))
    }

    @Test fun everyTextHasAllLanguages() {
        val rows = DictT738.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
        assertTrue(rows.any { it[0] == SEND_EMPTY_HINT })
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }
}
