package com.ipvio.stream

/** T-590: where the cursor of a menu ([OptionPopup]) starts. Pure logic. */
object OptionMenuLogic {
    /** The row that gets the cursor: the chosen one, the first one without a choice, the last one when the choice is past the end. */
    fun startRow(selected: Int, count: Int): Int = selected.coerceIn(0, (count - 1).coerceAtLeast(0))
}
