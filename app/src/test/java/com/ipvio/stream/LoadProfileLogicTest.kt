package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-135: counting of the load profile's stack samples and its Diagnostics lines (numbers and code names only). */
class LoadProfileLogicTest {
    private fun f(cls: String, m: String, line: Int = 10) = StackTraceElement(cls, m, "F.kt", line)

    @Test
    fun samplesAreCountedBySelfAppLineAndTotal() {
        val t = LoadProfileLogic.Tally()
        val regex = arrayOf(f("java.util.regex.Matcher", "find"), f("com.ipvio.stream.M3uParser", "seMatch", 46),
            f("com.ipvio.stream.M3uParser", "classify"), f("com.ipvio.stream.M3uParser", "parseLines"))
        val sql = arrayOf(f("android.database.sqlite.SQLiteConnection", "nativeExecute"), f("com.ipvio.stream.CatalogWriter", "write", 120),
            f("com.ipvio.stream.M3uParser", "parseLines"))
        // a recursive app method counts once per sample in the total
        val rec = arrayOf(f("com.ipvio.stream.M3uParser", "parseLines"), f("com.ipvio.stream.M3uParser", "parseLines"))
        repeat(3) { t.add(regex) }
        t.add(sql)
        t.add(rec)
        t.add(emptyArray())   // not counted
        assertEquals(5, t.samples)
        assertEquals(3, t.self["java.util.regex.Matcher.find"])
        assertEquals(3, t.appLine["M3uParser.seMatch:46"])
        assertEquals(1, t.appLine["CatalogWriter.write:120"])
        assertEquals(5, t.total["M3uParser.parseLines"])
        assertEquals(3, t.total["M3uParser.classify"])
        val lines = LoadProfileLogic.lines("parse", "loading thread", t, 20, 2, 1, 2)
        assertEquals("Profile parse, loading thread: 5 samples every 20 ms", lines[0])
        assertEquals("Profile parse, loading thread, self 60.0 %: java.util.regex.Matcher.find", lines[1])
        assertEquals("Profile parse, loading thread, app line 60.0 %: M3uParser.seMatch:46", lines[3])
        assertEquals("Profile parse, loading thread, total 100.0 %: M3uParser.parseLines", lines[4])
        assertEquals(6, lines.size)
        assertTrue(lines.all { it.length <= 160 })
    }

    @Test
    fun statsLinesGiveTheDifferencesAndUnknownValues() {
        val a = LoadProfileLogic.Snap(1_000, 5_000, 100, 10, 2_000, 1, 50, 1_000_000_000, 0, 0)
        val b = LoadProfileLogic.Snap(253_000, 405_000, 220_100, 1_244, 47_600, 13, 3_450, 5_567_000_000, 250_000_000, 384_000_000)
        val l = LoadProfileLogic.statsLines("parse", a, b, sameThread = true)
        assertEquals("Load stats parse: wall 252.0 s, app CPU 400.0 s, loading thread CPU 220.0 s", l[0])
        assertEquals("Load stats parse memory: GC 1234 times 45.6 s, blocking GC 12 times 3.4 s, allocated 4567 MB, heap 250 of 384 MB", l[1])
        val unknown = LoadProfileLogic.Snap(1_000, -1, 0, -1, -1, -1, -1, -1, 0, 0)
        val u = LoadProfileLogic.statsLines("database", unknown, b, sameThread = false)
        assertEquals("Load stats database: wall 252.0 s, app CPU ? s, loading thread CPU ? s", u[0])
        assertTrue(u[1].startsWith("Load stats database memory: GC ? times ? s, blocking GC ? times ? s, allocated ? MB"))
        assertEquals("Load stats parse reader: CPU 61.2 s, waited for the parser 180.0 s; parser waited for lines 2.5 s, after the last line 30.0 s",
            LoadProfileLogic.pumpLine("parse", 61_200, 180_000, 2_500, 30_000))
        assertEquals("Profile parse: taking the samples took 4.3 s", LoadProfileLogic.costLine("parse", 4_321))
        assertTrue((l + u).all { it.length <= 160 })
    }
}
