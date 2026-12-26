package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.ref.WeakReference

/** T-569: caches that belong to one list object do not keep the lists of earlier playlists in memory. */
class OldListLogicTest {
    /** Runs the garbage collector until [ref] is empty. */
    private fun collected(ref: WeakReference<*>): Boolean {
        repeat(100) { if (ref.get() == null) return true; System.gc(); Thread.sleep(20) }
        return ref.get() == null
    }

    // Lists are made in functions of their own, so that no local variable of a test still holds them
    private fun storedAndForgotten(c: ListResults<Item, String>, name: String): WeakReference<List<Item>> {
        val l = BigLiveList.make(50)
        c.put(l, name)
        return WeakReference(l)
    }

    @Test fun aResultIsFoundOnlyWithTheSameListObject() {
        val c = ListResults<Item, String>(3)
        val a = BigLiveList.make(10)
        c.put(a, "a")
        assertEquals("a", c.get(a))
        assertNull(c.get(ArrayList(a)))
    }

    @Test fun theOldestResultGoesFirst() {
        val c = ListResults<Item, Int>(3)
        val lists = List(4) { BigLiveList.make(5) }
        lists.forEachIndexed { n, l -> c.put(l, n) }
        assertNull(c.get(lists[0]))
        assertEquals(listOf(1, 2, 3), lists.drop(1).map { c.get(it) })
    }

    @Test fun aListNobodyUsesIsFreedWithItsResult_theOneInUseStays() {
        val c = ListResults<Item, String>(3)
        val inUse = BigLiveList.make(50)
        c.put(inUse, "now")
        val old = storedAndForgotten(c, "old")
        assertTrue("the cache must not hold the list", collected(old))
        c.dropGone()
        assertEquals(1, c.size)
        assertEquals("now", c.get(inUse))
    }

    @Test fun genresAndVersionsDoNotHoldTheirList() {
        fun split(): WeakReference<List<Item>> { val l = BigLiveList.make(1_000); LiveGenre.split(l); LiveBundleLogic.bundle(l); return WeakReference(l) }
        assertTrue(collected(split()))
    }

    @Test fun aNewPlaylistDropsTheResultsOfTheFormerOne_notItsOwn() {
        val c = ListResults<Item, String>(6)
        val old = BigLiveList.make(100)
        val shown = BigLiveList.make(100)   // equal titles, other objects: a playlist read again
        val filtered = shown.filter { it.group.startsWith("DE") }
        c.put(old, "old"); c.put(shown, "all"); c.put(filtered, "filtered")
        c.dropOthers(shown) { true }
        assertNull(c.get(old))
        assertEquals("all", c.get(shown))
        assertEquals("filtered", c.get(filtered))
    }

    @Test fun aResultForANewerListIsNeverDropped() {
        val c = ListResults<Item, String>(6)
        val a = BigLiveList.make(20)
        val b = BigLiveList.make(20)
        val older = BigLiveList.make(20)
        c.put(older, "older")
        // the newer list b is shown and its result stored while the pass for a is at work
        c.dropOthers(a) { c.put(b, "b"); true }
        assertEquals("b", c.get(b))
        assertNull(c.get(older))
        // a is not shown any more: nothing is dropped
        c.dropOthers(a) { false }
        assertEquals("b", c.get(b))
    }

    @Test fun theIndexServesUntilTheNextOneIsReady_butDoesNotHoldItsList() {
        val i = ListIndex<Item, Map<String, Int>>(emptyMap())
        fun build(): WeakReference<List<Item>> { val l = BigLiveList.make(50); i.set(l, "p1", mapOf("x" to 1)); assertTrue(i.isFor(l)); return WeakReference(l) }
        assertTrue(collected(build()))
        i.dropUnlessOf("p1", empty = false)   // a new list of the same playlist
        assertEquals(1, i.value["x"])
        assertFalse(i.isFor(BigLiveList.make(50)))
    }

    @Test fun theIndexOfAnotherPlaylistGoes() {
        val l = BigLiveList.make(5)
        val i = ListIndex<Item, String>("none")
        i.set(l, "p1", "one"); i.dropUnlessOf("p2", empty = false); assertEquals("none", i.value)
        i.set(l, "p1", "one"); i.dropUnlessOf(null, empty = false); assertEquals("none", i.value)
        i.set(l, "p1", "one"); i.dropUnlessOf("p1", empty = true); assertEquals("none", i.value)
        // sample entries have no address and keep their index
        i.set(l, null, "demo"); i.dropUnlessOf(null, empty = false); assertEquals("demo", i.value)
    }

    @Test fun aReloadThatTookTheTitlesOutFreesTheirIndex_notTheNewOne() {
        val whole = BigLiveList.make(50)
        val less = whole.take(5)
        val i = ListIndex<Item, String>("none")
        i.set(whole, "p1", "whole")
        i.dropUnlessFor(whole); assertEquals("whole", i.value)
        i.dropUnlessFor(less); assertEquals("none", i.value)
        i.set(less, "p1", "less"); i.dropUnlessFor(less); assertEquals("less", i.value)
    }

    @Test fun theCategoriesOfThePageStayWhileThePageHasThem() {
        val page: List<Pair<String, List<Item>>> = listOf("A" to BigLiveList.make(3))
        BrowseSiblings.entries = page
        System.gc()
        assertSame(page, BrowseSiblings.entries)
        fun left(): WeakReference<*> { val l = listOf("B" to BigLiveList.make(3)); BrowseSiblings.entries = l; return WeakReference(l) }
        assertTrue(collected(left()))
        assertTrue(BrowseSiblings.entries.isEmpty())
        assertNotNull(page)
    }
}
