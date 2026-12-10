package com.ipvio.stream

/**
 * T-183 (issue #250): what "Continue watching" shows after the user marks episodes as watched by hand. No Android imports,
 * covered by JVM tests.
 *
 * Before, marking the episode that was the resume point removed the series from "Continue watching". The player instead
 * replaces a finished episode by the next one. Marking by hand now does the same: the next episode that is not watched yet.
 */
object ManualWatchedLogic {
    /**
     * Key of the first episode after [fromKey] that is not in [seen].
     * [orderedKeys] are the episode keys ([ResumeLogic.key]) sorted by season and number.
     * Null when [fromKey] is not in the list or nothing unwatched follows (the series is finished, the entry is removed).
     */
    fun nextUnseen(orderedKeys: List<Long>, fromKey: Long, seen: Set<Long>): Long? {
        val i = orderedKeys.indexOf(fromKey)
        if (i < 0) return null
        for (j in i + 1 until orderedKeys.size) if (orderedKeys[j] !in seen) return orderedKeys[j]
        return null
    }
}
