package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.text.Normalizer
import kotlin.random.Random

/** T-620 (finding S5-08): titles written in decorative letters are found with plain letters; key file version 3. */
class SearchDecorativeLettersTest {

    /** [SearchIndex.norm] as it was before T-620 (key version 2), to compare with. */
    private val oldFold = mapOf('ø' to "o", 'æ' to "ae", 'œ' to "oe", 'ł' to "l", 'đ' to "d", 'ı' to "i")
    private val oldMarks = Regex("""\p{Mn}+""")

    private fun oldNorm(t: String): String {
        val lower = t.lowercase()
        val folded = if (lower.all { it.code < 0x80 }) lower
        else Normalizer.normalize(lower, Normalizer.Form.NFD).replace(oldMarks, "").replace("ß", "ss")
        val sb = StringBuilder()
        for (c in folded) {
            if (c == '&') { sb.append("and"); continue }
            val f = oldFold[c]
            if (f != null) { sb.append(f); continue }
            val mark = Character.getType(c) == Character.COMBINING_SPACING_MARK.toInt() || Character.getType(c) == Character.ENCLOSING_MARK.toInt()
            if (Character.isLetterOrDigit(c) || mark || Character.isSurrogate(c)) sb.append(c)
        }
        return sb.toString()
    }

    /** The capitals A–Z of an alphabet that starts at the code point [a]. */
    private fun styled(word: String, a: Int, small: Int = a): String = buildString {
        for (c in word) when (c) {
            in 'A'..'Z' -> appendCodePoint(a + (c - 'A'))
            in 'a'..'z' -> appendCodePoint(small + (c - 'a'))
            else -> append(c)
        }
    }

    private val smallCaps = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘꞯʀꜱᴛᴜᴠᴡxʏᴢ"

    private fun samples(): List<Pair<String, String>> = listOf(
        "full width" to styled("Proxies", 0xFF21, 0xFF41),
        "mathematical bold" to styled("Proxies", 0x1D400, 0x1D41A),
        "mathematical italic" to styled("Proxies", 0x1D434, 0x1D44E),
        "bold sans serif" to styled("Proxies", 0x1D5D4, 0x1D5EE),
        "monospace" to styled("Proxies", 0x1D670, 0x1D68A),
        "circled" to styled("Proxies", 0x24B6, 0x24D0),
        "parenthesized capitals" to styled("PROXIES", 0x1F110),
        "squared" to styled("PROXIES", 0x1F130),
        "dark circle" to styled("PROXIES", 0x1F150),
        "dark square" to styled("PROXIES", 0x1F170),
        "small capitals" to "Proxies".lowercase().map { smallCaps[it - 'a'] }.joinToString("")
    )

    private fun titles(q: String, vararg t: String): List<String> {
        val items = t.mapIndexed { i, x -> Item("$i", Kind.MOVIE, x, null, "u$i", null, "g") }
        return SearchIndex(items).find(q).first.map { it.title }
    }

    @Test fun everyStyleGivesThePlainKey() {
        for ((name, text) in samples()) {
            assertEquals(name, "proxies", SearchIndex.norm(text))
            assertEquals(name, listOf("$text (2024)"), titles("proxies", "$text (2024)", "Other"))
            assertEquals(name, listOf("Proxies"), titles(text, "Proxies", "Other"))   // the name copied into the search
        }
    }

    @Test fun ligaturesRaisedLettersAndFullWidthDigits() {
        assertEquals("final", SearchIndex.norm("\uFB01nal"))
        assertEquals("titlehd4k", SearchIndex.norm("Title ᴴᴰ ４Ｋ"))
        assertEquals("spiderman2", SearchIndex.norm("Ｓｐｉｄｅｒ－Ｍａｎ　２"))
        assertEquals("amelie", SearchIndex.norm("Ａｍéｌｉｅ"))
        assertEquals("strasse", SearchIndex.norm("Ｓｔｒａßｅ"))
    }

    @Test fun symbolsAndRaisedDigitsStayLeftOut() {
        assertEquals("title2", SearchIndex.norm("Title\u2122 2"))        // trademark sign: not "tm"
        assertEquals("alien1992", SearchIndex.norm("Alien\u00B3 1992"))  // small raised 3: left out as before
        assertEquals("part1", SearchIndex.norm("Part\u2026 \u2460 1"))   // ellipsis, circled digit
        assertEquals("disc", SearchIndex.norm("\u2116 disc"))           // numero sign
        assertEquals("tomjerry", SearchIndex.norm("Tom \uFF06 Jerry"))   // full-width ampersand: punctuation, as before
    }

    @Test fun otherAlphabetsAreNotChanged() {
        for (t in listOf("Москва слезам", "Ἰλιάς", "ذهب", "東京物語", "दिल से", "한글"))
            assertEquals(t, oldNorm(t), SearchIndex.norm(t))
        // a Cyrillic letter inside a Latin word stays Cyrillic
        assertTrue(SearchIndex.norm("Pr\u043Exies") != "proxies")
        // flags are not letters in a square
        assertEquals("\uD83C\uDDE9\uD83C\uDDEAfilm", SearchIndex.norm("\uD83C\uDDE9\uD83C\uDDEA Film"))
    }

    private val words = listOf(
        "Night", "the", "Amélie", "Straße", "Ｐｒｏ", "xies", "Москва", "слёзам", "東京", "ガ", "ｶﾞ", "한", "ذهب", "ﻻ", "नि", "น้ำ", "😀", "™", "³", "½", "①",
        "Ⅱ", "…", "№", "&", "-", " ", "ᴴᴰ", "\uFB01", "\uD835\uDC00", "\uD835\uDEBA", "\uD83C\uDD70", "ꜱ", "ɪ", "º", "İ", "ΟΔΟΣ", "4K", "2001", "É", "\u0301"
    )

    @Test fun whatWasFoundBeforeIsStillFound() {
        val r = Random(620)
        fun text(n: Int) = List(1 + r.nextInt(n)) { words[r.nextInt(words.size)] }.joinToString(if (r.nextBoolean()) " " else "")
        val titles = List(3_000) { text(5) }
        val keys = titles.map { oldNorm(it) to SearchIndex.norm(it) }
        var found = 0
        repeat(600) {
            val q = text(2)
            val old = oldNorm(q)
            if (old.isEmpty()) return@repeat
            val now = SearchIndex.norm(q)
            for (i in titles.indices) if (keys[i].first.contains(old)) {
                found++
                assertTrue("'$q' in '${titles[i]}'", keys[i].second.contains(now))
            }
        }
        assertTrue(found > 1_000)
    }

    /**
     * The one case where an old hit goes: a letter in a circle was left out as a symbol and now counts. A title with such a
     * badge between two words is not found by the two words alone any more.
     */
    @Test fun circledLettersNowCountAsLetters() {
        assertEquals("titlehd2", SearchIndex.norm("Title Ⓗⓓ 2"))
        assertEquals(listOf("Title Ⓗⓓ 2"), titles("title hd", "Title Ⓗⓓ 2"))
    }

    @Test fun aKeyFoldedAgainStaysTheSame() {
        for (cp in 0..0x2FFFF) {
            if (cp in 0xD800..0xDFFF) continue
            val s = "a" + String(Character.toChars(cp)) + "b"
            val once = SearchIndex.norm(s)
            assertEquals("U+" + cp.toString(16), once, SearchIndex.norm(once))
        }
    }

    @Test fun aVersion2KeyFileIsMadeAgainOnce() {
        val dir = Files.createTempDirectory("keys").toFile()
        try {
            assertEquals(3, SearchKeysLogic.VERSION)
            val f = File(dir, "pl_1.keys")
            val bold = styled("Proxies", 0x1D400, 0x1D41A)
            fun write(out: File) = SearchKeysLogic.Writer(out).let { w -> w.add(1, 1, bold); w.finish(7L) }
            write(f)
            val old = f.readBytes().also { it[7] = 2 }   // the version number in the header
            f.writeBytes(old)
            assertNull(SearchKeysLogic.open(f, 7L, false))
            assertNull(SearchKeysLogic.open(f, 7L, true))
            val tmp = SearchKeysLogic.rebuildTmp(f)
            write(tmp)
            assertTrue(tmp.renameTo(f))
            val k = SearchKeysLogic.open(f, 7L, false)
            assertNotNull(k)
            assertEquals(listOf(1L), k!!.find("proxies").movies.toList())
        } finally { dir.deleteRecursively() }
    }

    /** Time of the folding before and after, on plain, accented, non-Latin and decorative titles. Only with `IPVIO_MEASURE=1`. */
    @Test fun measureFolding() {
        assumeTrue(System.getenv("IPVIO_MEASURE") == "1")
        val out = StringBuilder()
        val sets = listOf(
            "ascii" to "The Last Night of the Dark Knight (2012) HD",
            "accents" to "Die fabelhafte Welt der Amélie (2001)",
            "cyrillic" to "Москва слезам не верит (1979)",
            "arabic" to "ذهب مع الريح (1939)",
            "decorative" to styled("The Last Night", 0x1D400, 0x1D41A) + " (2012)"
        )
        for ((name, title) in sets) {
            val list = List(100_000) { "$title $it" }
            fun ms(f: (String) -> String): Long {
                var sink = 0
                val runs = (1..7).map { val t = System.nanoTime(); for (x in list) sink += f(x).length; (System.nanoTime() - t) / 1_000_000 }.sorted()
                check(sink > 0)
                return runs[3]
            }
            out.append("$name: 100000 titles, ms old=${ms(::oldNorm)} new=${ms(SearchIndex::norm)}\n")
        }
        println(out)
        System.getenv("IPVIO_MEASURE_DUMP")?.let { File("$it.fold").writeText(out.toString()) }
    }
}
