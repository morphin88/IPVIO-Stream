package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.StringReader
import java.net.URLEncoder
import kotlin.random.Random

/**
 * T-573 (S5-05): the lines and addresses made from the provider's API stay byte for byte the same, although the regular
 * expressions with a constant result no longer run for every entry. [Old] is a copy of the code before the change.
 * S4-20: the "file type" in the diagnostics line of a series can only be the checked ending of the address.
 */
class XtreamLinesSameTest {

    /** The code of [XtreamLogic] and the year of [M3uParser] as they were before T-573. */
    private object Old {
        val SAFE = Regex("""^[A-Za-z0-9._~-]+$""")
        val EXT = Regex("""^[A-Za-z0-9]{1,5}$""")
        val YEAR_IN_NAME = Regex("""[\(\[](?:19|20)\d{2}[\)\]]""")
        val YEAR = Regex("""^(?:19|20)\d{2}""")
        val PARSER_YEAR = Regex("""[\(\[]((?:19|20)\d{2})[\)\]]""")

        fun pathPart(s: String): String = if (SAFE.matches(s)) s else URLEncoder.encode(s, "UTF-8").replace("+", "%20")
        fun ext(s: String?, def: String): String = s?.trim()?.trimStart('.')?.takeIf { EXT.matches(it) } ?: def
        fun liveUrl(a: XtreamLogic.Acct, id: String) = "${a.base}/live/${pathPart(a.user)}/${pathPart(a.pass)}/$id.ts"
        fun movieUrl(a: XtreamLogic.Acct, id: String, ext: String?) = "${a.base}/movie/${pathPart(a.user)}/${pathPart(a.pass)}/$id.${ext(ext, "mp4")}"
        fun episodeUrl(a: XtreamLogic.Acct, id: String, ext: String?) = "${a.base}/series/${pathPart(a.user)}/${pathPart(a.pass)}/$id.${ext(ext, "mp4")}"
        fun attr(s: String?): String = (s ?: "").replace('"', '\'').replace('\r', ' ').replace('\n', ' ').trim()
        fun name(s: String?): String = (s ?: "").replace(',', '‚').replace('\r', ' ').replace('\n', ' ').trim()
        fun idOf(f: Map<String, String>, key: String): String? = f[key]?.trim()?.takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
        fun group(f: Map<String, String>, cats: Map<String, String>): String =
            f["category_id"]?.let { cats[it.trim()] }?.takeIf { it.isNotBlank() } ?: "Sonstige"

        fun liveEntry(a: XtreamLogic.Acct, f: Map<String, String>, cats: Map<String, String>): String? {
            val id = idOf(f, "stream_id") ?: return null
            val n = name(f["name"]).ifEmpty { return null }
            val sb = StringBuilder(160).append("#EXTINF:-1")
            attr(f["epg_channel_id"]).takeIf { it.isNotEmpty() }?.let { sb.append(" tvg-id=\"").append(it).append('"') }
            attr(f["stream_icon"]).takeIf { it.startsWith("http") }?.let { sb.append(" tvg-logo=\"").append(it).append('"') }
            sb.append(" group-title=\"").append(attr(group(f, cats))).append('"')
            if (f["tv_archive"]?.trim() == "1") {
                val d = f["tv_archive_duration"]?.trim()?.toIntOrNull()?.takeIf { it > 0 }
                sb.append(" catchup=\"xc\"")
                if (d != null) sb.append(" catchup-days=\"").append(d).append('"')
            }
            return sb.append(',').append(n).append('\n').append(liveUrl(a, id)).toString()
        }

        fun movieEntry(a: XtreamLogic.Acct, f: Map<String, String>, cats: Map<String, String>): String? {
            val id = idOf(f, "stream_id") ?: return null
            var n = name(f["name"]).ifEmpty { return null }
            if (!YEAR_IN_NAME.containsMatchIn(n)) {
                val y = (f["year"] ?: f["releaseDate"] ?: f["release_date"])?.trim()?.let { YEAR.find(it)?.value }
                if (y != null) n = "$n ($y)"
            }
            val sb = StringBuilder(160).append("#EXTINF:-1")
            attr(f["stream_icon"]).takeIf { it.startsWith("http") }?.let { sb.append(" tvg-logo=\"").append(it).append('"') }
            sb.append(" group-title=\"").append(attr(group(f, cats))).append('"')
            f["added"]?.trim()?.takeIf { it.isNotEmpty() && it.all { ch -> ch.isDigit() } }?.let { sb.append(" added=\"").append(it).append('"') }
            (f["tmdb"] ?: f["tmdb_id"])?.trim()?.takeIf { it.isNotEmpty() && it.all { ch -> ch.isDigit() } }?.let { sb.append(" tmdb=\"").append(it).append('"') }
            return sb.append(',').append(n).append('\n').append(movieUrl(a, id, f["container_extension"])).toString()
        }

        fun lazyEntry(a: XtreamLogic.Acct, s: XtreamLogic.Series): String {
            val sb = StringBuilder(160).append("#EXTINF:-1")
            s.cover?.let { sb.append(" tvg-logo=\"").append(it).append('"') }
            sb.append(" group-title=\"").append(attr(s.group)).append('"')
            if (s.tmdb > 0) sb.append(" tmdb=\"").append(s.tmdb).append('"')
            if (s.lastMod > 0) sb.append(" added=\"").append(s.lastMod).append('"')
            sb.append(',').append(s.name).append(" S01E01")
            return sb.append('\n').append("${a.base}/series/${pathPart(a.user)}/${pathPart(a.pass)}/${s.id}.xtser").toString()
        }

        fun episodeEntry(a: XtreamLogic.Acct, s: XtreamLogic.Series, f: Map<String, String>, seasonKey: Int?): String? {
            val id = idOf(f, "id") ?: return null
            val season = f["season"]?.trim()?.toIntOrNull() ?: seasonKey ?: 1
            val num = f["episode_num"]?.trim()?.toIntOrNull() ?: return null
            if (season !in 0..99 || num !in 0..9999) return null
            val sb = StringBuilder(160).append("#EXTINF:-1")
            s.cover?.let { sb.append(" tvg-logo=\"").append(it).append('"') }
            sb.append(" group-title=\"").append(attr(s.group)).append('"')
            sb.append(',').append(s.name).append(" S").append(season.toString().padStart(2, '0'))
                .append('E').append(num.toString().padStart(2, '0'))
            return sb.append('\n').append(episodeUrl(a, id, f["container_extension"])).toString()
        }

        /** The year the parser read from an #EXTINF line. */
        fun year(info: String): Int? {
            val name = info.substringAfterLast(',').trim()
            return (PARSER_YEAR.find(name) ?: PARSER_YEAR.find(M3uNameLogic.displayTitle(info, name)))?.groupValues?.get(1)?.toIntOrNull()
        }
    }

    private val values = listOf(
        "user", "p", "A.b_c~d-9", "pa ss", " lead", "trail ", " ", "", "a/b", "/", "a//b/", "100%", "%2F", "%20", "a+b", "+", "a&b=c?d#e",
        "me@mail.tld", "ü", "straße", "пароль", "密码", "😀", "\uD83D", "a\nb", "a\n", "\t", "\"quote\"", "comma,semi;", "back\\slash", "$1", "\${x}",
        "٣٤", "ａｂ", "user:pass", "İ", "a\u0000b", "é", "e\u0301", "x".repeat(200)
    )
    private val bases = listOf("http://srv.tld:8080", "https://h/sub", "http://10.0.0.1", "http://bücher.tld/$1/ü")

    private val accounts = bases.flatMap { b -> values.map { XtreamLogic.Acct(b, it, values[(it.hashCode() and 0xffff) % values.size]) } } +
        values.map { XtreamLogic.Acct(bases[0], "user", it) }

    private val names = listOf(
        "Dune", "Dune (2021)", "Dune [2021]", "Dune (2021", "Dune 2021)", "Dune (1821)", "Dune ((1999))", "Dune (20211)", "(1984)", "[2001]", "2001: A Space Odyssey",
        "Twilight, Part 2 (2012)", "One (2001), Two", "DE | Film: Name (2010) 4K", "日本語の映画（2010）", "Film (20٢٤)", "Film (\uD835\uDFD0\uD835\uDFCE24)", "Film (20\uD835\uDFD0\uD835\uDFCF)",
        "Amélie", "Emoji 😀 (2020]", "a\nb (2000)", "Quote \" (2003), x", "Quote \", (2004) x\"", " ", "", "[]", "()", "( 2001 )", "(19)", "S01 E02 (2005)", "x (2001) y (2002)"
    )
    private val years = listOf(null, "", " ", "2021", " 1999 ", "2021-09-15", "1899", "20", "19x9", "200", "20٢٤", "20\uD835\uDFD0\uD835\uDFCE", "0", "N/A", "\n2020", "12.05.2020", "19995")
    private val exts = listOf(null, "", "mkv", ".mp4", "..avi", " ts ", "MKV", "m3u8", "abcdef", "../x", "mk v", "mp4\n", "mp\n4", "ü", "٣", "a.b", "mp4?t=1", ".", "abcde", "😀")

    private fun pick(r: Random, l: List<String?>): String? = l[r.nextInt(l.size)]
    private fun row(r: Random, i: Int, idKey: String): Map<String, String> {
        val f = HashMap<String, String>()
        fun put(k: String, v: String?) { if (v != null) f[k] = v }
        put(idKey, if (i % 97 == 0) pick(r, listOf(null, "", "x1", " 7 ", "٣")) else "$i")
        put("name", if (r.nextInt(3) == 0) pick(r, names) else "Title $i" + if (r.nextBoolean()) " (${1890 + r.nextInt(150)})" else "")
        put(pick(r, listOf("year", "releaseDate", "release_date"))!!, pick(r, years))
        put("container_extension", pick(r, exts))
        put("category_id", pick(r, listOf(null, "1", " 2 ", "9")))
        put("stream_icon", pick(r, listOf(null, "http://i/$i.png", "no", "http://i/\"x\".png")))
        put("cover", pick(r, listOf(null, "http://c/$i.jpg", "no")))
        put("epg_channel_id", pick(r, listOf(null, "id.$i", "a\"b")))
        put("tv_archive", pick(r, listOf(null, "1", "0")))
        put("tv_archive_duration", pick(r, listOf(null, "7", "x")))
        put("added", pick(r, listOf(null, "1700000$i", "x")))
        put("last_modified", pick(r, listOf(null, "1700000100", "x")))
        put("tmdb", pick(r, listOf(null, "$i", "tt1")))
        put("season", pick(r, listOf(null, "1", "12", "100")))
        put("episode_num", pick(r, listOf(null, "1", "1050", "3")))
        return f
    }
    private val cats = mapOf("1" to "DE | Film (2020)", "2" to "EN \"Mix\", all")

    @Test fun addressesStayTheSameForOddLogins() {
        for (a in accounts) for (e in exts) for (k in 0 until 2) {   // the second round reads the kept login part
            assertEquals(Old.liveUrl(a, "12"), XtreamLogic.liveUrl(a, "12"))
            assertEquals(Old.movieUrl(a, "12", e), XtreamLogic.movieUrl(a, "12", e))
            assertEquals(Old.episodeUrl(a, "12", e), XtreamLogic.episodeUrl(a, "12", e))
        }
    }

    @Test fun everyCharacterOfAnEndingIsJudgedAsBefore() {
        val a = accounts[0]
        for (c in 0..0xffff) for (e in arrayOf("${c.toChar()}", "m${c.toChar()}4")) assertEquals(Old.movieUrl(a, "1", e), XtreamLogic.movieUrl(a, "1", e))
    }

    @Test fun linesOfALargeListStayTheSame() {
        val r = Random(573)
        var made = 0
        for (i in 0 until 120_000) {
            val a = accounts[i % accounts.size]
            val s = row(r, i, "stream_id")
            assertEquals(Old.liveEntry(a, s, cats), XtreamLogic.liveEntry(a, s, cats))
            val movie = XtreamLogic.movieEntry(a, s, cats)
            assertEquals(Old.movieEntry(a, s, cats), movie)
            if (movie != null) made++
            val series = XtreamLogic.seriesOf(row(r, i, "series_id"), cats) ?: continue
            assertEquals(Old.lazyEntry(a, series), XtreamLogic.lazyEntry(a, series))
            val e = row(r, i, "id")
            assertEquals(Old.episodeEntry(a, series, e, 3), XtreamLogic.episodeEntry(a, series, e, 3))
            assertEquals(Old.episodeEntry(a, series, e, 3)?.substringAfterLast('\n'), XtreamLogic.episodeParts(a, e, 3)?.third)
        }
        assertTrue("only $made movies", made > 80_000)
    }

    @Test fun theParserReadsTheSameYears() {
        val r = Random(5)
        val a = XtreamLogic.Acct("http://srv.tld", "u", "p")
        val infos = ArrayList<String>()
        // titles with commas and quotes as other providers write them (the app's own lines have no comma in the name)
        for (x in names) for (y in names) infos += ("#EXTINF:-1 tvg-name=\"$x\" group-title=\"Film\",$x, $y").replace('\n', ' ')
        for (x in names) infos += "#EXTINF:-1 group-title=\"Film,$x".replace('\n', ' ')
        for (i in 0 until 60_000) XtreamLogic.movieEntry(a, row(r, i, "stream_id"), cats)?.let { infos += it.substringBefore('\n') }
        // every line gets its own address: what the parser leaves out (separators) or takes for a series cannot shift the comparison
        val want = HashMap<String, Int?>()
        val text = StringBuilder("#EXTM3U\n")
        for ((i, info) in infos.withIndex()) {
            val url = XtreamLogic.movieUrl(a, "$i", "mkv")
            want[url] = Old.year(info.trim())
            text.append(info).append('\n').append(url).append('\n')
        }
        val got = M3uParser.parseStream(StringReader(text.toString())).items.filter { it.kind == Kind.MOVIE }
        assertTrue("only ${got.size} movies", got.size > 40_000)
        assertTrue(got.count { it.year != null } > 10_000)
        assertTrue(got.count { it.year == null } > 1_000)
        for (m in got) assertEquals(m.title, want[m.url], m.year)
    }

    @Test fun theLoginPartIsMadeOncePerLogin() {
        val a = XtreamLogic.Acct("http://h", "u u", "p/p")
        assertEquals("/u%20u/p%2Fp/", a.loginPath())
        assertSame(a.loginPath(), a.loginPath())
        val b = a.copy(pass = "x")   // a changed login never keeps the part of the old one
        assertEquals("/u%20u/x/", b.loginPath())
        assertNotSame(a.loginPath(), XtreamLogic.Acct("http://h", "u u", "p/p").loginPath())
        assertEquals(a, XtreamLogic.Acct("http://h", "u u", "p/p"))   // the kept part does not count for equality
    }

    @Test fun theFileTypeOfTheEpisodeLineIsOnlyTheCheckedEnding() {
        // S4-20: every address the line is made from comes from episodeParts, so no piece of a host, login or path can get there
        for (a in accounts) for (e in exts) {
            val f = mapOf("id" to "9", "episode_num" to "1") + (if (e == null) emptyMap() else mapOf("container_extension" to e))
            val url = XtreamLogic.episodeParts(a, f, 1)!!.third
            assertEquals("Series episodes: 1 in 1 season(s), file type ${Old.ext(e, "mp4").lowercase()}", XtreamLogic.episodeNote(listOf(url), 1))
        }
    }
}
