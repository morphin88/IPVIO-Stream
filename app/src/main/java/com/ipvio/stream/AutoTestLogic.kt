package com.ipvio.stream

/**
 * T-110: evaluation of the automatic device test of the test build ([AutoTest]). Pure logic, no Android imports
 * (`AutoTestLogicTest`). Works on the lines of Settings > Diagnostics > Log (numbers only, never an address).
 */
object AutoTestLogic {
    /** One result line of the report. */
    class Check(val name: String, val ok: Boolean, val detail: String = "")

    /** The log lines written at or after [from] (epoch ms), text only. */
    fun since(history: List<Pair<Long, String>>, from: Long): List<String> = history.filter { it.first >= from }.map { it.second }

    /** First load of a playlist in the database mode (test build forces it). */
    fun firstLoadChecks(lines: List<String>): List<Check> = listOf(
        Check("add: database mode used", lines.any { it.startsWith("Database mode (test build):") || it.startsWith("Database mode:") && "titles in memory" in it }),
        Check("add: no load failure", lines.none { it.startsWith("load failed") }, lines.firstOrNull { it.startsWith("load failed") } ?: ""),
        Check("add: not stopped for memory", lines.none { "load stopped" in it }, lines.firstOrNull { "load stopped" in it } ?: "")
    )

    /** A reload of the shown playlist (B-062): one read, never stopped, window from the new database with the whole budget. */
    fun reloadChecks(lines: List<String>): List<Check> {
        val slim = lines.count { it.startsWith("Database mode: memory keeps") }
        val window = lines.firstOrNull { "read from the new database" in it }
        // T-303: a reload that downloads the same list is skipped (no parse, no new database): nothing is slimmed and no window is read
        val unchanged = lines.firstOrNull { "list unchanged since the last load" in it }
        if (unchanged != null) return listOf(
            Check("reload: unchanged list skipped (T-303), nothing slimmed", slim == 0, "$slim times"),
            Check("reload: not stopped for memory", lines.none { "load stopped" in it }, lines.firstOrNull { "load stopped" in it } ?: ""),
            Check("reload: no load failure", lines.none { it.startsWith("load failed") }, lines.firstOrNull { it.startsWith("load failed") } ?: "")
        )
        return listOf(
            Check("reload: list slimmed once (one read)", slim == 1, "$slim times"),
            Check("reload: not stopped for memory", lines.none { "load stopped" in it }, lines.firstOrNull { "load stopped" in it } ?: ""),
            Check("reload: no load failure", lines.none { it.startsWith("load failed") }, lines.firstOrNull { it.startsWith("load failed") } ?: ""),
            Check("reload: window read from the new database", window != null, window ?: "no window line"),
            Check("reload: whole budget (no quarter)", window != null && "quarter budget" !in window, window ?: "")
        )
    }

    /** The start after a load (B-059): no new download of the playlist. */
    fun restartChecks(lines: List<String>): List<Check> {
        val dl = lines.firstOrNull { it.startsWith("download:") }
        return listOf(Check("restart: no new download", dl == null, dl ?: ""))
    }

    /** Was the guide freed during the reload (F37)? Only information: the guide must come back either way. */
    fun guideFreed(lines: List<String>): Boolean = lines.any { it.startsWith("Database mode: TV guide freed") }

    /** Plain-text report: a summary line, the checks, then [extra] lines (status and log). */
    fun report(title: String, checks: List<Check>, extra: List<String>): String {
        val failed = checks.count { !it.ok }
        val sb = StringBuilder()
        sb.append(title).append('\n')
        sb.append(if (failed == 0) "RESULT: PASS (${checks.size} checks)" else "RESULT: FAIL ($failed of ${checks.size} checks failed)").append('\n')
        for (c in checks) {
            sb.append(if (c.ok) "  ok    " else "  FAIL  ").append(c.name)
            if (c.detail.isNotEmpty()) sb.append(" — ").append(c.detail.take(240))
            sb.append('\n')
        }
        for (l in extra) sb.append(l).append('\n')
        return sb.toString()
    }

    // ---- T-312: honest numbers in the automatic test ----

    /** Longest wait of the database read tests for the end of an automatic test phase (a hung phase cannot hide them for good). */
    const val READ_TEST_WAIT_MAX_MS = 120 * 60_000L

    /**
     * T-312: the load profile takes stack samples only outside the automatic test. In the weak1 run the sampling took 651 s of a
     * 2,432 s parse; the counters (time, CPU, GC, heap) are cheap and stay.
     */
    fun sampleStacks(autoTestRunning: Boolean): Boolean = !autoTestRunning

    /**
     * T-312: the database read tests ("Database read test", "Database live test", "Search keys test") wait while an automatic
     * test phase runs (in the weak1 run the live test alone took 75 s next to the start), but at most [READ_TEST_WAIT_MAX_MS].
     */
    fun readTestsWait(autoTestRunning: Boolean, waitedMs: Long): Boolean = autoTestRunning && waitedMs < READ_TEST_WAIT_MAX_MS
}
