package com.ipvio.stream

/**
 * T-319: result files of the automatic device test ([AutoTest]) as logcat lines, so the PC script gets them on every device even
 * when it cannot read the app's folder on shared storage (Fire OS, 16 Dec 2026). Pure logic, no Android imports (`AutoLogLogicTest`).
 * Test builds only; the PowerShell script `tools/device-test/weak1-autotest.ps1` mirrors the format and the reassembly rule.
 *
 * One message (logcat tag `IPVIO-AUTO`):
 * `AUTO1|<mode>|<id>|<name>|<seq>/<total>|<payload>`
 * - `mode`: `W` = the file is replaced (result, `.done` marker, live dump), `A` = the text is appended (progress lines).
 * - `id`: one per write, unique across app restarts (time in base 36 plus a counter); all chunks of one write share it.
 * - `name`: the file name, e.g. `autotest-b.txt`; no `|` in it.
 * - `seq/total`: chunk number from 1 and the chunk count.
 * - `payload`: the text, escaped to plain ASCII on one line: `\\` backslash, `\n`, `\r`, `\t`, `\p` for `|`, `\uXXXX` for every
 *   other character outside 32..126. At most [MAX_CHUNK] characters, an escape sequence is never cut.
 *
 * Reassembly rule ([reassemble], same in the script): chunks of one (name, id) form a group. A group is complete when every
 * number from 1 to total is there (a repeated number is ignored; a chunk that disagrees with its group's total or mode drops the group unless it was complete already). For mode `W` the
 * text of the complete group that completed last wins; for mode `A` the texts of all complete groups are joined in the order
 * they completed. A write whose chunks were lost is ignored; the earlier complete write stays.
 *
 * Numbers and log lines only: [scrub] replaces every web address in a text before it is logged (CLAUDE.md section 10).
 */
object AutoLogLogic {
    const val PREFIX = "AUTO1"
    const val MAX_CHUNK = 3_000

    /** A chunk as parsed from a message. */
    class Chunk(val mode: Char, val id: String, val name: String, val seq: Int, val total: Int, val payload: String)

    /** Replaces web addresses (also with a login in the query) by `<address>`. */
    fun scrub(text: String): String = ADDRESS.replace(text, "<address>")
    private val ADDRESS = Regex("""(?i)\b[a-z][a-z0-9+.-]*://[^\s"'<>)\]]+""")

    /** Unique per write: [nowMs] in base 36, a dot and [counter]. */
    fun newId(nowMs: Long, counter: Int): String = java.lang.Long.toString(nowMs, 36) + "." + counter

    /** One character as it appears in the payload (one token: a chunk never ends inside it). */
    private fun token(ch: Char): String = when {
        ch == '\\' -> "\\\\"
        ch == '\n' -> "\\n"
        ch == '\r' -> "\\r"
        ch == '\t' -> "\\t"
        ch == '|' -> "\\p"
        ch.code in 32..126 -> ch.toString()
        else -> "\\u" + String.format("%04x", ch.code)
    }

    fun escape(s: String): String {
        val sb = StringBuilder(s.length + 16)
        for (ch in s) sb.append(token(ch))
        return sb.toString()
    }

    fun unescape(s: String): String {
        val sb = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch != '\\' || i + 1 >= s.length) { sb.append(ch); i++; continue }
            when (val n = s[i + 1]) {
                '\\' -> { sb.append('\\'); i += 2 }
                'n' -> { sb.append('\n'); i += 2 }
                'r' -> { sb.append('\r'); i += 2 }
                't' -> { sb.append('\t'); i += 2 }
                'p' -> { sb.append('|'); i += 2 }
                'u' -> {
                    val code = if (i + 6 <= s.length) s.substring(i + 2, i + 6).toIntOrNull(16) else null
                    if (code != null) { sb.append(code.toChar()); i += 6 } else { sb.append(ch).append(n); i += 2 }
                }
                else -> { sb.append(ch).append(n); i += 2 }
            }
        }
        return sb.toString()
    }

    /** The messages of one write: [text] is scrubbed, escaped and cut into chunks of at most [MAX_CHUNK] payload characters. */
    fun messages(mode: Char, id: String, name: String, text: String): List<String> {
        val parts = ArrayList<String>()
        val cur = StringBuilder()
        for (ch in scrub(text)) {
            val t = token(ch)
            if (cur.length + t.length > MAX_CHUNK) { parts.add(cur.toString()); cur.setLength(0) }
            cur.append(t)
        }
        if (cur.isNotEmpty() || parts.isEmpty()) parts.add(cur.toString())
        return parts.mapIndexed { i, p -> "$PREFIX|$mode|$id|$name|${i + 1}/${parts.size}|$p" }
    }

    /** The chunk in [line] (a whole logcat line, with or without its prefix), or null when it holds none. */
    fun parse(line: String): Chunk? {
        val at = line.indexOf("$PREFIX|")
        if (at < 0) return null
        val f = line.substring(at).trimEnd('\r', '\n').split("|", limit = 6)
        if (f.size < 6 || f[0] != PREFIX || f[1].length != 1 || (f[1][0] != 'W' && f[1][0] != 'A')) return null
        val st = f[4].split("/")
        if (st.size != 2) return null
        val seq = st[0].toIntOrNull() ?: return null
        val total = st[1].toIntOrNull() ?: return null
        if (f[2].isEmpty() || f[3].isEmpty() || seq < 1 || total < 1 || seq > total) return null
        return Chunk(f[1][0], f[2], f[3], seq, total, f[5])
    }

    /** File name to text of every file the [lines] (logcat lines, in order) hold completely. See the class comment for the rule. */
    fun reassemble(lines: List<String>): Map<String, String> {
        class Group(val mode: Char, val name: String, val total: Int) {
            val parts = HashMap<Int, String>()
            var bad = false
            var completedAt = -1
        }
        val groups = LinkedHashMap<String, Group>()
        for ((index, line) in lines.withIndex()) {
            val c = parse(line) ?: continue
            val g = groups.getOrPut(c.name + "|" + c.id) { Group(c.mode, c.name, c.total) }
            if (g.bad || g.completedAt >= 0) continue
            if (g.total != c.total || g.mode != c.mode) { g.bad = true; continue }
            if (g.parts.containsKey(c.seq)) continue
            g.parts[c.seq] = c.payload
            if (g.parts.size == g.total) g.completedAt = index
        }
        val done = groups.values.filter { !it.bad && it.completedAt >= 0 }.sortedBy { it.completedAt }
        val result = LinkedHashMap<String, String>()
        for (g in done) {
            val text = unescape((1..g.total).joinToString("") { g.parts[it] ?: "" })
            result[g.name] = if (g.mode == 'A') (result[g.name] ?: "") + text else text
        }
        return result
    }
}

/**
 * T-319: the key test of the device script keeps the app on Home. Test builds only (`TestBuildLogic`): the script sends
 * `am start --activity-single-top --ez autotest_home true` before each key test and every 15 s during it, and
 * `--es autotest_tab <test name>` when the key test ends. Pure logic (`AutoLogLogicTest`).
 */
object KeyTestLogic {
    const val EXTRA_HOME = "autotest_home"
    const val EXTRA_TAB = "autotest_tab"
    /** T-322: open the Sports Hub (script `t322-sport-perf.ps1`, measurement of the Overview wait). */
    const val EXTRA_SPORT = "autotest_sport"
    /** T-342b: open the n-th live channel of the list (n from 1) through the same path as OK on a channel (script `t342b-channel-open.ps1`). */
    const val EXTRA_OPEN = "autotest_open"

    /** Index in a list of [size] channels for the 1-based [n] of [EXTRA_OPEN]; wraps around, -1 for an empty list or n < 1. */
    fun openIndex(n: Int, size: Int): Int = if (size <= 0 || n < 1) -1 else (n - 1) % size

    /** [android.content.Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY]: set by the system when an app is started again from Recents / the apps row. */
    const val FLAG_FROM_HISTORY = 0x00100000

    /**
     * T-341: whether `onCreate` may act on the test extras of its intent. After the system ended the process, or when the app is
     * opened again from Recents, the system hands the task's first intent back, with the test extras of the last script start
     * (for example `autotest_sport`), so the app opened the Sports Hub after every restart. A restored instance
     * ([hasSavedState]) or a start from history never counts as a new script start; `onNewIntent` is unaffected.
     */
    fun honourOnCreate(flags: Int, hasSavedState: Boolean): Boolean = !hasSavedState && (flags and FLAG_FROM_HISTORY) == 0

    /** The key test name from the script ("early-1", "settled"): letters, digits, `-` and `_`, at most 24 characters; else "?". */
    fun safeName(raw: String?): String = if (raw != null && NAME.matches(raw)) raw else "?"
    private val NAME = Regex("[A-Za-z0-9_-]{1,24}")

    /** The line the app writes (log and Diagnostics) when a key test ends; [tab] is the tab shown, 0 = Home. */
    fun endLine(name: String, tab: Int): String = "KEYTEST-END $name tab=$tab"

    /** The tab number in an end line of [name] (the last one in [lines]), or null when there is none. */
    fun tabOf(name: String, lines: List<String>): Int? {
        val re = Regex("KEYTEST-END " + Regex.escape(name) + " tab=(-?\\d+)")
        return lines.mapNotNull { re.find(it)?.groupValues?.get(1)?.toIntOrNull() }.lastOrNull()
    }

    fun onHome(tab: Int?): Boolean = tab == 0
}
