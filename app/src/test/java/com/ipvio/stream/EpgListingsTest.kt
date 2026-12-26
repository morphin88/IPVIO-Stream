package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-566: the programme table of an Xtream server; a broken entry costs only itself. */
class EpgListingsTest {
    private val now = System.currentTimeMillis() / 1000
    private fun show(from: Long) = """{"title":"","start_timestamp":"${now + from}","stop_timestamp":"${now + from + 600}"}"""

    @Test fun entriesOfTheWrongTypeAreSkipped() {
        val body = """{"epg_listings":[${show(600)},null,"text",7,[],${show(0)}]}"""
        assertEquals(listOf(now, now + 600), Epg.parseListings(body).map { it.start })
    }

    @Test fun anAnswerWithoutAListIsEmpty() {
        assertEquals(emptyList<EpgEntry>(), Epg.parseListings("""{"epg_listings":{}}"""))
        assertEquals(emptyList<EpgEntry>(), Epg.parseListings("<html>"))
    }
}
