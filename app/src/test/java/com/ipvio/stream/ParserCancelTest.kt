package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-572 (S5-14): a large file without entries (for example a web page) can be cancelled while it is read. */
class ParserCancelTest {
    private class Stop : RuntimeException()

    /** [n] lines of [line]; counts how many were taken. */
    private class Lines(val n: Int, val line: String) {
        var taken = 0
        fun seq(): Sequence<String> = generateSequence { if (taken < n) line.also { taken++ } else null }
    }

    @Test fun fileWithoutEntriesStopsSoon() {
        for (line in listOf("<div>text</div>", "", "# comment", "#EXTINF:-1,Name without address", "#EXTGRP:x")) {
            val l = Lines(500_000, line)
            try {
                M3uParser.parseLines(l.seq(), check = { throw Stop() })
                throw AssertionError("not stopped: '$line'")
            } catch (e: Stop) { }
            assertTrue("'$line' after ${l.taken} lines", l.taken <= M3uParser.CHECK_LINES)
        }
    }

    @Test fun theQuickPassesStopToo() {
        val text = "<div>\n".repeat(100_000)
        for (read in listOf<(() -> Unit) -> Unit>({ c -> M3uParser.scanStream(text.reader(), c) }, { c -> M3uParser.scanCategories(text.reader(), c) })) {
            var stopped = false
            try { read { throw Stop() } } catch (e: Stop) { stopped = true }
            assertTrue(stopped)
        }
    }

    /** A list as it normally looks is checked every 2,000 entries, no more often, also with several tag lines per entry. */
    @Test fun ordinaryListIsCheckedAsOftenAsBefore() {
        for (tags in 0..7) {
            val entry = List(tags) { "#EXTVLCOPT:network-caching=$it" }
            val lines = (0 until 20_000).asSequence().flatMap { listOf("#EXTINF:-1,Channel $it") + entry + "http://h/live/u/p/$it.ts" }
            var checks = 0
            M3uParser.parseLines(lines, check = { checks++ })
            assertEquals("$tags tag lines", 10, checks)
        }
    }
}
