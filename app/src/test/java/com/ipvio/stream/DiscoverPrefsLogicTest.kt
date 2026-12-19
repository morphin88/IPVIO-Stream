package com.ipvio.stream

import com.ipvio.stream.DiscoverPrefsLogic.Profile
import com.ipvio.stream.DiscoverPrefsLogic.Settings
import com.ipvio.stream.DiscoverPrefsLogic.Signal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-275b: IPVIO Discover settings and profile (pure part of DiscoverStore). */
class DiscoverPrefsLogicTest {
    private val matrix = Signal("m:603", listOf(28, 878))
    private val dark = Signal("t:1399", listOf(10765, 18))

    @Test fun fileName_andKeys_areFixed() {
        assertEquals("ipvio_discover", DiscoverPrefsLogic.FILE)
        assertEquals(
            listOf("on", "menuOff", "picker", "personal", "learn", "explain", "autoUpdate", "useHistory", "liked", "disliked", "moods", "history", "last"),
            with(DiscoverPrefsLogic) { listOf(K_ON, K_MENU_OFF, K_PICKER, K_PERSONAL, K_LEARN, K_EXPLAIN, K_AUTO_UPDATE, K_USE_HISTORY, K_LIKED, K_DISLIKED, K_MOODS, K_HISTORY, K_LAST) }
        )
    }

    @Test fun defaults_followThePlan() {
        val s = Settings()
        assertNull(s.on)
        assertTrue(s.menuOff)
        assertTrue(s.picker)
        assertTrue(s.personal)
        assertTrue(s.learn)
        assertTrue(s.explain)
        assertFalse(s.autoUpdate)
        assertTrue(s.useHistory)
        assertEquals(50, DiscoverPrefsLogic.HISTORY_MAX)
    }

    @Test fun effectiveOn_storedChoiceWins_elseExistingUserWithKey() {
        assertTrue(DiscoverPrefsLogic.effectiveOn(null, keyWorks = true, existingUser = true))
        assertFalse(DiscoverPrefsLogic.effectiveOn(null, keyWorks = false, existingUser = true))
        assertFalse(DiscoverPrefsLogic.effectiveOn(null, keyWorks = true, existingUser = false))
        assertFalse(DiscoverPrefsLogic.effectiveOn(false, keyWorks = true, existingUser = true))
        assertTrue(DiscoverPrefsLogic.effectiveOn(true, keyWorks = true, existingUser = false))
    }

    @Test fun learnOff_or_discoverOff_writesNothing() {
        val p = Profile(liked = listOf(dark), moods = mapOf("funny" to 2), history = listOf("i1"))
        assertFalse(DiscoverPrefsLogic.mayLearn(Settings(learn = false), on = true))
        assertFalse(DiscoverPrefsLogic.mayLearn(Settings(learn = true), on = false))
        assertTrue(DiscoverPrefsLogic.mayLearn(Settings(learn = true), on = true))
        assertSame(p, DiscoverPrefsLogic.like(p, matrix, allowed = false))
        assertSame(p, DiscoverPrefsLogic.dislike(p, matrix, allowed = false))
        assertSame(p, DiscoverPrefsLogic.countMood(p, "scary", allowed = false))
        assertSame(p, DiscoverPrefsLogic.addHistory(p, listOf("i2"), allowed = false))
    }

    @Test fun discoverOff_keepsData_settingsChangeDoesNotTouchProfile() {
        // The main switch is a setting; the profile is a separate value that only reset and clear empty.
        val p = Profile(liked = listOf(matrix), disliked = listOf(dark), moods = mapOf("funny" to 1), history = listOf("i1"))
        val off = Settings(on = false)
        assertFalse(DiscoverPrefsLogic.mayLearn(off, on = false))
        assertEquals(p, DiscoverPrefsLogic.like(p, Signal("m:1"), DiscoverPrefsLogic.mayLearn(off, false)))
        assertTrue(DiscoverPrefsLogic.PROFILE_KEYS.none { it == DiscoverPrefsLogic.K_ON })
    }

    @Test fun like_and_dislike_areExclusive_newestFirst_noDoubles() {
        var p = Profile()
        p = DiscoverPrefsLogic.like(p, matrix, true)
        p = DiscoverPrefsLogic.like(p, dark, true)
        p = DiscoverPrefsLogic.like(p, matrix, true)
        assertEquals(listOf("m:603", "t:1399"), p.liked.map { it.tmdbKey })
        p = DiscoverPrefsLogic.dislike(p, matrix, true)
        assertEquals(listOf("t:1399"), p.liked.map { it.tmdbKey })
        assertEquals(listOf("m:603"), p.disliked.map { it.tmdbKey })
        p = DiscoverPrefsLogic.like(p, matrix, true)
        assertTrue(p.disliked.isEmpty())
        // invalid keys are ignored
        assertSame(p, DiscoverPrefsLogic.like(p, Signal("603"), true))
        assertSame(p, DiscoverPrefsLogic.dislike(p, Signal("x:1"), true))
    }

    @Test fun signals_areCapped() {
        var p = Profile()
        repeat(DiscoverPrefsLogic.SIGNALS_MAX + 20) { p = DiscoverPrefsLogic.dislike(p, Signal("m:${it + 1}"), true) }
        assertEquals(DiscoverPrefsLogic.SIGNALS_MAX, p.disliked.size)
        assertEquals("m:${DiscoverPrefsLogic.SIGNALS_MAX + 20}", p.disliked.first().tmdbKey)
    }

    @Test fun history_keepsTheLast50_newestFirst_withoutDoubles() {
        var p = Profile()
        (1..60).chunked(5).forEach { ch -> p = DiscoverPrefsLogic.addHistory(p, ch.map { "i$it" }, true) }
        assertEquals(50, p.history.size)
        assertEquals("i56", p.history.first())
        // each batch keeps its own order at the front: the oldest kept batch is i11..i15
        assertEquals("i15", p.history.last())
        p = DiscoverPrefsLogic.addHistory(p, listOf("i20", "i20"), true)
        assertEquals("i20", p.history.first())
        assertEquals(50, p.history.size)
        assertEquals(1, p.history.count { it == "i20" })
    }

    @Test fun moods_areCounted() {
        var p = Profile()
        p = DiscoverPrefsLogic.countMood(p, "funny", true)
        p = DiscoverPrefsLogic.countMood(p, "funny", true)
        p = DiscoverPrefsLogic.countMood(p, "scary", true)
        assertEquals(mapOf("funny" to 2, "scary" to 1), p.moods)
        assertSame(p, DiscoverPrefsLogic.countMood(p, "bad=key", true))
    }

    @Test fun resetProfile_keepsHistory_clearHistory_keepsProfile() {
        val p = Profile(liked = listOf(matrix), disliked = listOf(dark), moods = mapOf("funny" to 3), history = listOf("i1", "i2"))
        val r = DiscoverPrefsLogic.resetProfile(p)
        assertTrue(r.liked.isEmpty() && r.disliked.isEmpty() && r.moods.isEmpty())
        assertEquals(listOf("i1", "i2"), r.history)
        val c = DiscoverPrefsLogic.clearHistory(p)
        assertTrue(c.history.isEmpty())
        assertEquals(p.liked, c.liked)
        assertEquals(p.disliked, c.disliked)
        assertEquals(p.moods, c.moods)
        assertEquals(listOf("liked", "disliked", "moods"), DiscoverPrefsLogic.PROFILE_KEYS)
    }

    @Test fun formats_roundTrip_andSkipBrokenLines() {
        val list = listOf(matrix, dark, Signal("m:7"))
        assertEquals(list, DiscoverPrefsLogic.decodeSignals(DiscoverPrefsLogic.encodeSignals(list)))
        assertEquals(listOf(matrix), DiscoverPrefsLogic.decodeSignals("m:603|28,878\ngarbage\nm:0|1\n\nm:603|1"))
        assertTrue(DiscoverPrefsLogic.decodeSignals(null).isEmpty())

        val moods = mapOf("funny" to 2, "scary" to 5)
        assertEquals(moods, DiscoverPrefsLogic.decodeMoods(DiscoverPrefsLogic.encodeMoods(moods)))
        assertEquals(mapOf("funny" to 2), DiscoverPrefsLogic.decodeMoods("funny=2,scary=x,=3,sad=-1"))

        val hist = listOf("a", "b", "c")
        assertEquals(hist, DiscoverPrefsLogic.decodeHistory(DiscoverPrefsLogic.encodeHistory(hist)))
        assertEquals(50, DiscoverPrefsLogic.decodeHistory((1..80).joinToString("\n") { "i$it" }).size)
    }

    @Test fun moodKeys_ofTheEngine_areValidProfileKeys() {
        var p = Profile()
        DiscoverLogic.Mood.values().forEach { p = DiscoverPrefsLogic.countMood(p, it.key, true) }
        assertEquals(DiscoverLogic.Mood.values().size, p.moods.size)
    }
}
