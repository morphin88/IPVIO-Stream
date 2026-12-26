package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/** T-511: titles found later on a Stalker portal stay in "Continue watching" and the lists after a restart. */
class KeptTitlesTest {
    private val url = "stalker:http://portal.example/c/#mac=00:1A:79:00:00:01"
    private fun movie(n: Int, title: String = "Movie $n") = Item("id$n", Kind.MOVIE, title, 2020, "http://h/$n", null, "EN | MOVIES")
    private fun ids(l: List<Item>) = l.map { it.id }

    @Test fun usedTitle_goesToTheFront_once() {
        val l = KeptTitles.with(KeptTitles.with(KeptTitles.with(emptyList(), movie(1)), movie(2)), movie(1, "New name"))
        assertEquals(listOf("id1", "id2"), ids(l))
        assertEquals("New name", l.first().title)
    }

    @Test fun oldestTitles_leaveWhenFull() =
        assertEquals(listOf("id4", "id3", "id2"), ids((1..4).fold(emptyList<Item>()) { l, n -> KeptTitles.with(l, movie(n), 3) }))

    @Test fun onlyTitlesOfTheActiveProfile_comeBack() =
        assertEquals(listOf("id2"), ids(KeptTitles.wanted(listOf(movie(1), movie(2)), setOf("id2", "other"))))

    @Test fun storedAndRead_isTheSameTitle() {
        val out = ByteArrayOutputStream()
        PlaylistCacheIO.write(out, url, listOf(movie(1), movie(2)), emptyList(), emptyMap())
        val back = PlaylistCacheIO.read(ByteArrayInputStream(out.toByteArray()), url, emptySet())!!.items
        assertEquals(listOf("id1", "id2"), ids(back))
        assertEquals(listOf("http://h/1", "Movie 1", "EN | MOVIES"), back.first().let { listOf(it.url, it.title, it.group) })
    }
}
