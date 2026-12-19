package com.ipvio.stream

/**
 * Which parts of the data a new backup contains (T-335). Pure logic, no Android classes, covered by JVM tests.
 * The parts map to [SyncLogic.Category]; the backup file keeps its keys and file names, a part that is not chosen
 * is simply left out of the file. Restoring a file with missing parts leaves the matching local data untouched.
 */
object BackupSelectLogic {
    /** Every part, the default of a new backup. */
    val ALL: Set<SyncLogic.Category> = SyncLogic.Category.values().toSet()

    /** Flips one part. The last chosen part cannot be switched off, a backup without any part would be empty. */
    fun toggle(chosen: Set<SyncLogic.Category>, part: SyncLogic.Category): Set<SyncLogic.Category> =
        if (part in chosen) (if (chosen.size > 1) chosen - part else chosen) else chosen + part

    /** True if the file [name] belongs in a backup with the [chosen] parts. */
    fun includes(chosen: Set<SyncLogic.Category>, name: String): Boolean = SyncLogic.categoryOf(name) in chosen

    /** True if the backup holds everything (same content as a backup made before the choice existed). */
    fun isComplete(chosen: Set<SyncLogic.Category>): Boolean = chosen.containsAll(ALL)

    /** Same-order list of the chosen parts, for a stable status text. */
    fun ordered(chosen: Set<SyncLogic.Category>): List<SyncLogic.Category> = SyncLogic.Category.values().filter { it in chosen }
}
