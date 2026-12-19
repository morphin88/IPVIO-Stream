package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoLogLogicTest {
    /** A logcat line as `adb logcat -v time` prints it. */
    private fun lc(msg: String) = "12-16 23:01:02.123 I/IPVIO-AUTO( 4242): $msg"

    @Test fun escapeAndUnescapeRoundTrip() {
        val s = "a|b\\c\nline two\r\ttab, ö ü ß € 😀 ok"
        val e = AutoLogLogic.escape(s)
        assertTrue(e.all { it.code in 32..126 })
        assertFalse(e.contains('|'))
        assertEquals(s, AutoLogLogic.unescape(e))
    }

    @Test fun shortTextIsOneMessage() {
        val m = AutoLogLogic.messages('W', "id1", "autotest-b.done", "PASS")
        assertEquals(listOf("AUTO1|W|id1|autotest-b.done|1/1|PASS"), m)
    }

    @Test fun emptyTextIsOneEmptyChunk() {
        val m = AutoLogLogic.messages('W', "id1", "autotest-b.done", "")
        assertEquals(listOf("AUTO1|W|id1|autotest-b.done|1/1|"), m)
        assertEquals("", AutoLogLogic.reassemble(m.map(::lc))["autotest-b.done"])
    }

    @Test fun longTextIsCutIntoChunksOfAtMost3000() {
        val text = (1..2000).joinToString("\n") { "12:00:${it % 60}  line $it with | and \\ and ö" }
        val m = AutoLogLogic.messages('W', "id2", "autotest-live.txt", text)
        assertTrue(m.size > 3)
        for (x in m) assertTrue(AutoLogLogic.parse(x)!!.payload.length <= AutoLogLogic.MAX_CHUNK)
        assertEquals(m.size, AutoLogLogic.parse(m[0])!!.total)
        assertEquals(text, AutoLogLogic.reassemble(m.map(::lc))["autotest-live.txt"])
    }

    @Test fun chunkNeverEndsInsideAnEscape() {
        // every character becomes a 6 character escape: 3,000 is a multiple of 6, 2,999 is not; both must stay whole
        for (n in listOf(499, 500, 501, 1500)) {
            val text = "ö".repeat(n) + "|".repeat(n) + "\\".repeat(n)
            val m = AutoLogLogic.messages('W', "id3", "x.txt", text)
            assertEquals(text, AutoLogLogic.reassemble(m.map(::lc))["x.txt"])
        }
        val odd = "a" + "ö".repeat(1000)
        val m = AutoLogLogic.messages('W', "id3", "x.txt", odd)
        assertEquals(odd, AutoLogLogic.reassemble(m.map(::lc))["x.txt"])
        for (x in m) assertTrue(AutoLogLogic.parse(x)!!.payload.length <= AutoLogLogic.MAX_CHUNK)
    }

    @Test fun addressesAreReplacedBeforeLogging() {
        val text = "list http://host.example:8080/get.php?username=u&password=p&type=m3u ok; also (https://x.example/a/b) end"
        val out = AutoLogLogic.reassemble(AutoLogLogic.messages('W', "i", "a.txt", text).map(::lc))["a.txt"]!!
        assertFalse(out.contains("host.example"))
        assertFalse(out.contains("password"))
        assertFalse(out.contains("x.example"))
        assertEquals("list <address> ok; also (<address>) end", out)
    }

    @Test fun numbersAndPlainLinesStayAsTheyAre() {
        val text = "Speed U1: 10587 ms, 158 titles (ratio 1:2)"
        assertEquals(text, AutoLogLogic.reassemble(AutoLogLogic.messages('W', "i", "a.txt", text).map(::lc))["a.txt"])
    }

    @Test fun parseIgnoresOtherLinesAndBrokenOnes() {
        assertNull(AutoLogLogic.parse("12-16 23:01:02.123 I/OtherTag( 1): hello"))
        assertNull(AutoLogLogic.parse(lc("AUTO1|X|id|n|1/1|p")))
        assertNull(AutoLogLogic.parse(lc("AUTO1|W|id|n|0/1|p")))
        assertNull(AutoLogLogic.parse(lc("AUTO1|W|id|n|2/1|p")))
        assertNull(AutoLogLogic.parse(lc("AUTO1|W|id|n|x/1|p")))
        assertNull(AutoLogLogic.parse(lc("AUTO1|W|id|n|1/1")))
        assertEquals("p", AutoLogLogic.parse(lc("AUTO1|W|id|n|1/1|p\r"))!!.payload)
    }

    @Test fun chunksInOtherOrderAndRepeatedChunksStillAssemble() {
        val text = "x".repeat(7000)
        val m = AutoLogLogic.messages('W', "id4", "r.txt", text).map(::lc)
        assertEquals(3, m.size)
        val shuffled = listOf(m[2], m[0], m[0], m[1], lc("noise"), m[2])
        assertEquals(text, AutoLogLogic.reassemble(shuffled)["r.txt"])
    }

    @Test fun latestCompleteWriteWins() {
        val a = AutoLogLogic.messages('W', "a", "autotest-live.txt", "old").map(::lc)
        val b = AutoLogLogic.messages('W', "b", "autotest-live.txt", "new").map(::lc)
        assertEquals("new", AutoLogLogic.reassemble(a + b)["autotest-live.txt"])
    }

    @Test fun incompleteNewerWriteDoesNotReplaceTheOlderOne() {
        val a = AutoLogLogic.messages('W', "a", "autotest-live.txt", "old").map(::lc)
        val b = AutoLogLogic.messages('W', "b", "autotest-live.txt", "y".repeat(7000)).map(::lc)
        assertEquals("old", AutoLogLogic.reassemble(a + b.take(2))["autotest-live.txt"])
    }

    @Test fun emptyDoneMarkerAtPhaseStartReplacesTheOldVerdict() {
        val old = AutoLogLogic.messages('W', "p1", "autotest-b.done", "PASS").map(::lc)
        val start = AutoLogLogic.messages('W', "p2", "autotest-b.done", "").map(::lc)
        assertEquals("", AutoLogLogic.reassemble(old + start)["autotest-b.done"])
        val end = AutoLogLogic.messages('W', "p3", "autotest-b.done", "FAIL").map(::lc)
        assertEquals("FAIL", AutoLogLogic.reassemble(old + start + end)["autotest-b.done"])
    }

    @Test fun progressLinesAreJoinedInOrder() {
        val l = listOf("1", "2", "3").flatMapIndexed { i, n ->
            AutoLogLogic.messages('A', AutoLogLogic.newId(1_000L + i, i), "autotest-progress.txt", "12:00:0$n  step $n\n").map(::lc)
        }
        assertEquals("12:00:01  step 1\n12:00:02  step 2\n12:00:03  step 3\n", AutoLogLogic.reassemble(l)["autotest-progress.txt"])
    }

    @Test fun differentFilesStayApart() {
        val l = AutoLogLogic.messages('W', "a", "autotest-b.txt", "result").map(::lc) +
            AutoLogLogic.messages('W', "b", "autotest-b.done", "PASS").map(::lc)
        val r = AutoLogLogic.reassemble(l)
        assertEquals("result", r["autotest-b.txt"])
        assertEquals("PASS", r["autotest-b.done"])
        assertEquals(2, r.size)
    }

    @Test fun groupsWithDisagreeingTotalsAreDropped() {
        val l = listOf(lc("AUTO1|W|z|f.txt|1/2|a"), lc("AUTO1|W|z|f.txt|2/3|b"), lc("AUTO1|W|z|f.txt|3/3|c"))
        assertNull(AutoLogLogic.reassemble(l)["f.txt"])
    }

    @Test fun idsDifferAcrossProcessesAndCounters() {
        assertTrue(AutoLogLogic.newId(1_000L, 1) != AutoLogLogic.newId(1_000L, 2))
        assertTrue(AutoLogLogic.newId(1_000L, 1) != AutoLogLogic.newId(2_000L, 1))
        assertFalse(AutoLogLogic.newId(1_700_000_000_000L, 12).contains('|'))
    }

    // --- key test ---

    @Test fun keyTestNameIsCheckedBeforeItIsLogged() {
        assertEquals("early-1", KeyTestLogic.safeName("early-1"))
        assertEquals("settled", KeyTestLogic.safeName("settled"))
        assertEquals("?", KeyTestLogic.safeName(null))
        assertEquals("?", KeyTestLogic.safeName(""))
        assertEquals("?", KeyTestLogic.safeName("a b"))
        assertEquals("?", KeyTestLogic.safeName("http://x"))
        assertEquals("?", KeyTestLogic.safeName("x".repeat(25)))
    }

    @Test fun scriptExtrasKeepTheirNames() {
        // the device scripts (weak1-autotest.ps1, t320-gpu-sweep.ps1, t322-sport-perf.ps1) send these names
        assertEquals("autotest_home", KeyTestLogic.EXTRA_HOME)
        assertEquals("autotest_tab", KeyTestLogic.EXTRA_TAB)
        assertEquals("autotest_sport", KeyTestLogic.EXTRA_SPORT)
    }

    @Test fun endLineCarriesNameAndTab() {
        assertEquals("KEYTEST-END early-1 tab=0", KeyTestLogic.endLine("early-1", 0))
        val lines = listOf("noise", lc(KeyTestLogic.endLine("early-1", 3)), lc(KeyTestLogic.endLine("settled", 0)), lc(KeyTestLogic.endLine("early-1", 0)))
        assertEquals(0, KeyTestLogic.tabOf("early-1", lines))
        assertEquals(0, KeyTestLogic.tabOf("settled", lines))
        assertNull(KeyTestLogic.tabOf("early-2", lines))
        assertEquals(3, KeyTestLogic.tabOf("early-1", lines.take(2)))
    }

    @Test fun onlyTabZeroIsHome() {
        assertTrue(KeyTestLogic.onHome(0))
        assertFalse(KeyTestLogic.onHome(7))
        assertFalse(KeyTestLogic.onHome(-1))
        assertFalse(KeyTestLogic.onHome(null))
    }
}
