package com.ipvio.stream

import java.io.ByteArrayOutputStream

/**
 * T-108 (F22): episodes of the series the parser collects, moved from working memory to device storage while a very large
 * list is parsed in the database mode. Pure interface and codec, no Android imports; the app stores the blocks in a
 * temporary SQLite file (`EpisodeSpillDb`), the JVM tests in memory ([MemorySpill]).
 *
 * Why: the parser groups episode lines into series only at the end of the list, so it keeps every episode until then (a
 * get.php list of an Xtream login can have millions of episode lines: about 190 MB on a 268 MB heap in the maintainer's test).
 *
 * How: each time the memory guard asks ([SpillCtl.want]), the parser writes what every series has collected since the last
 * time as one block per series ([put], at most [BLOCK] episodes per block) and empties its arrays; the parse goes on. At the
 * end each series gets its blocks back in order ([episodes], series asked in ascending number) plus what is still in memory,
 * so the series are built exactly as from the in-memory collection. Few large blocks instead of one row per episode keep the
 * writes and the read at the end mostly sequential and need no large sort.
 */
interface EpisodeSpill {
    /** Episodes of series [acc] (ascending number in the order the series were first seen), in the order collected. */
    fun put(acc: Int, eps: List<Ep>)

    /** Every block of series [acc] in the order put; series must be asked in ascending order. */
    fun episodes(acc: Int): List<Ep>

    /** Releases the storage (temporary file); safe to call more than once. */
    fun close()

    class Ep(val season: Int, val num: Int, val url: String, val label: String, val q: String?, val lang: String?)

    companion object {
        /** Episodes per stored block (keeps a block far below the 2 MB cursor window of Android). */
        const val BLOCK = 500

        /** One block as bytes: per episode season, number (varints) and four texts (UTF-8 with length; -1 = null). */
        fun encode(eps: List<Ep>): ByteArray {
            val o = ByteArrayOutputStream(eps.size * 80)
            fun varint(v: Int) {
                var x = v
                while (true) {
                    if (x and 0x7F.inv() == 0) { o.write(x); return }
                    o.write((x and 0x7F) or 0x80); x = x ushr 7
                }
            }
            fun text(s: String?) {
                if (s == null) { varint(0); return }
                val b = s.toByteArray(Charsets.UTF_8)
                varint(b.size + 1); o.write(b, 0, b.size)
            }
            varint(eps.size)
            for (e in eps) { varint(e.season); varint(e.num); text(e.url); text(e.label); text(e.q); text(e.lang) }
            return o.toByteArray()
        }

        fun decode(b: ByteArray, out: MutableList<Ep>) {
            var p = 0
            fun varint(): Int {
                var r = 0; var shift = 0
                while (true) {
                    val x = b[p++].toInt() and 0xFF
                    r = r or ((x and 0x7F) shl shift)
                    if (x and 0x80 == 0) return r
                    shift += 7
                }
            }
            fun text(): String? {
                val n = varint()
                if (n == 0) return null
                val s = String(b, p, n - 1, Charsets.UTF_8)
                p += n - 1
                return s
            }
            val count = varint()
            repeat(count) {
                val season = varint(); val num = varint()
                out.add(Ep(season, num, text() ?: "", text() ?: "", text(), text()))
            }
        }
    }
}

/**
 * T-108 (F22): when the parser moves its episodes to [EpisodeSpill]. [open] creates the spill on first use; the memory guard of
 * the database mode sets [want] when the heap gets tight, the parser then writes what it collected and clears [want].
 */
class SpillCtl(val open: () -> EpisodeSpill) {
    @Volatile var want: Boolean = false

    /** Episodes moved to the spill and how often (Diagnostics). */
    @Volatile var moved: Long = 0
        internal set
    @Volatile var flushes: Int = 0
        internal set
}

/** In-memory [EpisodeSpill] for tests (same contract as the storage version, blocks go through the codec). */
class MemorySpill : EpisodeSpill {
    private val byAcc = java.util.TreeMap<Int, ArrayList<ByteArray>>()
    var closed = false
        private set

    override fun put(acc: Int, eps: List<EpisodeSpill.Ep>) {
        for (part in eps.chunked(EpisodeSpill.BLOCK)) byAcc.getOrPut(acc) { ArrayList() }.add(EpisodeSpill.encode(part))
    }

    override fun episodes(acc: Int): List<EpisodeSpill.Ep> {
        val out = ArrayList<EpisodeSpill.Ep>()
        for (b in byAcc.remove(acc) ?: return out) EpisodeSpill.decode(b, out)
        return out
    }

    override fun close() { closed = true; byAcc.clear() }
}
