package com.ipvio.stream

/**
 * Once-per-process guard for the crash handler (T-317, PR #378, T-265 in the PR).
 *
 * `MainActivity.onCreate` runs again after every recreation (rotation, theme, memory);
 * each run used to wrap the previous handler once more. [runOnce] runs the installer
 * only the first time. It is marked done after the installer returned, so an installer
 * that threw can be tried again. No Android imports.
 *
 * Origin: pull request #378 (flag `installed`), moved here so a JVM test can cover it.
 */
class InstallOnce {
    private var done = false

    /** Runs [install] unless an earlier call finished it; true when it ran. */
    @Synchronized
    fun runOnce(install: () -> Unit): Boolean {
        if (done) return false
        install()
        done = true
        return true
    }
}
