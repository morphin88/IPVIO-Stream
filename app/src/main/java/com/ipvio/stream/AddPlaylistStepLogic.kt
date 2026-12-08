package com.ipvio.stream

/**
 * Steps of the Add Playlist screen on TV (T-140, without Android, testable).
 * Step 1 offers the phone (QR code) and the other ways; step 2 is the manual entry.
 */
object AddPlaylistStepLogic {
    enum class Back { TO_STEP_ONE, CANCEL, NONE }

    /** An interrupted entry (its fields are filled in) opens the manual step at once. */
    fun startsManual(hasPending: Boolean): Boolean = hasPending

    /** What the Back key does: TV step 2 goes back to step 1; otherwise it cancels, but only when a playlist already exists. */
    fun back(tv: Boolean, manual: Boolean, canCancel: Boolean): Back = when {
        tv && manual -> Back.TO_STEP_ONE
        canCancel -> Back.CANCEL
        else -> Back.NONE
    }
}
