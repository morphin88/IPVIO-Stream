package com.ipvio.stream

/**
 * T-613: when the queue left over from before the last start has to be set going again. Pure logic without Android imports.
 *
 * The engine starts paused and only the download service lifts that, so after a start of the app somebody has to start it.
 */
object DownloadResumeLogic {
    /** Media3's `Download.STATE_*` (the engine test checks the behaviour against the real ones). */
    private const val QUEUED = 0
    private const val STOPPED = 1
    private const val DOWNLOADING = 2
    private const val RESTARTING = 7

    /**
     * True when a listed download loads once the engine runs. A pause of the user does not count; a download that was held for
     * its profile does, because the engine lets it go when it starts in that profile.
     */
    fun waiting(state: Int, stopReason: Int): Boolean =
        state == QUEUED || state == DOWNLOADING || state == RESTARTING || (state == STOPPED && stopReason == DownloadOwnerLogic.HELD)

    /**
     * The service is started only with the app in front (Android forbids it from the background), and not while something plays
     * (many logins allow one connection only) or the downloads are being moved.
     */
    fun mayStart(appInFront: Boolean, playing: Boolean, moving: Boolean): Boolean = appInFront && !playing && !moving
}
