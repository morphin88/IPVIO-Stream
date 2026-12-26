package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

/** T-549: the shown list of `PlaylistStore`: one value for the loaded and the filtered list, titles that are added, one list replaced by another. */
class ShownListLogicTest {
    private val live = BigLiveList.make()
    private val none = ShownList<Item>(emptyList(), emptyList(), -1, false)
    private fun noAdult(l: List<Item>) = l.filterNot { ParentalLogic.isAdult(it.group, it.title) }
    private fun movie(id: String, lang: String = "de") = Item(id, Kind.MOVIE, "Movie $id", null, "http://example.invalid/$id.mp4", null, "Movies", lang = lang)

    /** What `PlaylistStore.channels` returns for [now] while the filters have the number [ver]. */
    private fun read(now: ShownList<Item>, ver: Int, hideAdult: Boolean): List<Item> =
        when (ListWorkLogic.interim(true, ver == now.ver, hideAdult, now.adult)) {
            ListWorkLogic.Interim.EMPTY -> emptyList()
            else -> now.items
        }

    @Test fun anEqualList_keepsTheObjects_andIsShownAtOnce() {
        val first = ShownListLogic.replace(none, live, 1, true, ::noAdult)
        assertEquals(noAdult(live), read(first, 1, true))
        val again = ShownListLogic.replace(first, live.map { it.copy() }, 1, true, ::noAdult)
        assertSame(first, again)                                      // before: empty until the filters had run again
        assertSame(first.items, read(again, 1, true))
    }

    @Test fun anEqualList_withAnotherFilterState_keepsTheObjects() {
        val first = ShownListLogic.replace(none, live, 1, true, ::noAdult)
        val again = ShownListLogic.replace(first, ArrayList(live), 2, true, ::noAdult)
        assertNotSame(first, again)
        assertEquals(2, again.ver)
        assertSame(first.raw, again.raw)
        assertSame(first.items, again.items)
        val refiltered = ShownListLogic.refiltered(again, again.raw, noAdult(live), 3, true)
        assertSame(first.items, refiltered.items)
    }

    @Test fun withoutFilters_theLoadedListIsTheShownOne() {
        val a = ShownListLogic.replace(none, live, 1, false) { it }
        assertSame(live, a.raw); assertSame(live, a.items)
        assertSame(a, ShownListLogic.replace(a, ArrayList(live), 1, false) { it })
        val b = ShownListLogic.replace(a, live.drop(1), 1, false) { it }
        assertSame(b.raw, b.items); assertEquals(live.size - 1, b.raw.size)
    }

    @Test fun aFilterSwitchedWhileTheFiltersRun_makesTheResultOutOfDate() {
        var hideAdult = false; var ver = 1
        // Parental control is switched on after the filters began: number and switch were read before
        val now = ShownListLogic.replace(none, live, ver, hideAdult) { hideAdult = true; ver = 2; it }
        assertTrue(now.items.any { ParentalLogic.isAdult(it.group, it.title) })
        assertTrue(read(now, ver, hideAdult).isEmpty())               // never an adult title, the filters run again
    }

    @Test fun addedTitles_giveTheSameListAsFilteringEverything() {
        val add = listOf(movie("m1"), movie("m2").copy(group = "XXX Adult"), movie("m3"))
        val all = add + live
        val now = ShownListLogic.replace(none, live, 5, true, ::noAdult)
        val passes = ArrayList<Int>()
        val next = ShownListLogic.added(now, add, all, 5, true) { passes += it.size; noAdult(it) }
        assertEquals(noAdult(all), next.items)
        assertSame(all, next.raw)
        assertEquals(listOf(3), passes)                               // only the new titles go through the filters
        val late = ShownListLogic.added(now, add, all, 6, true, ::noAdult)
        assertEquals(noAdult(all), late.items); assertEquals(6, late.ver)
        val open = ShownListLogic.replace(none, live, 5, false) { it }
        assertSame(all, ShownListLogic.added(open, add, all, 5, false) { it }.items)
    }

    /** `appendItems` before T-549: every id of the list in a set, kept until the list is replaced. */
    private class IdSet(private var base: List<Item>) {
        private val ids = HashSet<String>().also { s -> base.forEach { s.add(it.id) } }
        fun fresh(add: List<Item>, hidden: Set<String>) = add.filter { it.lang !in hidden && ids.add(it.id) }.also { base = it + base }
    }

    @Test fun newTitles_areTheSameAsWithTheIdSet() {
        val old = IdSet(live)
        var base = live
        val hidden = setOf("tr")
        val portions = listOf(
            listOf(movie("a"), movie("b", "tr"), movie("a"), live[0], movie("c"), live[live.size - 1]),
            listOf(movie("b", "tr"), movie("b"), movie("c"), live[31_000]),
            List(400) { movie("p${it % 250}", if (it % 7 == 0) "tr" else "en") } + live.subList(100, 300),
            live.subList(0, 50), emptyList()
        )
        for (p in portions) {
            val want = old.fresh(p, hidden)
            val got = ShownListLogic.fresh(base, p, { it.id }) { it.lang !in hidden }
            assertEquals(want, got)
            base = got + base
        }
    }

    @Test fun missingTitles_areTheOnesNotInTheList() {
        val wanted = LinkedHashSet(listOf("x1", live[5].id, "x2", live[59_999].id, live[0].id, "x3"))
        val have = live.mapTo(HashSet()) { it.id }
        assertEquals(wanted.filter { it !in have }, ShownListLogic.missing(wanted, live) { it.id })
        assertTrue(ShownListLogic.missing(emptySet(), live) { it.id }.isEmpty())
        assertTrue(ShownListLogic.missing(listOf(live[7].id), live) { it.id }.isEmpty())
    }

    @Test fun aChange_worksOnlyOnTheListItWasMadeFrom() {
        val l = ActiveList<String>()
        val a = listOf("a1"); val b = listOf("b1")
        var shown = emptyList<String>()
        l.set("A", a) { shown = a }
        assertTrue(l.change("A", a, listOf("a0", "a1")) { shown = listOf("a0", "a1") })
        assertFalse(l.change("A", a, listOf("late", "a1")) { shown = listOf("late") })      // the list was changed meanwhile
        l.set("B", b) { shown = b }
        assertFalse(l.change("A", l.items, listOf("a0", "b1")) { shown = listOf("a0") })    // another playlist
        assertEquals("B", l.url); assertSame(b, l.items); assertSame(b, shown)
        l.set(null, emptyList()) { shown = emptyList() }
        assertFalse(l.change("B", b, b) { shown = b })                                      // emptied: it does not come back
        assertTrue(shown.isEmpty())
    }

    /** `PlaylistStore` in small: the same steps and locks. Every id starts with the address of its playlist. */
    private class Store {
        val own = ActiveList<String>()
        private val listWork = Any()
        @Volatile var shown = ShownList<String>(emptyList(), emptyList(), 0, true)
        private fun filter(l: List<String>) = l.filterNot { it.endsWith("x") }

        fun show(url: String, items: List<String>) = synchronized(listWork) { own.set(url, items); rebuild() }

        private fun rebuild() {
            val u = own.url ?: return
            val base = own.items
            val next = ShownListLogic.replace(shown, base, 0, true, ::filter)
            Thread.yield()
            own.change(u, base, base) { shown = next }
        }

        fun append(u: String, add: List<String>): List<String> = synchronized(listWork) {
            val base = own.items
            val fresh = ShownListLogic.fresh(base, add, { it }) { true }
            if (fresh.isEmpty()) return fresh
            val now = shown
            val next = fresh + base
            val s = ShownListLogic.added(now, fresh, if (now.raw === base) next else fresh + now.raw, 0, true, ::filter)
            Thread.yield()
            if (own.change(u, base, next) { if (shown.raw === now.raw) shown = s }) fresh else emptyList()
        }

        fun empty() = own.set(null, emptyList()) { shown = ShownList(emptyList(), emptyList(), 0, true) }

        /** Address, titles and shown list of one moment. */
        fun look(): Triple<String?, List<String>, ShownList<String>> {
            var r: Triple<String?, List<String>, ShownList<String>>? = null
            own.step { r = Triple(own.url, own.items, shown) }
            return r!!
        }
    }

    @Test fun titlesOfOnePlaylist_neverLandInAnother_andNoneIsLost() {
        val s = Store()
        val wrong = AtomicReference<String?>(null)
        val stop = AtomicBoolean(false)
        val lists = listOf("A", "B", "C").associateWith { u -> List(300) { "$u-$it" + if (it % 10 == 0) "x" else "" } }
        s.show("A", lists.getValue("A"))
        val adders = lists.keys.map { u ->
            thread {
                var n = 0
                while (!stop.get()) {
                    if (s.own.url != u) { Thread.yield(); continue }
                    s.append(u, listOf("$u+${n}", "$u+${n}x", "$u-5")); n++
                }
            }
        }
        val reader = thread {
            while (!stop.get()) {
                val (u, items, shown) = s.look()
                val bad = items.firstOrNull { u == null || !it.startsWith(u) } ?: shown.items.firstOrNull { it.endsWith("x") }
                if (bad != null) wrong.compareAndSet(null, "$bad in $u")
                if (u == null && shown.raw.isNotEmpty()) wrong.compareAndSet(null, "titles without a playlist")
                if (shown.items.size != shown.raw.count { !it.endsWith("x") }) wrong.compareAndSet(null, "loaded and filtered list of two moments")
            }
        }
        val emptier = thread { while (!stop.get()) { s.empty(); Thread.sleep(1) } }   // the main thread: does not wait for the work
        repeat(3_000) { val u = listOf("A", "B", "C")[it % 3]; s.show(u, lists.getValue(u)) }
        stop.set(true)
        (adders + reader + emptier).forEach { it.join() }
        assertEquals(null, wrong.get())

        // Without another playlist in between, everything two threads add stays, in the titles and on screen
        s.show("A", lists.getValue("A"))
        val added = (1..2).map { t -> thread { repeat(300) { assertEquals(1, s.append("A", listOf("A*$t-$it")).size) } } }
        added.forEach { it.join() }
        assertEquals(900, s.own.items.size)
        assertEquals(s.own.items.filterNot { it.endsWith("x") }, s.shown.items)
    }
}
