package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CacheStartLogicTest {
    @Test fun setIsSortedAndCut() {
        assertEquals("[a,b]", CacheStartLogic.fmtSet(setOf("b", "a")))
        assertEquals("[]", CacheStartLogic.fmtSet(emptySet()))
        val big = (1..15).map { "t%02d".format(it) }.toSet()
        assertTrue(CacheStartLogic.fmtSet(big).endsWith(",+3]"))
    }

    @Test fun contextNamesEverySetting() {
        val s = CacheStartLogic.context(2, true, false, setOf("de"), true, false, 0)
        assertEquals("refreshMode=2 skipDownload=true dbMode=false listMode=0 contentChoice=true mergeSeasons=false hidden=[de]", s)
    }

    @Test fun mismatchShowsBothSides() {
        val s = CacheStartLogic.hiddenMismatch(setOf("de"), setOf("de", "MERGE"))
        assertTrue(s.contains("onlyStored=[]"))
        assertTrue(s.contains("onlyWanted=[MERGE]"))
    }

    @Test fun mismatchWithoutStoredSet() {
        assertTrue(CacheStartLogic.hiddenMismatch(null, setOf("x")).contains("old version"))
    }

    @Test fun missLine() {
        assertEquals("Start: stored list not used from cache (no cache file)", CacheStartLogic.miss(CacheStartLogic.NO_FILE))
        assertEquals("Start: stored list not used from cache (x): d", CacheStartLogic.miss("x", "d"))
    }
}
