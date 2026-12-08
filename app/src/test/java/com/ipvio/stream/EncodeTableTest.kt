package com.ipvio.stream

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** T-108 (F30): the fast episode encoding of an EpisodeTable gives exactly the bytes and prefix ids of the general one. */
class EncodeTableTest {
    private fun table(rnd: Random, n: Int): List<Episode> {
        val hosts = listOf("http://srv.example.com:8080/series/user/pass/", "http://b.example.net/series/u/p/", "http://x/", "", "http://cdn.example.org/s/")
        val eps = ArrayList<Episode>()
        for (i in 0 until n) {
            val h = hosts[rnd.nextInt(hosts.size)]
            val url = h + (1000 + i) + ".mkv"
            val q = listOf(null, "HD", "FHD", "4K")[rnd.nextInt(4)]
            val vars = if (rnd.nextInt(5) == 0) listOf(Variant(url, "DE · HD · x", "HD", "DE"), Variant(hosts[0] + "v$i.mkv", "EN · 4K", "4K", null)) else emptyList()
            eps.add(Episode(1 + i / 20, 1 + i % 20, EpTitles.of(1 + i % 20), url, vars, q))
        }
        return EpisodeTable.of(eps)
    }

    @Test
    fun fastEncodingIsByteIdentical() {
        val rnd = Random(4)
        var tables = 0
        for (cap in listOf(CatalogLogic.MAX_PREFIXES, 2)) {
            val a = CatalogLogic.PrefixTable(cap); val b = CatalogLogic.PrefixTable(cap)
            val newA = ArrayList<String>(); val newB = ArrayList<String>()
            val pa = CatalogLogic.PrefixTable(cap) { id, t -> newA.add("$id=$t") }
            val pb = CatalogLogic.PrefixTable(cap) { id, t -> newB.add("$id=$t") }
            repeat(60) {
                val t = table(rnd, 1 + rnd.nextInt(80))
                if (t is EpisodeTable) tables++
                val fast = CatalogLogic.encodeEpisodes(t, pa)
                val slow = CatalogLogic.encodeEpisodes(ArrayList(t), pb)
                assertArrayEquals(slow.data, fast.data)
                assertEquals(slow.pre, fast.pre)
                assertEquals(slow.count, fast.count)
                // and back
                val back = CatalogLogic.decodeEpisodes(fast.pre, fast.data) { pa.text(it) }
                assertEquals(t.map { "${it.season}x${it.num} ${it.url} ${it.quality} ${it.variants}" }, back.map { "${it.season}x${it.num} ${it.url} ${it.quality} ${it.variants}" })
            }
            assertEquals(newB, newA)
            assertTrue(a.size == 0 && b.size == 0)
        }
        assertTrue(tables > 100)
    }
}
