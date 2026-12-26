package com.ipvio.stream

/**
 * Steps of the Add Playlist screen on TV and touch (T-140, T-376c; without Android, testable).
 * Step 1 ([Step.WAYS]) offers "Add playlist", "Restore backup" and "Continue without playlist"; [Step.MANUAL] is the manual
 * entry; [Step.RESTORE] is the choice of the restore way (Google Drive, Wi-Fi, file). A loaded playlist leaves the screen (T-494).
 */
object AddPlaylistStepLogic {
    enum class Step { WAYS, MANUAL, RESTORE }
    enum class Back { TO_STEP_ONE, CANCEL, NONE }

    /** An interrupted entry (its fields are filled in) opens the manual step at once. */
    fun startsManual(hasPending: Boolean): Boolean = hasPending

    /** The step the screen opens with. T-633: [restore] = opened by "Restore backup" on the start page. */
    fun start(hasPending: Boolean, restore: Boolean = false): Step = if (restore) Step.RESTORE else if (startsManual(hasPending)) Step.MANUAL else Step.WAYS

    /** T-494: the screen is left after a load only when the loaded address is the saved main playlist now ([saved]). */
    fun goesOn(saved: String?, loaded: String?): Boolean = loaded != null && saved == loaded

    /** What the Back key does: the manual and restore steps go back to step 1; step 1 cancels, but only when a playlist already exists. */
    fun back(step: Step, canCancel: Boolean): Back = when {
        step != Step.WAYS -> Back.TO_STEP_ONE
        canCancel -> Back.CANCEL
        else -> Back.NONE
    }
}
