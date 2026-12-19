package com.ipvio.stream

/**
 * T-230: pure rules for keeping the D-pad focus (the cursor) in place while content is swapped, and for rows that remember
 * the chosen element. No Android or Compose imports, so the JVM tests cover them. The Compose side is `FocusPark.kt`.
 */
object FocusSwapLogic {

    /** Shortest time a moved focus request keeps trying (dialogs need a few frames before their window takes the focus). */
    const val MIN_WAIT_MS = 300L

    /**
     * How long [focusSoon] keeps trying where a fixed delay was used before (audit C2): at least [MIN_WAIT_MS], never less
     * than the old delay, so a slow box is not worse off than with the fixed wait.
     */
    fun waitMs(oldDelayMs: Long): Long = maxOf(oldDelayMs, MIN_WAIT_MS)

    /**
     * A swap parks the focus only when the shown content really changes. Parking without a change would leave the cursor on
     * the invisible anchor, because nothing would move it on.
     */
    fun <T> swapParks(current: T, next: T): Boolean = current != next

    /** The anchor can take the focus only while a swap is parked; otherwise the focus search must never find it. */
    fun anchorCanFocus(parked: Boolean): Boolean = parked

    /** Park state after the request for the anchor: a refused request (anchor not on screen) leaves nothing parked. */
    fun parkedAfterRequest(granted: Boolean): Boolean = granted

    /** Park state after a focus change of the anchor: the park ends as soon as the focus has left the anchor. */
    fun parkedAfterAnchorChange(parked: Boolean, anchorFocused: Boolean): Boolean = parked && anchorFocused

    /** Key direction as seen by an enter rule (Compose `FocusDirection`, mapped by the caller). */
    enum class Dir { UP, DOWN, LEFT, RIGHT, ENTER, OTHER }

    /**
     * Tab and pill rows (audit B7): Up or Down into the row go to the chosen (or last used) element. Left and Right keep the
     * normal search (the sidebar and the neighbour are reached sideways), and a direct focus request (ENTER, e.g. "Back =
     * Filter", the sidebar's way back, `HeaderFocus.returnTo`) keeps its own target.
     */
    fun rowEntersRemembered(dir: Dir): Boolean = dir == Dir.UP || dir == Dir.DOWN

    /**
     * Stable keys for a lazy list whose items move or are removed while focused (audit C1). The key is the id; a repeated id
     * gets "#2", "#3" ... by its occurrence, so the keys stay unique (a repeated key crashes a lazy list) and an item keeps its
     * key when it moves (the old "id#index" key changed with every move, so the focus did not follow the item).
     */
    fun uniqueKeys(ids: List<String>): List<String> {
        val seen = HashMap<String, Int>()
        val used = HashSet<String>()
        return ids.map { id ->
            var n = (seen[id] ?: 0) + 1
            var key = if (n == 1) id else "$id#$n"
            // an id that itself looks like "x#2" must not collide with the second "x"
            while (!used.add(key)) { n++; key = "$id#$n" }
            seen[id] = n
            key
        }
    }
}
