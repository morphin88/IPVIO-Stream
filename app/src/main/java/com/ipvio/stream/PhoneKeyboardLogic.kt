package com.ipvio.stream

/**
 * T-502: phone as keyboard for input fields on the TV. Pure parts without Android: which field the phone types into,
 * what it may see of it, and cleaning of the text. The fields register themselves ([Field]), the phone asks under
 * `/api/input` and writes with `POST /api/type` (see [RemoteHub]). Typed text is never logged or stored here.
 */
object PhoneKeyboardLogic {
    /** Longest text a phone may write into a field (UTF-16 units); the fields cut further where they need less. */
    const val MAX_TEXT = 500

    /**
     * The text as a field takes it: one line (line breaks and tabs become spaces), no control characters, no invisible
     * direction marks, no half surrogate pair, at most [max] units without splitting an emoji. Spaces at the ends stay,
     * the phone sends the text while it is typed.
     */
    fun clean(raw: String, max: Int = MAX_TEXT, digits: Boolean = false): String {
        val b = StringBuilder()
        var i = 0
        while (i < raw.length) {
            val c = raw.codePointAt(i)
            i += Character.charCount(c)
            val out: Int = when {
                c == '\n'.code || c == '\r'.code || c == '\t'.code || c == 0x2028 || c == 0x2029 -> ' '.code
                Character.isISOControl(c) -> continue
                c in 0xD800..0xDFFF -> continue
                // Format characters (direction overrides and the like); the joiners stay, emoji and some scripts need them
                Character.getType(c) == Character.FORMAT.toInt() && c != 0x200C && c != 0x200D && c !in 0xE0020..0xE007F -> continue
                else -> c
            }
            if (digits && out !in '0'.code..'9'.code) continue
            if (b.length + Character.charCount(out) > max) break
            b.appendCodePoint(out)
        }
        return b.toString()
    }

    /** What the phone may see of a field. */
    enum class Mode {
        /** Addresses, logins, keys, passwords: the phone can write, but the content is never sent to it. */
        PRIVATE,
        /** Search texts, names, numbers: the phone shows what is in the field. */
        SHARED,
        /** Like [SHARED], and offered while the field is on screen even without the cursor (search with the app's own keyboard). */
        SHARED_ON_SCREEN,
    }

    /** One registered field. [value], [write] and [done] are only called on the main thread. */
    class Entry(
        val id: Long, val mode: Mode, val number: Boolean, val password: Boolean,
        val name: () -> String, val value: () -> String, val write: (String) -> Unit, val done: () -> Unit,
    ) {
        var focused = false
            internal set
        internal var order = 0L
    }

    /** The fields on screen. Main thread only. */
    class Registry(firstId: Long = 1) {
        private var nextId = firstId
        private var clock = 0L
        private val entries = ArrayList<Entry>()
        private var blockers = 0

        /** A new field with a new id: text meant for an earlier field can never reach it. */
        fun add(
            mode: Mode, number: Boolean, password: Boolean, focused: Boolean,
            name: () -> String, value: () -> String, write: (String) -> Unit, done: () -> Unit,
        ): Entry {
            val e = Entry(nextId++, if (password) Mode.PRIVATE else mode, number, password, name, value, write, done)
            entries.add(e)
            e.order = ++clock
            e.focused = focused
            return e
        }

        fun focus(e: Entry, focused: Boolean) {
            if (focused && !e.focused) e.order = ++clock
            e.focused = focused
        }

        fun remove(e: Entry) { entries.remove(e) }

        /** While a PIN is being entered nothing can be typed from the phone. */
        fun block() { blockers++ }
        fun unblock() { if (blockers > 0) blockers-- }

        /** The field the phone types into: the one with the cursor, otherwise a search field on screen; null = none. */
        fun active(): Entry? {
            if (blockers > 0) return null
            return entries.filter { it.focused }.maxByOrNull { it.order }
                ?: entries.filter { it.mode == Mode.SHARED_ON_SCREEN }.maxByOrNull { it.order }
        }

        /** Writes [raw] (cleaned) into the field [id]; false when another field (or none) is active by now. */
        fun write(id: Long, raw: String): Boolean {
            val e = active()?.takeIf { it.id == id } ?: return false
            e.write(clean(raw, digits = e.number))
            return true
        }

        /** "Done" from the phone; false when the field is gone. */
        fun done(id: Long): Boolean {
            val e = active()?.takeIf { it.id == id } ?: return false
            e.done()
            return true
        }

        /** The answer of `/api/input`: `{"f":0}` without a field; the content "v" only for shared fields. */
        fun json(): String {
            val e = active() ?: return NONE
            return "{\"f\":" + e.id + ",\"n\":" + RemoteLogic.q(e.name()) + ",\"num\":" + e.number + ",\"pw\":" + e.password +
                (if (e.mode == Mode.PRIVATE) ",\"s\":true" else ",\"s\":false,\"v\":" + RemoteLogic.q(e.value().take(MAX_TEXT))) + "}"
        }
    }

    const val NONE = "{\"f\":0}"

    /** The answer of `POST /api/type` and, after "Done", the field whose action the TV runs a moment later. */
    class Typed(val json: String, val done: Long? = null)

    /**
     * Handles `POST /api/type`: "f" is the field, "v" the whole new content (left out = keep), "done" = 1 presses
     * "Done" afterwards. A field that is no longer the active one gets nothing. null = not a valid request.
     */
    fun type(fields: Registry, q: Map<String, String>): Typed? {
        val id = q["f"]?.toLongOrNull() ?: return null
        val text = q["v"]
        val ok = fields.active()?.id == id && (text == null || fields.write(id, text))
        if (!ok) return Typed(GONE)
        return Typed("{\"ok\":true}", id.takeIf { q["done"] == "1" })
    }

    const val GONE = "{\"ok\":false,\"gone\":true}"

    /** A phone counts as connected this long after its last request (the page asks every two seconds while visible). */
    const val PHONE_NEAR_MS = 90_000L

    fun phoneNear(lastSeenMs: Long, nowMs: Long): Boolean = lastSeenMs > 0 && nowMs - lastSeenMs < PHONE_NEAR_MS

    /** Narrowest field (dp) that has room for the hint beside its placeholder. */
    const val HINT_MIN_WIDTH_DP = 560

    /** The hint inside a field: only on the TV, with the cursor on an empty field wide enough, and no phone connected. */
    fun showHint(touch: Boolean, focused: Boolean, empty: Boolean, hasTrailing: Boolean, widthDp: Float, phoneNear: Boolean): Boolean =
        !touch && focused && empty && !hasTrailing && !phoneNear && widthDp >= HINT_MIN_WIDTH_DP
}
