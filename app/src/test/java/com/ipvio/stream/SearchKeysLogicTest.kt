package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import kotlin.random.Random

/**
 * T-108c: packed search keys (R5) must give the same movie and series hits as today's in-memory search ([SearchIndex.find]),
 * read into arrays and memory-mapped, including the typo pass and titles with non-Latin letters.
 */
class SearchKeysLogicTest {

    private val words = listOf(
        "night", "the", "last", "amélie", "Ünïcode", "straße", "game", "of", "thrones", "batman", "returns", "dark", "knight",
        "Москва", "слёзам", "東京", "物語", "ذهب", "😀", "love", "actually", "x", "a1", "2001", "odyssey", "LÉON", "naïve", "café"
    )

    private fun list(n: Int, seed: Int): List<Item> {
        val r = Random(seed)
        return List(n) { i ->
            val t = List(1 + r.nextInt(4)) { words[r.nextInt(words.size)] }.joinToString(" ")
            val kind = when (r.nextInt(10)) { 0 -> Kind.LIVE; 1, 2 -> Kind.SERIES; else -> Kind.MOVIE }
            Item("$i", kind, t, null, "u$i", null, "g")
        }
    }

    private fun write(items: List<Item>, dir: File, stamp: Long): File {
        val f = File(dir, "pl_1.keys")
        val w = SearchKeysLogic.Writer(f)
        items.forEachIndexed { i, it -> if (it.kind != Kind.LIVE) w.add(CatalogLogic.kindCode(it.kind), i + 1, it.title) }
        w.finish(stamp)
        assertTrue(SearchKeysLogic.Writer.partsOf(f).none { it.exists() })
        return f
    }

    private fun expect(items: List<Item>, q: String): Pair<List<Long>, List<Long>> {
        val pos = items.withIndex().associate { it.value to it.index + 1L }
        val (m, s, _) = SearchIndex(items).find(q)
        return m.map { pos[it]!! } to s.map { pos[it]!! }
    }

    private val queries = listOf(
        "night", "THE", "amelie", "Amélie", "strasse", "москва", "東京", "😀", "e", "a", " ", "", "batmn", "thrnoes", "odysey",
        "knigth", "xqzv", "cafe", "naive", "leon", "слезам", "game of", "s returns", "2001 o", "darkknight", "物"
    )

    @Test
    fun sameHitsAsTheSearchIndex() {
        val dir = Files.createTempDirectory("keys").toFile()
        try {
            val items = list(20_000, 7)   // about 300 KB of keys: several mapped pieces
            val f = write(items, dir, 42L)
            for (mapped in listOf(false, true)) {
                val k = SearchKeysLogic.open(f, 42L, mapped)!!
                assertEquals(items.count { it.kind != Kind.LIVE }, k.titles)
                for (q in queries) {
                    val (m, s) = expect(items, q)
                    val h = k.find(q)
                    assertEquals("movies '$q' mapped=$mapped", m, h.movies.toList())
                    assertEquals("series '$q' mapped=$mapped", s, h.series.toList())
                }
            }
        } finally { dir.deleteRecursively() }
    }

    /** T-108 (F33): the pigeonhole pre-filter of the typo pass keeps exactly the hits of the search index. */
    @Test
    fun typoPassWithPiecesEqualsTheSearchIndex() {
        val dir = Files.createTempDirectory("keys").toFile()
        try {
            val r = Random(11)
            val vocab = listOf("night", "knight", "batman", "returns", "interstellar", "inception", "matrix", "reloaded", "dune", "arrival", "gravity", "alien")
            val items = List(3_000) { i -> Item("$i", if (i % 4 == 0) Kind.SERIES else Kind.MOVIE, List(1 + r.nextInt(3)) { vocab[r.nextInt(vocab.size)] }.joinToString(" ") + " $i", null, "u", null, "g") }
            val f = write(items, dir, 5L)
            val k = SearchKeysLogic.open(f, 5L, mapped = false)!!
            repeat(300) {
                val w = StringBuilder(vocab[r.nextInt(vocab.size)])
                repeat(1 + r.nextInt(2)) {
                    val p = r.nextInt(w.length)
                    when (r.nextInt(3)) { 0 -> w.setCharAt(p, 'a' + r.nextInt(26)); 1 -> if (w.length > 4) w.deleteCharAt(p); else -> w.insert(p, 'a' + r.nextInt(26)) }
                }
                val q = w.toString()
                val (m, s) = expect(items, q)
                assertEquals(q, m, k.find(q).movies.toList())
                assertEquals(q, s, k.find(q).series.toList())
            }
            assertEquals(3, SearchKeysLogic.textPieces("abcdef", 3)!!.size)
            assertEquals("ab|cd|ef", SearchKeysLogic.textPieces("abcdef", 3)!!.joinToString("|") { String(it) })
        } finally { dir.deleteRecursively() }
    }

    /**
     * T-108 (F56): the one-scan piece filter keeps exactly the hits of the search index, also for keys and search texts with
     * other letters than a–z (Cyrillic, Arabic, Greek, emoji next to Latin words and years).
     */
    @Test
    fun typoPassInEveryScriptEqualsTheSearchIndex() {
        val dir = Files.createTempDirectory("keys").toFile()
        try {
            val r = Random(23)
            val vocab = listOf("москва", "любовь", "война", "город", "ذهب", "مدينة", "ηλιος", "θαλασσα", "batman", "matrix", "smile", "interstellar")
            val items = List(4_000) { i ->
                // emoji only in the titles: a random edit of a search text could cut one in half (not a text anyone types)
                val t = List(1 + r.nextInt(3)) { vocab[r.nextInt(vocab.size)] }.joinToString(" ") + (if (r.nextBoolean()) " ${1950 + i % 70}" else " HD") +
                    (if (i % 5 == 0) " 😀" else "")
                Item("$i", if (i % 3 == 0) Kind.SERIES else Kind.MOVIE, t, null, "u", null, "g")
            }
            val f = write(items, dir, 9L)
            for (mapped in listOf(false, true)) {
                val k = SearchKeysLogic.open(f, 9L, mapped)!!
                val rq = Random(5)
                repeat(250) {
                    val w = StringBuilder(vocab[rq.nextInt(vocab.size)])
                    repeat(1 + rq.nextInt(2)) {
                        val p = rq.nextInt(w.length)
                        val ch = "абвгдежзиклмнопрстуxyzقمن"[rq.nextInt(25)]
                        when (rq.nextInt(3)) { 0 -> w.setCharAt(p, ch); 1 -> if (w.length > 4) w.deleteCharAt(p); else -> w.insert(p, ch) }
                    }
                    val q = w.toString()
                    val (m, s) = expect(items, q)
                    assertEquals("$q mapped=$mapped", m, k.find(q).movies.toList())
                    assertEquals("$q mapped=$mapped", s, k.find(q).series.toList())
                }
            }
            // a cut never splits an emoji (two UTF-16 units); a piece that would be empty means: no filter
            assertEquals(listOf("ab", "😀", "cde"), SearchKeysLogic.textPieces("ab😀cde", 3)!!.map { String(it, Charsets.UTF_8) })
            assertEquals(listOf("a😀", "bc"), SearchKeysLogic.textPieces("a😀bc", 2)!!.map { String(it, Charsets.UTF_8) })   // cut moved past the pair
            assertEquals(null, SearchKeysLogic.textPieces("😀", 2))
            assertEquals(listOf("мос", "ква"), SearchKeysLogic.textPieces("москва", 2)!!.map { String(it, Charsets.UTF_8) })
        } finally { dir.deleteRecursively() }
    }

    @Test
    fun typoPassOnASmallList() {
        val dir = Files.createTempDirectory("keys").toFile()
        try {
            val titles = listOf("The Dark Knight", "Batman Returns", "Amélie", "Inception", "Interstellar", "Léon", "Москва слезам не верит")
            val items = titles.mapIndexed { i, t -> Item("$i", if (i % 3 == 2) Kind.SERIES else Kind.MOVIE, t, null, "u", null, "g") }
            val f = write(items, dir, 7L)
            val k = SearchKeysLogic.open(f, 7L, mapped = true)!!
            for (q in listOf("batmn", "inceptoin", "interstelar", "knihgt", "moskva", "москв", "амели", "leon", "xx", "dark")) {
                val (m, s) = expect(items, q)
                assertEquals(q, m, k.find(q).movies.toList())
                assertEquals(q, s, k.find(q).series.toList())
            }
            assertEquals(listOf(2L), k.find("batmn").movies.toList())   // row 2, one typo still finds "Batman Returns"
        } finally { dir.deleteRecursively() }
    }

    @Test
    fun staleOrDamagedFilesAreNotUsed() {
        val dir = Files.createTempDirectory("keys").toFile()
        try {
            val f = write(list(50, 1), dir, 5L)
            assertNotNull(SearchKeysLogic.open(f, 5L, false))
            assertNotNull(SearchKeysLogic.open(f, 0L, false))
            assertNull(SearchKeysLogic.open(f, 6L, false))        // belongs to another database
            assertNull(SearchKeysLogic.open(File(dir, "missing"), 5L, true))
            val b = f.readBytes()
            assertNull(SearchKeysLogic.fromBytes(b.copyOf(b.size / 2)))   // cut off
            b[0] = 0
            assertNull(SearchKeysLogic.fromBytes(b))                       // wrong magic
        } finally { dir.deleteRecursively() }
    }

    @Test
    fun emptyListAndLineBreaks() {
        val dir = Files.createTempDirectory("keys").toFile()
        try {
            val f = write(emptyList(), dir, 3L)
            val k = SearchKeysLogic.open(f, 3L, false)!!
            assertEquals(0, k.find("night").size)
            assertEquals("a b", SearchKeysLogic.keyOf("A\nB"))   // the separator never appears inside a key
            assertEquals(SearchIndex.norm("Amélie Straße"), SearchKeysLogic.keyOf("Amélie Straße"))
        } finally { dir.deleteRecursively() }
    }

    @Test
    fun memoryPerTitleStaysSmall() {
        val dir = Files.createTempDirectory("keys").toFile()
        try {
            val items = list(10_000, 3).filter { it.kind != Kind.LIVE }
            val f = write(items, dir, 1L)
            val k = SearchKeysLogic.open(f, 1L, false)!!
            val chars = items.sumOf { SearchKeysLogic.keyOf(it.title).toByteArray().size + 1 }
            assertEquals(chars + 8L * items.size, k.heapBytes)   // one byte per UTF-8 byte, 8 bytes per title
            assertEquals(SearchKeysLogic.CHUNK * 2L, SearchKeysLogic.open(f, 1L, true)!!.heapBytes)
        } finally { dir.deleteRecursively() }
    }
}
