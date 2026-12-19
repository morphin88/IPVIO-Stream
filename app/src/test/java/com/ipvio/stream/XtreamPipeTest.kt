package com.ipvio.stream

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.Reader
import java.util.zip.Deflater
import java.util.zip.GZIPOutputStream

/**
 * T-274: the streamed path (text through [LinePipe] into the parser) gives the same result as the file path (text written to a
 * file, read again, same parser). Pure JVM, no Android.
 *
 * What is covered: the line builders of [XtreamLogic] fed with the same sample player_api JSON on both paths, the pipe, the
 * parser ([M3uParser.parseStream]) and the stored `.m3u.gz` text. What is not covered (needs Android): [XtreamApi]'s HTTP and
 * `android.util.JsonReader` code. It is not changed by T-274 and writes the same lines to a Writer; here the lines come from
 * the same builders through `org.json`, read like `XtreamApi.flat` reads an object.
 */
class XtreamPipeTest {

    private val acct = XtreamLogic.fromUrl("http://srv.example:8080/get.php?username=u1&password=p%401&type=m3u_plus&output=ts")!!

    // ---------------------------------------------------------------- sample player_api answers

    private val liveCats = """[{"category_id":"1","category_name":"DE | News"},{"category_id":"2","category_name":"EN | Sport"},{"category_id":"9","category_name":"XXX hidden"}]"""
    private val live = """[
        {"stream_id":101,"name":"Tagesschau HD","stream_icon":"http://img.example/ts.png","epg_channel_id":"ts.de","category_id":"1","tv_archive":1,"tv_archive_duration":"3"},
        {"stream_id":"102","name":"Sky Sport, Live","category_id":"2","stream_icon":"not-a-url"},
        {"stream_id":103,"name":"Hidden One","category_id":"9"},
        {"stream_id":104,"name":"","category_id":"1"},
        {"name":"No id","category_id":"1"},
        {"stream_id":105,"name":"Канал Один","category_id":"1","epg_channel_id":"k1"},
        {"stream_id":105,"name":"Duplicate id","category_id":"2"},
        {"stream_id":106,"name":"No category"}
    ]"""
    private val vodCats = """[{"category_id":"11","category_name":"DE | Filme"},{"category_id":"12","category_name":"EN | Movies"},{"category_id":"19","category_name":"Hidden movies"}]"""
    private val vod = """[
        {"stream_id":201,"name":"Amélie (2001)","category_id":"11","stream_icon":"http://img.example/a.jpg","added":"1700000000","tmdb":"194","container_extension":"mkv"},
        {"stream_id":202,"name":"日本語の映画","category_id":"12","year":"2010"},
        {"stream_id":203,"name":"Emoji 😀 Movie","category_id":"12","releaseDate":"1999-05-01"},
        {"stream_id":204,"name":"Hidden Movie","category_id":"19"},
        {"stream_id":201,"name":"Amélie (2001)","category_id":"11"},
        {"stream_id":205,"category_id":"11"},
        {"stream_id":206,"name":"Quote \" and, comma","category_ids":["12"]},
        {"stream_id":207,"name":"Orphan","category_id":"77","tmdb_id":5}
    ]"""
    private val serCats = """[{"category_id":"21","category_name":"DE | Serien"},{"category_id":"22","category_name":"EN | Series"}]"""
    private val ser = """[
        {"series_id":301,"name":"Dark","category_id":"21","cover":"http://img.example/d.jpg","last_modified":"1700000100","tmdb":"70523"},
        {"series_id":302,"name":"Dark S02","category_id":"21"},
        {"series_id":303,"name":"The Show","category_id":"22"},
        {"series_id":303,"name":"The Show again","category_id":"22"},
        {"name":"no id","category_id":"22"}
    ]"""

    /** Like [XtreamApi.flat]: texts, numbers and booleans; of a list only the first text or number; category_id from category_ids. */
    private fun flat(o: JSONObject): Map<String, String> {
        val f = HashMap<String, String>()
        for (k in o.keys()) {
            when (val v = o.get(k)) {
                is String -> f[k] = v
                is Number -> f[k] = v.toString()
                is Boolean -> f[k] = v.toString()
                is JSONArray -> {
                    var first: String? = null
                    for (i in 0 until v.length()) {
                        val e = v.get(i)
                        if (first == null && (e is String || e is Number)) first = e.toString()
                    }
                    if (first != null && !f.containsKey(k)) f[k] = first
                }
            }
        }
        if (f["category_id"].isNullOrBlank()) f["category_ids"]?.let { f["category_id"] = it }
        return f
    }

    private fun cats(json: String): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        val a = JSONArray(json)
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            out[o.get("category_id").toString().trim()] = o.getString("category_name").trim()
        }
        return out
    }

    private fun rows(json: String): List<Map<String, String>> { val a = JSONArray(json); return (0 until a.length()).map { flat(a.getJSONObject(it)) } }

    /** The pieces [XtreamApi.write] hands to its Writer: header, channels, movies, series placeholders (each entry, then "\n"). */
    private fun pieces(dropLive: Set<String> = emptySet(), dropVod: Set<String> = emptySet()): List<String> {
        val out = ArrayList<String>()
        out += XtreamLogic.header(acct); out += "\n"
        val lc = cats(liveCats)
        for (f in rows(live)) if (f["category_id"]?.trim() !in dropLive) XtreamLogic.liveEntry(acct, f, lc)?.let { out += it; out += "\n" }
        val vc = cats(vodCats)
        for (f in rows(vod)) if (f["category_id"]?.trim() !in dropVod) XtreamLogic.movieEntry(acct, f, vc)?.let { out += it; out += "\n" }
        val sc = cats(serCats)
        val series = rows(ser).mapNotNull { XtreamLogic.seriesOf(it, sc) }
        for (s in series) { out += XtreamLogic.lazyEntry(acct, s); out += "\n" }
        return out
    }

    // ---------------------------------------------------------------- the two paths

    private class Result(val parsed: ParsedPlaylist, val sunk: List<Item>, val text: String, val gz: ByteArray)

    /** Reads everything the parser reads and keeps it: the text that the `.m3u.gz` copy is made from. */
    private class Capture(private val inner: Reader) : Reader() {
        val text = StringBuilder()
        override fun read(cbuf: CharArray, off: Int, len: Int): Int { val n = inner.read(cbuf, off, len); if (n > 0) text.append(cbuf, off, n); return n }
        override fun close() = inner.close()
    }

    private fun gzOf(text: String): ByteArray {
        val bo = ByteArrayOutputStream()
        object : GZIPOutputStream(bo) { init { def.setLevel(Deflater.BEST_SPEED) } }.use { z -> OutputStreamWriter(z, Charsets.UTF_8).use { it.write(text) } }
        return bo.toByteArray()
    }

    private fun parse(reader: Reader, hidden: Set<String>, allLangs: Boolean): Result {
        val cap = Capture(reader)
        val sunk = ArrayList<Item>()
        val p = M3uParser.parseStream(cap, hidden, sink = { sunk.add(it) }, allLangs = allLangs)
        val t = cap.text.toString()
        return Result(p, sunk, t, gzOf(t))
    }

    /** Old path: the text goes to a file (UTF-8) and is read from it again. */
    private fun viaFile(parts: List<String>, hidden: Set<String>, allLangs: Boolean): Result {
        val f = File.createTempFile("pipetest", ".m3u")
        try {
            OutputStreamWriter(FileOutputStream(f), Charsets.UTF_8).use { w -> parts.forEach { w.write(it) } }
            return InputStreamReader(FileInputStream(f), Charsets.UTF_8).use { parse(it, hidden, allLangs) }
        } finally { f.delete() }
    }

    /** New path: the same pieces through the pipe, written on another thread. */
    private fun viaPipe(parts: List<String>, hidden: Set<String>, allLangs: Boolean, chunk: Int = 64 * 1024, capacity: Int = 8): Result {
        lateinit var pipe: LinePipe
        val t = Thread {
            try { val w = pipe.writer; parts.forEach { w.write(it) }; w.close(); pipe.finish() } catch (e: Throwable) { pipe.fail(e) }
        }
        pipe = LinePipe(chunkChars = chunk, capacity = capacity, onFirstRead = { t.start() })
        try { return parse(pipe.reader, hidden, allLangs) } finally { pipe.reader.close(); t.join(5000) }
    }

    private fun assertSame(a: Result, b: Result) {
        assertEquals(a.text, b.text)
        assertTrue("stored text bytes", a.gz.contentEquals(b.gz))
        assertEquals(a.parsed.items, b.parsed.items)           // every field, same order
        assertEquals(a.sunk, b.sunk)                           // what the database writer receives
        assertEquals(a.parsed.counts, b.parsed.counts)
        assertEquals(a.parsed.bytes, b.parsed.bytes)           // Stats: the byte sizes come from the same lines
        assertEquals(a.parsed.epgUrls, b.parsed.epgUrls)
        assertEquals(a.parsed.catchup, b.parsed.catchup)
    }

    // ---------------------------------------------------------------- tests

    @Test fun sampleListHasEveryKindAndNotJustOneEntry() {
        val r = viaFile(pieces(), emptySet(), false)
        val kinds = r.parsed.items.map { it.kind }.toSet()
        assertTrue(Kind.LIVE in kinds && Kind.MOVIE in kinds && Kind.SERIES in kinds)
        assertTrue(r.parsed.items.size >= 8)
        assertTrue(r.parsed.items.any { it.title.contains("日本語") })
    }

    @Test fun roundTrip_sameItemsOrderCountsSizesAndStoredText() {
        for (hidden in listOf(emptySet(), setOf("DE"), setOf("EN"))) for (all in listOf(false, true)) {
            assertSame(viaFile(pieces(), hidden, all), viaPipe(pieces(), hidden, all))
        }
    }

    @Test fun roundTrip_hiddenCategoriesLeftOutOnTheProducerSide() {
        val p = pieces(dropLive = setOf("9"), dropVod = setOf("19"))
        val old = viaFile(p, emptySet(), false)
        assertFalse(old.parsed.items.any { it.title.startsWith("Hidden") })
        assertSame(old, viaPipe(p, emptySet(), false))
    }

    @Test fun roundTrip_tinyChunksAndOneSlotSplitEveryLineAndEveryCharacterPair() {
        assertSame(viaFile(pieces(), emptySet(), false), viaPipe(pieces(), emptySet(), false, chunk = 7, capacity = 1))
        assertSame(viaFile(pieces(), emptySet(), true), viaPipe(pieces(), emptySet(), true, chunk = 1, capacity = 1))
    }

    @Test fun roundTrip_aLargeListGivesTheSameResult() {
        val parts = ArrayList<String>()
        parts += XtreamLogic.header(acct); parts += "\n"
        val vc = cats(vodCats)
        for (i in 1..20_000) XtreamLogic.movieEntry(acct, mapOf("stream_id" to "$i", "name" to "Film Nr $i ü", "category_id" to (if (i % 2 == 0) "11" else "12")), vc)?.let { parts += it; parts += "\n" }
        assertSame(viaFile(parts, emptySet(), false), viaPipe(parts, emptySet(), false))
    }

    @Test fun loneSurrogatesBecomeQuestionMarksLikeOnTheFilePath() {
        val bad = listOf("#EXTM3U\n", "#EXTINF:-1 group-title=\"X\",A\uD800B \uDC00 C\uD83D", "\uDE00 D\uD83D\n", "http://h/1.ts\n", "#EXTINF:-1 group-title=\"X\",End\uD800", "\n", "http://h/2.ts\n")
        for (chunk in listOf(1, 3, 64)) assertSame(viaFile(bad, emptySet(), false), viaPipe(bad, emptySet(), false, chunk = chunk, capacity = 2))
        // and a pair that is split between two writes stays a pair
        val t = viaPipe(listOf("#EXTM3U\n#EXTINF:-1,Smile \uD83D", "\uDE00 ok\nhttp://h/3.ts\n"), emptySet(), false, chunk = 5)
        assertTrue(t.text.contains("Smile 😀 ok"))
    }

    // ---- failure: nothing partial is taken for a list, the caller falls back

    private fun brokenPipe(failAfter: Int): LinePipe {
        lateinit var pipe: LinePipe
        val parts = pieces()
        val t = Thread {
            try {
                val w = pipe.writer
                for ((i, s) in parts.withIndex()) { if (i == failAfter) throw IOException("connection lost"); w.write(s) }
                w.close(); pipe.finish()
            } catch (e: Throwable) { pipe.fail(e) }
        }
        pipe = LinePipe(chunkChars = 16, capacity = 2, onFirstRead = { t.start() })
        return pipe
    }

    @Test fun producerErrorMidStream_theParseFailsAndFallsBackToTheFilePath() {
        val hidden = emptySet<String>()
        val expected = viaFile(pieces(), hidden, false)
        var stopped = 0
        val notes = ArrayList<Throwable>()
        val streamed = XtreamPipe.orNull(stop = { stopped++ }, cancelled = { false }, note = { notes.add(it) }) {
            val pipe = brokenPipe(failAfter = 20)
            parse(pipe.reader, hidden, false)
        }
        assertNull("a broken stream gives no result", streamed)
        assertEquals(1, stopped)
        assertTrue(notes.single() is PipeBroken)
        assertEquals("connection lost", notes.single().cause?.message)
        // the caller then runs the file path: the same list, complete
        assertSame(expected, viaFile(pieces(), hidden, false))
    }

    @Test fun producerErrorBeforeTheFirstLine_alsyFails() {
        val r = XtreamPipe.orNull({}, { false }, {}) { parse(brokenPipe(failAfter = 0).reader, emptySet(), false) }
        assertNull(r)
    }

    @Test fun anEndWithoutFinishIsNeverAnEndOfStream() {
        // the producer wrote everything but did not finish (for example no entries): the consumer must not see a complete list
        lateinit var pipe: LinePipe
        var waits = 0
        pipe = LinePipe(
            onFirstRead = { Thread { val w = pipe.writer; w.write("#EXTM3U\n"); w.close() }.start() },
            check = { if (++waits >= 3) throw IllegalStateException("still waiting") }
        )
        try { parse(pipe.reader, emptySet(), false); fail("must not end") } catch (e: IllegalStateException) { assertEquals("still waiting", e.message) }
    }

    @Test fun cancelPassesOnAfterTheProducerWasStopped() {
        var stopped = false
        try {
            XtreamPipe.orNull(stop = { stopped = true }, cancelled = { true }, note = { fail("no note on cancel") }) {
                throw java.util.concurrent.CancellationException("abgebrochen")
            }
            fail("cancel must pass on")
        } catch (e: java.util.concurrent.CancellationException) { assertTrue(stopped) }
        // another failure while the user cancelled is a cancel too
        try {
            XtreamPipe.orNull(stop = {}, cancelled = { true }, note = { fail("no note on cancel") }) { throw IOException("x") }
            fail("cancel must pass on")
        } catch (e: java.util.concurrent.CancellationException) { /* ok */ }
    }

    @Test fun theParserStoppingFreesTheProducer() {
        lateinit var pipe: LinePipe
        var ended: Throwable? = null
        val t = Thread {
            try { val w = pipe.writer; while (true) w.write("0123456789\n") } catch (e: Throwable) { ended = e }
        }
        pipe = LinePipe(chunkChars = 8, capacity = 1, onFirstRead = { t.start() })
        val buf = CharArray(4)
        assertTrue(pipe.reader.read(buf, 0, 4) > 0)
        pipe.reader.close()
        t.join(5000)
        assertFalse("the producer thread ended", t.isAlive)
        assertTrue(ended is IOException)
    }

    @Test fun theProducerStartsOnlyWithTheFirstRead() {
        var started = 0
        val pipe = LinePipe(onFirstRead = { started++ })
        assertEquals(0, started)
        assertFalse(pipe.wasStarted)
        pipe.abandon()   // turned down before the parse: no request was ever made
        assertEquals(0, started)
    }

    // ---- rules

    @Test fun eligibleOnlyForAPlainApiLoadWithAStoredList() {
        assertTrue(XtreamPipe.eligible(api = true, questionPending = false, askWanted = false, rawReusable = false, storedBytes = 1))
        assertFalse(XtreamPipe.eligible(api = false, questionPending = false, askWanted = false, rawReusable = false, storedBytes = 1))
        assertFalse(XtreamPipe.eligible(api = true, questionPending = true, askWanted = false, rawReusable = false, storedBytes = 1))
        assertFalse(XtreamPipe.eligible(api = true, questionPending = false, askWanted = true, rawReusable = false, storedBytes = 1))
        assertFalse(XtreamPipe.eligible(api = true, questionPending = false, askWanted = false, rawReusable = true, storedBytes = 1))
        assertFalse(XtreamPipe.eligible(api = true, questionPending = false, askWanted = false, rawReusable = false, storedBytes = 0))
        // T-303: a stored list with a signature takes the file path (an unchanged refresh is skipped there)
        assertFalse(XtreamPipe.eligible(api = true, questionPending = false, askWanted = false, rawReusable = false, storedBytes = 1, storedSigKnown = true))
    }

    @Test fun sizeEstimateIsTwelveTimesTheStoredListAndNeverNegative() {
        assertEquals(12_000L, XtreamPipe.sizeEstimate(1_000L))
        assertEquals(0L, XtreamPipe.sizeEstimate(-5L))
    }

    @Test fun theRollbackSwitchIsOn() {
        // flipping XtreamPipe.ENABLED to false must be the only step to get the file path everywhere (eligible() is false then)
        assertTrue(XtreamPipe.ENABLED)
    }
}
