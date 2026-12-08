package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.Files

/**
 * T-108c measurement (task file, "T-108c – read API", C3): packed search keys read into arrays against memory-mapped, on the
 * generated list of T-108a. Runs only with `IPVIO_MEASURE=1` (about a minute); prints the numbers. Host values are an
 * indication only; the test build repeats the comparison on the device ("Search keys test" line in Diagnostics).
 */
class SearchKeysMeasureTest {

    /** Exact pass over a mapped buffer with one `get(i)` per byte: the plain way of using a mapped file (for comparison). */
    private fun perByte(map: ByteBuffer, q: ByteArray): Int {
        var hits = 0
        val last = map.limit() - q.size
        var i = 0
        while (i <= last) {
            if (map.get(i) == q[0]) {
                var k = 1
                while (k < q.size && map.get(i + k) == q[k]) k++
                if (k == q.size) {
                    hits++
                    while (i < map.limit() && map.get(i) != '\n'.code.toByte()) i++
                }
            }
            i++
        }
        return hits
    }

    private fun median(block: () -> Unit): Long {
        block()
        val runs = (1..5).map { val t = System.nanoTime(); block(); (System.nanoTime() - t) / 1_000 }.sorted()
        return runs[2]
    }

    @Test
    fun measurePackedKeys() {
        assumeTrue(System.getenv("IPVIO_MEASURE") == "1")
        val n = (System.getenv("IPVIO_MEASURE_N") ?: "500000").toInt()
        val items = PlaylistMeasureTest.SyntheticPlaylist.generate(n)
        val dir = Files.createTempDirectory("keys").toFile()
        val out = StringBuilder()
        try {
            val f = File(dir, "pl_1.keys")
            val tw = System.nanoTime()
            val w = SearchKeysLogic.Writer(f)
            items.forEachIndexed { i, it -> if (it.kind != Kind.LIVE) w.add(CatalogLogic.kindCode(it.kind), i + 1, it.title) }
            w.finish(1L)
            val vod = items.count { it.kind != Kind.LIVE }
            out.append("titles=$n vod=$vod file bytes=${f.length()} per vod title=${f.length() / vod} write ms=${(System.nanoTime() - tw) / 1_000_000}\n")

            val loadArr = median { SearchKeysLogic.open(f, 1L, false)!! }
            val loadMap = median { SearchKeysLogic.open(f, 1L, true)!! }
            val arr = SearchKeysLogic.open(f, 1L, false)!!
            val map = SearchKeysLogic.open(f, 1L, true)!!
            out.append("open us: arrays=$loadArr mapped=$loadMap; heap bytes: arrays=${arr.heapBytes} mapped=${map.heapBytes}\n")
            val index = SearchIndex(items)
            val raw = RandomAccessFile(f, "r").use { it.channel.map(FileChannel.MapMode.READ_ONLY, 0, it.length()) }
            for (q in listOf("night", "amelie", "the last", "e", "xqzv")) {
                val hitsA = arr.find(q)
                val hitsM = map.find(q)
                assertEquals(hitsA.movies.toList(), hitsM.movies.toList())
                val (m, s, _) = index.find(q)
                assertEquals(m.size + s.size, hitsA.size)
                val tIdx = median { index.find(q) }
                val tArr = median { arr.find(q) }
                val tMap = median { map.find(q) }
                val qb = SearchKeysLogic.keyOf(q).toByteArray()
                val tByte = median { perByte(raw, qb) }
                out.append("search '$q' hits=${hitsA.size} us: SearchIndex=$tIdx arrays=$tArr mapped(chunks)=$tMap mapped(per byte, exact only)=$tByte\n")
            }
        } finally {
            dir.deleteRecursively()
            println(out)
            System.getenv("IPVIO_MEASURE_DUMP")?.let { File(it).writeText(out.toString()) }
        }
    }
}
