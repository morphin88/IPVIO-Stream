package com.ipvio.stream

/**
 * T-370 (issue #435): the message for a file picker that is missing or did not open. No Android imports.
 * Some TV firmwares (Fire OS, TV boxes) have no handler for "create document"; they show a system message and
 * return "cancelled" at once instead of throwing, so the app also treats a very fast cancel as "no picker".
 */
object BackupPickerLogic {
    /** A cancel faster than this after the launch cannot be a person who looked at a picker. */
    const val FAST_CANCEL_MS = 1200L

    fun looksMissing(launchedAtMs: Long, resultAtMs: Long): Boolean =
        resultAtMs - launchedAtMs in 0 until FAST_CANCEL_MS

    fun saveMessage(withPlaylists: Boolean): String =
        if (withPlaylists) "This device has no file picker. Use the Wi-Fi transfer below and tick \"Include playlists with logins\"."
        else "This device has no file picker. Use \"Create backup\" instead."

    const val LOAD_MESSAGE = "This device has no file picker. Use the Wi-Fi transfer below, or the Restore backup button for a backup made here."
}
