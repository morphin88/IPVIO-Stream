package com.ipvio.stream

/** Shutting the download engine down. Pure logic, no Android. */
object DownloadReleaseLogic {
    /** Runs every step in order. A step that fails does not keep the later ones from running. */
    fun releaseAll(vararg steps: () -> Unit) {
        for (step in steps) runCatching { step() }
    }
}
