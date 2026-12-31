package com.ipvio.stream

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteStatement
import android.os.SystemClock
import java.io.File
import java.io.RandomAccessFile

/**
 * T-108b: writes the playlist database (`pl_<key>.db`, ADR 0007) while the parser reads the list. The parser hands every
 * title to [sink] (movies and live channels as they are read, series at the end with their episodes). Release builds write it
 * only in the database mode; the screens read it there (see [CatalogSwitch]).
 *
 * Safety:
 * - Built in a temporary file and renamed into place only after it is complete and flushed; a crash, a full disk or a
 *   cancelled load leaves the previous database (if any) in use and deletes the temporary file.
 * - Never fails the load: any error stops the writer, deletes its file and writes one line to Settings > Diagnostics.
 * - Stops when less than [CatalogLogic.MIN_FREE_BYTES] storage is free.
 * - Called from the loading thread only (never the main thread). Android binds a transaction to its thread, so [sink] and
 *   [finish] run on the thread that parses, without a suspension point in between (see `PlaylistStore.buildOnce`).
 */
class CatalogWriter private constructor(
    private val target: File, private val tmp: File, private val helper: CatalogDb,
    private val keysTarget: File, private val keysTmp: File
) {
    private val db: SQLiteDatabase = helper.writableDatabase
    private val insItem: SQLiteStatement = db.compileStatement(CatalogLogic.INSERT_ITEM)
    private val insPrefix: SQLiteStatement = db.compileStatement(CatalogLogic.INSERT_PREFIX)
    private val insGroup: SQLiteStatement = db.compileStatement(CatalogLogic.INSERT_GROUP)
    private val insEpisodes: SQLiteStatement = db.compileStatement(CatalogLogic.INSERT_EPISODES)
    private val prefixes = CatalogLogic.PrefixTable { id, text ->
        insPrefix.bindLong(1, id.toLong()); insPrefix.bindString(2, text); insPrefix.executeInsert()
    }
    private val groups = HashMap<String, Int>()
    private val groupOrd = ArrayList<IntArray>()   // next title position per category (index = id - 1)
    private val counts = CatalogLogic.Counts()
    private val liveRange = CatalogLiveLogic.Range()   // T-108d: rowid range of the live channels (D1)
    private var rows = 0
    // T-108 (F32): kind, date added and year per row (index = row number), so two rank orders need no sorted read
    private var kindOf = ByteArray(1024)
    private var addedOf = LongArray(1024)
    private var yearOf = LongArray(1024)
    private var inBatch = 0
    private var episodes = 0
    private var failed = false
    private var done = false
    private var inTx = false
    private var insertNs = 0L
    private var langIds: Map<String, Int> = emptyMap()
    /** T-108 (E30): the language choice and preferred languages the stored whole-kind orders are made for. */
    private var ordHidden: Set<String> = emptySet()
    private var ordPref: List<String> = emptyList()

    /** T-108c: packed search keys of movies and series, written next to the database ([SearchKeysLogic]). */
    private val keys = SearchKeysLogic.Writer(keysTmp)

    /** Ties the key file to this database (meta `keys`); a key file with another stamp is never used. */
    val stamp: Long = (System.currentTimeMillis() shl 16) xor (System.nanoTime() and 0xFFFF) or 1L

    /**
     * T-108 (F50): the writer stopped because the device storage was almost full (the load then reports "not enough free
     * storage" instead of going back to the old path, which ends in "too big" for these lists).
     */
    var noSpace = false
        private set

    /** Time spent writing rows while the parser ran (so the parse time line can leave it out). */
    val insertMs: Long get() = insertNs / 1_000_000

    /** Handed to [M3uParser.parseStream]. */
    val sink: (Item) -> Unit = { add(it) }

    private fun add(item: Item) {
        if (failed || done) return
        val t0 = System.nanoTime()
        try {
            if (!inTx) { db.beginTransaction(); inTx = true }
            write(item)
            if (++inBatch >= CatalogLogic.BATCH) {
                inBatch = 0
                commit()
                if (!CatalogLogic.enoughSpace(tmp.parentFile?.usableSpace ?: 0L)) { noSpace = true; fail("storage almost full"); return }
            }
        } catch (e: Exception) {
            fail(e.javaClass.simpleName)
        } finally {
            insertNs += System.nanoTime() - t0
        }
    }

    private fun commit() {
        inTx = false
        db.setTransactionSuccessful(); db.endTransaction()
    }

    private fun write(i: Item) {
        val kind = CatalogLogic.kindCode(i.kind)
        val gk = kind.toString() + CatalogLogic.SEP + i.group
        val grp = groups[gk] ?: (groups.size + 1).also { id ->
            groups[gk] = id
            groupOrd.add(IntArray(1))
            insGroup.bindLong(1, id.toLong()); insGroup.bindLong(2, kind.toLong()); insGroup.bindString(3, i.group); insGroup.bindLong(4, id.toLong())
            insGroup.executeInsert()
        }
        val ord = ++groupOrd[grp - 1][0]
        val rowid = ++rows
        if (rowid >= kindOf.size) {
            val n = kindOf.size * 2
            kindOf = kindOf.copyOf(n); addedOf = addedOf.copyOf(n); yearOf = yearOf.copyOf(n)
        }
        kindOf[rowid] = kind.toByte(); addedOf[rowid] = i.added; yearOf[rowid] = CatalogLogic.yearKey(i.year)
        // T-108c: the stored form comes from CatalogLogic.rowFor, the reader's CatalogLogic.toItem is its inverse (tested)
        val r = CatalogLogic.rowFor(i, rowid.toLong(), grp, prefixes)
        val s = insItem
        s.clearBindings()
        s.bindLong(1, r.rowid)
        s.bindString(2, r.id)
        s.bindLong(3, r.kind.toLong())
        s.bindString(4, r.title)
        r.year?.let { s.bindLong(5, it.toLong()) }
        if (r.urlPre != 0) s.bindLong(6, r.urlPre.toLong())
        r.urlSuf?.let { s.bindString(7, it) }
        if (r.logoPre != 0) s.bindLong(8, r.logoPre.toLong())
        r.logoSuf?.let { s.bindString(9, it) }
        s.bindLong(10, grp.toLong())
        s.bindLong(11, ord.toLong())
        r.quality?.let { s.bindString(12, it) }
        r.tvgId?.let { s.bindString(13, it) }
        s.bindString(14, r.lang)
        s.bindLong(15, r.src.toLong())
        s.bindLong(16, r.added)
        if (r.tmdb > 0) s.bindLong(17, r.tmdb.toLong())
        if (CatalogLogic.paged(i.kind)) {
            keys.add(kind, rowid, i.title)
            s.bindString(18, CatalogLogic.mergeKey(i.title, i.year))
            // Placeholder ranks of the same size as the final ones, so the rank pass does not move rows between pages
            for (col in 19..21) s.bindLong(col, rowid.toLong())
            // T-108e: placeholders for title group, merge group and language (dup stays NULL for most rows)
            s.bindLong(22, rowid.toLong()); s.bindLong(23, rowid.toLong()); s.bindLong(24, 1L)
            // T-108 (schema 3): title key hash for the person pages, "Because you watched" and trending (CatalogLogic.libHash)
            s.bindLong(26, CatalogLogic.libHash(i.kind == Kind.SERIES, i.title))
        }
        s.executeInsert()
        counts.add(kind, i.lang, grp, i.added > 0)
        if (i.kind == Kind.LIVE) liveRange.add(rowid.toLong())
        if (i.kind == Kind.SERIES && i.episodes.isNotEmpty()) {
            val b = CatalogLogic.encodeEpisodes(i.episodes, prefixes)
            insEpisodes.bindLong(1, rowid.toLong()); insEpisodes.bindLong(2, b.pre.toLong()); insEpisodes.bindBlob(3, b.data)
            insEpisodes.bindLong(4, i.episodes.size.toLong())   // F10: episode count for the window chosen from the database
            insEpisodes.executeInsert()
            episodes += b.count
        }
    }

    /**
     * Ranks, indexes and counts, then the file is put in place. Returns false (and keeps the previous database) on any
     * problem. [parsed] gives the language counts of the whole list, the parse report and the catch-up details; [epg] are
     * the EPG addresses the playlist is shown with (T-108d, the same list `pl_<key>.bin` stores). [all] (F10) = the parser
     * handed on every language (the database mode), [hidden] is then only the choice the window was made for.
     */
    fun finish(parsed: ParsedPlaylist, hidden: Set<String>, epg: List<String>, all: Boolean = false, pref: List<String> = emptyList()): Boolean {
        if (failed || done) return false
        if (rows == 0) { fail("no titles"); return false }
        ordHidden = if (all) hidden.filterTo(HashSet()) { !LangTagLogic.isPseudo(it) } else emptySet()
        ordPref = pref
        return try {
            if (inTx) commit()
            val t1 = SystemClock.elapsedRealtime()
            writeRanks()
            val t2 = SystemClock.elapsedRealtime()
            for (s in CatalogLogic.INDEXES) db.execSQL(s)
            db.execSQL("ANALYZE")
            val t3 = SystemClock.elapsedRealtime()
            writeMeta(parsed, hidden, epg, all)
            keys.finish(stamp)
            done = true
            closeStatements()
            helper.close()
            RandomAccessFile(tmp, "rw").use { it.fd.sync() }
            RandomAccessFile(keysTmp, "rw").use { it.fd.sync() }
            // The previous file is replaced in one step (rename over it); only files SQLite may have left next to it go first.
            // An open read connection to the old file is closed first (T-108c).
            Catalog.drop(target)
            for (f in CatalogDb.filesOf(target).drop(1)) f.delete()
            if (!tmp.renameTo(target)) throw IllegalStateException("rename")
            // T-570: a search may have opened the old file again just before the rename; closed, it cannot put old keys in place
            Catalog.drop(target)
            File(tmp.path + "-journal").delete()
            // Keys after the database: a crash in between leaves old keys with another stamp, which the reader ignores
            if (!keysTmp.renameTo(keysTarget)) keysTarget.delete()
            Diag.note(CatalogLogic.reportLine(rows, episodes, target.length(), insertMs, t2 - t1, t3 - t2))
            freeRowData()
            true
        } catch (e: Exception) {
            done = false
            fail(e.javaClass.simpleName)
            false
        }
    }

    /**
     * One pass per sort order collects the ranks (rowid order of the sorted rows), then one pass in rowid order writes all
     * three, so every page of the table is written once and in order (measured: as fast as a separate rank table).
     */
    private fun writeRanks() {
        val ts = SystemClock.elapsedRealtime()
        // T-108 (F32): the title order and the title groups come from one sorted read (TITLE_PASS_SQL has the order of
        // rankQuery(TITLE): kind, lower-case title, row number); NEW and YEAR are sorted in memory from the numbers kept per row.
        // Before: five sorted reads of every row.
        val tp = BrowseDbLogic.TitlePass(rows)
        val titleRank = IntArray(rows + 1)
        var tn = 0
        // T-134: the sort passes split for the next device measurement (first row = Android counts every row and fills the
        // first cursor window, so it holds one whole run of the sorted query; the rest are the further windows)
        var titleFirst = -1L
        sortedRows(BrowseDbLogic.TITLE_PASS_SQL, 2) { c ->
            if (titleFirst < 0) titleFirst = SystemClock.elapsedRealtime() - ts
            val rid = c.getInt(0); titleRank[rid] = ++tn; tp.add(rid, c.getString(1))
        }
        val tTitle = SystemClock.elapsedRealtime()
        val ranks = listOf(titleRank, CatalogLogic.ranksDesc(kindOf, addedOf, rows), CatalogLogic.ranksDesc(kindOf, yearOf, rows))
        val tSorts = SystemClock.elapsedRealtime()
        val mp = BrowseDbLogic.MergePass(rows)
        var mergeFirst = -1L
        sortedRows(BrowseDbLogic.MERGE_PASS_SQL, 4) { c ->
            if (mergeFirst < 0) mergeFirst = SystemClock.elapsedRealtime() - tSorts
            mp.add(c.getInt(0), c.getInt(1), c.getString(2), c.getString(3) ?: "")
        }
        langIds = mp.langs
        val tu = SystemClock.elapsedRealtime()
        val up = db.compileStatement(CatalogLogic.UPDATE_RANKS)
        db.beginTransaction()
        try {
            for (rowid in 1..rows) {
                if (ranks[0][rowid] == 0) continue   // live channel: no ranks
                up.bindLong(1, ranks[0][rowid].toLong()); up.bindLong(2, ranks[1][rowid].toLong()); up.bindLong(3, ranks[2][rowid].toLong())
                up.bindLong(4, tp.tgrp[rowid].toLong()); up.bindLong(5, mp.mkid[rowid].toLong()); up.bindLong(6, mp.lid[rowid].toLong())
                if (mp.dup[rowid]) up.bindLong(7, 1L) else up.bindNull(7)
                up.bindLong(8, rowid.toLong())
                up.executeUpdateDelete()
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
            up.close()
        }
        val to = SystemClock.elapsedRealtime()
        writeOrders(ranks, tp, mp)
        // T-108 (F31): where the rank step spends its time, for the next device measurement (numbers only)
        Diag.note("Database ranks: sort passes ${tu - ts} ms, update ${to - tu} ms, stored orders ${SystemClock.elapsedRealtime() - to} ms")
        Diag.note(CatalogLogic.sortPassLine(titleFirst, tTitle - ts, tSorts - tTitle, mergeFirst, tu - tSorts))
    }

    /**
     * T-135: every row of the sorted query [select] ([cols] columns) in its order, handed to [each]. The query is sorted once
     * into a temporary table ([BrowseDbLogic.PASS_TABLE]) and read back in blocks by row number, so no further cursor window
     * sorts again. The table is dropped afterwards in every case.
     */
    private inline fun sortedRows(select: String, cols: Int, each: (Cursor) -> Unit) {
        db.execSQL(BrowseDbLogic.passDrop())
        try {
            db.execSQL(BrowseDbLogic.passCreate(cols))
            db.execSQL(BrowseDbLogic.passFill(cols, select))
            var last = 0L
            while (true) {
                var n = 0
                db.rawQuery(BrowseDbLogic.passRead(cols, last), null).use { c ->
                    while (c.moveToNext()) { each(c); last = c.getLong(cols); n++ }
                }
                if (n < BrowseDbLogic.PASS_BLOCK) break
            }
        } finally {
            db.execSQL(BrowseDbLogic.passDrop())
        }
    }

    /**
     * T-108 (E30): the Browse list of a whole kind ("All movies", "Newly added") in every database order, finished now
     * ([BrowseDbLogic.select] on the same numbers the reader would read), so opening it reads one stored array instead of
     * every row of the kind (3.4 s for 187,000 movies on the maintainer's emulator). Valid for the language choice and the
     * preferred languages of this load ([BrowseDbLogic.storedUsable]); otherwise the reader computes it as before.
     */
    private fun writeOrders(ranks: List<IntArray>, tp: BrowseDbLogic.TitlePass, mp: BrowseDbLogic.MergePass) {
        val movies = counts.kind(1)
        val hideLids = ordHidden.mapNotNullTo(HashSet()) { mp.langs[it] }
        val prefLids = ordPref.mapNotNull { mp.langs[it] }.toIntArray()
        val ins = db.compileStatement(CatalogLogic.INSERT_ORD)
        db.beginTransaction()
        try {
            for (kind in listOf(Kind.MOVIE, Kind.SERIES)) {
                val code = CatalogLogic.kindCode(kind)
                val r = BrowseDbLogic.Rows(counts.kind(code))
                for (rowid in 1..rows) {
                    val t = ranks[0][rowid]
                    if (t == 0 || (t <= movies) != (kind == Kind.MOVIE)) continue   // ranks: movies first, then series
                    if (mp.lid[rowid] in hideLids) continue
                    r.add(rowid, tp.tgrp[rowid], ranks[1][rowid], mp.mkid[rowid], mp.lid[rowid], mp.dup[rowid])
                }
                val datedBelow = (CatalogLogic.rankBase(kind, movies) + counts.dated(code)).toInt()
                for (o in BrowseDbLogic.Order.values()) {
                    val ids = BrowseDbLogic.select(r, kind == Kind.MOVIE, prefLids, o, datedBelow)
                    var part = 0
                    var from = 0
                    while (from < ids.size || part == 0) {
                        val to = minOf(from + BrowseDbLogic.ORD_PART, ids.size)
                        ins.bindLong(1, code.toLong()); ins.bindLong(2, o.ordinal.toLong()); ins.bindLong(3, part.toLong())
                        ins.bindBlob(4, BrowseDbLogic.encodeIds(ids, from, to))
                        ins.executeInsert()
                        part++; from = to
                        if (from >= ids.size) break
                    }
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
            ins.close()
        }
    }

    private fun writeMeta(parsed: ParsedPlaylist, hidden: Set<String>, epg: List<String>, all: Boolean) {
        val m = db.compileStatement(CatalogLogic.INSERT_META)
        fun put(k: String, v: String) { m.bindString(1, k); m.bindString(2, v); m.executeInsert() }
        db.beginTransaction()
        try {
            put("schema", CatalogLogic.SCHEMA_VERSION.toString())
            put("written", System.currentTimeMillis().toString())
            put("titles", rows.toString())
            put("episodes", episodes.toString())
            put("groups", groups.size.toString())
            put("prefixes", prefixes.size.toString())
            put("hidden", CatalogLogic.encodeSet(hidden))
            if (all) {
                // F10: every language is in the file; which language changes it can serve without a new parse
                put(CatalogLogic.K_ALL, "1")
                put(CatalogLogic.K_CROSS, CatalogModeLogic.encodeCross(parsed.cross))
            }
            put("keys", stamp.toString())
            put(BrowseDbLogic.K_LANGS, BrowseDbLogic.encodeLangs(langIds))   // T-108e: language numbers of `lid`
            // T-108 (E30): what the stored whole-kind orders were made for
            put(BrowseDbLogic.K_ORD_PREF, BrowseDbLogic.encodePref(ordPref))
            put(BrowseDbLogic.K_ORD_HIDDEN, CatalogLogic.encodeSet(ordHidden))
            put("lang.counts", CatalogLogic.encodeMap(parsed.counts))
            put("lang.bytes", CatalogLogic.encodeMap(parsed.bytes))
            val r = parsed.report
            put("report", "${r.entries},${r.separators},${r.hiddenLang},${r.hiddenMode + r.leftOut},${r.episodes}")
            for ((k, v) in counts.meta()) put(k, v)
            // T-108d (B14): what the live channels need besides their rows
            for ((k, v) in liveRange.meta()) put(k, v)
            put(CatalogLiveLogic.K_EPG, CatalogLiveLogic.encodeEpg(epg))
            for ((k, v) in CatalogLiveLogic.encodeCatchup(parsed.catchup)) put(k, v)
            put("complete", "1")   // last: a file without it is never used
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
            m.close()
        }
    }

    /** Stops writing and deletes the temporary file; the previous database stays. Safe to call more than once. */
    fun abort() {
        if (failed || done) return
        failed = true
        close()
    }

    private fun fail(why: String) {
        if (failed) return
        failed = true
        close()
        Diag.note("Database test write stopped: $why")
    }

    private fun closeStatements() {
        for (st in listOf(insItem, insPrefix, insGroup, insEpisodes)) runCatching { st.close() }
    }

    /**
     * T-108 (F53): the per-row numbers (kind, date, year: 17 B per title, about 9 MB at 300,000 titles) and the category maps
     * are not needed after the file is written. The caller keeps this writer until the load ends (its [stamp]), and right
     * after a reload the window is read from the new file while it is still referenced: free them now.
     */
    private fun freeRowData() {
        kindOf = ByteArray(0); addedOf = LongArray(0); yearOf = LongArray(0)
        groups.clear(); groupOrd.clear(); langIds = emptyMap()
    }

    private fun close() {
        freeRowData()
        runCatching { if (inTx && db.inTransaction()) db.endTransaction() }
        inTx = false
        closeStatements()
        runCatching { helper.close() }
        for (f in CatalogDb.filesOf(tmp)) runCatching { f.delete() }
        runCatching { keys.abort() }
    }

    companion object {
        /**
         * A writer for the playlist with [key], or null when the switch is off, storage is short or the file cannot be opened.
         * [dbMode] = T-108f, the load keeps the playlist in the database (release builds write only then).
         */
        fun start(c: Context, key: Int, dbMode: Boolean = false): CatalogWriter? {
            if (!CatalogSwitch.write && !dbMode) return null
            val tmp = CatalogDb.tmpFile(c, key)
            var helper: CatalogDb? = null
            return try {
                for (f in CatalogDb.filesOf(tmp)) f.delete()
                if (!CatalogLogic.enoughSpace(c.filesDir.usableSpace)) { Diag.note("Database test write skipped: storage almost full"); return null }
                val keysTmp = SearchKeysLogic.loadTmp(Catalog.keysFile(c, key))
                for (f in SearchKeysLogic.Writer.filesOf(keysTmp)) f.delete()   // T-570: not those of a running rebuild
                helper = CatalogDb(c, tmp, forWrite = true)
                CatalogWriter(CatalogDb.file(c, key), tmp, helper, Catalog.keysFile(c, key), keysTmp)
            } catch (e: Exception) {
                runCatching { helper?.close() }   // T-570 (S5-12): preparing failed with the database open
                for (f in CatalogDb.filesOf(tmp)) runCatching { f.delete() }
                Diag.note("Database test write not started: " + e.javaClass.simpleName)
                null
            }
        }
    }
}
