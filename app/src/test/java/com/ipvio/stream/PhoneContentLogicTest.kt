package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneContentLogicTest {

    private val names = listOf("DE | Kinder", "DEUTSCH Filme", "EU - DE News", "FR Sport", "de:Serien", "24/7 Music")

    @Test
    fun parseKeepTakesOnlyNumbersInRange() {
        assertEquals(setOf(0, 3), PhoneContentLogic.parseKeep("0, 3,3,x,-1,99", 6))
        assertEquals(emptySet<Int>(), PhoneContentLogic.parseKeep("", 6))
        assertEquals(emptySet<Int>(), PhoneContentLogic.parseKeep(null, 6))
    }

    @Test
    fun keepAndExcludedAreInverse() {
        val excluded = setOf("FR Sport", "24/7 Music")
        val keep = PhoneContentLogic.keepFromExcluded(names, excluded)
        assertEquals(setOf(0, 1, 2, 4), keep)
        assertEquals(excluded, PhoneContentLogic.excludedFromKeep(names, keep))
    }

    @Test
    fun codeMatchesWholeWordOnly() {
        assertEquals(true, PhoneContentLogic.matchesCode("DE | Kinder", "de"))
        assertEquals(true, PhoneContentLogic.matchesCode("EU - DE News", "DE"))
        assertEquals(true, PhoneContentLogic.matchesCode("de:Serien", "DE"))
        assertEquals(false, PhoneContentLogic.matchesCode("DEUTSCH Filme", "DE"))
        assertEquals(false, PhoneContentLogic.matchesCode("FR Sport", "DE"))
        assertEquals(false, PhoneContentLogic.matchesCode("FR Sport", ""))
    }

    @Test
    fun visibleCombinesSearchAndCode() {
        assertEquals(listOf(0, 1, 2, 3, 4, 5), PhoneContentLogic.visible(names, "", null))
        assertEquals(listOf(0, 2, 4), PhoneContentLogic.visible(names, "", "DE"))
        assertEquals(listOf(2), PhoneContentLogic.visible(names, "news", "DE"))
        assertEquals(listOf(5), PhoneContentLogic.visible(names, "24/7", null))
    }

    @Test
    fun setShownKeepsOrDropsOnlyTheShownCategories() {
        val shown = listOf(0, 2, 4)
        assertEquals(setOf(0, 1, 2, 4), PhoneContentLogic.setShown(setOf(1), shown))
        assertEquals(setOf(1), PhoneContentLogic.setShown(setOf(0, 1, 2), shown, none = true))
    }
}
