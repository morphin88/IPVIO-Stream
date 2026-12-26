package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-563: a started title that is not in the in-memory list is recognised as private by its category. */
class StartedTitlesLogicTest {
    private fun item(id: String, kind: Kind, group: String, title: String = "T$id") = Item(id, kind, title, null, "u$id", null, group)

    private val keys = setOf(PrivateLogic.key(Kind.MOVIE, "Secret"))

    @Test fun titleOutsideTheWindowIsPrivateByItsCategory() {
        val window = listOf(item("1", Kind.MOVIE, "Drama"))
        val fromDatabase = item("2", Kind.MOVIE, "Secret")
        // what the id list knew before: only the titles in memory
        assertFalse("2" in PrivateLogic.ids(window, keys, false))
        val s = StartedTitles()
        s.note(fromDatabase)
        assertTrue(s.isPrivate("2", keys, false))
    }

    @Test fun otherKindOtherCategoryAndUnknownTitlesAreNotPrivate() {
        val s = StartedTitles()
        s.note(item("1", Kind.MOVIE, "Drama"))
        s.note(item("2", Kind.SERIES, "Secret"))
        for (id in listOf("1", "2", "never started")) assertFalse(s.isPrivate(id, keys, false))
    }

    @Test fun theCategoriesOfTheMomentCount() {
        val s = StartedTitles()
        s.note(item("1", Kind.MOVIE, "Secret"))
        assertFalse(s.isPrivate("1", emptySet(), false))   // not private yet
        assertTrue(s.isPrivate("1", keys, false))          // made private while it plays
        assertFalse(s.isPrivate("1", emptySet(), false))   // and no longer private
    }

    @Test fun flaggedTitlesCountOnlyWithTheOption() {
        val s = StartedTitles()
        s.note(item("1", Kind.MOVIE, "DE| FSK 18"))
        assertTrue(s.isPrivate("1", emptySet(), true))
        assertFalse(s.isPrivate("1", emptySet(), false))
        assertFalse(s.isPrivate("1", keys, false))
    }

    @Test fun onlyTheLastTitlesAreKept() {
        val s = StartedTitles(max = 3)
        for (n in 1..5) s.note(item("$n", Kind.MOVIE, "Secret"))
        assertEquals(listOf("3", "4", "5"), (1..5).map { "$it" }.filter { s.isPrivate(it, keys, false) })
        // the title that still plays (asked every few seconds) is not dropped by newer ones
        s.isPrivate("3", keys, false)
        s.note(item("6", Kind.MOVIE, "Secret"))
        assertTrue(s.isPrivate("3", keys, false))
        assertFalse(s.isPrivate("4", keys, false))
    }
}
