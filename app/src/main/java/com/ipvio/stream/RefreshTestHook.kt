package com.ipvio.stream

import android.content.Intent

/**
 * T-318d: test builds only (debug and bench, [TestBuildLogic]). `am start ... --ez refresh_due true` marks the playlist refresh
 * of this start as due, so the device script can measure frames during a silent refresh without waiting for the planned time.
 * The user build ignores the extra. Nothing is stored.
 */
object RefreshTestHook {
    private val allowed = TestBuildLogic.allowed(BuildConfig.DEBUG, BuildConfig.BUILD_TYPE)

    @Volatile var due = false
        private set

    fun fromIntent(intent: Intent?) {
        if (!allowed) return
        if (intent?.getBooleanExtra(RefreshCalmLogic.EXTRA_DUE, false) == true) due = true
    }
}
