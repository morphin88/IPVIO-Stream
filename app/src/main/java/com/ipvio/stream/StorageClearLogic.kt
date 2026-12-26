package com.ipvio.stream

/**
 * S14-01 (T-598): which files of the playlist cache the running app is using, so "Clear" on the memory page leaves them.
 * Deleting the open database left only the titles in memory (a part of a large list) until the next load. No Android imports.
 */
object StorageClearLogic {
    /**
     * True when the file [name] has to stay. [keys] are the playlists the app reads from their database (the shown one):
     * database, its SQLite side files and the search keys. While a load runs ([loadRunning]), also what that load is writing
     * or reading, of any playlist: temporary files, downloads, databases, search keys and the stored whole list.
     */
    fun inUse(name: String, keys: Set<Int>, loadRunning: Boolean): Boolean {
        if (keys.any { name == "pl_$it.db" || name.startsWith("pl_$it.db-") || name == "pl_$it.keys" }) return true
        if (!loadRunning) return false
        return StoredFileLogic.isLeftover(name) || name.contains(".tmp") || name.endsWith(".db") || name.contains(".db-") ||
            name.endsWith(".keys") || name.endsWith(".m3u.gz")
    }
}
