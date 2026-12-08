package com.ipvio.stream

/**
 * T-126: which background a start gets (no Android imports, so a JVM test can cover it).
 * Only a fresh install (no look setting stored at all) gets the new default; an install that already has a choice, or an old
 * one without a stored background, keeps the former one. The stored choice is user data (CLAUDE.md section 5).
 */
object LookDefaultsLogic {
    /** Index of "Tiefblau" (#070B14) in `Look.BGS`. */
    const val NEW_DEFAULT_BG = 4
    /** Index of "IPVIO Navy", the default before T-126. */
    const val LEGACY_BG = 0

    fun isFreshInstall(hasAccent: Boolean, hasBg: Boolean, hasVersion: Boolean): Boolean = !hasAccent && !hasBg && !hasVersion

    fun startBg(fresh: Boolean): Int = if (fresh) NEW_DEFAULT_BG else LEGACY_BG
}
