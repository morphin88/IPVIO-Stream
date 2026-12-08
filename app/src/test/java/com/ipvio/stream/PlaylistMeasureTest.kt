package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.IdentityHashMap
import java.util.Random

/**
 * T-108a: measurement of the memory one playlist title needs today, with a generated list.
 *
 * The small tests always run (generator and memory model). The large measurement (100,000 and 500,000 titles) runs only
 * with the environment variable `IPVIO_MEASURE=1`, so CI stays fast. With `IPVIO_MEASURE_DUMP=<file>` it also writes the
 * generated titles as tab-separated text, which `.claude/scripts/t108a-db-measure.py` turns into the draft database.
 * Results are written into `docs/tasks/T-108-playlist-database.md`.
 */
class PlaylistMeasureTest {

    /** Generated list with fixed shares and string shapes close to a large Xtream list (assumptions in the task file). */
    object SyntheticPlaylist {
        const val LIVE_SHARE = 0.06
        const val SERIES_SHARE = 0.14
        private const val SERVER = "http://line.example-iptv.com:8080"
        private const val USER = "u7Hk2PqZ91"
        private const val PASS = "x4LmW8sTnE"
        private val WORDS = listOf(
            "the", "last", "night", "city", "of", "love", "dark", "river", "king", "story", "lost", "man", "woman", "war",
            "secret", "house", "blood", "road", "home", "dream", "fire", "ice", "black", "white", "summer", "winter", "sky",
            "family", "game", "time", "heart", "world", "mission", "return", "shadow", "light", "girl", "boy", "island",
            "Château", "Smörgås", "Amélie", "garçon", "señor", "Ångström", "Ночь", "Город", "ليلة", "Kraliçe", "wonder"
        )
        private val QUALITIES = listOf(null, null, "HD", "FHD", "4K")
        private val LANGS = listOf("de", "en", "fr", "tr", "ar", "es", "it", "pl", "yu", "?")
        private const val ALNUM = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"

        /** [n] titles, the same for the same [seed]. Strings that the parser pools (group, quality, language) are shared. */
        fun generate(n: Int, seed: Long = 108L): List<Item> {
            val r = Random(seed)
            val pool = HashMap<String, String>()
            fun pooled(s: String) = pool.getOrPut(s) { s }
            val out = ArrayList<Item>(n)
            for (i in 0 until n) {
                val roll = r.nextDouble()
                val lang = LANGS[r.nextInt(LANGS.size)]
                val kind = when {
                    roll < LIVE_SHARE -> Kind.LIVE
                    roll < LIVE_SHARE + SERIES_SHARE -> Kind.SERIES
                    else -> Kind.MOVIE
                }
                val words = 1 + r.nextInt(4)
                val title = (0 until words).joinToString(" ") { WORDS[r.nextInt(WORDS.size)].replaceFirstChar { c -> c.uppercase() } }
                val streamId = 100_000 + i
                val group = pooled(lang.uppercase() + " | " + kind.name.lowercase() + " " + r.nextInt(if (kind == Kind.LIVE) 60 else 400))
                val q = QUALITIES[r.nextInt(QUALITIES.size)]?.let { pooled(it) }
                when (kind) {
                    Kind.LIVE -> {
                        val url = "$SERVER/live/$USER/$PASS/$streamId.ts"
                        val logo = "http://picons.example-iptv.com/logos/" + title.lowercase().replace(' ', '_') + ".png"
                        out.add(Item(url.hashCode().toString(), Kind.LIVE, title, null, url, logo, group, quality = q,
                            tvgId = title.lowercase().replace(' ', '.') + "." + lang, lang = pooled(lang)))
                    }
                    Kind.MOVIE -> {
                        val ext = if (r.nextInt(3) == 0) "mp4" else "mkv"
                        val url = "$SERVER/movie/$USER/$PASS/$streamId.$ext"
                        val logo = if (r.nextInt(10) == 0) null else tmdbPoster(r)
                        val year = 1950 + r.nextInt(76)
                        out.add(Item(url.hashCode().toString(), Kind.MOVIE, title, year, url, logo, group, quality = q,
                            lang = pooled(lang), added = 1_600_000_000L + r.nextInt(150_000_000), tmdb = if (r.nextBoolean()) 1 + r.nextInt(1_200_000) else 0))
                    }
                    Kind.SERIES -> {
                        val url = "$SERVER/series/$USER/$PASS/$streamId.mkv"
                        val logo = if (r.nextInt(10) == 0) null else tmdbPoster(r)
                        out.add(Item("s_" + title.lowercase() + "_" + i, Kind.SERIES, title, 1990 + r.nextInt(36), url, logo, group,
                            quality = q, lang = pooled(lang)))
                    }
                }
            }
            return out
        }

        private fun tmdbPoster(r: Random): String {
            val sb = StringBuilder("https://image.tmdb.org/t/p/w600_and_h900_bestv2/")
            repeat(27) { sb.append(ALNUM[r.nextInt(ALNUM.length)]) }
            return sb.append(".jpg").toString()
        }

        /** The #EXTINF line and address the provider would send for [i] (to compare with [LoadLogic.FACTOR]). */
        fun m3uBytes(i: Item): Long {
            val inf = "#EXTINF:-1 tvg-id=\"${i.tvgId ?: ""}\" tvg-name=\"${i.title}\" tvg-logo=\"${i.logo ?: ""}\" group-title=\"${i.group}\",${i.title}"
            return inf.toByteArray().size + 1L + i.url.length + 1L
        }
    }

    /**
     * Memory model of Android's runtime (ART): object header 8 bytes, references 4 bytes, objects aligned to 8 bytes,
     * string characters stored inside the string object. Android 8 and later store a string with only ASCII characters
     * at 1 byte per character ([compressed]); Android 7 (minSdk 24) always uses 2 bytes per character.
     */
    object ArtModel {
        private fun align(n: Long) = (n + 7) and 7L.inv()
        fun string(s: String, compressed: Boolean): Long {
            val ascii = compressed && s.all { it.code in 1..127 }
            return align(16L + if (ascii) s.length.toLong() else 2L * s.length)
        }
        /** `Item`: header + 12 references (11 fields and the cached `mk`) + src, tmdb (Int) + added (Long). */
        const val ITEM = 72L
        const val BOXED_INT = 16L
        const val LIST_SLOT = 4L

        /** Bytes of [items] in the list, each shared object (pooled strings, enum) counted once. */
        fun bytes(items: List<Item>, compressed: Boolean, withMk: Boolean): Long {
            val seen = IdentityHashMap<Any, Boolean>()
            var total = 0L
            fun str(s: String?) { if (s != null && seen.put(s, true) == null) total += string(s, compressed) }
            for (i in items) {
                total += ITEM + LIST_SLOT
                if (i.year != null) total += BOXED_INT
                str(i.id); str(i.title); str(i.url); str(i.logo); str(i.group); str(i.quality); str(i.tvgId); str(i.lang)
                if (withMk) total += string(i.mk, compressed)
            }
            return total
        }
    }

    /**
     * Measured option for search on the database path: the folded titles (UTF-8) in one byte block, rows found by
     * position. Memory: one byte per character plus 4 bytes per title, the same on Android 7 and later.
     */
    class PackedKeys private constructor(private val data: ByteArray, private val starts: IntArray) {
        fun bytes(): Long = data.size + 4L * starts.size
        /** Number of titles whose key contains [q] (each title counted once). */
        fun count(q: ByteArray): Int {
            var hits = 0
            var row = 0
            var i = 0
            val last = data.size - q.size
            val first = q[0]
            while (i <= last) {
                if (data[i] == first) {
                    var k = 1
                    while (k < q.size && data[i + k] == q[k]) k++
                    if (k == q.size) {
                        while (row + 1 < starts.size && starts[row + 1] <= i) row++
                        hits++
                        // jump to the next title
                        i = if (row + 1 < starts.size) starts[row + 1] else data.size
                        continue
                    }
                }
                i++
            }
            return hits
        }

        companion object {
            fun of(keys: List<String>): PackedKeys {
                val enc = keys.map { it.toByteArray() }
                val data = ByteArray(enc.sumOf { it.size + 1 })
                val starts = IntArray(enc.size)
                var p = 0
                enc.forEachIndexed { r, b -> starts[r] = p; System.arraycopy(b, 0, data, p, b.size); p += b.size; data[p++] = '\n'.code.toByte() }
                return PackedKeys(data, starts)
            }
        }
    }

    @Test fun packedKeysCountEachTitleOnce() {
        val p = PackedKeys.of(listOf("night night", "the night", "day"))
        assertEquals(2, p.count("night".toByteArray()))
        assertEquals(1, p.count("day".toByteArray()))
        assertEquals(0, p.count("tday".toByteArray()))
    }

    @Test fun generatorIsRepeatable() {
        val a = SyntheticPlaylist.generate(2_000)
        val b = SyntheticPlaylist.generate(2_000)
        assertEquals(a.map { it.id }, b.map { it.id })
        assertTrue(a.any { it.kind == Kind.LIVE } && a.any { it.kind == Kind.SERIES } && a.any { it.kind == Kind.MOVIE })
    }

    @Test fun artModelCountsStringsByVersion() {
        // "abc": 16 + 3 = 19 → 24 bytes compressed; 16 + 6 = 22 → 24 on Android 7. "abcdefghi": 25 → 32 / 34 → 40.
        assertEquals(24L, ArtModel.string("abc", true))
        assertEquals(24L, ArtModel.string("abc", false))
        assertEquals(32L, ArtModel.string("abcdefghi", true))
        assertEquals(40L, ArtModel.string("abcdefghi", false))
        // Not ASCII: never compressed
        assertEquals(40L, ArtModel.string("abcdefghé", true))
    }

    @Test fun pooledStringsCountOnce() {
        val g = "DE | Movies"
        val items = listOf(
            Item("1", Kind.MOVIE, "A", null, "u1", null, g),
            Item("2", Kind.MOVIE, "B", null, "u2", null, g)
        )
        val one = ArtModel.bytes(items.take(1), compressed = true, withMk = false)
        val two = ArtModel.bytes(items, compressed = true, withMk = false)
        // The second title adds Item + slot + id + title + url, not the group again
        assertEquals(ArtModel.ITEM + ArtModel.LIST_SLOT + 3 * 24L, two - one)
    }

    // ------------------------------------------------------------------ Large measurement (IPVIO_MEASURE=1)

    private fun usedHeap(): Long {
        val rt = Runtime.getRuntime()
        repeat(4) { System.gc(); Thread.sleep(60) }
        return rt.totalMemory() - rt.freeMemory()
    }

    @Test fun measureHeapAndSearch() {
        assumeTrue(System.getenv("IPVIO_MEASURE") == "1")
        val out = StringBuilder()
        for (n in listOf(100_000, 500_000)) {
            val before = usedHeap()
            val items = SyntheticPlaylist.generate(n)
            val afterList = usedHeap()
            items.forEach { it.mk }   // sorting fills the cached key in the app
            val afterMk = usedHeap()
            val t0 = System.nanoTime()
            val index = SearchIndex(items)
            val buildMs = (System.nanoTime() - t0) / 1_000_000
            val afterIndex = usedHeap()
            val m3u = items.sumOf { SyntheticPlaylist.m3uBytes(it) }
            val vod = items.count { it.kind != Kind.LIVE }
            // Search over the in-memory keys as today: median of 5 runs per query
            val searches = listOf("night", "amelie", "the last", "xqzv").map { q ->
                index.find(q)
                val runs = (1..5).map { val s = System.nanoTime(); index.find(q); (System.nanoTime() - s) / 1_000 }.sorted()
                q to runs[2]
            }
            out.append("n=$n vod=$vod m3uBytes=$m3u\n")
            out.append("  jvm list bytes=${afterList - before} per title=${(afterList - before) / n}\n")
            out.append("  jvm +mk bytes=${afterMk - afterList} per title=${(afterMk - afterList) / n}\n")
            out.append("  jvm search index bytes=${afterIndex - afterMk} per title=${(afterIndex - afterMk) / n} build ms=$buildMs\n")
            out.append("  heap/list-bytes factor (jvm, with mk)=${"%.3f".format((afterMk - before).toDouble() / m3u)}\n")
            for (c in listOf(true, false)) for (mk in listOf(false, true)) {
                val b = ArtModel.bytes(items, c, mk)
                out.append("  art ${if (c) "android8+" else "android7"} mk=$mk bytes=$b per title=${b / n}\n")
            }
            searches.forEach { (q, us) -> out.append("  search '$q' median us=$us\n") }
            // Option for the database path: only the folded titles of movies and series, packed into one byte block
            val packed = PackedKeys.of(items.filter { it.kind != Kind.LIVE }.map { SearchIndex.norm(it.title) })
            out.append("  packed keys bytes=${packed.bytes()} per vod title=${packed.bytes() / vod}\n")
            listOf("night", "amelie", "the last", "xqzv").forEach { q ->
                val key = q.toByteArray()
                packed.count(key)
                val runs = (1..5).map { val s = System.nanoTime(); packed.count(key); (System.nanoTime() - s) / 1_000 }.sorted()
                out.append("  packed search '$q' hits=${packed.count(key)} median us=${runs[2]}\n")
            }
            if (n == 500_000) System.getenv("IPVIO_MEASURE_DUMP")?.let { dump(items, File(it)) }
        }
        println(out)
        System.getenv("IPVIO_MEASURE_OUT")?.let { File(it).writeText(out.toString()) }
    }

    private fun dump(items: List<Item>, f: File) {
        f.bufferedWriter().use { w ->
            for (i in items) {
                w.append(listOf(i.id, i.kind.ordinal, i.title, SearchIndex.norm(i.title), i.year ?: 0, i.url, i.logo ?: "", i.group,
                    i.quality ?: "", i.tvgId ?: "", i.lang, i.src, i.added, i.tmdb).joinToString("\t")).append('\n')
            }
        }
    }
}
