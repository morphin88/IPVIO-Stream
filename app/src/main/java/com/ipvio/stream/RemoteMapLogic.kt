package com.ipvio.stream

import com.ipvio.stream.ColourKeyLogic.Binding
import com.ipvio.stream.ColourKeyLogic.NONE

/**
 * T-715: own functions for the keys of the TV remote, pure parts without Android (numbers = Android key codes). A key has one
 * [Binding] for a press and one for a hold. An empty one means "as without the app's mapping". The color keys keep their own
 * storage ([ColourKeyLogic]). A key without a code (unknown to Android) stands under its negative scan code.
 */
object RemoteMapLogic {
    const val OK = 23
    const val UP = 19
    const val DOWN = 20
    const val LEFT = 21
    const val RIGHT = 22

    /** Only "hold", and only in the Live TV player with nothing open: everywhere else these keys move the cursor. */
    val HOLD_ONLY = listOf(OK, UP, DOWN, LEFT, RIGHT)

    val COLOURS = listOf(183, 184, 185, 186)

    /** Keys the page always lists: Info, Guide, Menu, Subtitles, Audio, Last channel, Record, Stop, Bookmark. */
    val KNOWN = listOf(165, 172, 82, 175, 222, 229, 130, 86, 174)

    /** Never assignable: Home, Back, digits, volume, power, assistant, Escape, Tab, Space, Delete. */
    private val BLOCKED: Set<Int> = (listOf(3, 4, 24, 25, 26, 61, 62, 67, 111, 112, 164, 219, 231) + (7..16) + (144..153)).toSet()

    data class Entry(val code: Int, val press: Binding = NONE, val hold: Binding = NONE) {
        val empty: Boolean get() = press.empty && hold.empty
    }

    /** The key a code belongs to: the three OK keys are one; 0 = no key. */
    fun keyOf(keyCode: Int, scanCode: Int): Int = when {
        keyCode == 66 || keyCode == 160 -> OK
        keyCode > 0 -> keyCode
        scanCode > 0 -> -scanCode
        else -> 0
    }

    /** [printing] = the key types a character. */
    fun assignable(key: Int, printing: Boolean): Boolean = key in HOLD_ONLY || (key != 0 && !printing && key !in BLOCKED)

    /** One key per line: "key TAB press TAB hold". Damaged lines are left out. */
    fun parse(stored: String?): List<Entry> = stored?.split('\n').orEmpty().mapNotNull { line ->
        val f = line.split('\t')
        val key = f.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
        if (f.size != 3 || !assignable(key, printing = false) || key in COLOURS) return@mapNotNull null
        val e = Entry(key, if (key in HOLD_ONLY) NONE else ColourKeyLogic.parseSlot(f[1]) ?: NONE, ColourKeyLogic.parseSlot(f[2]) ?: NONE)
        e.takeIf { !it.empty }
    }.distinctBy { it.code }

    fun write(entries: List<Entry>): String = entries.filter { !it.empty }.joinToString("\n") { "${it.code}\t${it.press.wire}\t${it.hold.wire}" }

    fun of(entries: List<Entry>, key: Int): Entry = entries.firstOrNull { it.code == key } ?: Entry(key)

    fun with(entries: List<Entry>, key: Int, hold: Boolean, b: Binding): List<Entry> {
        if (b.arg.contains('\t') || (key in HOLD_ONLY && !hold)) return entries
        val old = of(entries, key)
        val new = if (hold) old.copy(hold = b) else old.copy(press = b)
        return (if (entries.any { it.code == key }) entries.map { if (it.code == key) new else it } else entries + new).filter { !it.empty }
    }

    /** Readable name of a key the app has no word for: "KEYCODE_BUTTON_1" is "Button 1". */
    fun plainName(android: String): String =
        android.removePrefix("KEYCODE_").replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }

    /**
     * PASS = the key works as always, WAIT = swallowed, REPLAY = a short press of a key with only a "hold": it is given to the
     * app now, as press and release.
     */
    enum class Step { PASS, WAIT, PRESS, HOLD, REPLAY }

    /**
     * One key from down to up. Remotes repeat a held key or stay silent until it comes up, so both are handled (as in
     * [ColourKeyLogic.Tracker]). A release without its press (a window was closed by it) does nothing here.
     */
    class Tracker {
        private var entry: Entry? = null
        private var downAt = 0L
        private var fired = false

        /** [e] = the mapping of the key that goes down, null when none applies now. It counts until the key is released. [long] = Android says it is a long press. */
        fun down(key: Int, e: Entry?, repeat: Int, now: Long, long: Boolean = false): Step {
            if (repeat == 0) {
                entry = e?.takeIf { !it.empty }
                downAt = now
                // without a "hold" there is nothing to wait for
                fired = entry?.hold?.empty == true
                return if (entry == null) Step.PASS else if (fired) Step.PRESS else Step.WAIT
            }
            if (entry?.code != key) return Step.PASS
            if (!fired && (long || now - downAt >= ColourKeyLogic.HOLD_MS)) { fired = true; return Step.HOLD }
            return Step.WAIT
        }

        fun up(key: Int, now: Long, canceled: Boolean = false): Step {
            val e = entry
            if (e?.code != key) return Step.PASS
            entry = null
            return when {
                fired || canceled -> Step.WAIT
                now - downAt >= ColourKeyLogic.HOLD_MS -> Step.HOLD
                e.press.empty -> Step.REPLAY
                else -> Step.PRESS
            }
        }
    }

    /** T-722: a second press of the same key this soon after the first counts as "hold". */
    const val PAIR_MS = 400L

    /** Pulses that follow each other faster than this belong to the same hold. */
    const val PULSE_GAP_MS = 400L

    /**
     * T-722: some remotes report no hold: a key sends press and release at once, or pulses while it is held. A short press of a
     * key with a "hold" therefore waits [PAIR_MS]: another press in that time runs the hold, and the pulses after it do nothing.
     */
    class PressGate {
        enum class Next { NORMAL, HOLD, SWALLOW }

        private var waiting = 0
        private var waitingSince = 0L
        private var held = 0
        private var heldDown = false
        private var heldAt = 0L

        /** The key whose short press waits, 0 = none. */
        val pending: Int get() = waiting

        /** A short press of [key] ended and waits for a second one. */
        fun short(key: Int, now: Long) { waiting = key; waitingSince = now }

        /** The wait is over; true when the press is still to be run. */
        fun due(key: Int): Boolean { val r = waiting == key; if (r) waiting = 0; return r }

        /** Every key event, before anything else looks at it. */
        fun key(key: Int, down: Boolean, repeat: Int, now: Long): Next {
            if (held != 0) {
                if (key == held && (heldDown || now - heldAt < PULSE_GAP_MS)) { heldDown = down; heldAt = now; return Next.SWALLOW }
                held = 0
            }
            if (down && repeat == 0 && key != 0 && key == waiting && now - waitingSince <= PAIR_MS) {
                waiting = 0; held = key; heldDown = true; heldAt = now
                return Next.HOLD
            }
            return Next.NORMAL
        }
    }

    /** Back held this long in the player gives every key its normal function again. */
    const val RESET_MS = 5_000L

    /** The way back without a working mapping. True = swallow the key; [reset] is called once, when the time is reached. */
    class BackHold {
        private var downAt = -1L
        private var done = false

        fun key(down: Boolean, repeat: Int, now: Long, active: Boolean, reset: () -> Unit): Boolean {
            if (down && repeat == 0) { downAt = if (active) now else -1L; done = false; return false }
            val swallow = done
            if (!done && downAt >= 0 && now - downAt >= RESET_MS) { done = true; reset(); if (!down) { downAt = -1L; done = false }; return true }
            if (!down) { downAt = -1L; done = false }
            return swallow
        }
    }
}
