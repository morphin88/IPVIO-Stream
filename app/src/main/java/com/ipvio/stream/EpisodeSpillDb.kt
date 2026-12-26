package com.ipvio.stream

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteStatement
import java.io.File

/**
 * T-108 (F22): [EpisodeSpill] in a temporary SQLite file (`pl_<key>.eps.tmp` in the app's files) while a very large list is
 * parsed in the database mode. Written and read on the parsing thread only (Android binds a transaction to its thread), no
 * journal and no waiting for the disk (the file is thrown away after the parse, also after a crash: the stale-file clean-up
 * of [PlaylistStore] removes `.tmp` files). Stops the load with "not enough free storage" (F50) when less than
 * [CatalogLogic.MIN_FREE_BYTES] storage is left.
 */
class EpisodeSpillDb private constructor(private val file: File, private val db: SQLiteDatabase) : EpisodeSpill {
    private val ins: SQLiteStatement = db.compileStatement("INSERT INTO ep(acc, data) VALUES(?,?)")
    private var cur: Cursor? = null
    private var has = false
    /** Blocks were added after the read began (a move while the series are built): the read starts again from there. */
    private var dirty = false
    private var closed = false
    private var indexed = false

    /** One block per [EpisodeSpill.BLOCK] episodes; one transaction per call (a flush writes every series in a few calls). */
    override fun put(acc: Int, eps: List<EpisodeSpill.Ep>) {
        if (eps.isEmpty()) return
        db.beginTransaction()
        try {
            for (part in eps.chunked(EpisodeSpill.BLOCK)) {
                ins.bindLong(1, acc.toLong()); ins.bindBlob(2, EpisodeSpill.encode(part))
                ins.executeInsert()
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        if (cur != null) dirty = true
        if (!CatalogLogic.enoughSpace(file.parentFile?.usableSpace ?: 0L)) throw CatalogModeLogic.noSpace()   // T-108 (F50)
    }

    override fun episodes(acc: Int): List<EpisodeSpill.Ep> {
        var c = cur
        if (c != null && dirty) {
            // F23: blocks of later series were added meanwhile; read again from this series on (the index keeps the order)
            c.close(); c = null; dirty = false
        }
        if (c == null) {
            // A small index (one row per block), then one pass in series order: the blocks of one flush lie together
            if (!indexed) { db.execSQL("CREATE INDEX ep_acc ON ep(acc)"); indexed = true }
            c = db.rawQuery("SELECT acc, data FROM ep WHERE acc >= ${CatalogLogic.ARG} ORDER BY acc, rowid", arrayOf(acc.toString()))
            cur = c
            has = c.moveToNext()
        }
        while (has && c.getInt(0) < acc) has = c.moveToNext()
        val out = ArrayList<EpisodeSpill.Ep>()
        while (has && c.getInt(0) == acc) {
            EpisodeSpill.decode(c.getBlob(1), out)
            has = c.moveToNext()
        }
        return out
    }

    override fun close() {
        if (closed) return
        closed = true
        runCatching { cur?.close() }
        runCatching { ins.close() }
        runCatching { db.close() }
        for (f in CatalogDb.filesOf(file)) runCatching { f.delete() }
    }

    companion object {
        /** Temporary episode file of the playlist with [key]. */
        fun file(c: Context, key: Int): File = File(c.filesDir, "pl_$key.eps.tmp")

        /** A new, empty spill for the playlist with [key] (a leftover file of a cancelled load is deleted first). */
        fun open(c: Context, key: Int): EpisodeSpillDb {
            val f = file(c, key)
            for (x in CatalogDb.filesOf(f)) x.delete()
            if (!CatalogLogic.enoughSpace(c.filesDir.usableSpace)) throw CatalogModeLogic.noSpace()   // T-108 (F50)
            val db = SQLiteDatabase.openOrCreateDatabase(f, null)
            try {
                db.rawQuery("PRAGMA journal_mode=OFF", null).use { it.moveToFirst() }
                db.execSQL("PRAGMA synchronous=OFF")
                db.execSQL("CREATE TABLE ep(acc INTEGER NOT NULL, data BLOB NOT NULL)")
                return EpisodeSpillDb(f, db)   // T-570 (S5-12): in here, so the database is closed when preparing its statement fails
            } catch (e: Exception) {
                runCatching { db.close() }
                for (x in CatalogDb.filesOf(f)) x.delete()
                throw e
            }
        }
    }
}
