package com.ipvio.stream

/** T-476: the X of the search field. Pure logic without Android imports. */
object SearchClearLogic {
    /**
     * With text the X is a stop for the cursor. Without text it is none, unless the cursor is already on it: it stays there
     * after clearing (B-602), and once the cursor has left, the empty field has no dead key to walk over.
     */
    fun focusable(hasText: Boolean, cursorOnIt: Boolean): Boolean = hasText || cursorOnIt
}
