package com.ipvio.stream

/** T-633 (#526): "Undo" after a title was removed from "Continue watching". No Android imports, so the JVM tests cover it. */
object ResumeUndoLogic {
    /** How long the button stays; while the cursor is on it, it does not go away. */
    const val SHOW_MS = 8_000L

    /** Entries that stand behind [itemId] in the stored list: the place to come back to, also when something was watched meanwhile. */
    fun behind(entries: List<Entry>, itemId: String): Int = entries.indexOfFirst { it.itemId == itemId }.let { if (it < 0) 0 else entries.size - 1 - it }

    /** [entries] with [e] back in its place; null when there is nothing to do, because the title was started again meanwhile. */
    fun restore(entries: List<Entry>, e: Entry, behind: Int): List<Entry>? {
        if (entries.any { it.itemId == e.itemId }) return null
        val at = (entries.size - behind).coerceIn(0, entries.size)
        return entries.take(at) + e + entries.drop(at)
    }

    /** Time left before the button goes, never negative. */
    fun left(until: Long, now: Long): Long = (until - now).coerceIn(0L, SHOW_MS)
}
