package com.ipvio.stream

/**
 * T-489: what the player does when a stream stays stuck, and which ways out it offers once nothing more happens by itself.
 * Before, a movie that kept buffering after the last reconnect showed the loading circle for ever. Pure logic (no Android),
 * covered by PlayerRecoveryLogicTest.
 */
object PlayerRecoveryLogic {
    enum class Stall { WAIT, RECONNECT, GIVE_UP }

    /** Buttons of the message box, in their order. */
    enum class Choice { RETRY, SOURCE, PREVIOUS_CHANNEL, BACK }

    /**
     * Next step for a picture that buffers since [stalledMs] after [tries] reconnects of at most [maxTries]. Live reconnects
     * without limit. Giving up only stops the reconnects: when data arrives after all, the picture simply continues.
     */
    fun onStall(live: Boolean, stalledMs: Long, tries: Int, maxTries: Int): Stall = when {
        stalledMs <= LiveRecoverLogic.stallMs(live) -> Stall.WAIT
        live || tries < maxTries -> Stall.RECONNECT
        else -> Stall.GIVE_UP
    }

    /**
     * T-543: whether a live channel offers the buttons although the retries go on behind them. A channel that never got ready
     * ([everReady] false) does so with the first message, from round [LiveRecoverLogic.SILENT_TRIES] + 1 on: before, the viewer
     * looked at a channel that answers every request with an error for more than 20 minutes. A channel that had played keeps its
     * quiet retries; only a stall that outlasts [limit] rounds ("Automatic retries") offers them, because the watchdog never gives up.
     */
    fun offerEarly(live: Boolean, everReady: Boolean, round: Int, limit: Int): Boolean =
        live && round > (if (everReady) limit else LiveRecoverLogic.SILENT_TRIES)

    /**
     * T-543: whether buttons that come or go place the focus anew. While something is [open] (menu, list, guide, bar) it keeps its
     * cursor; only when the cursor is gone ([hasFocus] false: it was on a button that has just disappeared) it is placed again.
     */
    fun takesFocus(open: Boolean, hasFocus: Boolean): Boolean = !open || !hasFocus

    /** [sources] = playable sources of the title including the current one; [previousChannel] = there is one to go back to. */
    fun choices(live: Boolean, sources: Int, previousChannel: Boolean): List<Choice> = buildList {
        add(Choice.RETRY)
        if (sources > 1) add(Choice.SOURCE)
        if (live && previousChannel) add(Choice.PREVIOUS_CHANNEL)
        add(Choice.BACK)
    }

    /** Where "Try again" starts: the place reached, or the planned start when nothing was played yet. Live: the live picture. */
    fun retryAt(live: Boolean, positionMs: Long, startMs: Long): Long =
        if (live) 0L else if (positionMs > 0L) positionMs else startMs.coerceAtLeast(0L)

    /**
     * Whether a Left or Right key moves between the buttons. At the two ends the key keeps its meaning in the player
     * (Live TV: channel list and TV guide).
     */
    fun movesFocus(right: Boolean, index: Int, count: Int): Boolean = if (right) index in 0 until count - 1 else index > 0
}
