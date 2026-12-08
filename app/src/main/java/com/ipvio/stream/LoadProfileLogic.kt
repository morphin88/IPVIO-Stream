package com.ipvio.stream

import java.util.Locale

/**
 * T-135: where a long load step spends its time on the device. [LoadProfile] (test builds only) samples the stacks of the
 * loading threads; this part counts the frames and makes the Diagnostics lines (numbers and names of code only, nothing of
 * the playlist). Pure logic, no Android.
 *
 * - self: the method on top of the stack (where the processor is), any package (regular expressions, SQLite, the runtime);
 * - app line: the first method of the app from the top, with its line (which app line calls the code that takes the time);
 * - total: every app method on the stack, once per sample (the time inside that method and everything it calls).
 */
object LoadProfileLogic {
    const val APP = "com.ipvio.stream."

    /** "Class.method" (the app's package left out), with ":line" when [line] and known. */
    fun frameName(e: StackTraceElement, line: Boolean = false): String {
        val c = e.className.removePrefix(APP)
        return c + "." + e.methodName + if (line && e.lineNumber > 0) ":" + e.lineNumber else ""
    }

    /** Frame counts of one thread. Used by one thread at a time. */
    class Tally {
        var samples = 0
            private set
        val self = HashMap<String, Int>()
        val appLine = HashMap<String, Int>()
        val total = HashMap<String, Int>()

        /** One sample: the stack of the thread, top first. An empty stack (thread not running yet or ended) is not counted. */
        fun add(stack: Array<StackTraceElement>) {
            if (stack.isEmpty()) return
            samples++
            bump(self, frameName(stack[0]))
            stack.firstOrNull { it.className.startsWith(APP) }?.let { bump(appLine, frameName(it, true)) }
            val seen = HashSet<String>()
            for (e in stack) {
                if (!e.className.startsWith(APP)) continue
                val n = frameName(e)
                if (seen.add(n)) bump(total, n)
            }
        }

        private fun bump(m: HashMap<String, Int>, k: String) { m[k] = (m[k] ?: 0) + 1 }
    }

    /** The [n] largest counts, largest first (equal counts by name). */
    fun top(m: Map<String, Int>, n: Int): List<Pair<String, Int>> =
        m.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).take(n).map { it.key to it.value }

    fun pct(k: Int, of: Int): String = if (of <= 0) "0" else String.format(Locale.ROOT, "%.1f", 100.0 * k / of)

    /**
     * Diagnostics lines of one thread's [t]: a head line, then the top [nSelf] self frames, [nApp] app lines and [nTotal]
     * app methods, one per line (the log keeps 160 characters of a line).
     */
    fun lines(phase: String, thread: String, t: Tally, everyMs: Long, nSelf: Int, nApp: Int, nTotal: Int): List<String> {
        val out = ArrayList<String>()
        out.add("Profile $phase, $thread: ${t.samples} samples every $everyMs ms")
        if (t.samples == 0) return out
        for ((k, v) in top(t.self, nSelf)) out.add("Profile $phase, $thread, self ${pct(v, t.samples)} %: $k")
        for ((k, v) in top(t.appLine, nApp)) out.add("Profile $phase, $thread, app line ${pct(v, t.samples)} %: $k")
        for ((k, v) in top(t.total, nTotal)) out.add("Profile $phase, $thread, total ${pct(v, t.samples)} %: $k")
        return out
    }

    /** Counters of the process at one moment ([LoadProfile.snap]); -1 = not available on this device. */
    class Snap(
        val wallMs: Long, val cpuMs: Long, val threadCpuMs: Long,
        val gcCount: Long, val gcMs: Long, val blockingCount: Long, val blockingMs: Long,
        val allocatedBytes: Long, val heapUsed: Long, val heapMax: Long
    )

    private fun s(ms: Long): String = if (ms < 0) "?" else String.format(Locale.ROOT, "%.1f", ms / 1000.0)
    private fun d(a: Long, b: Long): Long = if (a < 0 || b < 0) -1 else b - a
    private fun n(v: Long): String = if (v < 0) "?" else v.toString()
    private fun mb(bytes: Long): String = if (bytes < 0) "?" else (bytes / 1_000_000).toString()

    /**
     * Two lines for a step from [a] to [b]: time and processor time (all threads of the app; the loading thread, when [a]
     * and [b] were taken on the same thread), then the runtime's garbage collection and the memory.
     */
    fun statsLines(phase: String, a: Snap, b: Snap, sameThread: Boolean): List<String> = listOf(
        "Load stats $phase: wall ${s(d(a.wallMs, b.wallMs))} s, app CPU ${s(d(a.cpuMs, b.cpuMs))} s, " +
            "loading thread CPU ${if (sameThread) s(d(a.threadCpuMs, b.threadCpuMs)) else "?"} s",
        "Load stats $phase memory: GC ${n(d(a.gcCount, b.gcCount))} times ${s(d(a.gcMs, b.gcMs))} s, " +
            "blocking GC ${n(d(a.blockingCount, b.blockingCount))} times ${s(d(a.blockingMs, b.blockingMs))} s, " +
            "allocated ${mb(d(a.allocatedBytes, b.allocatedBytes))} MB, heap ${mb(b.heapUsed)} of ${mb(b.heapMax)} MB"
    )

    /** The profile's own cost: time spent taking and counting the samples. */
    fun costLine(phase: String, ms: Long): String = "Profile $phase: taking the samples took ${s(ms)} s"

    /** One line for the reader thread of a parse ([LinePump.Stats]). */
    fun pumpLine(phase: String, readerCpuMs: Long, readerWaitMs: Long, parserWaitMs: Long, tailMs: Long): String =
        "Load stats $phase reader: CPU ${s(readerCpuMs)} s, waited for the parser ${s(readerWaitMs)} s; " +
            "parser waited for lines ${s(parserWaitMs)} s, after the last line ${s(tailMs)} s"
}
