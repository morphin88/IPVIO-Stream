package com.ipvio.stream

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import java.util.concurrent.atomic.AtomicInteger

/**
 * T-548 (#367): who holds the load lock of [PlaylistStore], and what somebody who needs it does then. Before, a load that only
 * waited, a background job and a real load looked the same, and whoever did not get the lock gave up without a word: Home stayed
 * empty at the start, a reload or a playlist from the phone was dropped. No Android imports, covered by JVM tests.
 */
object LoadLockLogic {
    /** What the holder does. */
    enum class Owner {
        /** A load, a playlist switch, a language change, a new address being checked: real work, it is not stopped for others. */
        LOAD,
        /** The silent refresh of the start that only waits for a calm moment (T-318d). */
        SILENT_WAIT,
        /** The one-time database build in the background (T-272). */
        MIGRATION,
        /** A refresh into the stored copy that nobody waits for (hourly job, other playlists). */
        BACKGROUND,
        /** A step that ends by itself in a moment (a stored window is written, the shown list is put together again). */
        SHORT
    }

    /** Who needs the lock. */
    enum class Caller {
        /** Something the viewer asked for. */
        VIEWER,
        /** The load at the start of the app while nothing is shown yet: it must not end without a list. */
        START,
        /** The playlist the holder works on is being deleted: that work has no use any more. */
        REMOVAL
    }

    enum class Step {
        /** Give up: a real load runs. */
        LEAVE,
        /** Look again in a moment. */
        WAIT,
        /** Ask the holder to stop, then look again. */
        STOP
    }

    /** What [caller] does while [owner] holds the lock. null = the lock is changing hands right now. */
    fun step(owner: Owner?, caller: Caller): Step = when (owner) {
        null, Owner.SHORT -> Step.WAIT
        Owner.SILENT_WAIT, Owner.MIGRATION, Owner.BACKGROUND -> Step.STOP
        Owner.LOAD -> when (caller) {
            Caller.VIEWER -> Step.LEAVE
            Caller.START -> Step.WAIT
            Caller.REMOVAL -> Step.STOP
        }
    }

    /** Pause between two looks at the lock. */
    const val POLL_MS = 50L
}

/**
 * T-548: the load lock itself, one owner at any time. A viewer's action takes it with [take]: work nobody waits for stops for it
 * and does not start again while it waits. Background work only tries it ([tryTake]) and leaves when it is taken.
 */
class LoadLock(private val pollMs: Long = LoadLockLogic.POLL_MS) {
    /** One holder from taking the lock to giving it back. [url] = the playlist it works on now (null = not said). */
    class Hold internal constructor(@Volatile var owner: LoadLockLogic.Owner, @Volatile var url: String?) {
        /** The job that does the work: cancelling it ends this hold and never the next one. */
        @Volatile var job: Job? = null
    }

    private val mutex = Mutex()
    private val waiting = AtomicInteger(0)

    /** The holder now; null = free, or changing hands. */
    @Volatile var hold: Hold? = null
        private set

    val isLocked: Boolean get() = mutex.isLocked

    /** A real load holds the lock: a viewer's action does not start. Everything else gives way or is over in a moment. */
    val busy: Boolean get() = mutex.isLocked && hold?.let { LoadLockLogic.step(it.owner, LoadLockLogic.Caller.VIEWER) } == LoadLockLogic.Step.LEAVE

    /** Takes the lock only when it is free and nobody waits for it in [take]. For work in the background. */
    fun tryTake(owner: LoadLockLogic.Owner, url: String? = null): Boolean = waiting.get() == 0 && grab(owner, url)

    /**
     * Takes the lock for [owner], waiting as long as [LoadLockLogic.step] says so. [caller] is asked again at every look, because
     * the holder and what is on screen change meanwhile. [stop] asks a holder to stop; it can be called several times for the
     * same holder. false = not taken, a real load runs. Does not suspend when the lock is free.
     */
    suspend fun take(
        owner: LoadLockLogic.Owner, url: String? = null,
        caller: (Hold?) -> LoadLockLogic.Caller = { LoadLockLogic.Caller.VIEWER },
        stop: suspend (Hold) -> Unit
    ): Boolean {
        waiting.incrementAndGet()
        try {
            while (true) {
                if (grab(owner, url)) return true
                val h = hold
                when (LoadLockLogic.step(h?.owner, caller(h))) {
                    LoadLockLogic.Step.LEAVE -> return false
                    LoadLockLogic.Step.WAIT -> Unit
                    LoadLockLogic.Step.STOP -> if (h != null) stop(h)
                }
                delay(pollMs)
            }
        } finally {
            waiting.decrementAndGet()
        }
    }

    /** The holder goes on as something else (the silent refresh of the start: it waits, then it works). Holder only. */
    fun become(owner: LoadLockLogic.Owner) { hold?.owner = owner }

    /** Gives the lock back. Holder only. */
    fun give() { hold = null; mutex.unlock() }

    private fun grab(owner: LoadLockLogic.Owner, url: String?): Boolean {
        if (!mutex.tryLock()) return false
        hold = Hold(owner, url)
        return true
    }
}
