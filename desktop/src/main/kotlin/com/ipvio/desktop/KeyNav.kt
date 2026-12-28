package com.ipvio.desktop

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp

/**
 * The arrow keys move the highlight through the cards, rows and buttons (like the D-pad of the TV app); Enter opens the one that is
 * highlighted (a clickable element does that itself). Compose Desktop moves the focus only with Tab, so the window passes the
 * arrow keys that no text field used on to [onKey].
 */
object KeyNav {
    @Volatile var focus: FocusManager? = null
    /** True while only the window's root holds the focus (nothing is highlighted yet). */
    @Volatile var rootOnly = true

    /** The focus direction of an arrow key, null for any other key. */
    fun directionOf(key: Key): FocusDirection? = when (key) {
        Key.DirectionLeft -> FocusDirection.Left
        Key.DirectionRight -> FocusDirection.Right
        Key.DirectionUp -> FocusDirection.Up
        Key.DirectionDown -> FocusDirection.Down
        else -> null
    }

    fun onKey(e: KeyEvent): Boolean {
        if (e.type != KeyEventType.KeyDown || e.isCtrlPressed || e.isAltPressed || e.isMetaPressed) return false
        val dir = directionOf(e.key) ?: return false
        val fm = focus ?: return false
        if (rootOnly) return fm.moveFocus(FocusDirection.Next)   // nothing is highlighted yet: start at the first element
        if (fm.moveFocus(dir)) return true
        // no neighbour in that direction (e.g. a row item that is scrolled out of sight): step along the order of the elements
        return fm.moveFocus(if (dir == FocusDirection.Left || dir == FocusDirection.Up) FocusDirection.Previous else FocusDirection.Next)
    }
}

/** Holds the focus manager for [KeyNav] and tells it whether anything in the window has the focus. */
@Composable
fun KeyNavHost(content: @Composable () -> Unit) {
    val fm = LocalFocusManager.current
    val root = remember { FocusRequester() }
    SideEffect { KeyNav.focus = fm }
    LaunchedEffect(Unit) { try { root.requestFocus() } catch (e: Throwable) { } }
    Box(Modifier.fillMaxSize().focusRequester(root).onFocusChanged { KeyNav.rootOnly = it.isFocused }.focusTarget()) { content() }
}

/**
 * A green ring around a clickable element while the keyboard focus is on it. Put it in front of `.clickable` (the focus
 * state it watches belongs to the element that follows it in the chain).
 */
fun Modifier.kbFocus(shape: Shape = RoundedCornerShape(10.dp)): Modifier = composed {
    var f by remember { mutableStateOf(false) }
    this.onFocusChanged { f = it.isFocused }.then(if (f) Modifier.border(2.dp, Color(0xFF3DDC84), shape) else Modifier)
}
