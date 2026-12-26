package com.ipvio.stream

/** When a waiting sign appears (pure logic). */
object LoadingWaitLogic {
    /** A wait that is over before this shows no sign at all, so nothing flashes up. */
    const val SHOW_AFTER_MS = 350L

    /** In the player a little later: a jump or a short stall is over by then. */
    const val PLAYER_SHOW_AFTER_MS = 500L
}
