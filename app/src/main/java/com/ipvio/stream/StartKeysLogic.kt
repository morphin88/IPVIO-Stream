package com.ipvio.stream

/**
 * T-285g: which remote keys count as "the viewer has started using the app" at a start. Until the first such key the sidebar
 * does not open by itself (the first focus can land in it before the big picture is there) and the start-up step may move
 * the focus to "Watch now"; after it the viewer's choice always wins. Volume, media and colour keys do not count: they move
 * nothing on the screen. Pure logic, no Android imports (key codes as in android.view.KeyEvent).
 */
object StartKeysLogic {
    private val KEYS = setOf(
        19, 20, 21, 22, 23,   // D-pad up, down, left, right, centre
        66, 160,              // Enter, numpad Enter
        4,                    // Back
        96                    // game pad A (some remotes send it for OK)
    )

    fun counts(keyCode: Int): Boolean = keyCode in KEYS
}
