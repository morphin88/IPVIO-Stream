package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-308: keeping only the fields [XtreamFieldsLogic.wanted] gives the same list text as keeping every field. */
class XtreamFieldsLogicTest {
    private val a = XtreamLogic.Acct("http://h.example:8080", "user", "pa ss")
    private val cats = mapOf("1" to "DE | Sport", "2" to "Movies", "3" to "Series HD")

    private fun full(vararg kv: Pair<String, String>): Map<String, String> {
        val m = HashMap<String, String>()
        // fields the app does not read
        m["plot"] = "A long text with \"quotes\", commas and\nline breaks"; m["cast"] = "A, B"; m["rating"] = "7.1"
        m["backdrop_path"] = "http://x/y.jpg"; m["num"] = "5"; m["direct_source"] = ""; m["custom_sid"] = ""
        m["is_adult"] = "0"; m["thumbnail"] = "http://x/t.jpg"; m["title"] = "Other"; m["rating_5based"] = "3.5"
        for ((k, v) in kv) m[k] = v
        return m
    }

    private fun kept(m: Map<String, String>): Map<String, String> {
        val f = HashMap<String, String>(XtreamFieldsLogic.TABLE)
        for ((k, v) in m) if (XtreamFieldsLogic.wanted(k)) f[k] = v
        // the same fallback as XtreamApi.flat
        if (f["category_id"].isNullOrBlank()) f["category_ids"]?.let { f["category_id"] = it }
        return f
    }

    private fun withFallback(m: Map<String, String>): Map<String, String> {
        val f = HashMap(m)
        if (f["category_id"].isNullOrBlank()) f["category_ids"]?.let { f["category_id"] = it }
        return f
    }

    @Test fun liveEntrySameText() {
        val m = full("stream_id" to "101", "name" to "Das Erste HD", "epg_channel_id" to "ard.de", "stream_icon" to "http://l/ard.png",
            "category_id" to "1", "tv_archive" to "1", "tv_archive_duration" to "7")
        assertEquals(XtreamLogic.liveEntry(a, withFallback(m), cats), XtreamLogic.liveEntry(a, kept(m), cats))
    }

    @Test fun movieEntrySameText() {
        for (extra in listOf("year" to "2019", "releaseDate" to "2020-05-01", "release_date" to "2018-01-01")) {
            val m = full("stream_id" to "7", "name" to "Some Film", "stream_icon" to "http://l/f.png", "category_id" to "2",
                "added" to "1700000000", "tmdb" to "603", "container_extension" to "mkv", extra)
            assertEquals(XtreamLogic.movieEntry(a, withFallback(m), cats), XtreamLogic.movieEntry(a, kept(m), cats))
        }
        val m2 = full("stream_id" to "8", "name" to "Film (1999)", "category_ids" to "2", "tmdb_id" to "12")
        assertEquals(XtreamLogic.movieEntry(a, withFallback(m2), cats), XtreamLogic.movieEntry(a, kept(m2), cats))
    }

    @Test fun seriesSameResult() {
        val m = full("series_id" to "55", "name" to "A Show", "cover" to "http://l/c.jpg", "category_id" to "3",
            "last_modified" to "1690000000", "tmdb" to "1399")
        assertEquals(XtreamLogic.seriesOf(withFallback(m), cats), XtreamLogic.seriesOf(kept(m), cats))
    }

    @Test fun episodeSameText() {
        val s = XtreamLogic.Series("55", "A Show", "http://l/c.jpg", "Series HD")
        val m = full("id" to "9001", "season" to "2", "episode_num" to "4", "container_extension" to "mp4")
        assertEquals(XtreamLogic.episodeEntry(a, s, withFallback(m), null), XtreamLogic.episodeEntry(a, s, kept(m), null))
        assertEquals(XtreamLogic.episodeParts(a, withFallback(m), null), XtreamLogic.episodeParts(a, kept(m), null))
    }

    @Test fun unreadKeysAreSkipped() {
        for (k in listOf("plot", "cast", "director", "genre", "backdrop_path", "rating", "num", "title")) assertFalse(k, XtreamFieldsLogic.wanted(k))
    }

    @Test fun everyReadKeyIsKept() {
        for (k in listOf("stream_id", "series_id", "id", "name", "epg_channel_id", "stream_icon", "category_id", "category_ids", "tv_archive",
            "tv_archive_duration", "year", "releaseDate", "release_date", "added", "tmdb", "tmdb_id", "container_extension", "cover",
            "last_modified", "season", "episode_num")) assertTrue(k, XtreamFieldsLogic.wanted(k))
    }
}
