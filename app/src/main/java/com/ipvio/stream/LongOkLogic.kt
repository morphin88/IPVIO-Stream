package com.ipvio.stream

/**
 * T-173 (issue #239): long press on OK in Live TV jumps to the last watched channel. The decision is kept here, free of
 * Android imports, so a JVM test covers it. The press is armed when OK goes down with nothing open on top of the picture;
 * it counts as a long press once the key repeats; the jump happens when the key is released.
 */
object LongOkLogic {
    /** Key repeat count from which a held key is a long press (the first repeat event arrives after the system's long-press time). */
    const val LONG_PRESS_REPEAT = 1

    /**
     * True when OK going down can start a long-press jump: a live channel (no archive), no menu, panel, channel list, guide,
     * controls or number entry on screen, and not Boomer mode.
     */
    fun armed(
        live: Boolean, archive: Boolean, controls: Boolean, panelOpen: Boolean, channelList: Boolean,
        guide: Boolean, digitsTyped: Boolean, boomer: Boolean
    ): Boolean = live && !archive && !controls && !panelOpen && !channelList && !guide && !digitsTyped && !boomer

    fun isLongPress(repeatCount: Int): Boolean = repeatCount >= LONG_PRESS_REPEAT

    /** The jump runs on release, only for an armed press that turned into a long press. */
    fun jumpOnRelease(armed: Boolean, longSeen: Boolean): Boolean = armed && longSeen
}
