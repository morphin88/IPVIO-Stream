package com.ipvio.stream

/** Stored metadata files are named by a 32-bit hash, which two titles can share. Pure logic, no Android. */
object MetaFileLogic {
    /** [stored] = the key written into the file, null in files from before it was written. */
    fun belongs(stored: String?, key: String): Boolean = stored == null || stored == key
}
