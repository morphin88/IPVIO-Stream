package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CancellationException

/** T-584 (S12-05): the programme search gets past channels without programme and past channels that answer with an error. */
class ProgAskLogicTest {
    private val per = ProgSearchLogic.XTREAM_FETCH_PER_REQUEST

    /** A provider: channels below [empty] have no shows, those below [broken] answer with an error, the others have shows. */
    private class Provider(val empty: Int, val broken: Int) {
        val nothing = EmptyAnswers<Int>()
        val failed = EmptyAnswers<Int>()
        val cached = HashSet<Int>()
        val asked = ArrayList<Int>()

        fun pause(channels: List<Int>, now: Long): List<Int> {
            val l = ProgAskLogic.next(channels, open = { it !in cached }, resting = { nothing.skip(it, now) || failed.skip(it, now) })
            for (c in l) {
                asked.add(c)
                when { c < empty -> nothing.empty(c, now); c < broken -> ProgAskLogic.noteFailed(failed, c, now); else -> cached.add(c) }
            }
            return l
        }
    }

    @Test fun laterChannelsGetTheirTurnBehindChannelsWithoutProgramme() {
        val p = Provider(empty = 50, broken = 90)
        val all = (0 until 200).toList()
        val turns = (0 until 5).map { p.pause(all, 1_000_000L + it * 1_000L) }
        assertEquals((0 until 200).chunked(per), turns)
        assertEquals("no channel twice", p.asked.distinct(), p.asked)
        assertEquals((90 until 200).toSet(), p.cached)
        assertEquals(emptyList<Int>(), p.pause(all, 1_006_000L))
    }

    @Test fun neverMoreThanFortyAtOnceAndInTheOrderOfTheList() {
        val all = (0 until 60_000).toList()
        assertEquals(40, per)
        assertEquals((0 until per).toList(), ProgAskLogic.next(all, open = { true }, resting = { false }))
        assertEquals((1 until 2 * per step 2).toList(), ProgAskLogic.next(all, open = { it % 2 == 1 }, resting = { false }))
    }

    @Test fun aFailedChannelIsAskedAgainAfterAMinuteAndAnEmptyOneAfterTwo() {
        val m = EmptyAnswers<String>()
        ProgAskLogic.noteFailed(m, "a", 5_000_000L)
        m.empty("b", 5_000_000L)
        assertTrue(m.skip("a", 5_000_000L) && m.skip("a", 5_059_999L))
        assertFalse(m.skip("a", 5_060_000L))
        assertTrue(m.skip("b", 5_060_000L))
        assertFalse(m.skip("b", 5_120_000L))
    }

    @Test fun thePassOverALongListCanBeEnded() {
        var looked = 0
        val r = runCatching {
            ProgAskLogic.next((0 until 60_000).toList(), stop = { if (looked > 0) throw CancellationException() }, open = { looked++; false }, resting = { false })
        }
        assertTrue(r.exceptionOrNull() is CancellationException)
        assertEquals(ProgSearchLogic.CANCEL_CHECK_EVERY, looked)
    }
}
