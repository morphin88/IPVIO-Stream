package com.ipvio.stream

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File

/**
 * T-108: switches of the playlist database (ADR 0007). Since T-272 (ADR 0008) every playlist is kept in it ([everyPlaylist]);
 * before, release builds used it only for a playlist that does not fit into memory (T-108f). The test build (debug build,
 * own app id and own data, see `app/build.gradle.kts`) writes it on every load and uses the database mode for every playlist.
 */
object CatalogSwitch {
    /** Set to false to stop the test build from writing the database on every load (diagnostics probes). */
    private const val WRITE_IN_TEST_BUILD = true

    /**
     * The test build writes `pl_<key>.db` on every load (T-108b–e probes). Release builds write it only for a load in the
     * database mode ([dbMode], T-108f).
     */
    val write: Boolean get() = BuildConfig.DEBUG && WRITE_IN_TEST_BUILD

    /**
     * T-108f (F1): the database mode is on by default. A playlist whose shown titles do not fit the memory budget is kept in
     * the database instead of asking for languages or failing with "too big for this device's memory". Set to false to
     * go back to the old path everywhere (memory budget, language question, the old message).
     */
    private const val DB_MODE = true

    val dbMode: Boolean get() = DB_MODE

    /**
     * T-108f (F2): the test build uses the database mode for every playlist (also small ones), so the new path can be
     * tested with any list. Release builds use it only when a list does not fit. Set to false to test the memory mode
     * (and the T-108e comparison of the Browse lists, E9) in the test build.
     */
    private const val FORCE_DB_IN_TEST_BUILD = true

    val forced: Boolean get() = DB_MODE && BuildConfig.DEBUG && FORCE_DB_IN_TEST_BUILD

    /**
     * T-272 (ADR 0008): the database is the storage of every playlist's titles in every build, not only of one that does not fit
     * the memory budget. Rollback switch: set to false and release builds go back to the memory mode for lists that fit (the
     * old files `pl_<key>.bin` and `pl_<key>.m3u.gz` are never removed, so nothing has to be downloaded again). A playlist whose
     * database cannot be written (storage, writer) stays on the memory path ([CatalogModeLogic.lowStorageFallsBack]).
     */
    private const val EVERY_PLAYLIST = true

    val everyPlaylist: Boolean get() = DB_MODE && (EVERY_PLAYLIST || forced)

    /**
     * T-108e (E1): in the memory mode the test build's Browse also pages from the database and compares the result with the
     * in-memory list (E9). Release builds read the database only in the database mode.
     */
    private const val BROWSE_IN_TEST_BUILD = true

    val browse: Boolean get() = write && BROWSE_IN_TEST_BUILD

    /**
     * T-108g (G5, maintainer decision 2026-12-01): delete the stored whole list (`pl_<key>.m3u.gz`) once a verified database
     * of the playlist exists. Built, but **off** until a version with the database was released once.
     */
    const val CLEANUP_OLD_FILES = false

    /**
     * T-108 (F10, maintainer order 2026-12-02): the database mode writes every language into the database, so a change of
     * the language choice is a query instead of a new parse (S8). Set to false to write only the shown languages again.
     */
    private const val ALL_LANGS = true

    val allLangs: Boolean get() = ALL_LANGS
}

/**
 * T-108b: the playlist database of one playlist (`pl_<key>.db` in the app's files, same key as `pl_<key>.bin`). It is a
 * rebuildable cache of the provider's list, not user data: not in the backup, rebuilt on a schema change. Schema and SQL
 * in [CatalogLogic].
 *
 * [forWrite] = opened by [CatalogWriter] on a new temporary file: no journal and no waiting for the disk while writing
 * (the file is only renamed into place after it is complete and flushed, so a crash leaves the previous database in use).
 */
class CatalogDb(c: Context, file: File, private val forWrite: Boolean) :
    SQLiteOpenHelper(c.applicationContext, file.absolutePath, null, CatalogLogic.SCHEMA_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        if (!forWrite) return
        // PRAGMA journal_mode returns a row, so it goes through rawQuery
        db.rawQuery("PRAGMA journal_mode=OFF", null).use { it.moveToFirst() }
        db.execSQL("PRAGMA synchronous=OFF")
    }

    override fun onCreate(db: SQLiteDatabase) {
        for (s in CatalogLogic.TABLES) db.execSQL(s)
    }

    /** A cache: an older or newer schema is dropped and the playlist is written again at the next load. */
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = recreate(db)

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = recreate(db)

    private fun recreate(db: SQLiteDatabase) {
        for (s in CatalogLogic.DROP) db.execSQL(s)
        onCreate(db)
    }

    companion object {
        /** Database file of a playlist ([PlaylistStore.key] of its address). */
        fun file(c: Context, key: Int): File = File(c.filesDir, "pl_$key.db")

        /** Temporary file the writer builds; deleted by the stale-file clean-up of [PlaylistStore] after two days. */
        fun tmpFile(c: Context, key: Int): File = File(c.filesDir, "pl_$key.db.tmp")

        /** The database file and the files SQLite can leave next to it. */
        fun filesOf(f: File): List<File> = listOf(f, File(f.path + "-journal"), File(f.path + "-wal"), File(f.path + "-shm"))
    }
}
