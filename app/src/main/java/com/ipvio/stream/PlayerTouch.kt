package com.ipvio.stream

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * T-224h: pointer helpers of the player. Both return the modifier unchanged on TV (`isTouch()` is false there).
 */

/**
 * V4: every pointer event inside this element (initial pass, never consumed) calls [onPing], at most every 250 ms. Used on the player
 * root so taps on buttons, the seek bar and scrolling in lists keep the control bar, the channel list and the guide open.
 */
@Composable
fun Modifier.touchInteract(onPing: () -> Unit): Modifier =
    if (!isTouch()) this else this.pointerInput(Unit) {
        awaitPointerEventScope {
            var last = 0L
            while (true) {
                awaitPointerEvent(PointerEventPass.Initial)
                val now = System.currentTimeMillis()
                if (PlayerTouchLogic.shouldPing(last, now)) { last = now; onPing() }
            }
        }
    }

/**
 * V5: a tap on an empty part of a panel, the channel list or the archive panel stays there. Without it the tap would reach the
 * picture below and close the panel. Buttons and rows inside still get their taps first.
 */
@Composable
fun Modifier.touchSwallow(): Modifier =
    if (!isTouch()) this else this.pointerInput(Unit) { detectTapGestures { } }
