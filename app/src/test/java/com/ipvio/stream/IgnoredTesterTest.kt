package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-549 (S10-11): the test for ignored categories and bundles, one title at a time, gives the result of the test per title. */
class IgnoredTesterTest {
    private val titles: List<Item> = BigLiveList.make().mapIndexed { n, i ->
        when (n % 5) {
            1 -> i.copy(kind = Kind.MOVIE)
            2 -> i.copy(kind = Kind.MOVIE, group = "Cinema", title = (if (n % 2 == 0) "TR | " else "[EN] ") + i.title)
            3 -> i.copy(kind = Kind.SERIES, group = "Serien [DE]")
            4 -> i.copy(kind = Kind.SERIES, group = "", title = i.title + " (FR)")
            else -> i
        }
    }

    /** The rule per title, written out from the keys. */
    private fun ignored(keys: Set<String>, i: Item): Boolean {
        val t = IgnoredGroups.tagOf(i)
        return IgnoredGroups.groupKey(i.kind, i.group) in keys || (t.isNotEmpty() && IgnoredGroups.bundleKey(i.kind, t) in keys)
    }

    @Test fun sameResultAsTheRulePerTitle() {
        val choices = listOf(
            emptySet(),
            setOf("g:LIVE|DE| SPORT", "g:MOVIE|Cinema"),
            setOf("t:LIVE|DE", "t:MOVIE|TR"),
            setOf("t:SERIES|FR", "t:MOVIE|EN", "g:LIVE|EN| Music", "g:SERIES|")
        )
        for (keys in choices) {
            val t = IgnoredGroups.tester(keys)
            val want = titles.filterNot { ignored(keys, it) }
            assertEquals(want, titles.filterNot(t))
            assertEquals(want, titles.filterNot(t))   // the remembered categories give the same again
            assertTrue(want.isNotEmpty() && (keys.isEmpty() || want.size < titles.size))
        }
    }
}
