package com.ipvio.stream

import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * T-581 (S5-03): rules for a playlist database that SQLite reports as damaged. The database holds only what the app read from the
 * provider's list, so it can be built again from the stored whole list, which is only read here. No Android imports.
 */
object DamagedDbLogic {
    /** The database files SQLite found damaged, each with the time it was written: a file that replaced it is a new one. */
    class Files {
        private val at = ConcurrentHashMap<String, Long>()

        /** [f] is damaged. True = not known yet for this version of the file. */
        fun note(f: File): Boolean {
            val written = f.lastModified()
            return written != 0L && at.put(f.path, written) != written
        }

        /** Is the file that is there now one of them? */
        fun has(f: File): Boolean = at[f.path]?.let { it == f.lastModified() } == true
    }

    /** Pause between two looks while a load runs or the player is open. */
    const val POLL_MS = 10_000L

    /**
     * Build the database again? Asked while holding the load lock. [usable] = there is a readable one (a load wrote it meanwhile).
     * [shown] = the screens still read this playlist from its database. [stored] = the stored whole list exists. [storage] = there
     * is room for a second database. [tried] = tried in this run already: a storage that damages files must not cause a loop.
     */
    fun due(usable: Boolean, shown: Boolean, stored: Boolean, storage: Boolean, tried: Boolean): Boolean =
        !usable && shown && stored && storage && !tried

    /**
     * One repair. Waits with [pause] until the app is [ready] and the load lock is taken ([take], [give]), then builds the database
     * when it is [due]. [build] puts the new file in the place of the damaged one only when it is complete. [clear] removes the
     * file if it is still the damaged one: not built (or stopped) is then the same as before T-581, the next start finds no
     * database and builds or loads it. True = built.
     */
    suspend fun repair(
        ready: () -> Boolean, pause: suspend () -> Unit, take: () -> Boolean, give: () -> Unit,
        due: () -> Boolean, build: () -> Boolean, clear: () -> Unit
    ): Boolean {
        while (!ready() || !take()) pause()
        try {
            return due() && build()
        } finally {
            try { clear() } finally { give() }
        }
    }
}
