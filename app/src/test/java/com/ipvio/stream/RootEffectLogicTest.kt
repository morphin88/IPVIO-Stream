package com.ipvio.stream

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-555: what the effects of the root screen compare, and how long a request from outside waits. */
class RootEffectLogicTest {
    /** A title that counts how often it is compared by content. */
    private class Title(val n: Int, val count: IntArray) {
        override fun equals(other: Any?): Boolean { count[0]++; return other is Title && other.n == n }
        override fun hashCode(): Int = n
    }

    private val compared = IntArray(1)
    private fun titles(n: Int, last: Int = n - 1) = List(n) { Title(if (it == n - 1) last else it, compared) }

    @Test fun theSameListObjectIsEqual() {
        val l = titles(3)
        assertEquals(ListRun(l), ListRun(l))
        assertEquals(ListRun(l).hashCode(), ListRun(l).hashCode())
        assertEquals(0, compared[0])
    }

    @Test fun anotherListObjectIsAChangeWithoutLookingAtItsTitles() {
        assertNotEquals(ListRun(titles(3)), ListRun(titles(3)))
        assertEquals(0, compared[0])
    }

    @Test fun anotherRunNumberIsAChangeOfTheSameList() {
        val l = titles(3)
        assertNotEquals(ListRun(l, 0), ListRun(l, 1))
        assertEquals(ListRun(l, 1), ListRun(l, 1))
    }

    /** The lists a flow of the root hands out for a start value and the steps after it. */
    private fun collected(flow: Flow<List<Title>>, vararg steps: () -> Unit): List<List<Title>> = runBlocking {
        val seen = ArrayList<List<Title>>()
        val job = launch { flow.collect { seen.add(it) } }
        delay(20)
        compared[0] = 0
        for (s in steps) {
            val before = seen.size
            s()
            Snapshot.sendApplyNotifications()
            withTimeoutOrNull(300) { while (seen.size == before) delay(5) }
        }
        job.cancel()
        seen
    }

    @Test fun oneNewTitleAtTheEndOfABigListCostsNoComparison() {
        val old = titles(60_000)
        val new = titles(60_000, last = -1)
        val state = mutableStateOf(old, androidx.compose.runtime.referentialEqualityPolicy())
        val seen = collected(snapshotFlow { ListRun(state.value) }.map { it.list }, { state.value = new })
        assertEquals(2, seen.size)
        assertSame(new, seen[1])
        assertEquals(0, compared[0])
    }

    @Test fun theBlockRunsAgainForTheSameListOnlyWithAnotherRunNumber() {
        val l = titles(10)
        val state = mutableStateOf(l)
        val run = mutableIntStateOf(0)
        val other = mutableIntStateOf(0)
        val flow = snapshotFlow { other.intValue; ListRun(state.value, run.intValue) }.map { it.list }
        // An unrelated change that is read in the flow, a return to the app, the same list written again
        val seen = collected(flow, { other.intValue++ }, { run.intValue++ }, { state.value = l })
        assertEquals(2, seen.size)
        assertSame(l, seen[1])
    }

    @Test fun aRequestSurvivesASlowFirstLoad() {
        val min = 60_000L
        assertFalse(OpenRequestLogic.expired(ageMs = 0))
        // An hour of loading, nothing on screen yet
        assertFalse(OpenRequestLogic.expired(ageMs = 60 * min, idleMs = 0))
        assertTrue(OpenRequestLogic.AGE_MAX_MS > 4 * LoadFun.HINT_AFTER)
    }

    @Test fun aRequestThatIsNotInTheListEndsAfterFiveIdleMinutes() {
        val min = 60_000L
        assertFalse(OpenRequestLogic.expired(ageMs = 5 * min, idleMs = 5 * min - 1))
        assertTrue(OpenRequestLogic.expired(ageMs = 5 * min, idleMs = 5 * min))
    }

    @Test fun aRequestNeverOutlivesTheAgeLimit() {
        assertFalse(OpenRequestLogic.expired(OpenRequestLogic.AGE_MAX_MS - 1))
        assertTrue(OpenRequestLogic.expired(OpenRequestLogic.AGE_MAX_MS))
    }
}
