package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-535: channels of different countries are not qualities of one channel. */
class LiveBundleCountryTest {
    private fun ch(title: String, group: String = "SPORTS", lang: String = "en") = Item(title + "@" + group, Kind.LIVE, title, null, "http://x/$title", null, group, lang = lang)
    private fun rows(vararg c: Item) = LiveBundleLogic.bundle(c.toList()).let { r -> r.list.map { r.variants[it.id]?.map { v -> v.title } ?: listOf(it.title) } }

    @Test fun ukAndUsStayApartWithTheirQualities() {
        assertEquals(
            listOf(listOf("UK: ESPN 4K", "UK: ESPN HD"), listOf("US: ESPN FHD", "US: ESPN HD")),
            rows(ch("UK: ESPN HD"), ch("US: ESPN HD"), ch("UK: ESPN 4K"), ch("US: ESPN FHD"))
        )
    }

    @Test fun countriesWithoutAKnownLanguageStayApart() {
        assertEquals(2, rows(ch("CA: ESPN HD", lang = "?"), ch("AU: ESPN HD", lang = "?")).size)
    }

    @Test fun theCategoryNamesTheCountryWhenTheChannelDoesNot() {
        assertEquals(2, rows(ch("FOX NEWS HD", "ENGLISH | USA"), ch("FOX NEWS", "ENGLISH | UK")).size)
        assertEquals(2, rows(ch("FOX NEWS HD", "US | NEWS"), ch("FOX NEWS", "UK | NEWS")).size)
    }

    @Test fun regionsInTheNameStayApart() {
        assertEquals(3, rows(ch("US: HBO HD"), ch("US: HBO WEST HD"), ch("US: HBO PACIFIC HD")).size)
    }

    @Test fun oneCountryAndUntaggedStillBundle() {
        assertEquals(listOf(listOf("DE: RTL FHD", "RTL HD", "RTL")), rows(ch("RTL HD", lang = "de"), ch("DE: RTL FHD", lang = "de"), ch("RTL", lang = "de")))
        assertEquals(1, rows(ch("UK: SKY HD", "UK | SPORTS"), ch("GB: SKY 4K", "ENGLISH | UK")).size)
    }

    @Test fun untaggedStandsAloneBetweenTwoCountries() {
        assertEquals(3, rows(ch("ESPN HD"), ch("UK: ESPN HD"), ch("US: ESPN HD")).size)
    }

    @Test fun thePlayerOffersOnlyQualitiesOfTheSameCountry() {
        val us = ch("US: ESPN HD")
        val all = listOf(ch("UK: ESPN 4K"), us, ch("US: ESPN 4K"), ch("ESPN HD", lang = "es"))
        assertEquals(listOf("US: ESPN 4K", "US: ESPN HD"), LiveBundleLogic.qualities(us, all).map { it.title })
        assertEquals(listOf("4K"), LiveBundleLogic.qualities(ch("4K"), all).map { it.title })
    }

    @Test fun onlyTagsCountAsTheCountryOfATitle() {
        assertEquals("US", CountryTagLogic.ofTitle("US: ESPN"))
        assertEquals("UK", CountryTagLogic.ofTitle("|UK| SKY"))
        assertEquals("CA", CountryTagLogic.ofTitle("ESPN (CA)"))
        assertNull(CountryTagLogic.ofTitle("ESPN HD"))
        assertNull(CountryTagLogic.ofTitle("Canada Today"))
        assertNull(CountryTagLogic.ofTitle("NBA | CHICAGO BULLS"))
    }
}
