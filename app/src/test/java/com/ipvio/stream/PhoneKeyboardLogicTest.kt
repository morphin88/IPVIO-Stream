package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.Socket
import java.net.URLEncoder

/** T-502: phone as keyboard for input fields on the TV (which field, what the phone sees, cleaning, the real server). */
class PhoneKeyboardLogicTest {
    private class Box(var text: String = "", var done: Int = 0)

    private fun PhoneKeyboardLogic.Registry.field(
        box: Box, name: String = "Search", mode: PhoneKeyboardLogic.Mode = PhoneKeyboardLogic.Mode.SHARED,
        focused: Boolean = true, number: Boolean = false, password: Boolean = false,
    ) = add(mode, number, password, focused, { name }, { box.text }, { box.text = it }, { box.done++ })

    @Test fun umlauts_emoji_and_other_scripts_pass_unchanged() {
        for (s in listOf("Grüße aus Köln", "Ça va? Łódź", "👨‍👩‍👧 🎬 🇩🇪", "مرحبا בדיקה 中文", "a b  c ")) assertEquals(s, PhoneKeyboardLogic.clean(s))
    }

    @Test fun control_characters_and_direction_marks_are_removed_and_line_breaks_become_spaces() {
        assertEquals("ab", PhoneKeyboardLogic.clean("a\u0000\u0007\u001b\u007f\u009fb"))
        assertEquals("a b c d", PhoneKeyboardLogic.clean("a\nb\rc\td"))
        assertEquals("a b c", PhoneKeyboardLogic.clean("a\u2028b\u2029c"))
        assertEquals("gpj.exe", PhoneKeyboardLogic.clean("\u202Egpj\u200E.\uFEFFexe\u2066"))
        assertEquals("ab", PhoneKeyboardLogic.clean("a\uD83Db"))   // half an emoji
    }

    @Test fun long_text_is_cut_without_splitting_an_emoji() {
        assertEquals(PhoneKeyboardLogic.MAX_TEXT, PhoneKeyboardLogic.clean("x".repeat(100_000)).length)
        assertEquals("abc", PhoneKeyboardLogic.clean("abc🎬", max = 4))
        assertEquals("abc🎬", PhoneKeyboardLogic.clean("abc🎬", max = 5))
    }

    @Test fun number_fields_take_digits_only() {
        assertEquals("120", PhoneKeyboardLogic.clean("1a2 ٣0-", digits = true))
    }

    @Test fun the_field_with_the_cursor_gets_the_text_and_a_stale_id_is_refused() {
        val r = PhoneKeyboardLogic.Registry()
        val a = Box("old"); val b = Box()
        val ea = r.field(a)
        assertEquals(ea.id, r.active()!!.id)
        r.focus(ea, false)
        val eb = r.field(b, "Name")
        assertFalse(r.write(ea.id, "late text"))
        assertEquals("old", a.text)
        assertEquals("", b.text)
        r.remove(eb)
        assertNull(r.active())
        assertFalse(r.write(eb.id, "x"))
        assertFalse(r.done(eb.id))
        // the same field again is a new field for the phone
        r.remove(ea)
        assertNotEquals(ea.id, r.field(a).id)
    }

    @Test fun a_search_field_on_screen_is_offered_until_another_field_has_the_cursor() {
        val r = PhoneKeyboardLogic.Registry()
        val search = Box(); val other = Box()
        val s = r.field(search, mode = PhoneKeyboardLogic.Mode.SHARED_ON_SCREEN, focused = false)
        assertEquals(s.id, r.active()!!.id)
        val o = r.field(other)
        assertEquals(o.id, r.active()!!.id)
        r.remove(o)
        assertEquals(s.id, r.active()!!.id)
        // a normal field without the cursor is not offered
        r.remove(s)
        r.field(other, focused = false)
        assertNull(r.active())
    }

    @Test fun nothing_can_be_typed_while_a_pin_is_entered() {
        val r = PhoneKeyboardLogic.Registry()
        val box = Box()
        val e = r.field(box, mode = PhoneKeyboardLogic.Mode.SHARED_ON_SCREEN)
        r.block()
        assertEquals(PhoneKeyboardLogic.NONE, r.json())
        assertFalse(r.write(e.id, "1234"))
        assertEquals(PhoneKeyboardLogic.GONE, PhoneKeyboardLogic.type(r, mapOf("f" to "${e.id}", "v" to "1234"))!!.json)
        assertEquals("", box.text)
        r.unblock()
        assertTrue(r.write(e.id, "ok"))
    }

    @Test fun private_and_password_fields_never_send_their_content() {
        val r = PhoneKeyboardLogic.Registry()
        val key = Box("secret-api-key")
        var e = r.field(key, "API key", PhoneKeyboardLogic.Mode.PRIVATE)
        assertFalse(r.json().contains("secret"))
        assertTrue(r.json().contains("\"s\":true"))
        r.remove(e)
        // a password field is private even when marked shared
        e = r.field(key, "Password", PhoneKeyboardLogic.Mode.SHARED, password = true)
        assertFalse(r.json().contains("secret"))
        assertTrue(r.json().contains("\"pw\":true"))
        assertTrue(r.write(e.id, "new"))
        assertEquals("new", key.text)
    }

    @Test fun shared_fields_send_name_and_content_as_json() {
        val r = PhoneKeyboardLogic.Registry(firstId = 7)
        r.field(Box("Ärger \"x\" \\ 🎬"), "Suche")
        assertEquals("{\"f\":7,\"n\":\"Suche\",\"num\":false,\"pw\":false,\"s\":false,\"v\":\"Ärger \\\"x\\\" \\\\ 🎬\"}", r.json())
    }

    @Test fun done_without_text_keeps_the_content() {
        val r = PhoneKeyboardLogic.Registry()
        val box = Box("keep")
        val e = r.field(box, mode = PhoneKeyboardLogic.Mode.PRIVATE)
        val t = PhoneKeyboardLogic.type(r, mapOf("f" to "${e.id}", "done" to "1"))!!
        assertEquals(e.id, t.done)
        assertEquals("keep", box.text)
        assertNull(PhoneKeyboardLogic.type(r, mapOf("v" to "x")))
        assertNull(PhoneKeyboardLogic.type(r, mapOf("f" to "abc", "v" to "x")))
    }

    @Test fun hint_only_on_the_tv_on_an_empty_wide_field_without_a_phone() {
        fun hint(touch: Boolean = false, focused: Boolean = true, empty: Boolean = true, trailing: Boolean = false, width: Float = 700f, near: Boolean = false) =
            PhoneKeyboardLogic.showHint(touch, focused, empty, trailing, width, near)
        assertTrue(hint())
        assertFalse(hint(touch = true))
        assertFalse(hint(focused = false))
        assertFalse(hint(empty = false))
        assertFalse(hint(trailing = true))
        assertFalse(hint(width = 300f))
        assertFalse(hint(near = true))
        assertFalse(PhoneKeyboardLogic.phoneNear(0, 1_000))
        assertTrue(PhoneKeyboardLogic.phoneNear(1_000, 2_000))
        assertFalse(PhoneKeyboardLogic.phoneNear(1_000, 1_000 + PhoneKeyboardLogic.PHONE_NEAR_MS))
    }

    // ---- the real local server: the same routes and the same field logic as the app (only the main-thread hop is missing) ----

    private fun server(r: PhoneKeyboardLogic.Registry, calls: MutableList<String> = mutableListOf()): PhoneImport {
        val pi = PhoneImport { }
        pi.api = { name, q ->
            calls.add(name)
            when (name) {
                "input" -> r.json()
                "type" -> PhoneKeyboardLogic.type(r, q)?.also { t -> t.done?.let { r.done(it) } }?.json
                else -> null
            }
        }
        assertTrue(pi.start())
        return pi
    }

    private fun http(port: Int, head: String, body: String = ""): String = Socket("127.0.0.1", port).use { s ->
        s.soTimeout = 5000
        val bytes = body.toByteArray()
        s.getOutputStream().write(("$head HTTP/1.1\r\nHost: x\r\nContent-Length: ${bytes.size}\r\n\r\n").toByteArray() + bytes)
        s.getOutputStream().flush()
        s.getInputStream().readBytes().toString(Charsets.UTF_8)
    }

    private fun form(vararg p: Pair<String, String>) = p.joinToString("&") { it.first + "=" + URLEncoder.encode(it.second, "UTF-8").replace("+", "%20") }

    @Test fun typing_over_the_server_needs_the_code_and_reaches_the_field() {
        val r = PhoneKeyboardLogic.Registry()
        val box = Box("a")
        val calls = mutableListOf<String>()
        val e = r.field(box)
        val pi = server(r, calls)
        try {
            val wrong = if (pi.code == "1000") "1001" else "1000"
            assertTrue(http(pi.port, "GET /api/input?code=$wrong").startsWith("HTTP/1.1 403"))
            assertTrue(http(pi.port, "POST /api/type", form("code" to wrong, "f" to "${e.id}", "v" to "x")).startsWith("HTTP/1.1 403"))
            assertTrue(http(pi.port, "POST /api/type", form("f" to "${e.id}", "v" to "x")).startsWith("HTTP/1.1 403"))
            assertTrue(calls.isEmpty())
            assertEquals("a", box.text)
            assertTrue(http(pi.port, "GET /api/input?code=${pi.code}").contains("\"v\":\"a\""))
            val text = "Grüße & 100 % = 🎬+?#"
            assertTrue(http(pi.port, "POST /api/type", form("code" to pi.code, "f" to "${e.id}", "v" to text)).contains("{\"ok\":true}"))
            assertEquals(text, box.text)
            assertEquals(0, box.done)
            assertTrue(http(pi.port, "POST /api/type", form("code" to pi.code, "f" to "${e.id}", "done" to "1")).contains("{\"ok\":true}"))
            assertEquals(1, box.done)
            assertTrue(http(pi.port, "POST /api/type", form("code" to pi.code, "f" to "${e.id + 1}", "v" to "x")).contains("\"gone\":true"))
            assertEquals(text, box.text)
        } finally { pi.stop() }
    }

    @Test fun broken_and_oversized_requests_change_nothing() {
        val r = PhoneKeyboardLogic.Registry()
        val box = Box("a")
        val e = r.field(box)
        val calls = mutableListOf<String>()
        val pi = server(r, calls)
        try {
            val ok = "code=${pi.code}&f=${e.id}"
            assertTrue(http(pi.port, "POST /api/type", "$ok&v=" + "x".repeat(20_000)).startsWith("HTTP/1.1 413"))
            assertTrue(http(pi.port, "POST /api/type", "$ok&v=%zz").startsWith("HTTP/1.1 400"))
            assertTrue(http(pi.port, "POST /api/type", "").startsWith("HTTP/1.1 400"))
            // typing works only with POST: the text does not travel in an address
            assertTrue(http(pi.port, "GET /api/type?$ok&v=x").startsWith("HTTP/1.1 404"))
            assertTrue(calls.isEmpty())
            assertEquals("a", box.text)
            assertTrue(http(pi.port, "POST /api/type", "$ok&v=" + "x".repeat(2_000)).contains("{\"ok\":true}"))
            assertEquals(PhoneKeyboardLogic.MAX_TEXT, box.text.length)
        } finally { pi.stop() }
    }

    @Test fun too_many_wrong_codes_lock_typing_too() {
        val r = PhoneKeyboardLogic.Registry()
        val box = Box()
        val e = r.field(box)
        val pi = server(r)
        try {
            val wrong = if (pi.code == "1000") "1001" else "1000"
            repeat(5) { http(pi.port, "POST /api/type", "code=$wrong&f=${e.id}&v=x") }
            assertTrue(http(pi.port, "POST /api/type", "code=${pi.code}&f=${e.id}&v=x").startsWith("HTTP/1.1 429"))
            assertEquals("", box.text)
        } finally { pi.stop() }
    }

    @Test fun the_phone_page_has_the_keyboard_card_in_every_language() {
        for (li in I18nCore.CODES.indices) {
            val p = RemoteLogic.page(li)
            assertTrue(p.contains("id=\"kbc\""))
            assertTrue(p.contains("/api/type"))
        }
    }
}
