package com.ipvio.stream

import com.ipvio.stream.ListWorkLogic.Interim
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T-280 (ANR 05): the shown list while the filters are re-applied in the background. Parental control must never show an
 * adult title, not even for the moment the background filter of a 60,000-channel list needs.
 */
class ParentalInterimTest {
    private val live = BigLiveList.make()
    private fun adultFilter(l: List<Item>) = l.filterNot { ParentalLogic.isAdult(it.group, it.title) }

    @Test fun table() {
        assertEquals(Interim.CURRENT, ListWorkLogic.interim(sameList = true, upToDate = true, hideAdultNow = true, previousHidAdult = true))
        assertEquals(Interim.EMPTY, ListWorkLogic.interim(sameList = false, upToDate = false, hideAdultNow = false, previousHidAdult = false))
        assertEquals(Interim.EMPTY, ListWorkLogic.interim(sameList = true, upToDate = false, hideAdultNow = true, previousHidAdult = false))
        // parental control switched off: the previous (stricter) list may stay for the moment
        assertEquals(Interim.KEEP_PREVIOUS, ListWorkLogic.interim(sameList = true, upToDate = false, hideAdultNow = false, previousHidAdult = true))
        // broken links or ignored groups changed, parental control unchanged
        assertEquals(Interim.KEEP_PREVIOUS, ListWorkLogic.interim(sameList = true, upToDate = false, hideAdultNow = true, previousHidAdult = true))
        assertEquals(Interim.KEEP_PREVIOUS, ListWorkLogic.interim(sameList = true, upToDate = false, hideAdultNow = false, previousHidAdult = false))
    }

    /** A small model of `PlaylistStore.channels`: what a reader sees before and after the background filter. */
    private class Shown(val raw: List<Item>) {
        var filtered: List<Item> = raw
        var filteredAdult = false
        var hideAdult = false
        var upToDate = true
        fun read(): List<Item> = when (ListWorkLogic.interim(true, upToDate, hideAdult, filteredAdult)) {
            Interim.CURRENT, Interim.KEEP_PREVIOUS -> filtered
            Interim.EMPTY -> emptyList()
        }
        fun backgroundDone(f: (List<Item>) -> List<Item>) { filtered = if (hideAdult) f(raw) else raw; filteredAdult = hideAdult; upToDate = true }
    }

    @Test fun switchingParentalOn_neverShowsAnAdultTitle_thenTheSameListAsBefore() {
        assertTrue(live.any { ParentalLogic.isAdult(it.group, it.title) })
        val s = Shown(live)
        assertEquals(live, s.read())
        s.hideAdult = true; s.upToDate = false              // switched on, background filter still running
        assertTrue(s.read().none { ParentalLogic.isAdult(it.group, it.title) })
        s.backgroundDone(::adultFilter)
        val shown = s.read()
        assertEquals(adultFilter(live), shown)              // the same result as the former synchronous filter
        assertTrue(shown.isNotEmpty() && shown.none { ParentalLogic.isAdult(it.group, it.title) })
    }

    @Test fun switchingParentalOff_keepsTheFilteredList_untilTheFullOneIsReady() {
        val s = Shown(live)
        s.hideAdult = true; s.backgroundDone(::adultFilter)
        val filtered = s.read()
        s.hideAdult = false; s.upToDate = false
        assertTrue(s.read() === filtered)
        s.backgroundDone(::adultFilter)
        assertEquals(live, s.read())
    }
}
