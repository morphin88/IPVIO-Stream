package com.ipvio.stream

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CancellationException

/** T-584 (S12-07): a search pass over the titles ends soon after the typing went on, and finds the same as before when it does not. */
class SearchStopTest {
    private val words = listOf("Matrix", "Matriz", "Am\u00E9lie", "Spider-Man", "River", "Night", "The Last Garden", "Crime & Sons", "Harbour", "Signal")
    private val kinds = listOf(Kind.MOVIE, Kind.SERIES, Kind.LIVE)
    private val items = (0 until 60_000).map { Item("i$it", kinds[it % 3], "${words[it % words.size]} ${words[(it / 7) % words.size]} $it", null, "", null, "") }
    private val index = SearchIndex(items)
    private fun ids(t: Triple<List<Item>, List<Item>, List<Item>>) = listOf(t.first, t.second, t.third).map { l -> l.map { it.id } }

    /** Texts with many hits, with the typo pass, and without any hit. */
    private val texts = listOf("matrix", "ma", "amelie", "spidermann", "harbuor signal", "zzzzzz", "59999", "")

    @Test fun askingForAStopDoesNotChangeTheHits() {
        for (q in texts) {
            var asked = 0
            assertEquals(q, ids(index.find(q)), ids(index.find(q) { asked++ }))
            val passes = if (q.isEmpty()) 0 else if (q in setOf("spidermann", "harbuor signal", "zzzzzz")) 2 else 1
            if (passes > 0) assertTrue("$q asked $asked times", asked >= passes * (items.size / SearchIndex.STOP_CHECK_EVERY))
        }
    }

    @Test fun exactFirstWithAStopKeepsTheOrder() {
        for (q in texts) {
            val n = SearchIndex.norm(q)
            val (exact, typo) = items.partition { SearchIndex.norm(it.title).contains(n) }
            assertEquals(q, exact + typo, SearchIndex.exactFirst(items, q))
            assertEquals(q, exact + typo, SearchIndex.exactFirst(items, q) { })
        }
    }

    @Test fun everyPassEndsAtTheNextLook() {
        // "zzzzzz" has no hit: the first looks belong to the exact pass, the later ones to the typo pass
        val perPass = (items.size + SearchIndex.STOP_CHECK_EVERY - 1) / SearchIndex.STOP_CHECK_EVERY
        for (at in listOf(1, 3, perPass, perPass + 1, 2 * perPass)) {
            var asked = 0
            val r = runCatching { index.find("zzzzzz") { if (++asked == at) throw CancellationException() } }
            assertTrue("$at", r.exceptionOrNull() is CancellationException)
            assertEquals(at, asked)
        }
        var asked = 0
        val r = runCatching { SearchIndex.exactFirst(items, "matrix") { if (++asked == 2) throw CancellationException() } }
        assertTrue(r.exceptionOrNull() is CancellationException)
        assertEquals(2, asked)
    }

    /** As the search screen does it: the pass runs in a coroutine that is cancelled when the text changes. */
    @Test fun aCancelledSearchStopsRunning() = runBlocking {
        val began = CompletableDeferred<Unit>()
        val goOn = CompletableDeferred<Unit>()
        var asked = 0
        val job = async(Dispatchers.Default) {
            index.find("zzzzzz") { asked++; began.complete(Unit); runBlocking { goOn.await() }; ensureActive() }
        }
        began.await()
        job.cancel()
        goOn.complete(Unit)
        job.join()
        assertTrue(job.isCancelled)
        assertEquals(1, asked)
    }
}
