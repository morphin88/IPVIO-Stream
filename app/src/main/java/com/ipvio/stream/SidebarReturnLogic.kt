package com.ipvio.stream

/**
 * T-228 (focus audit A6): where Right (the "out" key) from the sidebar puts the cursor. Pure logic, no Android imports.
 *
 * A "level" is a list, row, grid or scroll column of the content ([returnLevel] in `Nav.kt`). When the cursor leaves a level,
 * the level stores its focused child (Compose `saveFocusedChild`). The levels are left from the inside out, so the last level
 * stored is the outermost one, and restoring it walks back down the stored children to the exact element.
 *
 * The stored level only counts when it was stored by the same key press that moved the cursor into the sidebar. A level left
 * earlier (for example from a title row to a header button that has no level) would point to an older element; then the
 * sidebar uses the fallbacks it had before (the element remembered by `trackFocus()`, then the screen's content target).
 */
class ReturnMemory<T : Any> {
    /** The level to restore, or null. */
    var level: T? = null
        private set
    private var levelKey = Long.MIN_VALUE

    /** A level was left. [saved] = it stored its focused child; [key] = number of the key press at that moment. */
    fun exited(t: T, saved: Boolean, key: Long) {
        if (!saved) return
        level = t
        levelKey = key
    }

    /** The cursor came into the sidebar during key press [key]: forget a level that was stored by an earlier press. */
    fun sidebarEntered(key: Long) {
        if (levelKey != key) level = null
    }

    /** A menu entry was picked (another screen or tab follows): nothing to go back to. */
    fun reset() {
        level = null
    }

    /** The level left the screen. */
    fun disposed(t: T) {
        if (level === t) level = null
    }
}

object SidebarReturnLogic {
    /**
     * Runs the ways back into the content in order until one works. A way also counts as done when the cursor has left the
     * sidebar although the request reported false: an enter rule in the content (for example the settings tab bar, B-180)
     * moves the cursor itself and cancels the original request.
     */
    fun firstThatWorks(ways: List<() -> Boolean>, cursorLeftSidebar: () -> Boolean): Boolean {
        for (way in ways) if (way() || cursorLeftSidebar()) return true
        return false
    }
}
