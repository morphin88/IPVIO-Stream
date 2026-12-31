package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** T-718 (#612): the channel menu lists the qualities of a channel from the whole channel list. */
class LiveBundleMenuTest {
    private fun ch(title: String, group: String = "SPORTS", lang: String = "en", src: Int = 0) =
        Item(title + "@" + group, Kind.LIVE, title, null, "http://x/$group/$title", null, group, lang = lang, src = src)
    private val id: (Item) -> String = { it.id }
    private fun titles(l: List<Item>) = l.map { it.title }

    /** What the channel list does: the row and its variants inside one category. */
    private fun here(all: List<Item>, group: String, me: Item) = LiveBundleLogic.bundle(all.filter { it.group == group }).variants[me.id].orEmpty()

    @Test fun variantsOfOtherCategoriesAndPlaylistsAreAddedBestFirst() {
        val me = ch("ESPN HD")
        val all = listOf(me, ch("ESPN SD", "NEWS"), ch("ESPN 4K", "UHD"), ch("ESPN FHD", "MORE", src = 1), ch("CNN HD", "NEWS"))
        assertEquals(listOf("ESPN 4K", "ESPN FHD", "ESPN HD", "ESPN SD"), titles(LiveBundleLogic.menuQualities(me, here(all, "SPORTS", me), all)))
    }

    @Test fun variantsOfTheOpenCategoryAreNotListedTwice() {
        val me = ch("ESPN 4K")
        val all = listOf(ch("ESPN HD"), me, ch("ESPN FHD", "NEWS"))
        assertEquals(listOf("ESPN 4K", "ESPN FHD", "ESPN HD"), titles(LiveBundleLogic.menuQualities(me, here(all, "SPORTS", me), all)))
    }

    @Test fun anotherCountryOrLanguageIsNotAdded() {
        val me = ch("US: ESPN HD", "US | SPORTS")
        val all = listOf(me, ch("UK: ESPN 4K", "UK | SPORTS"), ch("ESPN 4K", "LATINO", lang = "es"), ch("US: ESPN FHD", "US | UHD"))
        assertEquals(listOf("US: ESPN FHD", "US: ESPN HD"), titles(LiveBundleLogic.menuQualities(me, emptyList(), all)))
    }

    @Test fun aChannelWithoutVariantsStaysAlone() {
        val me = ch("CNN HD")
        assertEquals(listOf(me), LiveBundleLogic.menuQualities(me, emptyList(), listOf(me, ch("ESPN 4K", "UHD"), ch("CNN International HD", "NEWS"))))
    }

    @Test fun hiddenCategoriesAddNothing() {
        val me = ch("ESPN HD")
        val all = listOf(me, ch("ESPN 4K", "HIDDEN"), ch("ESPN SD", "NEWS"))
        assertEquals(listOf("ESPN HD", "ESPN SD"), titles(LiveBundleLogic.menuQualities(me, emptyList(), all, setOf("HIDDEN"))))
    }

    @Test fun whatTheCategoryAlreadyShowsStaysAlsoInAHiddenCategory() {
        // "All channels" holds hidden categories too: the entries it lists today are not taken away
        val me = ch("ESPN 4K", "HIDDEN")
        val other = ch("ESPN HD")
        assertEquals(listOf(me, other), LiveBundleLogic.menuQualities(me, listOf(me, other), listOf(me, other), setOf("HIDDEN")))
    }

    @Test fun aChannelThatIsNotInTheVisibleListKeepsItsOwnEntries() {
        // a private category: its channels are not in the list of visible channels
        val me = ch("ESPN HD", "PRIVATE")
        assertEquals(listOf("ESPN 4K", "ESPN HD"), titles(LiveBundleLogic.menuQualities(me, emptyList(), listOf(ch("ESPN 4K", "UHD")))))
    }

    @Test fun ofTwoEquallyGoodOnesTheOpenCategoryStaysInFront() {
        val me = ch("ESPN HD")
        val all = listOf(ch("ESPN HD", "NEWS"), me)
        assertEquals(listOf(me.id, "ESPN HD@NEWS"), LiveBundleLogic.menuQualities(me, emptyList(), all).map(id))
    }

    @Test fun theListItselfIsNotChanged() {
        val all = listOf(ch("ESPN HD"), ch("CNN", "NEWS"), ch("ESPN 4K", "UHD"))
        val rows = LiveBundleLogic.bundle(all.filter { it.group == "SPORTS" })
        LiveBundleLogic.menuQualities(rows.list[0], emptyList(), all)
        assertEquals(listOf("ESPN HD"), titles(rows.list))
        assertEquals(emptyMap<String, List<Item>>(), rows.variants)
    }

    @Test fun aVariantFromAnotherCategoryTakesTheRowsPlaceForZapping() {
        val row = ch("ESPN HD")
        val list = listOf(ch("ABC"), row, ch("CBS"))
        val picked = ch("ESPN 4K", "UHD")
        assertEquals(listOf("ABC", "ESPN 4K", "CBS"), titles(LiveBundleLogic.zapList(list, row, picked, emptyList())))
    }

    @Test fun theRowOrAVariantOfTheCategoryLeavesTheZapListAsItIs() {
        val row = ch("ESPN 4K")
        val own = ch("ESPN HD")
        val list = listOf(ch("ABC"), row)
        assertSame(list, LiveBundleLogic.zapList(list, row, row, listOf(row, own)))
        assertSame(list, LiveBundleLogic.zapList(list, row, own, listOf(row, own)))
        assertSame(list, LiveBundleLogic.zapList(list, row, list[0], emptyList()))
    }

    @Test fun theWayBackEndsOnTheRowTheVariantWasChosenOn() {
        val rows = listOf(ch("ABC"), ch("ESPN HD"))
        val picked = "ESPN 4K@UHD" to "ESPN HD@SPORTS"
        assertEquals(1, LiveListLogic.rowBack(rows, emptyMap(), picked.first, picked, id))
        // zapped on to another channel: that one counts
        assertEquals(0, LiveListLogic.rowBack(rows, emptyMap(), "ABC@SPORTS", picked, id))
        assertEquals(-1, LiveListLogic.rowBack(rows, emptyMap(), "CNN@NEWS", picked, id))
        assertEquals(-1, LiveListLogic.rowBack(rows, emptyMap(), picked.first, null, id))
    }

    @Test fun theWayBackFindsTheRowWhenAnotherQualityStandsForItMeanwhile() {
        val sd = ch("ESPN SD")
        val best = ch("ESPN FHD")
        val b = LiveBundleLogic.bundle(listOf(ch("ABC"), sd, best))
        assertEquals(1, LiveListLogic.rowBack(b.list, b.variants, "ESPN 4K@UHD", "ESPN 4K@UHD" to sd.id, id))
    }
}
