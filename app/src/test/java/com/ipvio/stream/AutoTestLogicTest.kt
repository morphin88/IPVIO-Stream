package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-110: evaluation of the automatic device test, on log lines taken from the maintainer's runs of 2026-12-03. */
class AutoTestLogicTest {
    private fun ok(cs: List<AutoTestLogic.Check>) = cs.all { it.ok }

    @Test
    fun goodReloadPasses() {
        val lines = listOf(
            "download: bytes=562474228 sized=false tailCut=false",
            "Database mode: memory keeps 56607 titles (live channels and your titles) while the playlist is read again",
            "Database mode: memory tight while reading (heap 201 of 268 MB), episodes moved to storage, load goes on",
            "Database mode: window of 110000 titles read from the new database in 9000 ms (a list was shown while reading)"
        )
        assertTrue(ok(AutoTestLogic.reloadChecks(lines)))
    }

    @Test
    fun reloadOfRun817Fails() {
        val lines = listOf(
            "Database mode: memory keeps 56607 titles (live channels and your titles) while the playlist is read again",
            "Database mode: memory tight while reading (heap 206 of 268 MB, 0 titles in memory, 56607 live), window at its minimum, load stopped",
            "Database mode: memory tight with every language, database written with the shown languages",
            "Database mode: memory keeps 56607 titles (live channels and your titles) while the playlist is read again",
            "Database mode: window of 83487 titles read from the new database in 18561 ms (a list was shown while reading)"
        )
        val c = AutoTestLogic.reloadChecks(lines)
        assertFalse(c.first { it.name.startsWith("reload: list slimmed once") }.ok)
        assertFalse(c.first { it.name == "reload: not stopped for memory" }.ok)
    }

    @Test
    fun quarterBudgetFails() {
        val lines = listOf(
            "Database mode: memory keeps 56607 titles (live channels and your titles) while the playlist is read again",
            "Database mode: window of 83487 titles read from the new database in 21323 ms (a list was shown while reading, memory tight: quarter budget)"
        )
        val c = AutoTestLogic.reloadChecks(lines)
        assertEquals(listOf("reload: whole budget (no quarter)"), c.filter { !it.ok }.map { it.name })
    }

    @Test
    fun restartWithDownloadFails() {
        assertTrue(ok(AutoTestLogic.restartChecks(listOf("Speed S1: app start to first titles 2000 ms, 110727 titles"))))
        assertFalse(ok(AutoTestLogic.restartChecks(listOf("download: bytes=562474228 sized=false tailCut=false"))))
    }

    @Test
    fun firstLoadAndReport() {
        val lines = listOf("Database mode (test build): 56607 live, 187042 movies, 53635 series; 110727 titles in memory (41.3 MB of 165.2 MB budget), 186557 only in the database")
        assertTrue(ok(AutoTestLogic.firstLoadChecks(lines)))
        assertFalse(ok(AutoTestLogic.firstLoadChecks(lines + "load failed: ParseStop")))
        val r = AutoTestLogic.report("T", listOf(AutoTestLogic.Check("a", true), AutoTestLogic.Check("b", false, "why")), listOf("x"))
        assertTrue(r.contains("RESULT: FAIL (1 of 2 checks failed)") && r.contains("  FAIL  b — why") && r.endsWith("x\n"))
        assertTrue(AutoTestLogic.since(listOf(1L to "a", 5L to "b"), 5L) == listOf("b"))
        assertTrue(AutoTestLogic.guideFreed(listOf("Database mode: TV guide freed from memory while reading (1 channels, 2 shows), read again after the load")))
    }

    @Test fun unchangedReloadIsSkippedAndPasses() {
        val c = AutoTestLogic.reloadChecks(listOf("host: list unchanged since the last load, parse and database write skipped"))
        assertTrue(c.all { it.ok })
        assertTrue(c.any { it.name.startsWith("reload: unchanged list skipped") })
    }

    @Test fun unchangedReloadThatStillSlimsFails() {
        val c = AutoTestLogic.reloadChecks(listOf("list unchanged since the last load", "Database mode: memory keeps 5 titles"))
        assertFalse(c.first { it.name.startsWith("reload: unchanged list skipped") }.ok)
    }

    @Test
    fun stackSamplesOnlyOutsideTheAutomaticTest() {
        assertFalse(AutoTestLogic.sampleStacks(autoTestRunning = true))
        assertTrue(AutoTestLogic.sampleStacks(autoTestRunning = false))
    }

    @Test
    fun readTestsWaitForThePhaseButNotForever() {
        assertFalse(AutoTestLogic.readTestsWait(autoTestRunning = false, waitedMs = 0L))
        assertTrue(AutoTestLogic.readTestsWait(autoTestRunning = true, waitedMs = 0L))
        assertTrue(AutoTestLogic.readTestsWait(autoTestRunning = true, waitedMs = AutoTestLogic.READ_TEST_WAIT_MAX_MS - 5_000L))
        assertFalse(AutoTestLogic.readTestsWait(autoTestRunning = true, waitedMs = AutoTestLogic.READ_TEST_WAIT_MAX_MS))
    }
}
