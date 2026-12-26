package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** T-243 follow-up (issue #220): one title per name and year, year-less entries join the known year (pure, no Android). */
class TitleYearLogicTest {
    private data class E(val title: String, val year: Int?, val lang: String = "en", val id: Int = 0)

    private val keyOf: (E) -> String = { TitleYearLogic.keyFn(listOf(it), { x -> x.title }, { x -> x.year })(it) }

    private fun keysOf(list: List<E>): List<String> =
        TitleYearLogic.keys(list, { it.title }, { it.year }).toList()

    @Test fun sameNameAndYear_isOneTitle() {
        assertEquals(keysOf(listOf(E("Dune", 2021), E("Dune", 2021, "de"))).distinct().size, 1)
    }

    @Test fun yearLessEntry_joinsTheOnlyKnownYearOfItsTitle() {
        val list = listOf(E("Dune", null, "de"), E("Dune", 2021, "en"))
        val k = keysOf(list)
        assertEquals(k[0], k[1])
    }

    @Test fun yearLessEntry_joinsTheYearEvenWhenItComesFirst() {
        val list = listOf(E("Dune", null), E("Dune", 2021), E("Dune", 2021, "de"))
        val k = keysOf(list)
        assertEquals(1, k.distinct().size)
    }

    @Test fun yearZero_countsAsNoYear() {
        val list = listOf(E("Dune", 0, "de"), E("Dune", 2021, "en"))
        val k = keysOf(list)
        assertEquals(k[0], k[1])
    }

    @Test fun yearLessEntry_withoutAnyKnownYear_isOneTitleWithOtherYearLessEntries() {
        val list = listOf(E("Heat", null, "de"), E("Heat", null, "en"))
        val k = keysOf(list)
        assertEquals(1, k.distinct().size)
    }

    /** Remakes with two known, different years stay separate. */
    @Test fun remakesWithTwoKnownYears_stayApart() {
        val list = listOf(E("Dune", 1984), E("Dune", 2021))
        val k = keysOf(list)
        assertNotEquals(k[0], k[1])
    }

    /** A year-less entry of a title with several known years keeps a key of its own, not one of the remakes. */
    @Test fun yearLessEntry_ofARemakeTitle_staysOnItsOwn() {
        val list = listOf(E("Dune", 1984), E("Dune", 2021), E("Dune", null))
        val k = keysOf(list)
        assertNotEquals(k[0], k[2])
        assertNotEquals(k[1], k[2])
    }

    @Test fun normalizedName_ignoresCaseDashesSpacesAndOuterSpaces() {
        val list = listOf(E("Avatar - The Way", 2022), E("  avatar – the  way ", 2022))
        val k = keysOf(list)
        assertEquals(k[0], k[1])
    }

    @Test fun differentName_sameYear_isNotOneTitle() {
        val list = listOf(E("Dune", 2021), E("Dune Part Two", 2021))
        val k = keysOf(list)
        assertNotEquals(k[0], k[1])
    }

    @Test fun keyFn_looksUpEveryEntryOfTheList() {
        val a = E("Dune", null, "de")
        val b = E("Dune", 2021, "en")
        val key = TitleYearLogic.keyFn(listOf(a, b), { it.title }, { it.year })
        assertEquals(key(a), key(b))
    }

    /** T-552: an entry the list does not hold gets the key of its own name and year, not one empty key for all of them. */
    @Test fun keyFn_unknownEntry_getsItsOwnNameAndYear() {
        val key = TitleYearLogic.keyFn(listOf(E("Dune", 2021)), { it.title }, { it.year })
        assertEquals("other|1999", key(E("Other", 1999)))
        assertEquals("heat|0", key(E(" Heat ", null)))
        assertEquals("heat|0", key(E("Heat", 0)))
    }

    /**
     * The movie list path: one entry per title and language, then one entry per title (language preference). The yearless
     * German copy and the 2021 English copy of "Dune" become one card, shown in the preferred language; "Heat" stays.
     */
    @Test fun mergeByTitleYearKey_keepsOneEntryPerTitleInThePreferredLanguage() {
        val list = listOf(E("Dune", null, "de", 1), E("Dune", 2021, "en", 2), E("Heat", 1995, "de", 3))
        val key = TitleYearLogic.keyFn(list, { it.title }, { it.year })
        val first = CategoryTitlesLogic.firstPerKeyInGroup(list, { "" }) { key(it) + "|" + it.lang }
        assertEquals(listOf(1, 2, 3), first.map { it.id })
        assertEquals(listOf(2, 3), LangMergeLogic.merge(first, key, { it.lang }, listOf("en")).map { it.id })
        assertEquals(listOf(1, 3), LangMergeLogic.merge(first, key, { it.lang }, listOf("de")).map { it.id })
    }

    /** Remakes with two known years are separate cards, also after the merge. */
    @Test fun mergeByTitleYearKey_remakesStayTwoCards() {
        val list = listOf(E("Dune", 1984, "en", 1), E("Dune", 2021, "en", 2))
        val key = TitleYearLogic.keyFn(list, { it.title }, { it.year })
        assertEquals(listOf(1, 2), LangMergeLogic.merge(list, key, { it.lang }, listOf("en")).map { it.id })
    }

    @Test fun emptyList_staysEmpty() {
        assertEquals(emptyList<String>(), keysOf(emptyList()))
    }

    @Test fun keyOfSingleEntry_isItsNameAndYear() {
        assertEquals("dune|2021", keyOf(E("Dune", 2021)))
    }
}
