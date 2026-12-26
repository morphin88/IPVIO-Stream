package com.ipvio.stream

/**
 * T-478: which finished downloads the automatic deletion removes. Pure logic without Android imports.
 *
 * The rule of the settings page: a download that was not used for the chosen number of days is removed, "used" meaning the
 * day it was last played. A download that was never played counts from the first check that saw it, and no download counts
 * from before it was finished. Whenever a time cannot be trusted, the download stays.
 */
object DownloadAutoDeleteLogic {
    /** The values the settings page offers. Any other stored value removes nothing. */
    val CHOICES = setOf(14, 30, 90)

    /** 2025-01-01 UTC. An earlier time means the clock of the device is not set (many TV devices start in 1970). */
    const val EARLIEST_MS = 1_735_689_600_000L

    /**
     * One download. [finished] = completely downloaded, not running, waiting, paused, failed or being removed.
     * [removable] = its files are in the folder of this profile and can be removed completely. [usedMs] = last play or
     * first check (0 = none yet). [finishedMs] = when it finished (0 = unknown).
     */
    class Candidate(val id: String, val url: String, val finished: Boolean, val removable: Boolean, val usedMs: Long, val finishedMs: Long)

    /** [delete] = ids to remove. [stamp] = ids whose time of use is missing or wrong: it starts now. */
    class Plan(val delete: List<String>, val stamp: List<String>)

    private fun trusted(ms: Long, nowMs: Long) = ms in EARLIEST_MS..nowMs

    fun plan(days: Int, nowMs: Long, downloads: List<Candidate>): Plan {
        if (days !in CHOICES || nowMs < EARLIEST_MS) return Plan(emptyList(), emptyList())
        val mine = downloads.filter { it.finished && it.removable }
        val stamp = mine.filter { !trusted(it.usedMs, nowMs) }.map { it.id }
        val due = mine.filter {
            trusted(it.usedMs, nowMs) && it.finishedMs <= nowMs &&
                DownloadLogic.expired(maxOf(it.usedMs, it.finishedMs), nowMs, days)
        }.map { it.id }.toHashSet()
        // two downloads of one address share their files: they stay as long as one of them stays
        val kept = downloads.filter { it.id !in due }.map { it.url }.toHashSet()
        return Plan(downloads.filter { it.id in due && it.url !in kept }.map { it.id }, stamp)
    }
}
