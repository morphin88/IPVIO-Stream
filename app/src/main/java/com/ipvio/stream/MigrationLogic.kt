package com.ipvio.stream

// Pure rules of the background database migration (`PlaylistStore.migrateLater`, T-272 P3). No Android, no other classes,
// covered by MigrationLogicTest. Rules R-02 to R-08 of the review of 14 Dec 2026 (docs/tasks/REVIEW-vesper-refactor.md).

object MigrationLogic {
    /**
     * R-02: a user action that needs the load lock stops the background migration when it runs ([running]) and holds the lock
     * ([lockHeld]). The migration is cancellable and keeps the stored list; a real load (lock held, no migration) is never stopped.
     */
    fun userLoadStopsMigration(running: Boolean, lockHeld: Boolean): Boolean = running && lockHeld

    /**
     * R-03: whether a failed database write ([memoryFallback] = the caller's wish) parses the same list again on the memory
     * path. A normal load does (its result replaces the shown list); the background migration does not: the shown whole list
     * is still in memory and the second result would be thrown away.
     */
    fun dbFailureFallsBack(memoryFallback: Boolean): Boolean = memoryFallback

    /**
     * R-07: whether the screen caches (home data, search index, counts) are freed before a database build starts. A reload that
     * shows a list ([shownBytes] > 0) frees them to make room beside the shown list; the background migration ([migration]) does
     * not replace the shown list and would only make home rows and search rebuild afterwards. The pressure-driven frees while
     * parsing are not affected.
     */
    fun releaseCachesBeforeBuild(useDb: Boolean, shownBytes: Long, migration: Boolean): Boolean = useDb && shownBytes > 0L && !migration

    /**
     * R-08: whether the migration may write the window it has read as the stored list (`pl_<key>.bin`) and set the database marker.
     * A quarter-budget window ([quarter]) is a reduced list: it is not stored; the stored whole list and the memory mode stay.
     */
    fun mayStoreWindow(quarter: Boolean): Boolean = !quarter
}
