package com.ipvio.stream

import com.ipvio.stream.ColourKeyLogic.Action
import com.ipvio.stream.ColourKeyLogic.Binding
import com.ipvio.stream.RemoteMapLogic.Entry
import com.ipvio.stream.RemoteMapLogic.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-715 (B-1132): own functions for the keys of the TV remote. */
class RemoteMapLogicTest {
    private val L = RemoteMapLogic
    private val info = 165
    private val guide = Binding(Action.GUIDE)
    private val mute = Binding(Action.MUTE)

    @Test fun storedAndReadBack() {
        var list = L.with(emptyList(), info, false, guide)
        list = L.with(list, L.OK, true, Binding(Action.CHANNEL, "id:1|x"))
        list = L.with(list, -240, true, Binding(Action.CATEGORY, "s|Drama, neu"))
        assertEquals(list, L.parse(L.write(list)))
        assertEquals(guide, L.of(list, info).press)
        // an emptied key leaves the list
        assertEquals(listOf(L.OK, -240), L.with(list, info, false, ColourKeyLogic.NONE).map { it.code })
    }

    @Test fun damagedLinesAreLeftOut() {
        assertEquals(emptyList<Entry>(), L.parse(null))
        assertEquals(emptyList<Entry>(), L.parse("x\n165\n4\tguide\tnone\n8\tguide\tnone\n183\tguide\tnone\n165\tnone\tnone\n165\twhat\tnone"))
        assertEquals(listOf(Entry(info, guide)), L.parse("165\tguide\twhat\n165\tmute\tnone"))
        assertEquals("OK has only a hold", emptyList<Entry>(), L.parse("23\tguide\tnone"))
        assertEquals(emptyList<Entry>(), L.with(emptyList(), L.UP, false, guide))
        assertEquals(emptyList<Entry>(), L.with(emptyList(), info, false, Binding(Action.CHANNEL, "a\tb")))
    }

    @Test fun backDigitsVolumeAndLettersStayFree() {
        for (k in listOf(0, 3, 4, 7, 16, 24, 25, 26, 62, 67, 144, 164)) assertFalse("$k", L.assignable(k, printing = false))
        assertFalse(L.assignable(29, printing = true))
        for (k in L.KNOWN + L.HOLD_ONLY + L.COLOURS + -240) assertTrue("$k", L.assignable(k, printing = false))
        assertEquals(L.OK, L.keyOf(66, 28)); assertEquals(-240, L.keyOf(0, 240)); assertEquals(0, L.keyOf(0, 0))
        assertEquals("Button 1", L.plainName("KEYCODE_BUTTON_1"))
    }

    @Test fun aKeyWithoutAMappingPasses() {
        val t = RemoteMapLogic.Tracker()
        assertEquals(Step.PASS, t.down(info, null, 0, 0)); assertEquals(Step.PASS, t.down(info, null, 1, 900)); assertEquals(Step.PASS, t.up(info, 950))
        assertEquals(Step.PASS, t.down(info, Entry(info), 0, 0)); assertEquals(Step.PASS, t.up(info, 50))
        assertEquals("release without its press", Step.PASS, t.up(info, 50))
    }

    @Test fun onlyAPressRunsAtOnceAndNeverTwice() {
        val t = RemoteMapLogic.Tracker(); val e = Entry(info, press = guide)
        assertEquals(Step.PRESS, t.down(info, e, 0, 0)); assertEquals(Step.WAIT, t.down(info, e, 5, 2000)); assertEquals(Step.WAIT, t.up(info, 2100))
    }

    @Test fun aHoldWithAndWithoutRepeats() {
        val t = RemoteMapLogic.Tracker(); val e = Entry(L.OK, hold = mute)
        assertEquals(Step.WAIT, t.down(L.OK, e, 0, 0)); assertEquals(Step.WAIT, t.down(L.OK, e, 1, 400)); assertEquals(Step.HOLD, t.down(L.OK, e, 2, 650))
        assertEquals(Step.WAIT, t.down(L.OK, e, 3, 700)); assertEquals(Step.WAIT, t.up(L.OK, 800))
        t.down(L.OK, e, 0, 1000); assertEquals(Step.HOLD, t.up(L.OK, 1700))
        // a short press keeps the normal function
        t.down(L.OK, e, 0, 2000); assertEquals(Step.REPLAY, t.up(L.OK, 2100))
        t.down(L.OK, e, 0, 3000); assertEquals(Step.WAIT, t.up(L.OK, 3100, canceled = true))
        t.down(info, Entry(info, guide, mute), 0, 4000); assertEquals(Step.PRESS, t.up(info, 4100))
    }

    /** T-722: remotes that report no hold. */
    @Test fun aSecondPressInTimeIsAHold() {
        val g = RemoteMapLogic.PressGate(); val n = RemoteMapLogic.PressGate.Next.NORMAL
        assertEquals(n, g.key(info, true, 0, 0)); assertEquals(n, g.key(info, false, 0, 40)); g.short(info, 40)
        assertEquals(RemoteMapLogic.PressGate.Next.HOLD, g.key(info, true, 0, 300)); assertFalse("the press does not run as well", g.due(info))
        // the release, and pulses of a key that is still held
        for (t in listOf(340L, 600L, 640L, 900L)) assertEquals(RemoteMapLogic.PressGate.Next.SWALLOW, g.key(info, t == 600L || t == 900L, 0, t))
        assertEquals(RemoteMapLogic.PressGate.Next.SWALLOW, g.key(info, false, 0, 3000))
        assertEquals("a new press later", n, g.key(info, true, 0, 3500))
    }

    @Test fun aSinglePressRunsAfterTheWait() {
        val g = RemoteMapLogic.PressGate(); g.short(info, 40)
        assertTrue(g.due(info)); assertFalse(g.due(info))
        assertEquals(RemoteMapLogic.PressGate.Next.NORMAL, g.key(info, true, 0, 300))
        g.short(info, 1000); assertEquals("too late", RemoteMapLogic.PressGate.Next.NORMAL, g.key(info, true, 0, 1000 + L.PAIR_MS + 1))
        g.short(info, 5000); assertEquals("another key", RemoteMapLogic.PressGate.Next.NORMAL, g.key(174, true, 0, 5100)); assertEquals(info, g.pending)
    }

    @Test fun androidSaysItIsALongPress() {
        val t = RemoteMapLogic.Tracker(); val e = Entry(info, guide, mute)
        t.down(info, e, 0, 0); assertEquals(Step.HOLD, t.down(info, e, 1, 5, long = true)); assertEquals(Step.WAIT, t.up(info, 6))
    }

    @Test fun everyActionHasATab() {
        ColourKeyLogic.GROUPS.forEachIndexed { i, g -> g.entries.forEach { assertEquals(it, i, ColourKeyLogic.groupOf(it)) } }
        assertEquals(0, ColourKeyLogic.groupOf(""))
    }

    @Test fun backHeldForFiveSecondsResetsOnce() {
        val b = RemoteMapLogic.BackHold(); var n = 0
        assertFalse(b.key(true, 0, 0, true) { n++ }); assertFalse(b.key(true, 1, 4000, true) { n++ })
        assertTrue(b.key(true, 2, 5000, true) { n++ }); assertTrue(b.key(true, 3, 5100, false) { n++ }); assertTrue(b.key(false, 0, 5200, false) { n++ })
        assertEquals(1, n)
        // a short press, one without repeats, and one where nothing is assigned
        assertFalse(b.key(true, 0, 6000, true) { n++ }); assertFalse(b.key(false, 0, 6100, true) { n++ })
        assertFalse(b.key(true, 0, 7000, true) { n++ }); assertTrue(b.key(false, 0, 12100, true) { n++ }); assertEquals(2, n)
        assertFalse(b.key(true, 0, 20000, false) { n++ }); assertFalse(b.key(false, 0, 26000, false) { n++ }); assertEquals(2, n)
    }

    @Test fun everyTextHasAllLanguages() {
        (DictT715 + DictT722).lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }
}
