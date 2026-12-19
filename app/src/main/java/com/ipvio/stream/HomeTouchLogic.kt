package com.ipvio.stream

/**
 * T-224d: decisions for the Home screen on touch devices (tablet and phone). Pure Kotlin, no Android imports, so JVM tests cover it.
 * TV and Fire TV never call this; they keep the focus-based Back path (see `HomeScreen.kt`).
 */
object HomeTouchLogic {
    /** What a Back gesture does on the Home screen shell when nothing else (page, dialog) is open. */
    enum class BackStep {
        /** Leave the app. */
        QUIT,
        /** Show the "press Back again to quit" notice and wait for a second Back. */
        WARN,
        /** Go to the Home tab (from Movies or Series). */
        GO_HOME
    }

    /** Second Back within this time leaves the app (same value as on TV). */
    const val QUIT_WINDOW_MS = 2500L

    /**
     * Back on touch: no focus ring walk through tabs and sidebar (nothing is focused on a touch screen).
     * Movies and Series (tab != 0) go to Home in one step; on Home the app asks once (if "confirm exit" is on) and then quits.
     * [msSinceLastBack] is the time since the last Back that showed the notice; a negative value counts as "long ago".
     */
    fun backStep(tab: Int, confirmExit: Boolean, msSinceLastBack: Long): BackStep = when {
        tab != 0 -> BackStep.GO_HOME
        !confirmExit -> BackStep.QUIT
        msSinceLastBack in 0 until QUIT_WINDOW_MS -> BackStep.QUIT
        else -> BackStep.WARN
    }
}
