package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * T-135: the hand-written matchers of [ParseFastLogic] give exactly the results of the regular expressions they replace
 * (kept here as the reference). They answer UNSURE only for text outside ASCII, and the callers then run the regular
 * expression, so the callers' results equal the regular expressions' for every text.
 */
class ParseFastLogicTest {
    private val seRest = Regex("""[\s._-]*[Ss](\d{1,2})[\s._-]*[Ee](\d{1,4})""")
    private val lang = Regex("""^\s*([A-Za-z]{2,3})\s*[|:]""")
    private val tagStart = Regex("""^\W*([A-Za-z]{2,4})\s*([|:\]]|[-–]\s)""")
    private val tagEnd = Regex("""[\[(|]\s*([A-Za-z]{2,4})\s*[\])|]?\s*$""")
    private val q4k = Regex("""\b(4K|UHD|2160p?)\b""", RegexOption.IGNORE_CASE)
    private val qfhd = Regex("""\b(FHD|1080[pi]?)\b""", RegexOption.IGNORE_CASE)
    private val qhd = Regex("""\b(HD|720p?)\b""", RegexOption.IGNORE_CASE)

    private fun ascii(s: String) = s.all { it.code < 0x80 }

    private fun random(r: Random, alphabet: String, max: Int) = String(CharArray(r.nextInt(max + 1)) { alphabet[r.nextInt(alphabet.length)] })

    /** Text of up to [max] pieces of [tokens] (finds far more matches than single characters). */
    private fun pieces(r: Random, tokens: List<String>, max: Int) = List(r.nextInt(max + 1)) { tokens[r.nextInt(tokens.size)] }.joinToString("")

    /** Fast answer [got] with groups [groups] (or null for NO) equals the regular expression's match [m]. */
    private fun check(s: String, got: Int, m: MatchResult?, groups: () -> List<Any>) {
        if (got == ParseFastLogic.UNSURE) { assertTrue("UNSURE for ASCII '$s'", !ascii(s)); return }
        if (m == null) assertEquals("'$s'", ParseFastLogic.NO, got)
        else {
            assertEquals("'$s'", ParseFastLogic.YES, got)
            assertEquals("'$s'", m.groups.map { it?.range }, groups())
        }
    }

    private fun ranges(vararg p: Int): List<IntRange> = (p.indices step 2).map { p[it] until p[it + 1] }

    private fun sameSe(s: String, from: Int) {
        val o = IntArray(6)
        val got = ParseFastLogic.seasonEpisode(s, from, o)
        check(s, got, seRest.find(s, from)) { ranges(o[0], o[1], o[2], o[3], o[4], o[5]) }
    }

    private fun sameLang(s: String) {
        val o = IntArray(2)
        val got = ParseFastLogic.langPrefix(s, o)
        val m = lang.find(s)
        check(s, got, m) { listOf(m!!.range) + ranges(o[0], o[1]) }
        assertEquals("'$s'", m?.groupValues?.get(1)?.uppercase(), M3uParser.langPrefix(s))
    }

    private fun sameTagStart(s: String) {
        val o = IntArray(4)
        val got = ParseFastLogic.tagStart(s, o)
        val m = tagStart.find(s)
        check(s, got, m) { listOf(m!!.range) + ranges(o[0], o[1], o[2], o[3]) }
    }

    private fun sameTagEnd(s: String) {
        val o = IntArray(2)
        val got = ParseFastLogic.tagEnd(s, o)
        val m = tagEnd.find(s)
        check(s, got, m) { listOf(m!!.range) + ranges(o[0], o[1]) }
    }

    private fun oldLevel(s: String) = when { q4k.containsMatchIn(s) -> 3; qfhd.containsMatchIn(s) -> 2; qhd.containsMatchIn(s) -> 1; else -> 0 }

    private fun oldQuality(name: String, group: String): String? {
        if (!M3uParser.mayHaveQuality(group) && !M3uParser.mayHaveQuality(name)) return null
        return when (oldLevel("$name $group")) { 3 -> "4K"; 2 -> "FHD"; 1 -> "HD"; else -> null }
    }

    private fun sameLevel(s: String) {
        val got = ParseFastLogic.qualityLevel(s)
        if (got == ParseFastLogic.UNSURE) assertTrue(!ascii(s)) else assertEquals("'$s'", oldLevel(s), got)
        assertEquals("'$s'", oldLevel(s), M3uParser.levelOf(s))
    }

    @Test
    fun seasonEpisodeEqualsTheRegularExpression() {
        val names = listOf(
            "DE: The Show S01 E05", "Show S01E05", "show s1e1", "Show.S01.E02.German", "Show_S01_E02", "Show - S01 - E002",
            "S01E01 Pilot", "SS01E01", "Show S123E01", "Show S12 E12345", "Show S1E", "Show S E1", "Show S01 x E02",
            "Show S01  -  E1050", "Show\tS01\tE01", "Show S01 E01", "Show S٠١E٠٢", "Sons S01E01", "Season 1 S02E03",
            "Show S01E01 S02E03", "Sx1 S2E3", "x s9e9999 y", "S1 S2E3", "s1-.-_e1", "S1\u000BE1", "S1\u000CE2", "Brücke S01E01"
        )
        for (n in names) for (from in 0..n.length) sameSe(n, from)
        val r = Random(11)
        val alphabet = "SsEe0123456789 ._-abx\t\n\u000B\u000C ٣"
        repeat(40_000) { val s = random(r, alphabet, 16); sameSe(s, if (s.isEmpty()) 0 else r.nextInt(s.length + 1)) }
        val tokens = listOf("S", "s", "E", "e", "0", "1", "12", "123", "1050", "12345", " ", "  ", ".", "_", "-", "\t", "x", "Show",
            "\u00A0", "\u0663", "Ü")
        repeat(40_000) { val s = pieces(r, tokens, 9); sameSe(s, if (s.isEmpty()) 0 else r.nextInt(s.length + 1)) }
    }

    @Test
    fun episodeMatchOfTheParserIsUnchanged() {
        // the parser's seMatch (fast path first) against the old whole pattern, as ParseSpeedLogicTest does
        val old = Regex("""^(.*?)[\s._-]*[Ss](\d{1,2})[\s._-]*[Ee](\d{1,4})""")
        val r = Random(12)
        val alphabet = "SsEe0123456789 ._-ab\tx ٣ \n"
        repeat(40_000) {
            val s = random(r, alphabet, 16)
            assertEquals("'$s'", old.find(s)?.groupValues, M3uParser.seMatch(s)?.groupValues)
        }
    }

    @Test
    fun languagePrefixEqualsTheRegularExpression() {
        val names = listOf("DE: Show", "EN | Show", " de|x", "\tFRA :x", "DEU|", "ABCD|x", "A|x", "Show", "", "  ", "DE", "DE ",
            "DE x|", "DE |", " DE|", "Ü DE|", "DEÜ|", "de\n:", "D1|", "_DE|", "DE -", "DE:")
        for (n in names) sameLang(n)
        val r = Random(13)
        val alphabet = "DEabcxyz |:-_1 \t\n\u000B Ü"
        repeat(40_000) { sameLang(random(r, alphabet, 9)) }
        val tokens = listOf("DE", "EN", "FRA", "ABCD", "D", " ", "\t", "|", ":", "-", "x", "1", "\u00A0", "Ü")
        repeat(40_000) { sameLang(pieces(r, tokens, 6)) }
    }

    @Test
    fun tagStartEqualsTheRegularExpression() {
        val names = listOf("DE | Title", "[DE] Title", "DE: Title", "DE - Title", "DE -Title", "DE– Title", "IT – Welcome",
            "||EN|| x", "1DE|", "_DE|", "DEUTS|x", "D|x", "*** DE ] x", "DE  -  x", "DE - x", "Ü DE|", "DE", "", "DE -",
            "Us - Show", "(EN) x", "EN\t:x")
        for (n in names) sameTagStart(n)
        val r = Random(14)
        val alphabet = "DEUSabxy |:]-–_1([ \t Ü*"
        repeat(40_000) { sameTagStart(random(r, alphabet, 10)) }
        val tokens = listOf("DE", "US", "ENG", "DEUTS", "D", " ", "\t", "|", ":", "]", "[", "-", "–", "*", "_", "1", "x", "\u00A0", "Ü")
        repeat(40_000) { sameTagStart(pieces(r, tokens, 6)) }
    }

    @Test
    fun tagEndEqualsTheRegularExpression() {
        val names = listOf("Title [DE]", "Title (GER)", "Title |EN|", "Title |EN", "Title [DE] x", "Title (DE) [EN]",
            "Title [ de ]  ", "Title [DEUTS]", "Title [D]", "Title [DE]\n", "Title [DE])", "Title [DE]]", "(DE", "[]", "",
            "Title [DE] ", "Title [DÜ]", "Title Ü [DE]", "|EN|", "[EN]|", "Title [DE] \t")
        for (n in names) sameTagEnd(n)
        val r = Random(15)
        val alphabet = "DEGRabx [](|) \t\n Ü1"
        repeat(40_000) { sameTagEnd(random(r, alphabet, 10)) }
        val tokens = listOf("DE", "GER", "DEUTS", "D", "Title", " ", "\t", "\n", "[", "]", "(", ")", "|", "1", "\u00A0", "Ü")
        repeat(40_000) { sameTagEnd(pieces(r, tokens, 7)) }
    }

    @Test
    fun detectTaggedIsUnchanged() {
        fun old(name: String): String? {
            tagStart.find(name)?.let { m ->
                val code = m.groupValues[1].uppercase()
                val dash = m.groupValues[2].trim().let { it == "-" || it == "–" }
                if (!(dash && code in setOf("IT", "US", "AT", "UK", "DE", "ES"))) LangTagLogic.detectTagged("[$code]")?.let { return it }
            }
            tagEnd.find(name)?.let { m -> LangTagLogic.detectTagged("[" + m.groupValues[1].uppercase() + "]")?.let { return it } }
            return null
        }
        val names = listOf("DE | Title", "[DE] Title", "Title [GER]", "IT - Welcome", "IT | Welcome", "Us - x", "Title (EN)",
            "Title", "FR: x [DE]", "XX | x [EN]", "Brücke [DE]", "DE – Titel", "")
        for (n in names) assertEquals("'$n'", old(n), LangTagLogic.detectTagged(n))
        val r = Random(16)
        val alphabet = "DEFRNGabx |:[]()-– Ü"
        repeat(20_000) { val s = random(r, alphabet, 10); assertEquals("'$s'", old(s), LangTagLogic.detectTagged(s)) }
    }

    @Test
    fun qualityLevelEqualsTheRegularExpressions() {
        val names = listOf("Show 4K", "Show UHD", "Show 2160p", "Show 2160", "Show 2160px", "Show FHD", "1080p", "1080i",
            "1080x", "x1080", "HD", "hd720", "720p", "720P", "Birthday", "4k_", "4k-x", "_hd", "a.HD.b", "FHD HD 4K", "", "UHD+",
            "Shadow HD", "4Kx", "ÜHD", "HDÜ", "Ü HD", "K")
        for (n in names) sameLevel(n)
        val r = Random(17)
        val alphabet = "4KkUuHhDdFf2160p78iP _.-xÜ"
        repeat(40_000) { sameLevel(random(r, alphabet, 9)) }
        val tokens = listOf("4K", "4k", "UHD", "2160", "p", "P", "FHD", "1080", "i", "HD", "hd", "720", " ", "_", "-", ".", "x", "1",
            "Ü", "\u212A")
        repeat(40_000) { sameLevel(pieces(r, tokens, 6)) }
    }

    @Test
    fun qualityOfTheParserIsUnchanged() {
        val r = Random(18)
        val alphabet = "4KkUuHhDdFf21608p7i _-xÜ|"
        repeat(40_000) {
            val tokens = listOf("4K", "UHD", "2160", "p", "FHD", "1080", "i", "HD", "720", " ", "_", "x", "Ü", "|")
            val name = if (it % 2 == 0) random(r, alphabet, 8) else pieces(r, tokens, 5)
            val group = if (it % 3 == 0) random(r, alphabet, 6) else pieces(r, tokens, 4)
            val groupMay = M3uParser.mayHaveQuality(group)
            assertEquals("'$name' '$group'", oldQuality(name, group), M3uParser.quality(name, group))
            assertEquals("'$name' '$group'", oldQuality(name, group), M3uParser.quality(name, group, groupMay, M3uParser.levelOf(group)))
        }
    }

    @Test
    fun categoryScanIsUnchanged() {
        // the scan before the parse reads the category of an #EXTINF line once and lower-cases a run of equal names once
        fun old(lines: List<String>): LoadLogic.Scanned {
            val all = HashSet<String>(); val movies = HashSet<String>(); val series = HashSet<String>()
            var group: String? = null
            for (raw in lines) {
                if (raw.startsWith("#EXTINF")) LoadLogic.groupTitle(raw)?.let { all.add(LoadLogic.normGroup(it)) }
                val l = raw.trim()
                if (l.startsWith("#EXTINF")) { group = LoadLogic.groupTitle(l)?.let { LoadLogic.normGroup(it) }; continue }
                if (l.isEmpty() || l.startsWith("#")) continue
                val g = group
                if (g != null) { if (l.contains("/movie/")) movies.add(g) else if (l.contains("/series/")) series.add(g) }
                group = null
            }
            return LoadLogic.Scanned(all, LoadLogic.VodGroups(movies, series))
        }
        val r = Random(19)
        val kinds = listOf(
            "#EXTINF:-1 group-title=\"DE | Filme\",A", "#EXTINF:-1 group-title=\"DE | Filme\",B ", "  #EXTINF:-1 group-title=\"X\",C",
            "#EXTINF:-1 group-title=\"Serien \" ,D\t", "#EXTINF:-1 group-title=\"open,E", "#EXTINF:-1,F", "#EXTGRP:G", "",
            "http://h/movie/u/p/1.mp4", "http://h/series/u/p/2.mkv ", " http://h/live/u/p/3.ts", "#EXTVLCOPT:x",
            "#EXTINF:-1 group-title=\"ÄÖ \\\" q\",H"
        )
        repeat(3_000) {
            val lines = List(r.nextInt(30)) { kinds[r.nextInt(kinds.size)] }
            val a = old(lines)
            val b = LoadLogic.scanGroups(lines.asSequence())
            assertEquals(a.all, b.all); assertEquals(a.vod.movies, b.vod.movies); assertEquals(a.vod.series, b.vod.series)
        }
    }

    @Test
    fun searchKeyOfPlainTextIsUnchanged() {
        val marks = Regex("""\p{Mn}+""")
        // T-368: the earlier folding (lower case, accents, ß) followed by the new step: "&" as "and", everything else that is not a letter, digit or mark left out
        val rest = Regex("""[^\p{L}\p{Nd}\p{Mc}\p{Me}]+""")
        fun old(t: String) = java.text.Normalizer.normalize(t.lowercase(), java.text.Normalizer.Form.NFD).replace(marks, "").replace("ß", "ss")
            .replace("&", "and").replace(rest, "")
        val r = Random(20)
        val alphabet = "AaZz09 .-|:[]()&'\t\u007FÉéßÜ\u0301"
        repeat(40_000) { val s = random(r, alphabet, 12); assertEquals("'$s'", old(s), SearchIndex.norm(s)) }
        for (s in listOf("The Office", "DE | Dark (2017)", "", "Amélie", "Straße", "Cafe\u0301")) assertEquals(old(s), SearchIndex.norm(s))
    }

    @Test
    fun languageOfAnEmptyCategoryIsUnchanged() {
        // the adult check is skipped for an empty category: it can never match one
        assertTrue(!ParentalLogic.isAdult("", ""))
        assertEquals(LangTagLogic.UNKNOWN, LangTagLogic.of("", "Show S01E01", false))
        assertEquals("de", LangTagLogic.of("", "DE | Show", false))
        assertEquals(LangTagLogic.ADULT, LangTagLogic.of("XXX Movies", "Show", false))
    }

    // T-309: prefix removal, dash tag, case-folding word search and the trim of the cleaned title

    private val prefixRe = Regex("""^\s*[A-Za-z]{2,3}\s*[|:]\s*""")
    private val dashRe = Regex("""^\s*([A-Za-z]{2,4})\s*[-–]\s+""")

    private fun samePrefix(s: String) {
        val o = IntArray(1)
        val got = ParseFastLogic.prefixEnd(s, o)
        val m = prefixRe.find(s)
        if (got == ParseFastLogic.UNSURE) assertTrue("UNSURE for ASCII '$s'", !ascii(s))
        else if (m == null) assertEquals("'$s'", ParseFastLogic.NO, got)
        else { assertEquals("'$s'", ParseFastLogic.YES, got); assertEquals("'$s'", m.range.last + 1, o[0]) }
        assertEquals("'$s'", s.replace(prefixRe, ""), M3uParser.removePrefix(s))
    }

    private fun sameDash(s: String) {
        val o = IntArray(3)
        val got = ParseFastLogic.dashTag(s, o)
        val m = dashRe.find(s)
        if (got == ParseFastLogic.UNSURE) assertTrue("UNSURE for ASCII '$s'", !ascii(s))
        else if (m == null) assertEquals("'$s'", ParseFastLogic.NO, got)
        else {
            assertEquals("'$s'", ParseFastLogic.YES, got)
            assertEquals("'$s'", m.groups[1]!!.range, o[0] until o[1])
            assertEquals("'$s'", m.range.last + 1, o[2])
        }
        // the whole function against its old body
        val old = dashRe.find(s)?.let { r ->
            val code = r.groupValues[1].uppercase()
            if (code in LangTagLogic.CODES && code !in setOf("IT", "US", "AT", "UK", "DE", "ES")) s.substring(r.range.last + 1) else s
        } ?: s
        val viaDash = if (s.indexOf('-') < 0 && s.indexOf('–') < 0) s else old
        assertEquals("'$s'", viaDash, LangTagLogic.stripDashTag(s))
    }

    private fun oldMentions(l: String) = l.contains("catchup", true) || l.contains("timeshift=", true) || l.contains("tvg-rec=", true)
    private fun oldTag(l: String) = l.contains("hevc", true) || l.contains("h265", true) || l.contains("multi", true) ||
        l.contains("german", true) || l.contains("dual", true)

    private fun sameFold(s: String) {
        val a = ParseFastLogic.containsFold(s, arrayOf("catchup", "timeshift=", "tvg-rec="))
        if (a == ParseFastLogic.UNSURE) assertTrue("UNSURE for ASCII '$s'", !ascii(s))
        else assertEquals("'$s'", oldMentions(s), a == ParseFastLogic.YES)
        assertEquals("'$s'", oldMentions(s), CatchupLogic.mentions(s))
        val b = ParseFastLogic.containsFold(s, arrayOf("hevc", "h265", "multi", "german", "dual"))
        if (b == ParseFastLogic.UNSURE) assertTrue("UNSURE for ASCII '$s'", !ascii(s))
        else assertEquals("'$s'", oldTag(s), b == ParseFastLogic.YES)
        assertEquals("'$s'", M3uParser.mayHaveQuality(s) || oldTag(s), M3uParser.mayHaveTag(s))
    }

    @Test
    fun prefixEqualsTheRegularExpression() {
        val names = listOf("DE: Show", "EN | Show", " de|x", "\tFRA :x", "DEU|", "ABCD|x", "A|x", "Show", "", "DE|  ", "DE|\u00A0x",
            "DE|\u2003x", "Ü DE|", "DEÜ|", "D1|", "DE|DE|x", "xx:yy: z")
        for (n in names) samePrefix(n)
        val r = Random(21)
        val tokens = listOf("DE", "EN", "FRA", "ABCD", "D", " ", "\t", "|", ":", "-", "x", "1", "\u00A0", "Ü", "\n")
        repeat(60_000) { samePrefix(pieces(r, tokens, 7)) }
    }

    @Test
    fun dashTagEqualsTheRegularExpression() {
        val names = listOf("EN - Title", "DE - Title", "De – Title", "FRA -Title", "FRA - ", "FRA -", "IT - Welcome", "Show - Part 2",
            "ABCDE - x", "A - x", " fr  -   x", "EN –\u00A0x", "EN -\u00A0x", "EN \u00A0- x", "Ü - x", "TR\t-\tx", "")
        for (n in names) sameDash(n)
        val r = Random(22)
        val tokens = listOf("EN", "DE", "TR", "IT", "FRA", "ABCDE", "D", " ", "\t", "-", "–", "x", "1", "\u00A0", "Ü", "|")
        repeat(60_000) { sameDash(pieces(r, tokens, 7)) }
    }

    @Test
    fun caseFoldingSearchEqualsContains() {
        val names = listOf("x catchup=\"d\"", "CATCHUP", "Timeshift=3", "TIMESHIFT 3", "tvg-rec=3", "TVG-REC", "catchu", "xcatchupx",
            "ſ", "timeſhift=", "catchuP", "HEVC", "H265", "Multi", "GERMAN", "dual", "dua", "cATCHUP", "İ", "tımeshift=", "K", "")
        for (n in names) sameFold(n)
        val r = Random(23)
        val tokens = listOf("catch", "up", "CATCHUP", "time", "shift", "=", "tvg", "-", "rec", "hev", "c", "h", "26", "5", "multi",
            "ger", "man", "du", "al", " ", "x", "ſ", "ı", "İ", "K", "Ü")
        repeat(60_000) { sameFold(pieces(r, tokens, 8)) }
    }

    @Test
    fun trimOfTheCleanedTitleEqualsTheTwoTrims() {
        val r = Random(24)
        val tokens = listOf("-", "|", ":", ".", " ", "\t", "\n", "x", "Show", "\u00A0", "\u2003", "–")
        repeat(60_000) {
            val s = pieces(r, tokens, 8)
            assertEquals("'$s'", s.trim().trim('-', '|', ':', '.', ' '), M3uParser.trimEnds(s))
        }
    }
}
