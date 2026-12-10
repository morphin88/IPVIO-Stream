package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardLayersLogicTest {
    @Test fun otherLanguagesKeepLatinAndSpecial() {
        assertEquals(listOf("latin", "special"), KeyboardLayersLogic.layers("de"))
        assertEquals("latin", KeyboardLayersLogic.initial("en"))
        assertEquals("special", KeyboardLayersLogic.next("de", "latin"))
        assertEquals("latin", KeyboardLayersLogic.next("de", "special"))
    }
    @Test fun arabicStartsWithArabicAndCyclesThroughAllLayers() {
        assertEquals("ar", KeyboardLayersLogic.initial("ar"))
        assertEquals("latin", KeyboardLayersLogic.next("ar", "ar"))
        assertEquals("special", KeyboardLayersLogic.next("ar", "latin"))
        assertEquals("ar", KeyboardLayersLogic.next("ar", "special"))
    }
    @Test fun unknownLayerGivesTheFirstLayer() {
        assertEquals("latin", KeyboardLayersLogic.next("de", "ar"))
    }
    @Test fun arabicRowsHaveNoRepeatedLetterAndCoverTheAlphabet() {
        val all = KeyboardLayersLogic.ARABIC_ROWS.joinToString("")
        assertEquals(all.length, all.toSet().size)
        assertEquals(3, KeyboardLayersLogic.ARABIC_ROWS.size)
        assertTrue(KeyboardLayersLogic.ARABIC_ROWS.all { it.length == 11 })
        for (c in "ابتثجحخدذرزسشصضطظعغفقكلمنهويةىء") assertTrue("missing $c", c in all)
    }
    @Test fun layerKeyLabelsNameTheTargetLayer() {
        assertEquals("ع", KeyboardLayersLogic.keyLabel("ar"))
        assertEquals("abc", KeyboardLayersLogic.keyLabel("latin"))
        assertEquals("äöü", KeyboardLayersLogic.keyLabel("special"))
    }
}
