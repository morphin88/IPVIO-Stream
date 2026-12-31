package com.ipvio.stream

/** T-716: the steps of the page on which the buttons of the Live TV player are arranged in the picture. Pure Kotlin. */
object PlayerButtonEditLogic {
    /** [shown] = the row of the player, [picked] = the button that is being moved. */
    data class State(val shown: List<String>, val picked: String? = null)

    /** The buttons of the second row, in the order of the settings page. */
    fun hidden(shown: List<String>): List<String> = PlayerButtonsLogic.ALL - shown.toSet()

    /** OK or a tap: a hidden button comes back at the end of the row; a shown one is picked up or put down. */
    fun ok(s: State, id: String): State = when {
        id !in PlayerButtonsLogic.ALL -> s
        id !in s.shown -> State(s.shown + id)
        else -> s.copy(picked = if (s.picked == id) null else id)
    }

    /** Moves the picked button [by] places; at the ends it stays. */
    fun move(s: State, by: Int): State {
        val id = s.picked ?: return s
        val to = (s.shown.indexOf(id) + by).coerceIn(0, s.shown.lastIndex)
        return s.copy(shown = PlayerButtonsLogic.move(s.shown, id, to))
    }

    /** Hides the picked button. */
    fun hide(s: State): State = if (s.picked == null) s else State(s.shown - s.picked)
}
