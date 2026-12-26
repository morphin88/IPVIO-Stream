package com.ipvio.stream

import android.content.SharedPreferences

/**
 * T-621: the switches "live sync" and "daily automatic backup" in the Drive settings file (`ipvio_drive`).
 *
 * Up to 1.x both used the key `auto`, so one switch moved the other. `auto` now belongs to live sync alone. The daily backup
 * has its own key, filled once from `auto` while it is missing: an existing user keeps both states as they were.
 */
object DriveSwitches {
    private const val LIVE = "auto"
    private const val DAILY = "auto_daily"

    fun live(p: SharedPreferences): Boolean = p.getBoolean(LIVE, false)

    @Synchronized
    fun daily(p: SharedPreferences): Boolean {
        seedDaily(p)
        return p.getBoolean(DAILY, false)
    }

    @Synchronized
    fun setDaily(p: SharedPreferences, on: Boolean) {
        p.edit().putBoolean(DAILY, on).apply()
    }

    @Synchronized
    fun setLive(p: SharedPreferences, on: Boolean, favorites: Boolean, history: Boolean) {
        // Before `auto` changes: afterwards it no longer says what the daily backup was set to
        seedDaily(p)
        p.edit().putBoolean(LIVE, on).putBoolean("auto_fav", favorites).putBoolean("auto_hist", history).apply()
    }

    private fun seedDaily(p: SharedPreferences) {
        if (!p.contains(DAILY)) p.edit().putBoolean(DAILY, live(p)).apply()
    }
}
