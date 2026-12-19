package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-243 (issue #220): titles per provider category, the same title in another category is not dropped (pure, no Android). */
class CategoryTitlesLogicTest {
    private data class E(val group: String, val title: String, val lang: String = "en")

    private val byTitle: (E) -> String = { it.title + "|" + it.lang }
    private val byGroup: (E) -> String = { it.group }

    @Test fun sameTitleInTwoCategories_isKeptInBoth() {
        val list = listOf(E("FR Movies", "Dune"), E("4K", "Dune"))
        assertEquals(list, CategoryTitlesLogic.firstPerKeyInGroup(list, byGroup, byTitle))
    }

    @Test fun duplicateInsideOneCategory_keepsTheFirst() {
        val first = E("4K", "Dune")
        val list = listOf(first, E("4K", "Dune"), E("4K", "Heat"))
        assertEquals(listOf(first, E("4K", "Heat")), CategoryTitlesLogic.firstPerKeyInGroup(list, byGroup, byTitle))
    }

    @Test fun sameTitleInOtherLanguage_isKept() {
        val list = listOf(E("4K", "Dune", "en"), E("4K", "Dune", "de"))
        assertEquals(2, CategoryTitlesLogic.firstPerKeyInGroup(list, byGroup, byTitle).size)
    }

    /**
     * Issue #220 case: "FR Movies" has three titles, the 4K category has five titles, three of them also in "FR Movies".
     * The old rule over the whole playlist keeps only the two new titles in the 4K category; the per-category rule keeps all five.
     */
    @Test fun issueCase_oldRuleLosesTitlesOfTheLaterCategory_perCategoryRuleKeepsThem() {
        val fr = listOf("A", "B", "C").map { E("FR Movies", it) }
        val fourK = listOf("A", "B", "C", "D", "E").map { E("4K", it) }
        val all = fr + fourK

        val oldRule = PlaylistLogic.firstPerKey(all) { it.title + "|" + it.lang }
        assertEquals(2, oldRule.count { it.group == "4K" })

        val perCategory = CategoryTitlesLogic.firstPerKeyInGroup(all, byGroup, byTitle)
        assertEquals(5, perCategory.count { it.group == "4K" })
        assertEquals(3, perCategory.count { it.group == "FR Movies" })
    }

    @Test fun orderOfTheRemainingEntriesIsKept() {
        val list = listOf(E("B", "x"), E("A", "y"), E("B", "x"), E("A", "z"))
        assertEquals(
            listOf(E("B", "x"), E("A", "y"), E("A", "z")),
            CategoryTitlesLogic.firstPerKeyInGroup(list, byGroup, byTitle)
        )
    }

    @Test fun emptyList_staysEmpty() {
        assertEquals(emptyList<E>(), CategoryTitlesLogic.firstPerKeyInGroup(emptyList<E>(), byGroup, byTitle))
    }

    // ---- database rows (option B): row number, category, merge group, language

    @Test fun rows_sameTitleInTwoCategories_keptInBoth() {
        // rows 1 and 2 are "FR" and "4K" of one title; row 3 is a second title in 4K
        val keep = CategoryTitlesLogic.keepFirstPerLanguage(
            rowid = intArrayOf(1, 2, 3), grp = intArrayOf(10, 20, 20), mkid = intArrayOf(7, 7, 8), lid = intArrayOf(1, 1, 1), n = 3)
        assertEquals(listOf(true, true, true), keep.toList())
    }

    @Test fun rows_duplicateInsideCategory_keepsLowestRowNumber() {
        // 4K has the title twice (HD row 5, 4K row 9) and once in English + German
        val keep = CategoryTitlesLogic.keepFirstPerLanguage(
            rowid = intArrayOf(9, 5, 4), grp = intArrayOf(20, 20, 20), mkid = intArrayOf(7, 7, 7), lid = intArrayOf(1, 1, 2), n = 3)
        assertEquals(listOf(false, true, true), keep.toList())
    }

    @Test fun rows_withoutCategoryNumbers_isOneCategory() {
        val keep = CategoryTitlesLogic.keepFirstPerLanguage(
            rowid = intArrayOf(1, 2), grp = null, mkid = intArrayOf(7, 7), lid = intArrayOf(1, 1), n = 2)
        assertEquals(listOf(true, false), keep.toList())
    }

    @Test fun rows_onlyTheFirstNRowsAreRead() {
        val keep = CategoryTitlesLogic.keepFirstPerLanguage(
            rowid = intArrayOf(1, 2, 3), grp = intArrayOf(1, 1, 1), mkid = intArrayOf(7, 7, 7), lid = intArrayOf(1, 1, 1), n = 2)
        assertEquals(2, keep.size)
        assertEquals(listOf(true, false), keep.toList())
    }
}
