package com.ipvio.stream

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.focus.onFocusChanged

/**
 * T-230 (audit B1 to B3): keeps the D-pad focus inside the screen while the content under the cursor is replaced.
 *
 * Why it is needed (Compose 1.12.1 sources): when the focused element leaves the composition, `FocusTargetNode.onDetach`
 * clears the focus of the whole hierarchy and schedules `FocusInvalidationManager`. After the changes are applied,
 * `invalidateOwnerFocusState` finds no focused element and calls `clearOwnerFocus()`; Android then gives the focus back to
 * the Compose view, whose default focus is the top-left element: the sidebar. A `requestFocus` that comes later (after a
 * frame or a fixed delay) moves it back, so the sidebar lights up for a moment, or stays focused if nothing asks again.
 *
 * How: [FocusPark.park] moves the focus to an invisible anchor of the same screen *before* the state change. The removed
 * element is then not focused, its `onDetach` does nothing, and the owner keeps the focus. [FocusPark.land] moves the focus
 * to the new target as soon as it is attached. The anchor is a plain `focusTarget` that can take the focus only while parked
 * (`canFocus`), so the normal focus search never finds it, and it draws and scrolls nothing (`focusTarget` has no
 * bring-into-view). The park ends by itself when the focus leaves the anchor.
 *
 * Use: `val park = rememberFocusPark()`, put [FocusParkAnchor] (or [focusParkAnchor] on a stable leaf without focusable
 * children) into a part of the screen that stays during the swap, call `park.park()` right before the state change and
 * `park.land { target.requestFocus() }` in the effect that focuses the new content. Without an attached anchor `park()`
 * does nothing and the old behaviour remains.
 */
@Stable
class FocusPark internal constructor() {
    internal val requester = FocusRequester()
    internal var parked = false

    /** Moves the focus to the anchor; true if it is parked. Call right before the change that removes the focused element. */
    fun park(): Boolean {
        parked = true
        parked = FocusSwapLogic.parkedAfterRequest(runCatching { requester.requestFocus() }.getOrDefault(false))
        return parked
    }

    /** Whether the focus currently waits on the anchor. */
    val isParked: Boolean get() = parked

    internal fun anchorChanged(focused: Boolean) { parked = FocusSwapLogic.parkedAfterAnchorChange(parked, focused) }

    /**
     * Focuses the new content: at once, then as soon as it is laid out ([focusSoon]) for up to [maxMs]. If [request] never
     * succeeds and the focus still waits on the anchor, [fallback] is asked, so the cursor is not left invisible.
     */
    suspend fun land(maxMs: Long = FocusSwapLogic.MIN_WAIT_MS, fallback: (() -> Boolean)? = null, request: () -> Boolean): Boolean {
        if (runCatching(request).getOrDefault(false)) return true
        if (focusSoon(maxMs) { runCatching(request).getOrDefault(false) }) return true
        if (parked && fallback != null) return runCatching(fallback).getOrDefault(false)
        return false
    }
}

@Composable
fun rememberFocusPark(): FocusPark = remember { FocusPark() }

/** The invisible anchor of [park] (size 0). Place it in a part of the screen that stays while the content is swapped. */
@Composable
fun FocusParkAnchor(park: FocusPark) {
    Spacer(Modifier.focusParkAnchor(park))
}

/**
 * Makes this element the anchor of [park]. Only for an element without focusable children (a text, a spacer): on a container
 * it would become a focus group and change the focus search inside it.
 */
fun Modifier.focusParkAnchor(park: FocusPark): Modifier =
    this.focusRequester(park.requester)
        .onFocusChanged { park.anchorChanged(it.isFocused) }
        .focusProperties { canFocus = FocusSwapLogic.anchorCanFocus(park.parked) }
        .focusTarget()

/**
 * Memory of a tab or pill row (audit B7): [target] is the requester of the element Up or Down goes to when the focus comes
 * into the row from below or above; null = the normal geometric search. Tab rows pass the requester of the chosen tab; pill
 * rows remember the last focused pill ([rememberFocusIn]).
 */
@Stable
class FocusChoice(var target: FocusRequester? = null)

/**
 * A row that sends Up and Down into it to `choice.target` (T-230, audit B7). Left, Right and direct focus requests keep the
 * normal search ([FocusSwapLogic.rowEntersRemembered]). Same pattern as `SettingsTabBar` (T-225): the rule runs only on a
 * focus group, so the chain ends with `focusGroup()`. If the target is not on screen (a lazy row scrolled away), the
 * normal search goes on.
 */
fun Modifier.enterRemembered(choice: FocusChoice): Modifier =
    this.focusProperties {
        onEnter = {
            val dir = when (requestedFocusDirection) {
                FocusDirection.Up -> FocusSwapLogic.Dir.UP
                FocusDirection.Down -> FocusSwapLogic.Dir.DOWN
                FocusDirection.Left -> FocusSwapLogic.Dir.LEFT
                FocusDirection.Right -> FocusSwapLogic.Dir.RIGHT
                FocusDirection.Enter -> FocusSwapLogic.Dir.ENTER
                else -> FocusSwapLogic.Dir.OTHER
            }
            val t = choice.target
            if (t != null && FocusSwapLogic.rowEntersRemembered(dir) && runCatching { t.requestFocus() }.getOrDefault(false)) cancelFocusChange()
        }
    }.focusGroup()

/**
 * A pill whose row remembers the last focused pill: it gets [req] and becomes `choice.target` when it has the focus. Pass
 * [attach] = false when [req] is already attached to the element (e.g. `filterFocus`).
 */
fun Modifier.rememberFocusIn(choice: FocusChoice, req: FocusRequester, attach: Boolean = true): Modifier =
    (if (attach) this.focusRequester(req) else this).onFocusChanged { if (it.hasFocus) choice.target = req }
