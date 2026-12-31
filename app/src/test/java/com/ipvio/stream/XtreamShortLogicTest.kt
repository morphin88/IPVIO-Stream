package com.ipvio.stream

import com.ipvio.stream.XtreamShortLogic.Verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-730: a much too short answer of an Xtream API is noticed; empty categories of a provider are not taken for one. */
class XtreamShortLogicTest {
    private fun ids(n: Int) = (1..n).map { it.toString() }.toCollection(LinkedHashSet())

    @Test fun missingOnlyWhenLessThanHalfArrived() {
        assertEquals(emptyList<String>(), XtreamShortLogic.missing(ids(10), ids(5)))
        assertEquals(6, XtreamShortLogic.missing(ids(10), ids(4)).size)
        assertEquals(10, XtreamShortLogic.missing(ids(10), emptySet()).size)
    }

    @Test fun fewCategoriesDecideNothing() {
        assertTrue(XtreamShortLogic.missing(ids(4), emptySet()).isEmpty())
    }

    @Test fun entriesOfUnknownCategoriesDoNotCount() {
        assertEquals(10, XtreamShortLogic.missing(ids(10), setOf("900", "901", "902", "903", "904", "905")).size)
    }

    @Test fun emptyCategoriesAreCompleteAfterThreeRequests() {
        val asked = ArrayList<String>()
        assertEquals(Verdict.COMPLETE, XtreamShortLogic.fill(ids(100).toList(), false) { asked.add(it); 0 })
        assertEquals(listOf("1", "51", "100"), asked)
    }

    @Test fun shortListIsFilledCategoryByCategory() {
        val asked = HashSet<String>()
        assertEquals(Verdict.COMPLETE, XtreamShortLogic.fill(ids(100).toList(), false) { asked.add(it); 7 })
        assertEquals(ids(100), asked)
    }

    @Test fun probeStopsAtTheFirstEntries() {
        var n = 0
        assertEquals(Verdict.SHORT, XtreamShortLogic.fill(ids(100).toList(), true) { n++; if (n == 2) 5 else 0 })
        assertEquals(2, n)
    }

    @Test fun noAnswerIsUnknown() {
        var n = 0
        assertEquals(Verdict.UNKNOWN, XtreamShortLogic.fill(ids(100).toList(), false) { n++; null })
        assertEquals(3, n)
        assertEquals(Verdict.UNKNOWN, XtreamShortLogic.fill(ids(100).toList(), false) { if (it == "1") null else 0 })
    }

    @Test fun answersThatStopLaterLeaveTheListShort() {
        var n = 0
        assertEquals(Verdict.SHORT, XtreamShortLogic.fill(ids(100).toList(), false) { if (++n <= 10) 5 else null })
        assertEquals(13, n)
    }

    @Test fun requestsAreLimited() {
        var n = 0
        assertEquals(Verdict.SHORT, XtreamShortLogic.fill(ids(500).toList(), false) { n++; 1 })
        assertEquals(XtreamShortLogic.MAX_ASK, n)
    }

    @Test fun nothingMissingAsksNothing() {
        assertEquals(Verdict.COMPLETE, XtreamShortLogic.fill(emptyList(), false) { throw AssertionError("no request expected") })
    }

    @Test fun orderKeepsEveryCategoryOnce() {
        for (n in 1..8) assertEquals(ids(n), XtreamShortLogic.order(ids(n).toList()).also { assertFalse(it.size != n) }.toSet())
    }
}
