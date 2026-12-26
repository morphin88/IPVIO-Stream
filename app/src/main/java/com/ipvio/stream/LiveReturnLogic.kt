package com.ipvio.stream

/**
 * T-576 (S7-07): the player continues live after a short return to the app. Streams from the server go to their default position, the live
 * picture. In the live buffer the default position is the place where the buffer was opened last, up to its whole length back. Pure logic
 * (no Android), covered by LiveReturnLogicTest.
 */
object LiveReturnLogic {
    enum class Step { DEFAULT, LIVE, STAY }

    /** Up to this distance the viewer was at the live picture: the time away (8 s at most, then the player reconnects) and its reserve. */
    const val NEAR_MS = 15_000L

    /**
     * [buffered] = the player reads from the live buffer. [reconnecting] = the return has opened the stream again or asks the portal for an
     * address; opening the old buffer would end that. [failed] = the player had an error and starts anew, its place is lost. Otherwise a
     * viewer who has rewound ([behindMs]) stays where they were.
     */
    fun onReturn(buffered: Boolean, reconnecting: Boolean, failed: Boolean, behindMs: Long): Step = when {
        !buffered || reconnecting -> Step.DEFAULT
        failed || behindMs <= NEAR_MS -> Step.LIVE
        else -> Step.STAY
    }
}
