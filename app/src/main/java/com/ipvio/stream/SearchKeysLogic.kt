package com.ipvio.stream

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.Buffer
import java.nio.ByteBuffer
import java.nio.IntBuffer
import java.nio.channels.FileChannel

/**
 * T-108c: packed search keys of the playlist database (task file, R5 and decision C3). The folded titles of movies and series
 * ([SearchIndex.norm]) as one UTF-8 byte block per kind, in a file next to the database (`pl_<key>.keys`). Searching it gives
 * the same hits as [SearchIndex.find] on the same titles (text anywhere in the title, typo pass when there are few hits),
 * with about 1 byte per character plus 8 bytes per title instead of a Java string per title. No Android imports.
 *
 * File layout (big-endian, written by [Writer]):
 * `magic "IPVK", version, stamp (8 bytes), sections`, then per section: `kind code, n, data length, rowid[n], start[n],
 * data (padded to 4 bytes)`. Every key in `data` ends with a line break. The stamp equals the meta value `keys` of the
 * database written at the same time; a file with another stamp belongs to an older database and is not used.
 */
object SearchKeysLogic {
    const val MAGIC = 0x4950564B   // "IPVK"
    /**
     * T-368: 2 = punctuation and spacing folded out of the keys. T-620: 3 = decorative letters folded. Files of an older
     * version are not opened and [Catalog] makes them again.
     */
    const val VERSION = 3
    private const val NL: Byte = '\n'.code.toByte()

    /** Search key of a title: as [SearchIndex] folds it; a line break (the key separator) becomes a space. */
    fun keyOf(title: String): String = SearchIndex.norm(title).replace('\n', ' ')

    /** Temporary file of the database writer for the key file [keys]. */
    fun loadTmp(keys: File): File = File(keys.path + ".tmp")

    /**
     * T-570: temporary file of a rebuild by the search ([KeysRebuildLogic]). Never a name of [loadTmp] or its parts: a load can
     * write at the same time. Starts with `pl_` and ends with `.tmp`, so the stale-file clean-up knows it.
     */
    fun rebuildTmp(keys: File): File = File(keys.path + ".rebuild.tmp")

    /** Row numbers of the hits, movies and series apart, in the order [SearchIndex.find] returns them. */
    class Hits(val movies: LongArray, val series: LongArray) {
        val size: Int get() = movies.size + series.size
    }

    // ------------------------------------------------------------------ writing

    /**
     * Collects the keys while the database is written (one call per movie or series, in row order) and writes the file at
     * the end. Keys go to two temporary files at once, so the writer's memory is only 4 bytes per title (row numbers).
     */
    class Writer(private val out: File) {
        private val parts = arrayOf(Part(1, File(out.path + ".1.tmp")), Part(2, File(out.path + ".2.tmp")))

        private class Part(val kind: Int, val file: File) {
            val data = BufferedOutputStream(FileOutputStream(file), 64 * 1024)
            var rowids = IntArray(1024)
            var n = 0
            var bytes = 0L
        }

        /** [kind] = kind code (1 movie, 2 series); other kinds are ignored. */
        fun add(kind: Int, rowid: Int, title: String) {
            val p = parts.firstOrNull { it.kind == kind } ?: return
            if (p.n == p.rowids.size) p.rowids = p.rowids.copyOf(p.n * 2)
            p.rowids[p.n++] = rowid
            val b = keyOf(title).toByteArray(Charsets.UTF_8)
            p.data.write(b); p.data.write(NL.toInt())
            p.bytes += b.size + 1
        }

        val titles: Int get() = parts.sumOf { it.n }

        /** Writes the file [out] (not renamed, not flushed to disk: the caller does that) and removes the parts. */
        fun finish(stamp: Long) {
            for (p in parts) p.data.close()
            DataOutputStream(BufferedOutputStream(FileOutputStream(out), 64 * 1024)).use { o ->
                o.writeInt(MAGIC); o.writeInt(VERSION); o.writeLong(stamp); o.writeInt(parts.size)
                for (p in parts) {
                    require(p.bytes <= Int.MAX_VALUE) { "keys too large" }
                    o.writeInt(p.kind); o.writeInt(p.n); o.writeInt(p.bytes.toInt())
                    for (i in 0 until p.n) o.writeInt(p.rowids[i])
                    // starts: one pass over the part, the position after every line break begins the next key
                    BufferedInputStream(FileInputStream(p.file), 64 * 1024).use { inp ->
                        var pos = 0
                        var row = 0
                        if (p.n > 0) { o.writeInt(0); row = 1 }
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val r = inp.read(buf)
                            if (r < 0) break
                            for (i in 0 until r) {
                                pos++
                                if (buf[i] == NL && row < p.n) { o.writeInt(pos); row++ }
                            }
                        }
                        require(row == p.n && pos.toLong() == p.bytes) { "keys" }   // T-570: also not more than this writer wrote
                    }
                    FileInputStream(p.file).use { it.copyTo(o, 64 * 1024) }
                    for (i in 0 until pad(p.bytes)) o.write(0)
                }
            }
            for (p in parts) p.file.delete()
        }

        /** Stops and removes everything this writer made. */
        fun abort() {
            for (p in parts) { runCatching { p.data.close() }; p.file.delete() }
            out.delete()
        }

        companion object {
            /** T-570: [out] and its two parts: every file one writer makes. */
            fun filesOf(out: File): List<File> = listOf(out, File(out.path + ".1.tmp"), File(out.path + ".2.tmp"))

            /**
             * Every temporary file that can lie next to [out] ([loadTmp]) when a playlist is deleted: its parts and, T-570, the
             * files of a rebuild. Not for the start of a writer: a rebuild may be running ([filesOf]).
             */
            fun partsOf(out: File): List<File> = filesOf(out).drop(1) + filesOf(rebuildTmp(File(out.path.removeSuffix(".tmp"))))
        }
    }

    private fun pad(n: Long): Int = ((4 - (n % 4)) % 4).toInt()

    // ------------------------------------------------------------------ reading

    /**
     * The keys of one kind. Either all in Java arrays ([data] != null) or memory-mapped ([map] != null): then nothing of
     * the keys is on the Java heap, and the search copies the keys piece by piece into a small buffer (see [Keys.find]).
     */
    class Section internal constructor(
        val kind: Int, val n: Int, val len: Int,
        internal val rowids: IntArray?, internal val starts: IntArray?, internal val data: ByteArray?,
        internal val mapRowids: IntBuffer?, internal val mapStarts: IntBuffer?, internal val map: ByteBuffer?
    ) {
        fun rowid(i: Int): Int = rowids?.get(i) ?: mapRowids!!.get(i)
        fun start(i: Int): Int = starts?.get(i) ?: mapStarts!!.get(i)
        /** End of key [i] (position of its line break). */
        fun end(i: Int): Int = (if (i + 1 < n) start(i + 1) else len) - 1
    }

    /** The search keys of a database: movies and series. [heapBytes] = what the keys use on the Java heap. */
    class Keys internal constructor(val stamp: Long, val sections: List<Section>, val mapped: Boolean) {
        val titles: Int get() = sections.sumOf { it.n }
        val heapBytes: Long get() = if (mapped) CHUNK.toLong() * 2 else sections.sumOf { it.len.toLong() + 8L * it.n }

        /** The same hits as [SearchIndex.find] gives for movies and series over the same titles in the same order. */
        fun find(q: String): Hits = search(this, q)
    }

    /** Bytes copied from a mapped file per step (keys of a few thousand titles). */
    const val CHUNK = 64 * 1024

    /**
     * Opens a key file. [mapped] = memory-mapped (keys stay off the Java heap), otherwise read into arrays. Returns null
     * when the file is missing, damaged, of another version, or its stamp is not [stamp] (0 = any).
     */
    fun open(f: File, stamp: Long, mapped: Boolean): Keys? = runCatching {
        if (!f.isFile || f.length() < 20) return null
        RandomAccessFile(f, "r").use { raf ->
            val ch = raf.channel
            val all: ByteBuffer = if (mapped) ch.map(FileChannel.MapMode.READ_ONLY, 0, ch.size())
            else ByteBuffer.allocate(ch.size().toInt()).also { b -> while (b.hasRemaining()) if (ch.read(b) < 0) break; (b as Buffer).flip() }
            parse(all, stamp, mapped)
        }
    }.getOrNull()

    /** The same from bytes in memory (tests). */
    fun fromBytes(b: ByteArray, stamp: Long = 0L): Keys? = runCatching { parse(ByteBuffer.wrap(b), stamp, false) }.getOrNull()

    private fun parse(all: ByteBuffer, stamp: Long, mapped: Boolean): Keys? {
        if (all.getInt(0) != MAGIC || all.getInt(4) != VERSION) return null
        val st = all.getLong(8)
        if (stamp != 0L && st != stamp) return null
        val count = all.getInt(16)
        if (count !in 0..4) return null
        var p = 20
        val out = ArrayList<Section>(count)
        repeat(count) {
            val kind = all.getInt(p); val n = all.getInt(p + 4); val len = all.getInt(p + 8)
            if (n < 0 || len < 0 || len < n) return null
            p += 12
            val rOff = p; p += 4 * n
            val sOff = p; p += 4 * n
            val dOff = p; p += len + pad(len.toLong())
            if (p > all.limit()) return null
            if (mapped) {
                out.add(Section(kind, n, len, null, null, null, slice(all, rOff, 4 * n).asIntBuffer(), slice(all, sOff, 4 * n).asIntBuffer(), slice(all, dOff, len)))
            } else {
                val r = IntArray(n); slice(all, rOff, 4 * n).asIntBuffer().get(r)
                val s = IntArray(n); slice(all, sOff, 4 * n).asIntBuffer().get(s)
                val d = ByteArray(len); slice(all, dOff, len).get(d)
                out.add(Section(kind, n, len, r, s, d, null, null, null))
            }
        }
        return Keys(all.getLong(8), out, mapped)
    }

    private fun slice(b: ByteBuffer, off: Int, len: Int): ByteBuffer {
        val d = b.duplicate()
        // through Buffer: ByteBuffer's own position(int)/limit(int) exist only on newer Android versions (minSdk 24)
        (d as Buffer).limit(off + len); (d as Buffer).position(off)
        return d.slice()
    }

    // ------------------------------------------------------------------ search

    private fun search(keys: Keys, q: String): Hits {
        val n = keyOf(q)
        if (n.isEmpty()) return Hits(LongArray(0), LongArray(0))
        val qb = n.toByteArray(Charsets.UTF_8)
        val exact = HashMap<Int, LongList>()
        for (s in keys.sections) exact[s.kind] = LongList().also { l -> eachChunk(s) { buf, base, from, to -> exact(s, buf, base, from, to, qb, l) } }
        val m = exact[1] ?: LongList(); val se = exact[2] ?: LongList()
        // Few hits: forgive typos (as SearchIndex: movies and series, at least 4 characters)
        if (m.size + se.size < SearchIndex.FUZZY_BELOW && n.length >= 4) {
            val k = SearchIndex.maxErrors(n.length)
            val ascii = qb.size == n.length
            val col = IntArray(qb.size + 1)
            // T-108 (F33): with at most k edits one of k + 1 pieces of the search text stays whole (pigeonhole), so a key
            // that contains none of them cannot be a hit; the distance table is computed only for the others. Same hits.
            val pieces = textPieces(n, k + 1)
            val hits = ArrayList<Fuzzy>()
            // one key: the distance when the key is not an exact hit and long enough (as SearchIndex)
            fun check(s: Section, buf: ByteArray, base: Int, i: Int) {
                val a = s.start(i) - base
                val e = s.end(i) - base
                val d: Int
                val len: Int
                if (ascii && isAscii(buf, a, e)) {
                    len = e - a
                    if (len < n.length - k || indexOf(buf, a, e, qb) >= 0) return
                    d = approxDist(qb, buf, a, e, col)
                } else {
                    val key = String(buf, a, e - a, Charsets.UTF_8)
                    len = key.length
                    if (len < n.length - k || key.contains(n)) return
                    d = SearchIndex.approxDist(n, key)
                }
                if (d <= k) hits.add(Fuzzy(d, len, s.rowid(i).toLong(), s.kind))
            }
            // T-108 (F56): one scan over the key bytes finds the keys that hold a piece (a table of the pieces' first bytes, as
            // the exact pass); only those are checked. The pieces are whole characters as UTF-8 bytes, which appear in a key's
            // bytes exactly when the characters appear in its text, so keys and search texts in any script are filtered. Same
            // hits; before, every key was scanned 4 to 5 times, and keys or search texts with other letters than a–z got the
            // whole distance table for every key.
            val first = BooleanArray(256)
            pieces?.forEach { first[it[0].toInt() and 0xFF] = true }
            for (s in keys.sections) {
                if (s.kind != 1 && s.kind != 2) continue
                eachChunk(s) { buf, base, from, to ->
                    if (pieces != null) eachWithPiece(s, buf, base, from, to, pieces, first) { i -> check(s, buf, base, i) }
                    else for (i in from until to) check(s, buf, base, i)
                }
            }
            // as SearchIndex: by distance, then key length, then list order (stable); at most FUZZY_MAX
            hits.sortWith(compareBy<Fuzzy>({ it.d }, { it.len }, { it.rowid }))
            for (h in hits.take(SearchIndex.FUZZY_MAX)) (if (h.kind == 1) m else se).add(h.rowid)
        }
        return Hits(m.toArray(), se.toArray())
    }

    private class Fuzzy(val d: Int, val len: Int, val rowid: Long, val kind: Int)

    /**
     * Calls [block] with keys `from until to` of [s] in a byte array; key i lies at `start(i) - base … end(i) - base`.
     * Arrays: one call with everything. Mapped: the keys are copied piece by piece (at most [CHUNK] bytes, at least one
     * key) into one reused buffer, so the search loop always runs over a plain array.
     */
    private inline fun eachChunk(s: Section, block: (ByteArray, Int, Int, Int) -> Unit) {
        if (s.n == 0) return
        val d = s.data
        if (d != null) { block(d, 0, 0, s.n); return }
        val map = s.map!!
        var buf = ByteArray(CHUNK)
        var i = 0
        while (i < s.n) {
            val base = s.start(i)
            var j = i + 1
            while (j < s.n && s.start(j) - base <= CHUNK) j++
            // keys i until j fit (j - 1 ends before the next start or the end of the data)
            var end = if (j < s.n) s.start(j) else s.len
            if (end - base > CHUNK && j > i + 1) { j--; end = s.start(j) }
            val size = end - base
            if (size > buf.size) buf = ByteArray(size)
            val dup = map.duplicate(); (dup as Buffer).position(base); dup.get(buf, 0, size)
            block(buf, base, i, j)
            i = j
        }
    }

    /** Exact pass: every key of `from until to` that contains [q] once, in order (the scan jumps to the next key after a hit). */
    private fun exact(s: Section, buf: ByteArray, base: Int, from: Int, to: Int, q: ByteArray, out: LongList) {
        val first = q[0]
        val endAll = (if (to < s.n) s.start(to) else s.len) - base
        val last = endAll - q.size
        var row = from
        var i = s.start(from) - base
        while (i <= last) {
            if (buf[i] == first) {
                var k = 1
                while (k < q.size && buf[i + k] == q[k]) k++
                if (k == q.size) {
                    while (row + 1 < to && s.start(row + 1) - base <= i) row++
                    out.add(s.rowid(row).toLong())
                    if (row + 1 >= to) return
                    row++
                    i = s.start(row) - base
                    continue
                }
            }
            i++
        }
    }

    /**
     * T-108 (F56): calls [block] with every key of `from until to` that contains one of [pieces] (each key once, in order);
     * [first] marks the pieces' first bytes. One pass over the bytes; after a hit the scan jumps to the next key. A piece never
     * holds the line break between two keys, so a hit lies inside one key.
     */
    private inline fun eachWithPiece(
        s: Section, buf: ByteArray, base: Int, from: Int, to: Int, pieces: List<ByteArray>, first: BooleanArray, block: (Int) -> Unit
    ) {
        val endAll = (if (to < s.n) s.start(to) else s.len) - base
        var row = from
        var i = s.start(from) - base
        while (i < endAll) {
            if (!first[buf[i].toInt() and 0xFF] || !pieceAt(buf, i, endAll, pieces)) { i++; continue }
            while (row + 1 < to && s.start(row + 1) - base <= i) row++
            block(row)
            if (++row >= to) return
            i = s.start(row) - base
        }
    }

    private fun pieceAt(b: ByteArray, i: Int, end: Int, pieces: List<ByteArray>): Boolean {
        for (p in pieces) {
            if (i + p.size > end) continue
            var k = 0
            while (k < p.size && b[i + k] == p[k]) k++
            if (k == p.size) return true
        }
        return false
    }

    /**
     * [n] cut into [parts] pieces of nearly equal length (in characters, a cut never splits a surrogate pair), each as UTF-8
     * bytes; null when a piece would be empty (then every key is checked). For an ASCII text the pieces are its bytes cut
     * as in F33.
     */
    internal fun textPieces(n: String, parts: Int): List<ByteArray>? {
        val p = parts.coerceIn(1, maxOf(1, n.length))
        val cut = IntArray(p + 1) { i -> (i * n.length / p).let { c -> if (c in 1 until n.length && Character.isLowSurrogate(n[c])) c + 1 else c } }
        if ((0 until p).any { cut[it] >= cut[it + 1] }) return null
        return (0 until p).map { n.substring(cut[it], cut[it + 1]).toByteArray(Charsets.UTF_8) }
    }

    private fun isAscii(b: ByteArray, from: Int, to: Int): Boolean {
        for (i in from until to) if (b[i] < 0) return false
        return true
    }

    private fun indexOf(b: ByteArray, from: Int, to: Int, q: ByteArray): Int {
        val last = to - q.size
        var i = from
        while (i <= last) {
            var k = 0
            while (k < q.size && b[i + k] == q[k]) k++
            if (k == q.size) return i
            i++
        }
        return -1
    }

    /** [SearchIndex.approxDist] on ASCII bytes (one byte = one character), same result without building a string. */
    private fun approxDist(p: ByteArray, t: ByteArray, from: Int, to: Int, col: IntArray): Int {
        val m = p.size
        if (m == 0) return 0
        for (i in 0..m) col[i] = i
        var best = m
        for (x in from until to) {
            val c = t[x]
            var diag = col[0]
            col[0] = 0
            for (i in 1..m) {
                val up = col[i]
                col[i] = minOf(col[i] + 1, col[i - 1] + 1, diag + (if (p[i - 1] == c) 0 else 1))
                diag = up
            }
            if (col[m] < best) best = col[m]
        }
        return best
    }

    /** Growable list of row numbers without boxing. */
    private class LongList {
        private var a = LongArray(16)
        var size = 0
            private set
        fun add(v: Long) { if (size == a.size) a = a.copyOf(size * 2); a[size++] = v }
        fun toArray(): LongArray = a.copyOf(size)
    }
}
