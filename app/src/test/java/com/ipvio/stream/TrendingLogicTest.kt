package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrendingLogicTest {
    private val day = 24L * 60 * 60 * 1000

    @Test
    fun storedListIsReadBackUnchanged() {
        val t = setOf("dune", "theoffice", "zipwire")
        assertEquals(1234L to t, TrendingLogic.decode(TrendingLogic.encode(1234L, t)))
    }

    @Test
    fun damagedOrOtherVersionFilesAreNotUsed() {
        assertNull(TrendingLogic.decode(""))
        assertNull(TrendingLogic.decode("trending-v2\t1\ndune\n"))
        assertNull(TrendingLogic.decode("trending-v1\tabc\ndune\n"))
        assertNull(TrendingLogic.decode("trending-v1\t5\n"))
        assertNull(TrendingLogic.decode("dune\nzipwire\n"))
    }

    @Test
    fun aListIsUsedForOneWeekAndFetchedAgainAfterSixHours() {
        val now = 100 * day
        assertTrue(TrendingLogic.usable(now - 6 * day, now))
        assertFalse(TrendingLogic.usable(now - 8 * day, now))
        assertFalse(TrendingLogic.usable(0, now))
        assertFalse(TrendingLogic.needsRefresh(now - 60_000, now))
        assertTrue(TrendingLogic.needsRefresh(now - 7 * 60 * 60 * 1000, now))
    }

    @Test
    fun aClockSetBackStillUsesTheListButFetchesItAgain() {
        val now = 100 * day
        assertTrue(TrendingLogic.usable(now + day, now))
        assertTrue(TrendingLogic.needsRefresh(now + day, now))
    }

    @Test
    fun theBigPictureStaysWhileAllItsTitlesAreStillCandidates() {
        assertEquals(listOf("a", "b"), TrendingLogic.keepHero(listOf("a", "b"), listOf("x", "b", "a", "c")))
        assertEquals(emptyList<String>(), TrendingLogic.keepHero(listOf("a", "b"), listOf("a", "c")))
        assertEquals(emptyList<String>(), TrendingLogic.keepHero(emptyList(), listOf("a")))
    }

    @Test
    fun aShortSlideshowIsKeptSoTheCallerCanFillItUp() {
        val kept = TrendingLogic.keepHero(listOf("a"), listOf("x", "a", "y", "z"))
        assertEquals(listOf("a"), kept)
        assertTrue(kept.size < TrendingLogic.HERO_MAX)
    }

    @Test
    fun picturesOfAnotherTabAreNotKept() {
        assertEquals(emptyList<String>(), TrendingLogic.keepHero(listOf("a"), listOf("a"), sameTab = false))
    }

    @Test
    fun aPartialFileWithACutLastTitleStillDecodes() {
        val d = TrendingLogic.decode("trending-v1\t9\ndune\nzipw")
        assertEquals(setOf("dune", "zipw"), d?.second)
    }

    @Test
    fun quickPickTakesFirstTitlesWithPictureInOrder() {
        val withPic = setOf("b", "d", "e")
        assertEquals(listOf("b", "d", "e"), TrendingLogic.quickPick(listOf("a", "b", "c", "d", "e")) { it in withPic })
    }

    @Test
    fun quickPickStopsAtMaxAndIsEmptyWithoutPictures() {
        val many = (1..20).map { "t$it" }
        assertEquals(TrendingLogic.HERO_MAX, TrendingLogic.quickPick(many) { true }.size)
        assertEquals(listOf("t1", "t2"), TrendingLogic.quickPick(many, 2) { true })
        assertEquals(emptyList<String>(), TrendingLogic.quickPick(many) { false })
    }

    @Test
    fun quickPickMatchesWhatKeepHeroKeepsWhenTheFullListArrives() {
        // the picture drawn from the cached rows stays when the full list holds the same titles
        val seed = TrendingLogic.quickPick(listOf("a", "b", "c")) { it != "b" }
        assertEquals(seed, TrendingLogic.keepHero(seed, listOf("x", "a", "b", "c"), sameTab = true))
    }

    /** T-644: a Korean film listed by the provider under its English name has neither the German nor the original title. */
    @Test
    fun trendingTitlesAreAskedInGermanAndEnglish() {
        val r = TrendingLogic.requests()
        assertEquals(12, r.toSet().size)
        for (type in listOf("movie", "tv")) for (page in 1..3) for (lang in listOf("de-DE", "en-US"))
            assertTrue("$type $page $lang", "$type/week?language=$lang&page=$page" in r)
    }
}
