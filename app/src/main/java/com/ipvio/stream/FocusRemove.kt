package com.ipvio.stream

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester

/**
 * T-227 (focus audit A5, B4): moves the cursor to a neighbour row BEFORE a button or card removes its own row. Without it
 * Compose drops the focus with the removed element and Android puts it into the sidebar.
 *
 * Usage: one instance per list ([rememberFocusRemove]); the element of each row that should take the cursor gets
 * [target] with the row's key; the remove action calls [before] first and removes afterwards. Rules: [FocusRemoveLogic].
 */
class FocusRemove(private val slotKeeps: Boolean) {
    private val byKey = HashMap<String, FocusRequester>()

    /** Focus requester of the row [key] (created on first use, kept for the life of the list). */
    fun requester(key: String): FocusRequester = byKey.getOrPut(key) { FocusRequester() }

    /** Marks the element of row [key] that takes the cursor when a neighbour row is removed. */
    fun target(key: String): Modifier = Modifier.focusRequester(requester(key))

    /**
     * Call before row [removed] of [keys] (all rows, in screen order) disappears: focuses the next row, else the previous one,
     * else runs [fallback] (e.g. the page's next button). Returns true when the focus moved or can stay.
     */
    fun before(keys: List<String>, removed: String, fallback: () -> Boolean = { false }): Boolean {
        val order = FocusRemoveLogic.targetKeys(keys, removed, slotKeeps) ?: return true
        for (k in order) if (byKey[k].takeFocus()) return true
        return fallback()
    }
}

/** One [FocusRemove] per list. [slotKeeps]: true for lists without keys (see [FocusRemoveLogic.targets]). */
@Composable
fun rememberFocusRemove(slotKeeps: Boolean = false): FocusRemove = remember { FocusRemove(slotKeeps) }

/** Asks [this] for the focus; false when it is null, not placed or cannot take the focus. */
fun FocusRequester?.takeFocus(): Boolean = this != null && runCatching { requestFocus() }.getOrDefault(false)

/**
 * T-227: moves the cursor in [first], else in [second], whichever has a target (for a single element without rows, or as a
 * fallback). Two parameters instead of a vararg: `FocusDirection` is a value class, and Kotlin forbids a vararg of one.
 */
fun FocusManager.moveAway(first: FocusDirection, second: FocusDirection? = null): Boolean =
    listOfNotNull(first, second).any { d -> runCatching { moveFocus(d) }.getOrDefault(false) }
