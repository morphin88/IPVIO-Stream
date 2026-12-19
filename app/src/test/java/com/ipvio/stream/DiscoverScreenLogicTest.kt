package com.ipvio.stream

import com.ipvio.stream.DiscoverLogic.Candidate
import com.ipvio.stream.DiscoverLogic.ContentType
import com.ipvio.stream.DiscoverLogic.Mood
import com.ipvio.stream.DiscoverLogic.TimeSlot
import com.ipvio.stream.DiscoverScreenLogic.Choice
import com.ipvio.stream.DiscoverScreenLogic.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.ipvio.stream.DiscoverScreenLogic as L

/** T-275f: picker flow, choice storage, filters, replacement and texts of the Discover screen. */
class DiscoverScreenLogicTest {

    private fun cand(id: String, genres: List<Int>, tv: Boolean = false, key: String = "m:" + id.filter(Char::isDigit), group: String = "Movies", title: String = id) =
        Candidate(id, key, tv, genres, rating = 7.0, votes = 500, group = group, title = title)

    @Test fun choice_roundTrips_andBrokenValuesGiveNull() {
        val c = Choice(Mood.FUNNY, TimeSlot.UP_TO_90, ContentType.MOVIES)
        assertEquals("funny,u90,movies", L.encodeChoice(c))
        assertEquals(c, L.decodeChoice(L.encodeChoice(c)))
        for (s in listOf(null, "", "funny", "funny,u90", "x,u90,movies", "funny,x,movies", "funny,u90,x", "funny,u90,movies,1")) assertNull(s, L.decodeChoice(s))
    }

    @Test fun initialChoice_lastThenMostPickedMoodThenDefault() {
        assertEquals(Choice(Mood.SCARY, TimeSlot.UNDER_30, ContentType.SERIES), L.initialChoice("scary,u30,series", mapOf("funny" to 9)))
        assertEquals(L.DEFAULT.copy(mood = Mood.FUNNY), L.initialChoice(null, mapOf("action" to 2, "funny" to 5)))
        assertEquals(L.DEFAULT.copy(mood = Mood.FUNNY), L.initialChoice("broken", mapOf("funny" to 1, "unknown" to 7)))
        assertEquals(L.DEFAULT, L.initialChoice(null, emptyMap()))
        assertEquals(Choice(Mood.SURPRISE, TimeSlot.ANY, ContentType.BOTH), L.DEFAULT)
    }

    @Test fun picker_threeOkPressesReachTheResults() {
        // OK on row 0 -> row 1, row 1 -> row 2, row 2 -> done (plan section 9, criterion 2)
        assertEquals(1, L.nextStep(0))
        assertEquals(2, L.nextStep(1))
        assertEquals(3, L.nextStep(2))
        assertNull(L.nextStep(3))
        assertEquals(4, L.STEPS)
        assertEquals(L.STEPS, L.STEP_TITLES.size)
    }

    @Test fun pickerSwitch_decidesStartAndBack() {
        assertEquals(Stage.PICKER, L.startStage(picker = true))
        assertEquals(Stage.RESULTS, L.startStage(picker = false))
        assertTrue(L.backToPicker(Stage.RESULTS, picker = true))
        assertFalse(L.backToPicker(Stage.RESULTS, picker = false))
        assertFalse(L.backToPicker(Stage.PICKER, picker = true))
    }

    @Test fun widen_timeFirstThenType() {
        val c = Choice(Mood.ACTION, TimeSlot.UP_TO_60, ContentType.MOVIES)
        val w1 = L.widen(c)!!
        assertEquals(c.copy(time = TimeSlot.ANY), w1.first)
        assertEquals(L.WIDEN_TIME, w1.second)
        val w2 = L.widen(w1.first)!!
        assertEquals(c.copy(time = TimeSlot.ANY, type = ContentType.BOTH), w2.first)
        assertEquals(L.WIDEN_TYPE, w2.second)
        assertNull(L.widen(w2.first))
    }

    @Test fun coverage_percentAndThreshold() {
        assertNull(L.coveragePercent(5, 0))
        assertEquals(10, L.coveragePercent(10, 100))
        assertEquals(100, L.coveragePercent(150, 100))
        assertEquals(0, L.coveragePercent(0, 3))
        assertTrue(L.lowCoverage(19))
        assertFalse(L.lowCoverage(20))
        assertFalse(L.lowCoverage(null))
    }

    @Test fun restricted_followsPrivateCategoriesAsOnHome() {
        val keys = setOf(PrivateLogic.key(Kind.MOVIE, "Secret"))
        assertTrue(L.restricted(false, "Secret", "A", keys, false))
        assertFalse(L.restricted(true, "Secret", "A", keys, false))
        assertFalse(L.restricted(false, "Other", "A", keys, false))
        assertTrue(L.restricted(false, "XXX Adult", "A", emptySet(), true))
        assertFalse(L.restricted(false, "XXX Adult", "A", emptySet(), false))
        // the same answer as PrivateLogic for a real Item
        val i = Item("1", Kind.MOVIE, "A", null, "u", null, "Secret")
        assertEquals(PrivateLogic.isPrivate(i, keys, false), L.restricted(false, "Secret", "A", keys, false))
    }

    @Test fun exclusions_respectTheSwitches() {
        val e1 = L.exclusions(listOf("h1"), true, listOf("m:1"), true, setOf("s1"), setOf("m:9"), adultOff = true)
        assertEquals(setOf("h1", "s1"), e1.itemIds)
        assertEquals(setOf("m:1", "m:9"), e1.tmdbKeys)
        assertTrue(e1.adultOff)
        // history off: watched titles may come back; personal off: the profile's "Not interested" is not read
        val e2 = L.exclusions(listOf("h1"), false, listOf("m:1"), false, setOf("s1"), setOf("m:9"), adultOff = false)
        assertEquals(setOf("s1"), e2.itemIds)
        assertEquals(setOf("m:9"), e2.tmdbKeys)
    }

    @Test fun notInterested_inTheSessionRemovesTheTitleFromLaterResults() {
        val pool = listOf(cand("a1", listOf(35)), cand("b2", listOf(35)), cand("c3", listOf(18)))
        val req = DiscoverLogic.Request(Mood.FUNNY, TimeSlot.ANY, ContentType.BOTH)
        val ex = L.exclusions(emptyList(), true, listOf("m:1"), true, emptySet(), emptySet(), false)
        val ids = DiscoverLogic.recommend(pool, req, DiscoverLogic.Taste(), ex).map { it.itemId }
        assertFalse("a1" in ids)
        assertTrue("b2" in ids)
    }

    @Test fun taste_personalOffReadsNothing() {
        val p = DiscoverPrefsLogic.Profile(liked = listOf(DiscoverPrefsLogic.Signal("m:1", listOf(35))), disliked = listOf(DiscoverPrefsLogic.Signal("m:2", listOf(27))))
        val off = L.taste(false, p, listOf(listOf(18)), setOf("x"))
        assertFalse(off.personal)
        assertTrue(off.genreAffinity.isEmpty() && off.similarToLiked.isEmpty() && off.likedGenres.isEmpty() && off.recentGenres.isEmpty())
        val on = L.taste(true, p, listOf(listOf(18)), setOf("x"))
        assertTrue(on.personal)
        assertTrue(on.genreAffinity.getValue(35) > 0 && on.genreAffinity.getValue(27) < 0 && on.genreAffinity.getValue(18) > 0)
        assertEquals(setOf("x"), on.similarToLiked)
        assertEquals(setOf(18), on.recentGenres)
    }

    @Test fun replacement_takesTheNextTitleNotOnScreenAndNotSkipped() {
        val pool = (1..9).map { cand("i$it", listOf(if (it % 2 == 0) 35 else 18)) }
        val req = DiscoverLogic.Request(Mood.FUNNY, TimeSlot.ANY, ContentType.BOTH, seed = 3)
        val ranked = DiscoverLogic.rank(pool, req, DiscoverLogic.Taste(), DiscoverLogic.Exclusions())
        val cards = DiscoverLogic.diverse(ranked, 4)
        val drop = cards[1]
        val next = L.replacement(ranked, cards, 1, setOf(drop.candidate.itemId))!!
        assertTrue(next.candidate.itemId !in cards.map { it.candidate.itemId })
        assertNotEquals(drop.candidate.itemId, next.candidate.itemId)
        // nothing left
        assertNull(L.replacement(cards, cards, 0, setOf(cards[0].candidate.itemId)))
    }

    @Test fun replaceAt_andFocusAfterRemove() {
        assertEquals(listOf("a", "x", "c"), L.replaceAt(listOf("a", "b", "c"), 1, "x"))
        assertEquals(listOf("a", "c"), L.replaceAt(listOf("a", "b", "c"), 1, null))
        assertEquals(listOf("a"), L.replaceAt(listOf("a"), 5, "x"))
        assertEquals(1, L.focusAfterRemove(2, 2))
        assertEquals(0, L.focusAfterRemove(0, 0))
        assertEquals(1, L.focusAfterRemove(1, 3))
    }

    @Test fun texts_everyChoiceHasItsOwnLabel_andNewTextsHaveRows() {
        assertEquals(Mood.values().size, Mood.values().map { L.moodText(it) }.toSet().size)
        assertEquals(10, Mood.values().size)
        assertEquals(6, TimeSlot.values().map { L.timeText(it) }.toSet().size)
        assertEquals(3, ContentType.values().map { L.typeText(it) }.toSet().size)
        val blocks = listOf(DictT275, DictT275Nl, DictT275Ar, DictT275Pl, DictT275Zh, DictT275Pt, DictT275He, DictT275Uk)
        for (t in L.newTexts()) for ((i, b) in blocks.withIndex()) {
            val row = b.lineSequence().firstOrNull { it.split('¦')[0].trim() == t }
            assertTrue("missing '$t' in block $i", row != null)
            val cols = row!!.split('¦').map(String::trim)
            assertEquals("columns of '$t' in block $i", if (i == 0) 9 else 2, cols.size)
            // "Genre" is the same word in German and English, so its copy is allowed (no other text is exempt)
            if (t != "Genre") cols.drop(1).forEach { assertNotEquals("German copy of '$t' in block $i", t, it) }
        }
        // reused rows are not repeated in DictT275
        val main = DictT275.lineSequence().map { it.split('¦')[0].trim() }.toSet()
        L.REUSED.forEach { assertFalse("reused '$it' repeated", it in main) }
        assertEquals(38, L.newTexts().size)
    }

    @Test fun englishLabels() {
        I18nCore.load(DictT275)
        val en = I18nCore.CODES.indexOf("en")
        assertEquals("More like this", I18nCore.translate(L.MORE, en))
        assertEquals("Not interested", I18nCore.translate(L.NOT_INTERESTED, en))
        assertEquals("Mind-bending", I18nCore.translate(L.moodText(Mood.MIND_BENDING), en))
        assertEquals("60–90 min", I18nCore.translate(L.timeText(TimeSlot.UP_TO_90), en))
    }
}
