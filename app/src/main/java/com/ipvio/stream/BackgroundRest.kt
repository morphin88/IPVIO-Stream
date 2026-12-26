package com.ipvio.stream

import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first

/** T-576 (S7-21): the timers of the player screen stand still after the Home key instead of waking the device up. */
object BackgroundRest {
    private const val STATE_IDLE = 1   // Player.STATE_IDLE, guarded by BackgroundRestTest

    /** In the background the timers go on only until the player has let go of its stream ([BackgroundReleaseLogic]); then nothing changes. */
    fun works(foreground: Boolean, playbackState: Int): Boolean = foreground || playbackState != STATE_IDLE

    /** Returns at once while [works] holds, otherwise as soon as it does. [works] reads Compose state; nothing runs while waiting. */
    suspend fun await(works: () -> Boolean) {
        if (!works()) snapshotFlow(works).first { it }
    }
}
