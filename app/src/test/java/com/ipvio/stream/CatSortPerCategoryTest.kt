package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-637: the title sort of a single category, above the default of all categories. */
class CatSortPerCategoryTest {
    private val n = 10
    private val none = CatSortLogic.NOT_SET

    @Test fun categoryWithoutOwnChoiceTakesTheDefault() {
        assertEquals(6, CatSortLogic.forCategory(null, 6, -1, n, true))
        assertEquals(4, CatSortLogic.forCategory(null, none, 4, n, true))
        assertEquals(4, CatSortLogic.forCategory(null, CatSortLogic.FOLLOW, 4, n, true))
        assertEquals(0, CatSortLogic.forCategory(null, none, -1, n, true))
    }

    @Test fun ownChoiceBeatsTheDefault() {
        assertEquals(7, CatSortLogic.forCategory(7, 6, 4, n, true))
        assertEquals(0, CatSortLogic.forCategory(0, 6, 4, n, true))
    }

    @Test fun damagedOwnChoiceFallsBackToTheDefault() {
        assertEquals(6, CatSortLogic.forCategory(99, 6, -1, n, true))
        assertEquals(6, CatSortLogic.forCategory(-1, 6, -1, n, true))
    }

    @Test fun moviesNeverSortByLastModified() {
        assertEquals(0, CatSortLogic.forCategory(9, 6, -1, n, false))
        assertEquals(9, CatSortLogic.forCategory(9, 6, -1, n, true))
    }

    @Test fun equalNamesKeepSeparateChoices() {
        val scopes = listOf(
            CatSortLogic.scope(CatOrder.MOVIE, false, "x"), CatSortLogic.scope(CatOrder.SERIES, false, "x"),
            CatSortLogic.scope(CatOrder.MOVIE, true, "x"), CatSortLogic.scope(CatOrder.SERIES, true, "x"),
            CatSortLogic.scope(null, true, "Anime"), CatSortLogic.scope(null, true, "Kids")
        )
        assertEquals(scopes.size, scopes.map { CatSortLogic.ownKey(it, "Action") }.toSet().size)
    }

    @Test fun choicesSurviveStoring() {
        val own = mapOf(
            CatSortLogic.ownKey(CatOrder.MOVIE, "DE | Action: 4K, \"neu\"") to 6,
            CatSortLogic.ownKey(CatOrder.SERIES, "a\tb") to 0,
            CatSortLogic.ownKey("hub:Anime", "Drama") to 3
        )
        assertEquals(own, CatSortLogic.decodeOwn(CatSortLogic.encodeOwn(own)))
    }

    @Test fun nothingStoredOrDamagedLinesGiveNoChoice() {
        assertEquals(emptyMap<String, Int>(), CatSortLogic.decodeOwn(null))
        assertEquals(emptyMap<String, Int>(), CatSortLogic.decodeOwn(""))
        assertEquals(mapOf(CatSortLogic.ownKey("movie", "B") to 2), CatSortLogic.decodeOwn("x\tmovie\tA\n2\tmovie\tB\n-2\tmovie\tC\n3\tmovie"))
    }

    @Test fun aRenamedCategoryUsesTheDefaultAndTheOldChoiceStays() {
        val own = CatSortLogic.decodeOwn("6\tmovie\tOld name")
        assertNull(own[CatSortLogic.ownKey("movie", "New name")])
        assertEquals(6, own[CatSortLogic.ownKey("movie", "Old name")])
    }

    @Test fun pickingAnotherCategoryTakesItsSortUnlessChangedOnThePage() {
        assertEquals(6, CatSortLogic.afterSwitch(shown = 0, opened = 0, next = 6))
        assertEquals(2, CatSortLogic.afterSwitch(shown = 2, opened = 0, next = 6))
    }

    @Test fun theNewKeyIsRestoredAsText() {
        assertEquals("s", BackupCheckLogic.typeOf("ipvio_cat", "cat_sort_own"))
        assertEquals("s", BackupCheckLogic.typeOf("ipvio_cat_p2", "cat_sort_own"))
        assertEquals("i", BackupCheckLogic.typeOf("ipvio_cat", "cat_sort"))
    }
}
