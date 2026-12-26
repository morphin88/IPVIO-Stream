package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-553: language filter and language choices of a title list, with and without the index of the language versions. */
class BrowseLangLogicTest {
    @Test fun choicesAreCountedAgainOnlyWhenTheIndexArrives() {
        assertFalse(BrowseLangLogic.keepChoices(countedWithIndex = false, indexReady = true))
        assertTrue(BrowseLangLogic.keepChoices(countedWithIndex = false, indexReady = false))
        assertTrue(BrowseLangLogic.keepChoices(countedWithIndex = true, indexReady = true))
        // a reload took the index away: the choices stay
        assertTrue(BrowseLangLogic.keepChoices(countedWithIndex = true, indexReady = false))
    }

    /** Why the list needs the index first: the shown version of every title is German, half of them exist in English too. */
    @Test fun aLanguageFilterFindsTheOtherVersionsOnlyWithTheIndex() {
        val de = (1..2_000).map { Item("de:$it", Kind.MOVIE, "Title $it", 2000, "http://x/$it", null, "Drama", lang = "DE") }
        val en = de.filterIndexed { i, _ -> i % 2 == 0 }.map { it.copy(id = "en" + it.id.drop(2), lang = "EN") }
        val index = LangMergeLogic.versions(de + en, { it.mk }, { it.lang })
        val keep = BrowseFilterLogic.keep(0.0, "0-0", null, null, "EN") { null }
        fun shown(versions: Map<String, List<Item>>) =
            de.map { i -> versions[LangMergeLogic.normKey(i.mk)]?.firstOrNull { it.lang == "EN" } ?: i }.filter(keep)
        assertEquals(0, shown(emptyMap()).size)
        assertEquals(en.map { it.id }, shown(index).map { it.id })
    }
}
