package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-211 phase B: MDBList lists as categories (list address parser, URLs, item parser, paging, storage, refresh rule). */
class MdbListListsLogicTest {

    private val day = 24L * 60 * 60 * 1000
    private fun ref(input: String) = MdbListListsLogic.parseListRef(input)

    // ---- List address parser ----

    @Test
    fun parse_fullAddress() {
        assertEquals(MdbListListsLogic.ListRef("jdoe", "top-horror", null), ref("https://mdblist.com/lists/jdoe/top-horror"))
        assertEquals(MdbListListsLogic.ListRef("jdoe", "top-horror", null), ref("http://www.mdblist.com/lists/jdoe/top-horror/"))
        assertEquals(MdbListListsLogic.ListRef("jdoe", "top-horror", null), ref("  mdblist.com/lists/jdoe/top-horror?sort=score#x "))
    }

    @Test
    fun parse_shortFormAndNumber() {
        assertEquals(MdbListListsLogic.ListRef("jdoe", "top_horror.2024", null), ref("jdoe/top_horror.2024"))
        assertEquals(MdbListListsLogic.ListRef(null, null, 12345L), ref("12345"))
    }

    @Test
    fun parse_rejectsOtherInput() {
        assertNull(ref(""))
        assertNull(ref("0"))
        assertNull(ref("https://example.com/lists/jdoe/top"))
        assertNull(ref("https://mdblist.com/lists/jdoe"))
        assertNull(ref("https://mdblist.com/lists/jdoe/top/items"))
        assertNull(ref("jdoe/top horror"))
        assertNull(ref("jdoe/../x"))
        assertNull(ref("jdoe/top&apikey=x"))
        assertNull(ref("a".repeat(301)))
    }

    @Test
    fun ref_keysAreStable() {
        assertEquals("u:jdoe/top", ref("jdoe/top")!!.key)
        assertEquals("id:42", ref("42")!!.key)
        assertEquals("MDBList|u:jdoe/top", MdbListListsLogic.storeKey(ref("jdoe/top")!!))
    }

    // ---- URLs ----

    @Test
    fun infoUrl_byNameAndById() {
        assertEquals("https://api.mdblist.com/lists/jdoe/top/?apikey=k1", MdbListListsLogic.infoUrl(ref("jdoe/top")!!, "k1"))
        assertEquals("https://api.mdblist.com/lists/42/?apikey=k1", MdbListListsLogic.infoUrl(ref("42")!!, "k1"))
        assertNull(MdbListListsLogic.infoUrl(ref("42")!!, ""))
    }

    @Test
    fun itemsUrl_withLimitAndEncodedCursor() {
        assertEquals("https://api.mdblist.com/lists/jdoe/top/items?apikey=k1&limit=1000", MdbListListsLogic.itemsUrl(ref("jdoe/top")!!, "k1", null))
        assertEquals("https://api.mdblist.com/lists/42/items?apikey=k1&limit=1000&cursor=a%2Bb%3D%26c",
            MdbListListsLogic.itemsUrl(ref("42")!!, "k1", "a+b=&c"))
        assertNull(MdbListListsLogic.itemsUrl(ref("42")!!, " ", null))
    }

    // ---- Info and items parser ----

    @Test
    fun infoName_readsNameOrSlug() {
        assertEquals("Top Horror", MdbListListsLogic.parseInfoName("""{"id":1,"name":" Top Horror ","slug":"top-horror"}"""))
        assertEquals("top-horror", MdbListListsLogic.parseInfoName("""{"id":1,"name":"","slug":"top-horror"}"""))
        assertNull(MdbListListsLogic.parseInfoName("""{"error":"not found"}"""))
        assertNull(MdbListListsLogic.parseInfoName("<html>"))
    }

    private val page = """
        {"movies":[{"title":"Alien","release_year":1979,"mediatype":"movie","imdb_id":"tt0078748"},
                   {"title":" ","release_year":2000},
                   {"title":"The Thing","release_year":0,"mediatype":"movie"}],
         "shows":[{"title":"Twin Peaks","release_year":1990,"mediatype":"show"}],
         "pagination":{"has_more":true,"next_cursor":"abc"}}
    """.trimIndent()

    @Test
    fun items_toRows_moviesThenShows() {
        val p = MdbListListsLogic.parseItems(page)
        assertNotNull(p)
        assertEquals(listOf("Alien", "The Thing", "Twin Peaks"), p!!.rows.map { it.title })
        assertEquals(listOf(1979, null, 1990), p.rows.map { it.year })
        assertEquals(listOf(false, false, true), p.rows.map { it.series })
        assertEquals("abc", p.nextCursor)
    }

    @Test
    fun items_cursorAtTopLevel_andEndOfPaging() {
        assertEquals("t1", MdbListListsLogic.parseItems("""{"movies":[],"next_cursor":"t1"}""")!!.nextCursor)
        assertNull(MdbListListsLogic.parseItems("""{"movies":[],"pagination":{"has_more":false,"next_cursor":"x"}}""")!!.nextCursor)
        assertNull(MdbListListsLogic.parseItems("""{"movies":[],"next_cursor":null}""")!!.nextCursor)
        assertNull(MdbListListsLogic.parseItems("""{"movies":[]}""")!!.nextCursor)
        assertNull(MdbListListsLogic.parseItems("not json"))
    }

    @Test
    fun items_matchAgainstPlaylist_inListOrder() {
        val rows = MdbListListsLogic.parseItems(page)!!.rows
        val playlist = listOf(
            Item("s1", Kind.SERIES, "Twin Peaks", 1990, "u1", null, "G"),
            Item("m1", Kind.MOVIE, "Alien", 1979, "u2", null, "G"),
            Item("m2", Kind.MOVIE, "Alien", 1979, "u3", null, "G"),
            Item("m3", Kind.MOVIE, "Other", 2001, "u4", null, "G"),
        )
        val hits = ListImportLogic.hitsChunks(rows, sequenceOf(playlist))
        assertEquals(listOf("m1", "s1"), MdbListListsLogic.hitIds(hits))
    }

    // ---- Storage and limits ----

    @Test
    fun refs_roundTrip_andBadEntriesDropped() {
        val refs = listOf(ref("jdoe/top")!!.copy(name = "Top"), ref("42")!!.copy(name = "Forty-two"))
        assertEquals(refs, MdbListListsLogic.decodeRefs(MdbListListsLogic.encodeRefs(refs)))
        assertEquals(emptyList<MdbListListsLogic.ListRef>(), MdbListListsLogic.decodeRefs(null))
        assertEquals(emptyList<MdbListListsLogic.ListRef>(), MdbListListsLogic.decodeRefs("garbage"))
        val bad = """[{"user":"a b","slug":"x"},{"id":-1},{"user":"ok","slug":"fine","name":"N"},{"user":"ok","slug":"fine"}]"""
        assertEquals(listOf(MdbListListsLogic.ListRef("ok", "fine", null, "N")), MdbListListsLogic.decodeRefs(bad))
    }

    @Test
    fun canAdd_checksInvalidDuplicateAndLimit() {
        val one = listOf(ref("jdoe/top")!!)
        assertEquals(MdbListListsLogic.AddResult.INVALID, MdbListListsLogic.canAdd(one, null))
        assertEquals(MdbListListsLogic.AddResult.DUPLICATE, MdbListListsLogic.canAdd(one, ref("https://mdblist.com/lists/jdoe/top")))
        assertEquals(MdbListListsLogic.AddResult.OK, MdbListListsLogic.canAdd(one, ref("42")))
        val full = (1..MdbListListsLogic.MAX_LISTS).map { ref(it.toString())!! }
        assertEquals(MdbListListsLogic.AddResult.FULL, MdbListListsLogic.canAdd(full, ref("jdoe/other")))
    }

    @Test
    fun categoryTitle_usesNameOrFallback() {
        assertEquals("MDBList · Top Horror", MdbListListsLogic.categoryTitle(ref("jdoe/top")!!.copy(name = "Top Horror")))
        assertEquals("MDBList · top", MdbListListsLogic.categoryTitle(ref("jdoe/top")!!))
        assertEquals("MDBList · 42", MdbListListsLogic.categoryTitle(ref("42")!!))
    }

    @Test
    fun refresh_onceADay() {
        assertTrue(MdbListListsLogic.refreshDue(10 * day, 0L))
        assertFalse(MdbListListsLogic.refreshDue(10 * day, 10 * day - 1))
        assertTrue(MdbListListsLogic.refreshDue(10 * day, 9 * day))
        assertTrue(MdbListListsLogic.refreshDue(10 * day, 11 * day))
    }
}
