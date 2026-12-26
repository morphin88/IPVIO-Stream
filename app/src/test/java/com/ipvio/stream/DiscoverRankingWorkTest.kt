package com.ipvio.stream

import com.ipvio.stream.DiscoverLogic.Candidate
import com.ipvio.stream.DiscoverLogic.ContentType
import com.ipvio.stream.DiscoverLogic.Exclusions
import com.ipvio.stream.DiscoverLogic.Mood
import com.ipvio.stream.DiscoverLogic.Parts
import com.ipvio.stream.DiscoverLogic.Request
import com.ipvio.stream.DiscoverLogic.Scored
import com.ipvio.stream.DiscoverLogic.Taste
import com.ipvio.stream.DiscoverLogic.TimeSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.min
import com.ipvio.stream.DiscoverFlowLogic as F
import com.ipvio.stream.DiscoverScreenLogic as S

/** T-585: the ranking of Discover and "Next" give the same titles in the same order as before, with less work. */
class DiscoverRankingWorkTest {
    private val genreIds = listOf(28, 12, 16, 35, 80, 99, 18, 10751, 14, 36, 27, 10402, 9648, 10749, 878, 53, 10752, 37, 10759, 10762, 10764, 10765, 10768)

    private fun genres(r: Random, max: Int = 4): List<Int> = List(r.nextInt(max + 1)) { genreIds[r.nextInt(genreIds.size)] }

    private fun pool(n: Int, seed: Long, names: Int = n): List<Candidate> {
        val r = Random(seed)
        return List(n) { i ->
            val tv = r.nextInt(3) == 0
            val name = if (r.nextInt(50) == 0) "(20${10 + r.nextInt(10)})" else listOf("", "DE - ", "EN | ")[r.nextInt(3)] + "Title " + r.nextInt(names) + listOf("", " (2019)", " [4K]")[r.nextInt(3)]
            Candidate("i$i", DiscoverLogic.tmdbKey(i - i % 40 / 39, tv), tv, genres(r), if (r.nextInt(3) == 0) null else 20 + r.nextInt(150),
                if (r.nextInt(9) == 0) null else r.nextInt(100) / 10.0, r.nextInt(5000), "Group", name)
        }
    }

    private fun taste(liked: Int, seed: Long): Taste {
        val r = Random(seed)
        val l = List(liked) { genres(r) }
        return Taste(true, DiscoverLogic.genreAffinity(l, List(20) { genres(r) }), setOf("i3", "i17"), l, setOf(18, 35))
    }

    // ---- The old way, copied from the commit before T-585 ----

    private fun oldJaccard(a: List<Int>, b: List<Int>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val sa = a.toSet()
        val sb = b.toSet()
        val inter = sa.count { it in sb }
        val union = sa.size + sb.size - inter
        return if (union == 0) 0.0 else min(1.0, inter.toDouble() / union)
    }

    private fun oldSimilarShare(c: Candidate, taste: Taste): Double {
        if (c.itemId in taste.similarToLiked) return 1.0
        if (c.genreIds.isEmpty()) return 0.0
        val best = taste.likedGenres.maxOfOrNull { oldJaccard(c.genreIds, it) } ?: 0.0
        return best * DiscoverLogic.GENRE_SIMILARITY_SHARE
    }

    private fun oldRank(all: List<Candidate>, req: Request, taste: Taste, ex: Exclusions): List<Scored> =
        DiscoverLogic.filter(all, req.type, ex).filter { DiscoverLogic.genreMatches(it, req.genre) }
            .map { c ->
                // Only the part "similar" was changed: the other parts come from the present code, without liked titles
                val p = DiscoverLogic.score(c, req, taste.copy(likedGenres = emptyList())).parts
                Scored(c, p.copy(similar = if (taste.personal) DiscoverLogic.W_SIMILAR * oldSimilarShare(c, taste) else 0.0))
            }
            .sortedWith(compareByDescending<Scored> { it.score }
                .thenByDescending { DiscoverLogic.jitter(req.seed, it.candidate.itemId) }
                .thenBy { it.candidate.itemId })
            .distinctBy { it.candidate.tmdbKey }

    private fun oldReplacement(ranked: List<Scored>, cards: List<Scored>, index: Int, skip: Set<String>): Scored? {
        val others = cards.filterIndexed { i, _ -> i != index }
        val onScreen = cards.mapTo(HashSet()) { it.candidate.itemId }
        val left = ranked.filter { it.candidate.itemId !in onScreen && it.candidate.itemId !in skip }
        return DiscoverLogic.diverse(left, 1, others).firstOrNull() ?: left.firstOrNull()
    }

    // ---- Ranking ----

    @Test fun rankingIsTheSameForEveryMoodAndForLargeLists() {
        val all = pool(DiscoverPoolLogic.MAX_POOL, 1)
        val taste = taste(60, 2)
        for ((i, mood) in Mood.values().withIndex()) {
            val req = Request(mood, TimeSlot.values()[i % TimeSlot.values().size], ContentType.values()[i % 3], seed = 77L + i)
            val old = oldRank(all, req, taste, Exclusions(itemIds = setOf("i5")))
            assertTrue(old.size > 1_000)
            assertEquals(mood.key, old, DiscoverLogic.rank(all, req, taste, Exclusions(itemIds = setOf("i5"))))
        }
    }

    @Test fun rankingIsTheSameWithTheMostLikedTitles() {
        val all = pool(1_500, 3)
        val taste = taste(DiscoverPrefsLogic.SIGNALS_MAX, 4)
        val req = Request(Mood.FUNNY, TimeSlot.UP_TO_120, ContentType.BOTH, seed = 5)
        assertEquals(oldRank(all, req, taste, Exclusions()), DiscoverLogic.rank(all, req, taste, Exclusions()))
    }

    @Test fun rankingIsTheSameWithoutLikedTitlesOrPersonalSuggestions() {
        val all = pool(500, 6)
        val req = Request(Mood.SCARY, TimeSlot.ANY, ContentType.BOTH, seed = 1)
        for (t in listOf(Taste(), Taste(likedGenres = listOf(emptyList())), taste(30, 7).copy(personal = false)))
            assertEquals(oldRank(all, req, t, Exclusions()), DiscoverLogic.rank(all, req, t, Exclusions()))
    }

    @Test fun overlapIsTheSameForDoubledGenresAndAnyOrder() {
        val r = Random(8)
        val liked = List(200) { genres(r, 6) } + listOf(emptyList(), listOf(18, 18), listOf(18, 35), listOf(35, 18))
        val prepared = LikedGenres(liked)
        repeat(3_000) {
            val g = genres(r, 6)
            assertEquals(liked.maxOf { l -> oldJaccard(g, l) }, prepared.best(g), 0.0)
        }
        assertEquals(0.0, LikedGenres(emptyList()).best(listOf(18)), 0.0)
        assertEquals(0.0, LikedGenres(listOf(emptyList())).best(listOf(18)), 0.0)
        assertEquals(0.0, prepared.best(emptyList()), 0.0)
    }

    // ---- "Next" ----

    private fun ranking(n: Int, seed: Long, names: Int, shown: Set<String>): List<Scored> {
        val r = Random(seed)
        return F.distinctTitles(pool(n, seed, names).map { Scored(it, Parts(r.nextDouble(), 0.0, 0.0, 0.0, 0.0, 0.0)) }, shown)
    }

    @Test fun nextIsTheSameTitleAsBefore() {
        val r = Random(9)
        var none = 0
        repeat(600) { n ->
            val before = if (n % 2 == 0) emptySet() else F.shownTitleKeys(pool(5, n.toLong(), 30))
            val ranked = ranking(5 + r.nextInt(120), n.toLong(), 60, before)
            // Mostly the best titles are on screen or were shown, by id or only by name
            val cards = ranked.filter { r.nextInt(4) != 0 }.take(5)
            val index = if (cards.isEmpty()) 0 else r.nextInt(cards.size)
            val some = ranked.filterIndexed { i, _ -> if (n % 5 == 0) i % 9 != 0 else r.nextInt(3) == 0 }
            val skip = some.filter { r.nextBoolean() }.mapTo(HashSet()) { it.candidate.itemId }
            val titles = before + F.shownTitleKeys((some + cards).map { it.candidate })
            val old = oldReplacement(F.distinctTitles(ranked, titles), cards, index, skip)
            if (old == null) none++
            assertEquals("run $n", old, S.replacement(ranked, cards, index, skip) { F.notShown(it, titles) })
            assertEquals("run $n, without titles", oldReplacement(ranked, cards, index, skip), S.replacement(ranked, cards, index, skip))
        }
        assertTrue("both a title and the end of the ranking were compared", none in 1..500)
    }

    @Test fun nextAsksForTheNameOfAFewTitlesOnly() {
        val ranked = ranking(DiscoverPoolLogic.MAX_POOL, 10, 1_000_000, emptySet())
        val cards = DiscoverLogic.diverse(ranked)
        var asked = 0
        val next = S.replacement(ranked, cards, 0, cards.mapTo(HashSet()) { it.candidate.itemId }) { asked++; true }
        assertTrue(next != null)
        assertTrue("asked $asked of ${ranked.size}", asked <= 2)
    }
}
