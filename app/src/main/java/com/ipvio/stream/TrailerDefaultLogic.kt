package com.ipvio.stream

/**
 * T-642: trailers on the detail page and on Home default to off for new installs. An existing install never chose that default, so
 * it keeps trailers on (the keys without a stored value get "on" once, marker [DONE_KEY]). Pure logic, no Android imports.
 */
object TrailerDefaultLogic {
    /** Marker in the general settings file: the migration of [resolve] has run. */
    const val DONE_KEY = "trailer_defaults_v2"

    /** [keepOn]: write "on" for the two trailer switches that have no stored value. [markDone]: write [DONE_KEY]. */
    class Result(val keepOn: Boolean, val markDone: Boolean)

    /** [done] = marker present; [freshFile] = the general settings file held nothing before this start. */
    fun resolve(done: Boolean, freshFile: Boolean): Result = when {
        done -> Result(keepOn = false, markDone = false)
        freshFile -> Result(keepOn = false, markDone = true)
        else -> Result(keepOn = true, markDone = true)
    }
}
