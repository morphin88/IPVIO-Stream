package com.ipvio.stream

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File

/**
 * T-276b: `smartcat.db` in the app's files (ADR 0012): the TMDB lists of the smart collections and the age ratings of the Kids
 * hub. A cache, not in the backup. Tables and statements are in [SmartCatDbLogic]. Filled by [SmartCatFetch], read by [SmartCatTitles].
 *
 * Every function reads or writes the disk: background thread only ([BgWork.io]). The file is created by the first call, so
 * nothing may call this while the smart categories are off.
 */
class SmartCatStore private constructor(c: Context) :
    SQLiteOpenHelper(c, File(c.filesDir, SmartCatDbLogic.FILE).absolutePath, null, SmartCatDbLogic.SCHEMA_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        for (s in SmartCatDbLogic.TABLES) db.execSQL(s)
    }

    /** A cache: another schema is dropped and the lists are loaded again. */
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = recreate(db)
    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = recreate(db)

    private fun recreate(db: SQLiteDatabase) {
        for (s in SmartCatDbLogic.DROP) db.execSQL(s)
        onCreate(db)
    }

    /** All or nothing: an interrupted write leaves the state before it. */
    private fun run(list: List<SmartCatDbLogic.Stmt>) {
        if (list.isEmpty()) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (s in list) db.execSQL(s.sql, s.args.toTypedArray())
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun states(): List<SmartCatLogic.ListState> = readableDatabase.rawQuery(SmartCatDbLogic.STATES_SQL, null).use { q ->
        val out = ArrayList<SmartCatLogic.ListState>()
        while (q.moveToNext()) out += SmartCatLogic.ListState(q.getString(0), q.getInt(1) == 1, q.getInt(2), q.getInt(3), q.getInt(4), q.getLong(5))
        out
    }

    /** Stores one loaded page of a list and its new state ([SmartCatDbLogic.savePage]). */
    fun savePage(coll: CollectionRules.Coll, isTv: Boolean, page: Int, totalPages: Int, ids: List<Int>, now: Long) {
        val old = states().firstOrNull { it.key == coll.key && it.isTv == isTv }
        run(SmartCatDbLogic.savePage(coll.key, isTv, coll.version, page, totalPages, ids, old, now))
    }

    /** TMDB ids of a list, best known first. */
    fun ids(list: String, isTv: Boolean): List<Int> =
        readableDatabase.rawQuery(SmartCatDbLogic.IDS_SQL, arrayOf(list, if (isTv) "1" else "0")).use { q ->
            val out = ArrayList<Int>(q.count)
            while (q.moveToNext()) out += q.getInt(0)
            out
        }

    fun saveAge(isTv: Boolean, tmdbId: Int, country: String, age: Int?, now: Long) =
        run(listOf(SmartCatDbLogic.saveAge(isTv, tmdbId, country, age, now)))

    /** Stored age ratings of one type and country by TMDB id. */
    fun ages(isTv: Boolean, country: String): Map<Int, SmartCatDbLogic.Age> =
        readableDatabase.rawQuery(SmartCatDbLogic.AGES_SQL, arrayOf(if (isTv) "1" else "0", country)).use { q ->
            val out = HashMap<Int, SmartCatDbLogic.Age>()
            while (q.moveToNext()) out[q.getInt(0)] = SmartCatDbLogic.ageOf(q.getInt(1), q.getLong(2))
            out
        }

    /** "Update now": complete lists count as old, so the next pass loads them again; their titles stay until then. */
    fun expire() = run(listOf(SmartCatDbLogic.Stmt(SmartCatDbLogic.EXPIRE_SQL)))

    /** Drops the lists of collections this version no longer has. */
    fun prune() = run(SmartCatDbLogic.prune(states(), CollectionRules.LISTS.map { it.key }.toSet()))

    fun clear() = run(SmartCatDbLogic.CLEAR.map { SmartCatDbLogic.Stmt(it) })

    companion object {
        @Volatile private var instance: SmartCatStore? = null

        fun get(c: Context): SmartCatStore =
            instance ?: synchronized(this) { instance ?: SmartCatStore(c.applicationContext).also { instance = it } }
    }
}
