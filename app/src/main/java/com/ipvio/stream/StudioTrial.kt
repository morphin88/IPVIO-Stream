package com.ipvio.stream

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay

/**
 * T-430: a value that is only marked in the Appearance studio is shown at once in the preview. It is set in memory only, so
 * nothing is stored: OK ([StudioState.change]) stores it through the usual setters, Back or leaving the row restores what was there.
 */
internal object StudioTrial {
    /** What the settings really are while something else is shown; null = the app shows the stored values. */
    var base by mutableStateOf<StudioValues?>(null)
        private set
    private var token = 0

    val active: Boolean get() = base != null

    /** The stored settings, also while a trial is shown. */
    fun stored(): StudioValues = base ?: StudioValues.now()

    private fun show(change: (StudioValues) -> StudioValues): Int {
        end()
        val before = StudioValues.now()
        base = before
        change(before).preview()
        return ++token
    }

    /** Takes back the trial [only], or whatever is shown. Safe to call when nothing is. */
    fun end(only: Int? = null) {
        val before = base ?: return
        if (only != null && only != token) return
        before.preview()
        base = null
    }

    /**
     * Shows [change] after a short rest and keeps it until the calling effect is cancelled. The rest is longer on a weak
     * device, where drawing the whole app again is slow and a quick move over several values should draw nothing.
     */
    suspend fun hold(change: (StudioValues) -> StudioValues) {
        delay(if (DevicePerf.reduceVisuals) 500 else 150)
        val mine = show(change)
        try { awaitCancellation() } finally { end(mine) }
    }
}
