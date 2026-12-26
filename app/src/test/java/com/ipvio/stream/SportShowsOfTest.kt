package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** T-593: the shows of the Channels tab, computed in the background, are the ones the page computed before. */
class SportShowsOfTest {
    private val nowSec = 1_800_000_000L
    private val all: List<ChShow> = (0 until 4_000).map { i ->
        val ch = Item("c${i % 400}", Kind.LIVE, "Sky Sport ${i % 400}", null, "http://h/$i.ts", null, "Sport")
        val start = nowSec - 7_200 + (i % 97) * 2_400L
        val cat = listOf("Tennis", "Golf", SportLogic.catName(SportLogic.OTHER))[i % 3]
        ChShow(SportLogic.Slot(ch, EpgEntry("Show ${i % 50} NBA", "", start, start + 5_400), i % 5 == 0), SportFilterLogic.sportKeyOfCat(cat), cat, i % 7 == 0)
    }

    /** The code that ran while the page was composed. */
    private fun before(sports: Set<String>, favOnly: Boolean): SportShows {
        val view = SportFilterLogic.filter(all, sports, favOnly, { it.sport }, { it.fav })
        val slots = SportLogic.current(view.map { it.s }, nowSec, 48 * 3600L)
        val (now, soon) = SportLogic.display(slots, 600)
        val byShow = view.associate { (it.s.ch.id + "|" + it.s.prog.start) to it.cat }
        return SportShows(all, now, soon.distinctBy { it.ch.id + "|" + it.prog.start }, (now + soon).associate { System.identityHashCode(it) to byShow[it.ch.id + "|" + it.prog.start].orEmpty() }, nowSec)
    }

    private fun lines(s: SportShows) = (s.now + s.soon).map { it.ch.id + "|" + it.prog.start + "|" + it.live + "|" + s.category(it) }

    @Test fun sameShowsInTheSameOrder() {
        for (sports in listOf(emptySet(), setOf(SportFilterLogic.sportKeyOfCat("Tennis")))) for (fav in listOf(false, true)) {
            val a = before(sports, fav)
            val b = sportShowsOf(all, nowSec, sports, fav)
            assertEquals(lines(a), lines(b))
            assertEquals(a.now.size, b.now.size)
            assertEquals(true, a.now.isNotEmpty() && a.soon.isNotEmpty())
            assertSame(all, b.all)
            assertEquals(nowSec, b.nowSec)
        }
    }
}
