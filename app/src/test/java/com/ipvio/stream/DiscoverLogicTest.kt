package com.ipvio.stream

import com.ipvio.stream.DiscoverLogic.Candidate
import com.ipvio.stream.DiscoverLogic.ContentType
import com.ipvio.stream.DiscoverLogic.Exclusions
import com.ipvio.stream.DiscoverLogic.Genre
import com.ipvio.stream.DiscoverLogic.Mood
import com.ipvio.stream.DiscoverLogic.Reason
import com.ipvio.stream.DiscoverLogic.Request
import com.ipvio.stream.DiscoverLogic.Taste
import com.ipvio.stream.DiscoverLogic.TimeSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-275a: IPVIO Discover engine (mood table, filters, score, variety, explanation). Pure, no Android. */
class DiscoverLogicTest {
    private fun movie(id: String, vararg g: Int, runtime: Int? = null, rating: Double? = 7.0, votes: Int = 1000, tmdb: Int = id.hashCode() and 0xffff) =
        Candidate(id, DiscoverLogic.tmdbKey(tmdb + 1, false), false, g.toList(), runtime, rating, votes, "Movies", "Title $id")

    private fun show(id: String, vararg g: Int, tmdb: Int = id.hashCode() and 0xffff) =
        Candidate(id, DiscoverLogic.tmdbKey(tmdb + 1, true), true, g.toList(), 45, 7.5, 800, "Series", "Show $id")

    private fun req(mood: Mood, time: TimeSlot = TimeSlot.ANY, type: ContentType = ContentType.BOTH, seed: Long = 1L) =
        Request(mood, time, type, seed)

    @Test fun weights_addUpToHundred() {
        val sum = DiscoverLogic.W_GENRE + DiscoverLogic.W_MOOD + DiscoverLogic.W_PERSONAL + DiscoverLogic.W_SIMILAR +
            DiscoverLogic.W_RUNTIME + DiscoverLogic.W_RATING
        assertEquals(100.0, sum, 1e-9)
        assertEquals(25.0, DiscoverLogic.W_GENRE, 0.0)
        assertEquals(25.0, DiscoverLogic.W_MOOD, 0.0)
        assertEquals(20.0, DiscoverLogic.W_PERSONAL, 0.0)
        assertEquals(15.0, DiscoverLogic.W_SIMILAR, 0.0)
        assertEquals(10.0, DiscoverLogic.W_RUNTIME, 0.0)
        assertEquals(5.0, DiscoverLogic.W_RATING, 0.0)
    }

    @Test fun moodTable_hasTenMoods_stableUniqueKeys_andRoundTrips() {
        assertEquals(10, Mood.values().size)
        assertEquals(10, Mood.values().map { it.key }.toSet().size)
        Mood.values().forEach { assertEquals(it, Mood.of(it.key)) }
        assertEquals(null, Mood.of("nope"))
        assertEquals(6, TimeSlot.values().size)
        assertEquals(3, ContentType.values().size)
    }

    @Test fun moodTable_tvUsesTvGenreIds() {
        assertTrue(Genre.ACTION in Mood.ACTION.movie.core)
        assertTrue(Genre.TV_ACTION_ADVENTURE in Mood.ACTION.tv.core)
        assertFalse(Genre.ACTION in Mood.ACTION.tv.core)
        assertTrue(Genre.TV_SCI_FI_FANTASY in Mood.MIND_BENDING.tv.core)
        assertFalse(Genre.SCIENCE_FICTION in Mood.MIND_BENDING.tv.core)
        // A mood never lists one genre both as wanted and as contradicting
        Mood.values().forEach { m ->
            listOf(m.movie, m.tv).forEach { g -> assertTrue(m.key, (g.core + g.fit).none { it in g.avoid }) }
        }
        assertTrue(Mood.SURPRISE.movie.core.isEmpty() && Mood.SURPRISE.tv.core.isEmpty())
    }

    @Test fun actionMood_ranksTvActionAdventureSeries_aboveTvDrama() {
        val action = show("a", Genre.TV_ACTION_ADVENTURE)
        val drama = show("d", Genre.DRAMA)
        val ranked = DiscoverLogic.rank(listOf(drama, action), req(Mood.ACTION), Taste(personal = false), Exclusions())
        assertEquals("a", ranked.first().candidate.itemId)
    }

    @Test fun filter_type_watched_notInterested_restricted_adult() {
        val m = movie("m1", Genre.COMEDY)
        val s = show("s1", Genre.COMEDY)
        assertEquals(listOf(m), DiscoverLogic.filter(listOf(m, s), ContentType.MOVIES, Exclusions()))
        assertEquals(listOf(s), DiscoverLogic.filter(listOf(m, s), ContentType.SERIES, Exclusions()))
        assertEquals(listOf(s), DiscoverLogic.filter(listOf(m, s), ContentType.BOTH, Exclusions(itemIds = setOf("m1"))))
        assertEquals(listOf(m), DiscoverLogic.filter(listOf(m, s), ContentType.BOTH, Exclusions(tmdbKeys = setOf(s.tmdbKey))))
        assertEquals(listOf(s), DiscoverLogic.filter(listOf(m.copy(restricted = true), s), ContentType.BOTH, Exclusions()))
        val adult = m.copy(itemId = "x", group = "XXX Movies")
        assertEquals(listOf(s), DiscoverLogic.filter(listOf(adult, s), ContentType.BOTH, Exclusions(adultOff = true)))
        assertEquals(2, DiscoverLogic.filter(listOf(adult, s), ContentType.BOTH, Exclusions(adultOff = false)).size)
    }

    @Test fun unknownRuntime_isNeutral_insideBeatsUnknownBeatsFarOutside() {
        assertEquals(DiscoverLogic.NEUTRAL, DiscoverLogic.runtimeShare(null, TimeSlot.UP_TO_90), 0.0)
        assertEquals(DiscoverLogic.NEUTRAL, DiscoverLogic.runtimeShare(0, TimeSlot.UP_TO_90), 0.0)
        assertEquals(DiscoverLogic.NEUTRAL, DiscoverLogic.runtimeShare(200, TimeSlot.ANY), 0.0)
        assertEquals(1.0, DiscoverLogic.runtimeShare(85, TimeSlot.UP_TO_90), 0.0)
        assertEquals(0.0, DiscoverLogic.runtimeShare(180, TimeSlot.UP_TO_90), 0.0)
        assertEquals(0.5, DiscoverLogic.runtimeShare(105, TimeSlot.UP_TO_90), 1e-9)
        assertEquals(1.0, DiscoverLogic.runtimeShare(25, TimeSlot.UNDER_30), 0.0)
        assertEquals(1.0, DiscoverLogic.runtimeShare(150, TimeSlot.OVER_120), 0.0)

        val inside = movie("in", Genre.COMEDY, runtime = 85)
        val unknown = movie("un", Genre.COMEDY, runtime = null)
        val outside = movie("out", Genre.COMEDY, runtime = 170)
        val r = req(Mood.FUNNY, TimeSlot.UP_TO_90)
        val order = DiscoverLogic.rank(listOf(outside, unknown, inside), r, Taste(personal = false), Exclusions()).map { it.candidate.itemId }
        assertEquals(listOf("in", "un", "out"), order)
    }

    @Test fun rating_isWeightedByVotes() {
        val fewPerfect = DiscoverLogic.ratingShare(10.0, 3)
        val manyGood = DiscoverLogic.ratingShare(8.0, 5000)
        assertTrue(manyGood > fewPerfect)
        assertEquals(DiscoverLogic.RATING_PRIOR / 10.0, DiscoverLogic.ratingShare(null, 0), 1e-9)
        assertTrue(DiscoverLogic.ratingShare(9.0, 10_000) <= 1.0)
    }

    @Test fun avoidGenre_zeroesMoodShare() {
        val horrorComedy = movie("hc", Genre.COMEDY, Genre.HORROR)
        assertEquals(1.0, DiscoverLogic.genreShare(horrorComedy, Mood.FUNNY), 0.0)
        assertEquals(0.0, DiscoverLogic.moodShare(horrorComedy, Mood.FUNNY), 0.0)
        assertEquals(1.0, DiscoverLogic.moodShare(movie("c", Genre.COMEDY, Genre.FAMILY), Mood.FUNNY), 0.0)
        assertEquals(0.5, DiscoverLogic.moodShare(movie("cd", Genre.COMEDY, Genre.DRAMA), Mood.FUNNY), 0.0)
    }

    @Test fun personalPreference_andSimilarity_liftATitle_onlyWhenPersonalOn() {
        val a = movie("a", Genre.THRILLER)
        val b = movie("b", Genre.THRILLER)
        val taste = Taste(similarToLiked = setOf("b"), genreAffinity = mapOf(Genre.THRILLER to 1.0))
        val on = DiscoverLogic.rank(listOf(a, b), req(Mood.EXCITING), taste, Exclusions())
        assertEquals("b", on.first().candidate.itemId)
        assertEquals(DiscoverLogic.W_SIMILAR, on.first().parts.similar, 1e-9)
        assertEquals(DiscoverLogic.W_PERSONAL, on.first().parts.personal, 1e-9)

        val off = DiscoverLogic.rank(listOf(a, b), req(Mood.EXCITING), taste.copy(personal = false), Exclusions())
        off.forEach { assertEquals(0.0, it.parts.personal, 0.0); assertEquals(0.0, it.parts.similar, 0.0) }
    }

    @Test fun personalShare_isNeutralWithoutData_andFollowsAffinity() {
        val c = movie("c", Genre.HORROR)
        assertEquals(DiscoverLogic.NEUTRAL, DiscoverLogic.personalShare(c, Taste()), 0.0)
        assertEquals(0.0, DiscoverLogic.personalShare(c, Taste(genreAffinity = mapOf(Genre.HORROR to -1.0))), 0.0)
        assertEquals(1.0, DiscoverLogic.personalShare(c, Taste(genreAffinity = mapOf(Genre.HORROR to 1.0))), 0.0)
    }

    @Test fun genreAffinity_likesMinusDislikes_scaledToOne() {
        val a = DiscoverLogic.genreAffinity(
            liked = listOf(listOf(Genre.ACTION, Genre.THRILLER), listOf(Genre.ACTION)),
            disliked = listOf(listOf(Genre.HORROR))
        )
        assertEquals(1.0, a[Genre.ACTION]!!, 1e-9)
        assertEquals(0.5, a[Genre.THRILLER]!!, 1e-9)
        assertEquals(-0.5, a[Genre.HORROR]!!, 1e-9)
        assertTrue(DiscoverLogic.genreAffinity(emptyList(), emptyList()).isEmpty())
    }

    @Test fun diversity_atMostTwoPerMainGenre_amongFive() {
        val pool = (1..6).map { movie("c$it", Genre.COMEDY, rating = 9.0 - it * 0.1) } +
            (1..6).map { movie("d$it", Genre.DRAMA, Genre.COMEDY) } +
            (1..3).map { movie("f$it", Genre.FAMILY, Genre.COMEDY) }
        val five = DiscoverLogic.diverse(DiscoverLogic.rank(pool, req(Mood.FUNNY), Taste(personal = false), Exclusions()))
        assertEquals(5, five.size)
        five.groupBy { it.candidate.mainGenre }.values.forEach { assertTrue(it.size <= DiscoverLogic.MAX_PER_MAIN_GENRE) }
    }

    @Test fun diversity_returnsFewer_whenThePoolHasNoVariety() {
        val pool = (1..8).map { movie("c$it", Genre.COMEDY) }
        val out = DiscoverLogic.recommend(pool, req(Mood.FUNNY), Taste(personal = false))
        assertEquals(2, out.size)
    }

    @Test fun next_skipsShown_andCountsTheirGenres() {
        val pool = listOf(movie("c1", Genre.COMEDY), movie("c2", Genre.COMEDY), movie("c3", Genre.COMEDY), movie("d1", Genre.DRAMA, Genre.COMEDY))
        val ranked = DiscoverLogic.rank(pool, req(Mood.FUNNY), Taste(personal = false), Exclusions())
        val shown = ranked.filter { it.candidate.itemId in setOf("c1", "c2") }
        val next = DiscoverLogic.diverse(ranked, 1, shown)
        assertEquals(listOf("d1"), next.map { it.candidate.itemId })
    }

    @Test fun output_isPlaylistItemIdsOnly_oneCardPerTmdbTitle() {
        val en = movie("item-en", Genre.COMEDY, tmdb = 41)
        val de = movie("item-de", Genre.COMEDY, tmdb = 41)
        val other = movie("item-x", Genre.DRAMA, Genre.COMEDY, tmdb = 77)
        val picks = DiscoverLogic.recommend(listOf(en, de, other), req(Mood.FUNNY), Taste(personal = false))
        assertEquals(2, picks.size)
        val ids = setOf("item-en", "item-de", "item-x")
        picks.forEach { assertTrue(it.itemId in ids); assertFalse(it.itemId.startsWith("m:") || it.itemId.startsWith("t:")) }
        assertEquals(1, picks.count { it.itemId == "item-en" || it.itemId == "item-de" })
        // Pick has exactly two fields: item id and reason, no TMDB id
        assertEquals(listOf("itemId", "reason"), DiscoverLogic.Pick::class.java.declaredFields.map { it.name }.filter { !it.startsWith("$") }.sorted())
    }

    @Test fun reason_followsTheStrongestPart() {
        val liked = movie("l", Genre.THRILLER, rating = 6.0, votes = 100)
        val tl = Taste(similarToLiked = setOf("l"))
        val s1 = DiscoverLogic.score(liked, req(Mood.FUNNY), tl)
        assertEquals(Reason.LIKED_SIMILAR, DiscoverLogic.reason(s1, req(Mood.FUNNY), tl))

        val fit = movie("f", Genre.COMEDY, rating = 6.0, votes = 100)
        val s2 = DiscoverLogic.score(fit, req(Mood.FUNNY), Taste(personal = false))
        assertEquals(Reason.FITS_MOOD, DiscoverLogic.reason(s2, req(Mood.FUNNY), Taste(personal = false)))

        val timed = movie("t", Genre.DRAMA, runtime = 88, rating = 6.0, votes = 100)
        val r3 = req(Mood.FUNNY, TimeSlot.UP_TO_90)
        val s3 = DiscoverLogic.score(timed, r3, Taste(personal = false))
        assertEquals(Reason.FITS_TIME, DiscoverLogic.reason(s3, r3, Taste(personal = false)))

        val top = movie("r", Genre.WAR, rating = 9.0, votes = 20_000)
        val s4 = DiscoverLogic.score(top, req(Mood.FUNNY), Taste(personal = false))
        assertEquals(Reason.HIGHLY_RATED, DiscoverLogic.reason(s4, req(Mood.FUNNY), Taste(personal = false)))

        val plain = movie("p", Genre.WAR, rating = 6.0, votes = 100)
        val s5 = DiscoverLogic.score(plain, req(Mood.SURPRISE), Taste(personal = false))
        assertEquals(Reason.SURPRISE, DiscoverLogic.reason(s5, req(Mood.SURPRISE), Taste(personal = false)))

        Reason.values().forEach { assertTrue(it.key.startsWith("discover.reason.")) }
    }

    @Test fun surprise_hasNoGenreWeight_prefersUnseenGenres_andDependsOnSeed() {
        val seen = movie("seen", Genre.ACTION, rating = 7.0)
        val fresh = movie("fresh", Genre.DOCUMENTARY, rating = 7.0)
        val taste = Taste(recentGenres = setOf(Genre.ACTION))
        val s = DiscoverLogic.rank(listOf(seen, fresh), req(Mood.SURPRISE), taste, Exclusions())
        assertEquals("fresh", s.first().candidate.itemId)

        val pool = (1..30).map { movie("x$it", 1000 + it, rating = 7.0, votes = 1000) }
        val a = DiscoverLogic.recommend(pool, req(Mood.SURPRISE, seed = 1L), Taste(personal = false)).map { it.itemId }
        val a2 = DiscoverLogic.recommend(pool, req(Mood.SURPRISE, seed = 1L), Taste(personal = false)).map { it.itemId }
        val b = DiscoverLogic.recommend(pool, req(Mood.SURPRISE, seed = 99L), Taste(personal = false)).map { it.itemId }
        assertEquals(a, a2)
        assertTrue(a != b)
    }

    @Test fun rank_isIndependentOfInputOrder() {
        val pool = listOf(movie("a", Genre.COMEDY), movie("b", Genre.COMEDY), movie("c", Genre.DRAMA, Genre.COMEDY))
        val r = req(Mood.FUNNY)
        val x = DiscoverLogic.rank(pool, r, Taste(), Exclusions()).map { it.candidate.itemId }
        val y = DiscoverLogic.rank(pool.reversed(), r, Taste(), Exclusions()).map { it.candidate.itemId }
        assertEquals(x, y)
    }

    @Test fun tmdbKey_format() {
        assertEquals("m:603", DiscoverLogic.tmdbKey(603, false))
        assertEquals("t:1399", DiscoverLogic.tmdbKey(1399, true))
    }
}
