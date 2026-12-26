package com.ipvio.stream

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.media3.common.Player
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundRestTest {
    private val states = listOf(Player.STATE_IDLE, Player.STATE_BUFFERING, Player.STATE_READY, Player.STATE_ENDED)

    @Test fun inTheForegroundTheTimersAlwaysRun() = states.forEach { assertTrue(BackgroundRest.works(true, it)) }

    @Test fun inTheBackgroundTheyRunUntilThePlayerIsStopped() =
        assertEquals(listOf(false, true, true, true), states.map { BackgroundRest.works(false, it) })

    @Test fun aTimerStandsStillInTheBackgroundAndGoesOnAtTheReturn() = runBlocking(Dispatchers.Unconfined) {
        var foreground by mutableStateOf(true)
        var state by mutableIntStateOf(Player.STATE_READY)
        var rounds = 0
        val timer = launch { while (true) { rounds++; yield(); BackgroundRest.await { BackgroundRest.works(foreground, state) } } }
        suspend fun pass() { Snapshot.sendApplyNotifications(); repeat(20) { yield() } }

        pass()
        assertTrue(rounds > 5)
        foreground = false; pass()
        val beforeStop = rounds
        pass()
        assertTrue("runs until the player is stopped", rounds > beforeStop)

        state = Player.STATE_IDLE; pass()
        val resting = rounds
        repeat(10) { pass() }
        assertEquals(resting, rounds)

        foreground = true
        withTimeout(5_000) { while (rounds == resting) pass() }
        assertFalse(rounds == resting)
        timer.cancel()
    }
}
