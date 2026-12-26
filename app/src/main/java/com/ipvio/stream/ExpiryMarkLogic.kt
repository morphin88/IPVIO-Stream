package com.ipvio.stream

/** S4-22 (T-600): which step of the "subscription ends" reminder counts as sent. No Android imports. */
object ExpiryMarkLogic {
    /**
     * Sends the reminder that is due for [left] days with [send] and returns the step to store; null = nothing to store,
     * because none is due or [send] could not show it (so it is tried again at the next check).
     */
    fun send(left: Long, sent: Int, send: () -> Boolean): Int? {
        if (!PlaylistExpiryLogic.due(left, sent)) return null
        val step = PlaylistExpiryLogic.step(left) ?: return null
        return if (send()) step else null
    }
}
