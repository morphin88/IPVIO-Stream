package com.ipvio.stream

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** T-568: the one clock of the Live TV screen; the channel rows on screen and the large panel follow it. Rules in [LiveProgramLogic]. */
@Stable
class LiveClock internal constructor() {
    /** Counts up at every full minute and when another guide is loaded, only while the app is in front. */
    internal val ticks = MutableStateFlow(0)
    internal var minute = LiveProgramLogic.minute(System.currentTimeMillis())
    internal var guide = Xmltv.logoVersion
}

@Composable
internal fun rememberLiveClock(): LiveClock {
    val clock = remember { LiveClock() }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        // After Home or standby nothing is asked for; on the return a missed minute counts at once
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch { snapshotFlow { Xmltv.logoVersion }.collect { if (it != clock.guide) { clock.guide = it; clock.ticks.value++ } } }
            while (true) {
                val m = LiveProgramLogic.minute(System.currentTimeMillis())
                if (m != clock.minute) { clock.minute = m; clock.ticks.value++ }
                delay(LiveProgramLogic.untilNextMinute(System.currentTimeMillis()))
            }
        }
    }
    return clock
}

/**
 * Programme of a channel on screen; [list] null = still loading. A new object every minute, so what depends on the time (the
 * running show, its progress) is worked out again. A channel without a programme gets none and is not drawn again.
 */
internal class LiveShows(val list: List<EpgEntry>?)

/** The programme of [item], kept up to date with [clock]. [restMs]: wait before the first load, for rows that only fly past. */
@Composable
internal fun liveShows(item: Item, clock: LiveClock, restMs: Long = 0L): State<LiveShows> =
    produceState(LiveShows(Epg.peek(item)), item.id) {
        var at = clock.ticks.value
        var guide = Xmltv.logoVersion
        // The same row slot can show another channel (list changed): never keep the previous channel's program
        val cached = Epg.peek(item)
        if (value.list !== cached) value = LiveShows(cached)
        if (cached == null) {
            if (restMs > 0) { delay(restMs); while (LiveHold.active()) delay(120) }
            // off the main thread: the guide lookup must not block scrolling
            value = LiveShows(withContext(Dispatchers.Default) { Epg.now(item) })
        }
        var inGuide = Xmltv.hasItem(item)
        var due = LiveProgramLogic.dueAt(value.list.orEmpty(), System.currentTimeMillis() / 1000)
        clock.ticks.collect { tick ->
            if (tick == at) return@collect
            at = tick
            while (LiveHold.active()) delay(120)
            val old = value.list.orEmpty()
            val nowSec = System.currentTimeMillis() / 1000
            val version = Xmltv.logoVersion
            val has = Xmltv.hasItem(item)
            val why = LiveProgramLogic.why(old, due, nowSec, version != guide, has, inGuide)
            if (why == LiveProgramLogic.Why.NONE) {
                if (old.isNotEmpty()) value = LiveShows(old)
                return@collect
            }
            val fresh = withContext(Dispatchers.Default) { Epg.now(item) }
            val now = LiveProgramLogic.shown(old, fresh, why, nowSec)
            // The same object is the answer kept from before the new guide (up to 2 minutes): look again at the next minute
            if (fresh !== old || old.isEmpty()) { guide = version; inGuide = has }
            due = LiveProgramLogic.dueAt(now, nowSec)
            if (now.isNotEmpty() || old.isNotEmpty()) value = LiveShows(now)
        }
    }
