package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-566: shows of several guide files, and of a new and the former guide, together without doubles. */
class EpgMergeLogicTest {
    private val h = 3_600L
    private val now = 1_000_000L * h
    private fun e(title: String, from: Long, to: Long, desc: String = "") = EpgEntry(title, desc, now + from * h, now + to * h)
    private fun titles(l: List<EpgEntry>?) = l?.map { it.title }
    private fun complete(part: GuideData, before: GuideData, tvg: Set<String>, items: Set<String> = emptySet(), past: Map<String, Int> = emptyMap(), at: Long = now) =
        EpgMergeLogic.complete(part, before, tvg, items, past, at)

    @Test fun tidy_sortsAndKeepsOneShowPerStart() {
        val l = listOf(e("B", 1, 2), e("A", 0, 1), e("B twice", 1, 2), e("C", 2, 3))
        assertEquals(listOf("A", "B", "C"), titles(EpgMergeLogic.tidy(l)))
    }

    @Test fun tidy_keepsTheLongerShow_asTheGuideDrawsIt() {
        val n = System.currentTimeMillis() / 1000
        val l = listOf(EpgEntry("short", "", n, n + 600), EpgEntry("long", "", n, n + 1_200), EpgEntry("next", "", n + 1_200, n + 1_800))
        assertEquals(listOf("long", "next"), titles(EpgMergeLogic.tidy(l)))
        assertEquals(cleanEpg(l), cleanEpg(EpgMergeLogic.tidy(l)))
    }

    @Test fun covered_isTheSameAsLookingAtEveryShow() {
        val r = java.util.Random(566)
        repeat(300) {
            val have = EpgMergeLogic.tidy(List(r.nextInt(30)) { val s = now + r.nextInt(200) * 600L; EpgEntry("x", "", s, s + (1 + r.nextInt(72)) * 600L) })
            repeat(30) {
                val s = now + r.nextInt(220) * 600L
                val end = s + (1 + r.nextInt(72)) * 600L
                assertEquals(have.any { it.start < end && it.end > s }, EpgMergeLogic.covered(have, s, end))
            }
        }
        assertFalse(EpgMergeLogic.covered(null, 1L, 2L))
    }

    @Test fun fill_aSecondFileWithTheSameShowsAddsNothing() {
        val own = listOf(e("A", 0, 1), e("B", 1, 2))
        assertSame(own, EpgMergeLogic.fill(own, listOf(e("A other text", 0, 1), e("B other text", 1, 2))))
    }

    @Test fun fill_aSecondFileFillsTheGapsInTime() {
        val first = listOf(e("A", 0, 1), e("D", 3, 4))
        val second = listOf(e("A2", 0, 1), e("B", 1, 2), e("C", 2, 3), e("overlaps D", 2, 4), e("E", 4, 5))
        assertEquals(listOf("A", "B", "C", "D", "E"), titles(EpgMergeLogic.fill(first, second)))
        assertEquals(second, EpgMergeLogic.fill(null, second))
    }

    @Test fun complete_channelsThatDidNotComeStayFromTheGuideBefore() {
        val before = GuideData(mapOf("a" to listOf(e("A old", 0, 1)), "b" to listOf(e("B old", 0, 1))), icons = mapOf("b" to "http://b"))
        val r = complete(GuideData(mapOf("a" to listOf(e("A new", 0, 1)))), before, setOf("a", "b"))
        assertEquals(listOf("A new"), titles(r.guide.progs["a"]))
        assertEquals(listOf("B old"), titles(r.guide.progs["b"]))
        assertEquals("http://b", r.guide.icons["b"])
        assertEquals(1, r.channels)
    }

    @Test fun complete_aChannelThatBrokeOffKeepsItsLaterShows() {
        val before = GuideData(mapOf("a" to listOf(e("old 0", 0, 1), e("old 1", 1, 2), e("old 2", 2, 3))))
        val r = complete(GuideData(mapOf("a" to listOf(e("new 0", 0, 1)))), before, setOf("a"))
        assertEquals(listOf("new 0", "old 1", "old 2"), titles(r.guide.progs["a"]))
        assertEquals(1, r.channels)
    }

    @Test fun complete_theOldGuideRunsOut_soADeadAddressIsNotKeptForEver() {
        val before = GuideData(mapOf("b" to listOf(e("B 0", 0, 1), e("B 35", 35, 36))))
        val part = GuideData(mapOf("a" to listOf(e("A", 40, 41))))
        assertEquals(1, complete(part, before, setOf("a", "b"), at = now + 20 * h).channels)
        val later = complete(part, before, setOf("a", "b"), at = now + 38 * h)
        assertEquals(0, later.channels)
        assertEquals(setOf("a"), later.guide.progs.keys)
    }

    @Test fun complete_pastShowsStayOnlyForAChannelWithArchive() {
        val before = GuideData(mapOf("a" to listOf(e("yesterday", -20, -19)), "b" to listOf(e("yesterday", -20, -19))))
        val r = complete(GuideData.EMPTY, before, setOf("a", "b"), past = mapOf("a" to 2))
        assertEquals(setOf("a"), r.guide.progs.keys)
        assertEquals(0, r.channels)
    }

    @Test fun complete_leavesOutChannelsThatAreNotWantedAnyMore() {
        val before = GuideData(
            mapOf("hidden" to listOf(e("H", 0, 1)), "g1" to listOf(e("G1", 0, 1)), "g2" to listOf(e("G2", 0, 1)), "g3" to listOf(e("G3", 0, 1))),
            redirect = mapOf("ard" to "g1", "gone" to "hidden"), byItem = mapOf("i2" to "g2", "i9" to "g3")
        )
        val r = complete(GuideData.EMPTY, before, setOf("ard"), setOf("i2"))
        assertEquals(setOf("g1", "g2"), r.guide.progs.keys)
        assertEquals(mapOf("ard" to "g1"), r.guide.redirect)
        assertEquals(mapOf("i2" to "g2"), r.guide.byItem)
    }

    @Test fun complete_theNewMatchWins() {
        val before = GuideData(mapOf("g1" to listOf(e("G1", 0, 1))), redirect = mapOf("ard" to "g1"))
        val r = complete(GuideData(mapOf("g2" to listOf(e("G2", 0, 1))), redirect = mapOf("ard" to "g2")), before, setOf("ard"))
        assertEquals(setOf("g2"), r.guide.progs.keys)
        assertEquals("g2", r.guide.keyOf("ARD"))
    }

    @Test fun keyOf_theIdItselfWinsOverAMatch() {
        val g = GuideData(mapOf("ard" to listOf(e("A", 0, 1))), redirect = mapOf("ard" to "other", "zdf" to "z"))
        assertEquals("ard", g.keyOf("ARD")); assertEquals("z", g.keyOf("ZDF")); assertEquals("rtl", g.keyOf("RTL"))
        assertTrue(GuideData.EMPTY.progs.isEmpty())
    }
}
