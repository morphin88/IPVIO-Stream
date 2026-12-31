package com.ipvio.stream

/**
 * T-676 (#583): the last picture of the old live channel stays while the new one starts (pure logic, no Android).
 */
object ZapFrameLogic {
    /** The longest time the old picture stays, counted from when it appears; further channel keys do not start it again. */
    const val MAX_MS = 8_000L
    /** How long the change of channel waits for the copy of the picture; without it the screen is black as before. */
    const val CAPTURE_WAIT_MS = 150L

    /** Size of the one stored picture: smaller on devices with 1 GB of RAM ([Mem.tier] 0). */
    fun width(tier: Int): Int = if (tier <= 0) 640 else 960
    fun height(tier: Int): Int = if (tier <= 0) 360 else 540

    /**
     * A picture is taken only when a live channel on screen (no archive) changes to another address. Never with tunneled
     * playback, where the picture usually cannot be read, and not with two pictures side by side.
     */
    fun mayCapture(enabled: Boolean, fromLive: Boolean, played: Boolean, sameAddress: Boolean, tunneled: Boolean, sideBySide: Boolean): Boolean =
        enabled && fromLive && played && !sameAddress && !tunneled && !sideBySide

    /** A channel without a video track (radio) never has a first frame: the old picture goes as soon as the tracks are known. */
    fun hasNoPicture(anyTracks: Boolean, videoSelected: Boolean): Boolean = anyTracks && !videoSelected
}
