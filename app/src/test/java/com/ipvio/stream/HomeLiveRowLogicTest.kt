package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-633: a channel stands once in the "Live TV" row of the start page. */
class HomeLiveRowLogicTest {
    private fun ch(id: String, title: String, lang: String = "en") = Item(id, Kind.LIVE, title, null, "http://x/$id", null, "News", lang = lang)
    private val hd = ch("hd", "News One HD"); private val fhd = ch("fhd", "News One FHD"); private val uhd = ch("uhd", "News One 4K")
    private val other = ch("o", "Sport Two HD")

    private fun own(vararg l: Item, on: Boolean = true) = HomeLiveRowLogic.own(l.toList(), on).map { it.id }

    @Test fun theQualitiesOfOneChannelAreOneCard() = assertEquals(listOf("hd", "o"), own(hd, other, fhd, uhd))

    @Test fun theFavouriteStaysTheOneThatOpens() = assertEquals(listOf("fhd"), own(fhd, uhd, hd))

    @Test fun withTheSettingOffEverythingStays() = assertEquals(listOf("hd", "o", "fhd"), own(hd, other, fhd, hd, on = false))

    @Test fun twoCountriesStayTwoCards() = assertEquals(listOf("uk", "us"), own(ch("uk", "UK: Channel HD"), ch("us", "US: Channel FHD")))

    @Test fun withoutFavouritesTheBestVersionIsShown() = assertEquals(listOf("uhd", "o"), HomeLiveRowLogic.first(listOf(hd, uhd, other), true).map { it.id })

    @Test fun groupedChannelsMakeRoomForOthers() {
        val live = (1..40).map { ch("c$it", "Channel ${(it + 1) / 2}x ${if (it % 2 == 0) "HD" else "FHD"}") }
        assertEquals(20, HomeLiveRowLogic.first(live, true).size)
        assertEquals((1..20).map { "c$it" }, HomeLiveRowLogic.first(live, false).map { it.id })
    }

    @Test fun aGenreRowIsGroupedBeforeItIsCut() {
        val live = (0 until 120).map { ch("c$it", "Channel ${it / 3}x " + listOf("HD", "FHD", "4K")[it % 3]) }
        val row = HomeLiveRowLogic.genre(live, true)
        assertEquals((0 until 40).map { "c${it * 3 + 2}" }, row.map { it.id })   // 40 different channels, each as 4K
        assertEquals((0 until 40).map { "c$it" }, HomeLiveRowLogic.genre(live, false).map { it.id })
    }

    @Test fun regionsStayApartInAGenreRow() =
        assertEquals(listOf("uk", "us"), HomeLiveRowLogic.genre(listOf(ch("uk", "UK: Channel HD"), ch("us", "US: Channel FHD")), true).map { it.id })
}
