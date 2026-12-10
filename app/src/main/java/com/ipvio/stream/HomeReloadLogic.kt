package com.ipvio.stream

/** T-171 (issue #232): when the reload button in the home header starts a reload. No Android imports. */
object HomeReloadLogic {
    /** A reload starts when a playlist is saved and no load is running (a second press during a load does nothing). */
    fun canStart(hasPlaylist: Boolean, loadRunning: Boolean): Boolean = hasPlaylist && !loadRunning
}
