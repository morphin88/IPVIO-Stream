package com.ipvio.stream

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class SportFeedLogicTest {
    @Test fun theFirstAnswerIsShownAtOnceAndTheFollowingOnesTogether() = runBlocking {
        val signals = Channel<Unit>(Channel.CONFLATED)
        var data = 0
        val shown = ArrayList<Int>()
        val job = launch { SportFeedLogic.publishCollected(signals, 300) { shown.add(data) } }
        data++; signals.trySend(Unit)
        delay(50)
        assertEquals(listOf(1), shown)
        repeat(4) { data++; signals.trySend(Unit) }
        delay(50)
        assertEquals(listOf(1), shown)
        delay(1_000)
        assertEquals(listOf(1, 5), shown)
        data++; signals.trySend(Unit)
        delay(50)
        assertEquals(listOf(1, 5, 6), shown)
        signals.close()
        job.join()
    }
}
