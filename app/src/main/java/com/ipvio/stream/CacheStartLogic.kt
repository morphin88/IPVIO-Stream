package com.ipvio.stream

/**
 * T-241 (#217): text for the Diagnostics log that says why the start did not take the stored list straight from the
 * cache file. Pure (no Android), so a JVM test covers it. Nothing here changes a file name, format or decision.
 */
object CacheStartLogic {
    private const val MAX_TAGS = 12

    /** A set as a short sorted text; long sets are cut ("+N"). */
    fun fmtSet(s: Set<String>): String {
        val l = s.sorted()
        val shown = l.take(MAX_TAGS).joinToString(",")
        return "[" + shown + (if (l.size > MAX_TAGS) ",+" + (l.size - MAX_TAGS) else "") + "]"
    }

    /** The settings that decide the start load: refresh mode, database mode, language, content, merged seasons. */
    fun context(
        refreshMode: Int, skip: Boolean, dbMode: Boolean, hidden: Set<String>,
        contentChoice: Boolean, mergeSeasons: Boolean, listMode: Int
    ): String =
        "refreshMode=$refreshMode skipDownload=$skip dbMode=$dbMode listMode=$listMode contentChoice=$contentChoice " +
            "mergeSeasons=$mergeSeasons hidden=${fmtSet(hidden)}"

    /** The stored header's language set against the one wanted now, as "stored-only" and "wanted-only" tags. */
    fun hiddenMismatch(stored: Set<String>?, wanted: Set<String>): String {
        if (stored == null) return "stored header has no language set (old version)"
        return "stored=${fmtSet(stored)} wanted=${fmtSet(wanted)} onlyStored=${fmtSet(stored - wanted)} onlyWanted=${fmtSet(wanted - stored)}"
    }

    /** One line for an exit of the stored-list read that is not the cache hit. [reason] is a fixed English key. */
    fun miss(reason: String, detail: String = ""): String =
        "Start: stored list not used from cache (" + reason + ")" + (if (detail.isEmpty()) "" else ": $detail")

    const val NO_FILE = "no cache file"
    const val HEADER_UNREADABLE = "cache header unreadable, file removed"
    const val HIDDEN_DIFFERS = "language/content set differs from the stored one"
    const val LEGACY_TOO_BIG = "old cache without language counts and too big for memory"
    const val READ_FAILED = "cache file could not be read (stopped, damaged or out of memory)"
    const val EMPTY = "cache read but holds no languages"
    const val DB_DOWNLOAD = "database mode: no stored list or database, download"
    const val WRITE_FAILED = "stored list could not be written"
}
