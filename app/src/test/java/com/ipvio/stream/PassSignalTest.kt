package com.ipvio.stream

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-666: the age ratings of the Kids hub wait for the genre detection through this signal. */
class PassSignalTest {
    @Test
    fun returnsAtOnceWhenNoPassWasStarted() = runBlocking {
        PassSignal().await()
    }

    @Test
    fun waitsUntilThePassHasEnded() = runBlocking {
        val signal = PassSignal()
        val pass = signal.begin()
        val waiter = launch(start = CoroutineStart.UNDISPATCHED) { signal.await() }
        yield()
        assertFalse(waiter.isCompleted)
        pass.complete(Unit)
        waiter.join()
        assertTrue(waiter.isCompleted)
    }

    @Test
    fun aReplacedPassIsNotTheEnd() = runBlocking {
        val signal = PassSignal()
        val first = signal.begin()
        val waiter = launch(start = CoroutineStart.UNDISPATCHED) { signal.await() }
        val second = signal.begin()
        first.complete(Unit)
        repeat(3) { yield() }
        assertFalse(waiter.isCompleted)
        second.complete(Unit)
        waiter.join()
        assertTrue(waiter.isCompleted)
    }
}
