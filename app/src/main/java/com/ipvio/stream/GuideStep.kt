package com.ipvio.stream

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/**
 * T-733: counts up when another guide was loaded, as a key for reading a programme again. It waits for a pause without keys and
 * while [held] says that the cursor is on one of the shows ([GuideStepLogic]). Before, what was read before the guide arrived
 * stayed on screen (often "no programme") until the page was opened again.
 */
@Composable
internal fun rememberGuideStep(held: () -> Boolean = { false }): State<Int> {
    val step = remember { mutableIntStateOf(Xmltv.logoVersion) }
    val heldNow = rememberUpdatedState(held)
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            snapshotFlow { Xmltv.logoVersion }.collectLatest { v ->
                if (v == step.intValue) return@collectLatest
                while (!GuideStepLogic.mayFollow(Calm.isCalm(GuideStepLogic.QUIET_MS), heldNow.value())) delay(500)
                step.intValue = v
            }
        }
    }
    return step
}
