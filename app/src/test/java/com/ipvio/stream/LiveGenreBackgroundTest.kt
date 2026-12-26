package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** T-277 (ANR 01, 08, 10): genre rows and quality bundles of a 60,000-channel list, computed off the UI thread. */
class LiveGenreBackgroundTest {
    private val live = BigLiveList.make()

    /** The genre split as it was computed before T-277 (one filter per genre, empty genres left out). */
    private fun reference(l: List<Item>): Map<String, List<Item>> {
        val out = LinkedHashMap<String, List<Item>>()
        for (g in LiveGenre.ALL) l.filter { LiveGenre.matches(g, it) }.takeIf { it.isNotEmpty() }?.let { out[g.key] = it }
        return out
    }

    @Test fun split_givesTheSameGenresAsBefore() {
        val r = LiveGenre.split(live)
        val ref = reference(live)
        assertEquals(ref.keys.toList(), r.keys.toList())
        ref.forEach { (k, v) -> assertEquals(k, v, r[k]) }
        assertTrue(r.getValue("GEN:sport").isNotEmpty())
    }

    /** T-516: categories and titles that hit different genres, and a movie in a sports category (sport counts channels only). */
    @Test fun split_givesTheSameGenresForMixedCategoriesAndKinds() {
        val groups = listOf("Sport HD", "Kids", "Movies", "News", "Other", "")
        val titles = listOf("CNN", "Disney Junior", "Sky Cinema", "MTV Music", "Discovery", "Fussball Live: A", "Plain 1")
        val l = groups.flatMap { g -> titles.mapIndexed { n, t ->
            Item("$g|$t", if (n % 3 == 0) Kind.MOVIE else Kind.LIVE, t, null, "u", null, g)
        } }
        val r = LiveGenre.split(l)
        val ref = reference(l)
        assertEquals(ref.keys.toList(), r.keys.toList())
        ref.forEach { (k, v) -> assertEquals(k, v, r[k]) }
    }

    @Test fun split_isComputedOnce_andReusedForTheSameList() {
        val l = BigLiveList.make()
        assertNull(LiveGenre.cached(l))
        val first = LiveGenre.split(l)
        assertSame(first, LiveGenre.cached(l))
        assertSame(first, LiveGenre.split(l))
        // an equal list that is another object is not mistaken for the cached one
        assertNull(LiveGenre.cached(ArrayList(l)))
    }

    @Test fun cached_doesNotWaitForARunningPass() {
        val other = BigLiveList.make(5_000)
        LiveGenre.split(other)
        val big = BigLiveList.make()
        val started = CountDownLatch(1)
        val t = Thread { started.countDown(); LiveGenre.split(big) }
        t.start()
        started.await(5, TimeUnit.SECONDS)
        val t0 = System.nanoTime()
        repeat(200) { LiveGenre.cached(other) }
        assertTrue("cached() must not wait for the pass", System.nanoTime() - t0 < TimeUnit.MILLISECONDS.toNanos(500))
        t.join(60_000)
        assertTrue(LiveGenre.cached(big) != null)
    }

    @Test fun twoCallersForOneList_shareOneResult() {
        val l = BigLiveList.make(20_000)
        var a: Any? = null
        val t = Thread { a = LiveGenre.split(l) }
        t.start()
        val b = LiveGenre.split(l)
        t.join(60_000)
        assertSame(a, b)
    }

    @Test fun bundle_sameResultAsBefore_cachedOnlyForBigLists() {
        val small = live.take(LiveBundleLogic.CACHE_MIN)
        LiveBundleLogic.bundle(small)
        assertNull(LiveBundleLogic.cached(small))
        val r = LiveBundleLogic.bundle(live)
        assertSame(r, LiveBundleLogic.cached(live))
        assertSame(r, LiveBundleLogic.bundle(live))
        // fewer rows than channels (HD / FHD / SD of one channel are one row), every channel kept as a row or a variant
        assertTrue(r.list.size < live.size)
        val inVariants = r.variants.values.sumOf { it.size } - r.variants.size
        assertEquals(live.size, r.list.size + inVariants)
    }

    @Test fun forInput_neverShowsTheResultOfAnotherList() {
        val a = BigLiveList.make(10)
        val b = BigLiveList.make(10)
        assertEquals("x", ListWorkLogic.forInput(a to "x", a))
        assertNull(ListWorkLogic.forInput(a to "x", b))
        assertNull(ListWorkLogic.forInput<String>(null, a))
    }
}
