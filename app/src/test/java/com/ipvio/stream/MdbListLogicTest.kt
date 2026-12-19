package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-211 phase A: MDBList ratings logic (URL building, parser, cache expiry, OMDb overlap filter). Pure, no Android. */
class MdbListLogicTest {

    private val day = 24L * 60 * 60 * 1000
    private val hour = 60L * 60 * 1000

    // ---- Request and URL ----

    @Test
    fun request_prefersImdbId() {
        assertEquals(MdbListLogic.Request("imdb", "movie", "tt0111161"), MdbListLogic.request("tt0111161", 278, isTv = false))
    }

    @Test
    fun request_usesShowTypeForSeries() {
        assertEquals("show", MdbListLogic.request("tt0903747", null, isTv = true)?.type)
    }

    @Test
    fun request_fallsBackToTmdbId() {
        assertEquals(MdbListLogic.Request("tmdb", "show", "1396"), MdbListLogic.request(null, 1396, isTv = true))
        assertEquals(MdbListLogic.Request("tmdb", "movie", "278"), MdbListLogic.request("not-an-id", 278, isTv = false))
    }

    @Test
    fun request_withoutUsableId_isNull() {
        assertNull(MdbListLogic.request(null, null, false))
        assertNull(MdbListLogic.request("", 0, false))
        assertNull(MdbListLogic.request("tt12/../x", -5, false))
    }

    @Test
    fun url_hasProviderTypeIdAndKey() {
        val r = MdbListLogic.Request("imdb", "movie", "tt0111161")
        assertEquals("https://api.mdblist.com/imdb/movie/tt0111161/?apikey=abc123", MdbListLogic.url(r, "abc123"))
    }

    @Test
    fun url_withoutKey_isNull() {
        val r = MdbListLogic.Request("imdb", "movie", "tt0111161")
        assertNull(MdbListLogic.url(r, ""))
        assertNull(MdbListLogic.url(r, "  &?/ "))
    }

    @Test
    fun cleanKey_dropsCharactersThatCouldChangeTheAddress() {
        assertEquals("abcXYZ09", MdbListLogic.cleanKey(" abc&XYZ=09/? "))
        assertEquals(64, MdbListLogic.cleanKey("a".repeat(100)).length)
    }

    @Test
    fun cacheName_hasOwnPrefix() {
        val n = MdbListLogic.cacheName(MdbListLogic.Request("tmdb", "show", "1396"))
        assertEquals("mdbl_tmdb_show_1396.txt", n)
        assertTrue(n.startsWith(MdbListLogic.FILE_PREFIX))
    }

    // ---- Outcome ----

    @Test
    fun outcome_mapsHttpCodes() {
        assertEquals(MdbListLogic.Outcome.OK, MdbListLogic.outcome(200))
        assertEquals(MdbListLogic.Outcome.NO_DATA, MdbListLogic.outcome(404))
        assertEquals(MdbListLogic.Outcome.KEY_REJECTED, MdbListLogic.outcome(401))
        assertEquals(MdbListLogic.Outcome.KEY_REJECTED, MdbListLogic.outcome(403))
        assertEquals(MdbListLogic.Outcome.LIMIT, MdbListLogic.outcome(429))
        assertEquals(MdbListLogic.Outcome.SERVER_ERROR, MdbListLogic.outcome(503))
    }

    @Test
    fun wrongKeyAndLimit_pauseAllCalls_otherFailuresDoNot() {
        assertTrue(MdbListLogic.pausesAll(MdbListLogic.Outcome.KEY_REJECTED))
        assertTrue(MdbListLogic.pausesAll(MdbListLogic.Outcome.LIMIT))
        assertFalse(MdbListLogic.pausesAll(MdbListLogic.Outcome.NO_DATA))
        assertFalse(MdbListLogic.pausesAll(MdbListLogic.Outcome.SERVER_ERROR))
    }

    // ---- Parser (field names "source" and "value" are unverified, see the task file) ----

    private val sample = """
        {"id":1,"imdb_id":"tt0111161","title":"The Shawshank Redemption","year":1994,"type":"movie","score":88,
         "ratings":[
           {"source":"imdb","value":9.3,"score":93,"votes":3000000},
           {"source":"tmdb","value":87,"score":87},
           {"source":"tomatoes","value":89,"score":89},
           {"source":"popcorn","value":98,"score":98},
           {"source":"metacritic","value":82,"score":82},
           {"source":"trakt","value":91,"score":91},
           {"source":"letterboxd","value":4.5,"score":90},
           {"source":"rogerebert","value":null},
           {"source":"","value":5},
           {"value":7}
         ]}
    """.trimIndent()

    @Test
    fun parse_readsSourcesWithNumbers_andSkipsEmptyOnes() {
        val r = MdbListLogic.parse(sample)
        assertNotNull(r)
        assertEquals(listOf("imdb", "tmdb", "tomatoes", "popcorn", "metacritic", "trakt", "letterboxd"), r!!.map { it.source })
        assertEquals(4.5, r.first { it.source == "letterboxd" }.value, 0.0001)
    }

    @Test
    fun parse_withoutRatings_isEmpty_andBrokenBody_isNull() {
        assertEquals(emptyList<MdbListLogic.Rating>(), MdbListLogic.parse("""{"title":"x"}"""))
        assertNull(MdbListLogic.parse("<html>error</html>"))
        assertNull(MdbListLogic.parse(""))
    }

    @Test
    fun parse_skipsOutOfRangeValues() {
        val r = MdbListLogic.parse("""{"ratings":[{"source":"metacritic","value":0},{"source":"trakt","value":250},{"source":"letterboxd","value":-1}]}""")
        assertEquals(emptyList<MdbListLogic.Rating>(), r)
    }

    @Test
    fun parse_normalisesSourceNames() {
        val r = MdbListLogic.parse("""{"ratings":[{"source":"MetaCritic","value":70}]}""")
        assertEquals("metacritic", r!!.single().source)
    }

    // ---- OMDb overlap filter and line ----

    @Test
    fun shown_neverIncludesImdbRottenTomatoesOrTmdb() {
        val shown = MdbListLogic.shown(MdbListLogic.parse(sample)!!).map { it.source }
        assertFalse(shown.contains("imdb"))
        assertFalse(shown.contains("tomatoes"))
        assertFalse(shown.contains("popcorn"))
        assertFalse(shown.contains("tmdb"))
        assertEquals(listOf("metacritic", "letterboxd", "trakt"), shown)
    }

    @Test
    fun hiddenSources_areNotInTheShownList() {
        assertTrue(MdbListLogic.SHOWN.none { it.first in MdbListLogic.HIDDEN })
    }

    @Test
    fun line_usesEnglishSourceLabels() {
        assertEquals("Metacritic 82 · Letterboxd 4.5 · Trakt 91%", MdbListLogic.line(MdbListLogic.parse(sample)!!))
    }

    @Test
    fun line_onlyOmdbSources_isEmpty() {
        val r = listOf(MdbListLogic.Rating("imdb", 8.1), MdbListLogic.Rating("tomatoes", 90.0))
        assertEquals("", MdbListLogic.line(r))
        assertEquals("", MdbListLogic.line(emptyList()))
    }

    // T-240: chips for the rating row (same rules as the line)

    @Test
    fun chips_areLabelAndValue_inShownOrder() {
        val chips = MdbListLogic.chips(MdbListLogic.parse(sample)!!)
        assertEquals(listOf("Metacritic" to "82", "Letterboxd" to "4.5", "Trakt" to "91%"), chips)
    }

    @Test
    fun chips_keepOrderOfShownList_regardlessOfInputOrder() {
        val r = listOf(MdbListLogic.Rating("trakt", 70.0), MdbListLogic.Rating("metacritic", 60.0))
        assertEquals(listOf("Metacritic" to "60", "Trakt" to "70%"), MdbListLogic.chips(r))
    }

    @Test
    fun chips_empty_whenOnlyOmdbSourcesOrNoRatings() {
        assertEquals(emptyList<Pair<String, String>>(), MdbListLogic.chips(listOf(MdbListLogic.Rating("imdb", 8.1))))
        assertEquals(emptyList<Pair<String, String>>(), MdbListLogic.chips(emptyList()))
    }

    @Test
    fun format_wholeAndDecimalValues() {
        assertEquals("74", MdbListLogic.format(MdbListLogic.Rating("metacritic", 74.0)))
        assertEquals("3.9", MdbListLogic.format(MdbListLogic.Rating("letterboxd", 3.87)))
        assertEquals("78%", MdbListLogic.format(MdbListLogic.Rating("trakt", 78.0)))
    }

    // ---- Cache ----

    @Test
    fun cache_roundTrip() {
        val e = MdbListLogic.CacheEntry(1_000L, true, listOf(MdbListLogic.Rating("metacritic", 82.0), MdbListLogic.Rating("letterboxd", 4.5)))
        assertEquals(e, MdbListLogic.decode(MdbListLogic.encode(e)))
    }

    @Test
    fun cache_failedEntry_hasNoRatings() {
        val e = MdbListLogic.CacheEntry(5L, false, emptyList())
        val d = MdbListLogic.decode(MdbListLogic.encode(e))
        assertEquals(e, d)
    }

    @Test
    fun cache_unknownFormat_isNull() {
        assertNull(MdbListLogic.decode(""))
        assertNull(MdbListLogic.decode("v2\n1\nok\n"))
        assertNull(MdbListLogic.decode("v1\nabc\nok\n"))
        assertNull(MdbListLogic.decode("v1\n1\nmaybe\n"))
    }

    @Test
    fun cache_successIsFreshForSevenDays() {
        val e = MdbListLogic.CacheEntry(0L, true, emptyList())
        assertTrue(MdbListLogic.fresh(e, 6 * day))
        assertTrue(MdbListLogic.fresh(e, 7 * day - 1))
        assertFalse(MdbListLogic.fresh(e, 7 * day))
    }

    @Test
    fun cache_failureIsFreshForOneHourOnly() {
        val e = MdbListLogic.CacheEntry(0L, false, emptyList())
        assertTrue(MdbListLogic.fresh(e, hour - 1))
        assertFalse(MdbListLogic.fresh(e, hour))
    }

    @Test
    fun cache_entryFromTheFuture_isNotFresh() {
        assertFalse(MdbListLogic.fresh(MdbListLogic.CacheEntry(10 * day, true, emptyList()), 0L))
    }
}
