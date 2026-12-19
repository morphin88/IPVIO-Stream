package com.ipvio.stream

/**
 * T-318f: start work that the first frame does not read (reminder alarms, live sync, audio levelling) runs after the first
 * frame instead of inside the first composition. Pure rules, no Android imports.
 */
object LateInitLogic {
    /** Frames that must be drawn before the late work starts. */
    const val FRAMES = 1

    /** Latest start after the effect began (no playlist or a slow load: Home may never report its first rows). */
    const val CAP_MS = 4_000L

    /** True when the late work may run: the first frame is drawn and Home showed its rows, or the cap passed. */
    fun ready(framesDrawn: Int, homeShown: Boolean, waitedMs: Long): Boolean =
        framesDrawn >= FRAMES && (homeShown || waitedMs >= CAP_MS)

    /** The live sync polls the network at once, so it starts only while the app is in front (the activity is started). */
    fun liveSyncMayStart(appInFront: Boolean): Boolean = appInFront

    /** One Diagnostics line per process (numbers only). */
    fun line(waitedMs: Long, ranMs: Long): String = "Start: late init after $waitedMs ms, took $ranMs ms"
}
