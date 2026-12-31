package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HeroPickLogicTest {
    private val id = { s: String -> s }
    private val trend = (1..40).map { "http://host/movie/u/p/$it.mkv" }

    @Test fun theFirstPictureIsNotTheSameEveryDay() {
        val first = (20_000L until 20_056L).map { HeroPickLogic.candidates(trend, emptyList(), it, id).first() }
        assertTrue("only ${first.toSet().size} titles in 8 weeks", first.toSet().size >= 20)
        assertTrue(first.groupingBy { it }.eachCount().values.max() <= 8)
    }

    @Test fun everyTrendingTitleGetsItsTurn() {
        val seen = (20_000L until 20_056L).flatMap { HeroPickLogic.trending(trend, it, id) }.toSet()
        assertEquals(trend.toSet(), seen)
    }

    @Test fun aShortTrendingListStillChangesItsOrder() {
        val three = trend.take(3)
        assertEquals(three.toSet(), (20_000L until 20_030L).map { HeroPickLogic.trending(three, it, id).first() }.toSet())
    }

    @Test fun withoutTrendingTheNewestTitlesChangeToo() {
        val first = (20_000L until 20_030L).map { HeroPickLogic.candidates(emptyList(), trend, it, id).first() }.toSet()
        assertTrue(first.size >= 12)
    }

    @Test fun theOrderStaysDuringADay() {
        assertEquals(HeroPickLogic.candidates(trend, trend, 20_000L, id), HeroPickLogic.candidates(trend.reversed(), trend, 20_000L, id))
    }

    @Test fun aSnapshotWithTheTitlesOfTheDayGivesTheSameChoice() {
        val day = 20_003L
        val snapshot = (0..HeroPickLogic.DAYS_AHEAD).flatMap { HeroPickLogic.trending(trend, 20_000L + it, id) }.toSet()
        assertEquals(HeroPickLogic.trending(trend, day, id), HeroPickLogic.trending(trend.filter { it in snapshot }, day, id))
    }

    @Test fun trendingTitlesComeFirstAndOnce() {
        val c = HeroPickLogic.candidates(listOf("a", "b"), listOf("b", "m"), 1L, id)
        assertEquals(setOf("a", "b"), c.take(2).toSet())
        assertEquals(3, c.size)
    }

    @Test fun theDayFollowsTheLocalTime() {
        val utc23 = 23 * 3_600_000L
        assertEquals(0L, HeroPickLogic.day(utc23, 0))
        assertEquals(1L, HeroPickLogic.day(utc23, 3_600_000))
        assertEquals(-1L, HeroPickLogic.day(0L, -3_600_000))
    }
}
