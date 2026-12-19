package com.ipvio.stream

/**
 * T-339: "Keep screen awake while browsing" is on for everyone. Existing installs had it off by default, so the value is raised
 * once per settings file (marker key [DONE_KEY]); after that a choice made in Settings is kept. Pure logic, no Android imports.
 */
object KeepAwakeDefaultLogic {
    /** New key in the general settings file (the key of the setting itself, `keep_awake_browse`, is unchanged). */
    const val DONE_KEY = "keep_awake_browse_on_v1"

    class Result(val value: Boolean, val writeNow: Boolean)

    /** [migrated] = marker present; [stored] = the stored value, null when the key does not exist. */
    fun resolve(migrated: Boolean, stored: Boolean?): Result =
        if (!migrated) Result(true, true) else Result(stored ?: true, false)
}
