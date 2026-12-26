package com.ipvio.stream

/**
 * T-401: keys and states of the trailer view ("Play" and "Stop trailer" over a running trailer). The view ends only by
 * "Stop trailer", Back or the end of the trailer; moving the cursor never ends it. Pure logic, no Android, testable.
 */
object TrailerViewLogic {
    const val PLAY = 0
    const val STOP = 1

    /** After the view closed by a key, OK is ignored this long, so a double press cannot start anything. */
    const val GUARD_MS = 600L

    enum class Key { LEFT, RIGHT, UP, DOWN, OK, BACK, MENU, OTHER }

    enum class Action { NONE, PLAY, STOP }

    /**
     * [selection] after the key, what to do, whether the view keeps the key ([consume]) and [armed] = OK went down here.
     * OK acts when it is released, so no release or repeat of that press can reach the button behind the view.
     */
    data class Result(val selection: Int, val action: Action = Action.NONE, val consume: Boolean = true, val armed: Boolean = false)

    /** [down] = key down, otherwise key up; [repeat] = repeat count of a held key; [rtl] = the two buttons are mirrored. */
    fun onKey(selection: Int, armed: Boolean, key: Key, down: Boolean, repeat: Int, rtl: Boolean = false): Result = when (key) {
        Key.LEFT, Key.RIGHT -> Result(if (!down) selection else if ((key == Key.LEFT) != rtl) PLAY else STOP, armed = armed)
        Key.UP, Key.DOWN, Key.MENU -> Result(selection, armed = armed)
        Key.OK -> when {
            down -> Result(selection, armed = armed || repeat == 0)
            armed -> Result(selection, if (selection == PLAY) Action.PLAY else Action.STOP)
            else -> Result(selection)
        }
        // Back is handled by the back handler of the page (key up), volume and the like belong to the system
        Key.BACK, Key.OTHER -> Result(selection, consume = false, armed = armed)
    }

    /** Cursor when the view opens: it stays on Play if it was there (still visible), otherwise on "Stop trailer". */
    fun startSelection(cursorWasOnPlay: Boolean): Int = if (cursorWasOnPlay) PLAY else STOP

    /**
     * Cursor on the page after the view closed: true = the Play button, false = the "Trailer" button.
     * [byUser] = closed by "Stop trailer" or Back: never Play then, so the next OK cannot start the film.
     */
    fun returnsToPlay(selection: Int, byUser: Boolean): Boolean = !byUser && selection == PLAY

    /** True while OK presses are still ignored after the view closed at [closedAt] (0 = never closed). */
    fun guarded(now: Long, closedAt: Long): Boolean = closedAt > 0 && now - closedAt < GUARD_MS

    /**
     * Whether the trailer runs. [asked] by a button: until stopped or over. Automatic: starts only while the cursor rests
     * on the header (T-349); once the view is open, the cursor no longer matters.
     */
    fun runs(asked: Boolean, auto: Boolean, stopped: Boolean, viewOpen: Boolean, cursorStill: Boolean, onHeader: Boolean): Boolean =
        asked || (auto && !stopped && (viewOpen || (cursorStill && onHeader)))
}
