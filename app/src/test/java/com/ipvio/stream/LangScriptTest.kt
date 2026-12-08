package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-109a: language from the script of a category name (no code or word found). */
class LangScriptTest {
    @Test fun erkenntArabischKyrillischGriechisch() {
        assertEquals("ar", LangTagLogic.detectScript("قنوات عربية"))
        assertEquals("ru", LangTagLogic.detectScript("Фильмы"))
        assertEquals("el", LangTagLogic.detectScript("Ελληνικά κανάλια"))
        assertEquals("he", LangTagLogic.detectScript("ערוצים"))
        assertEquals("hi", LangTagLogic.detectScript("फ़िल्में"))
        assertEquals("th", LangTagLogic.detectScript("ภาพยนตร์"))
        assertEquals("zh", LangTagLogic.detectScript("电影"))
        assertEquals("ko", LangTagLogic.detectScript("영화"))
        assertEquals("ja", LangTagLogic.detectScript("アニメ"))
    }

    @Test fun brauchtEinenKlarenMehrheitsanteil() {
        // Latin letters are the majority here: no script language
        assertNull(LangTagLogic.detectScript("Movies Фильмы"))
        // Cyrillic is the clear majority
        assertEquals("ru", LangTagLogic.detectScript("Фильмы HD"))
    }

    @Test fun lateinischeOderLeerenNamenBleibenOhneSprache() {
        assertNull(LangTagLogic.detectScript("NETFLIX MOVIES"))
        assertNull(LangTagLogic.detectScript("24/7"))
        assertNull(LangTagLogic.detectScript(""))
    }

    @Test fun ofNutztScriptNurOhneKuerzel() {
        // A code still wins over the script
        assertEquals("de", LangTagLogic.of("DE | فيلم", "x", live = false))
        // No code, no word: the script of the category decides
        assertEquals("ar", LangTagLogic.of("قنوات", "Title", live = true))
        // Latin without any code stays unknown
        assertEquals(LangTagLogic.UNKNOWN, LangTagLogic.of("NETFLIX MOVIES", "Title", live = false))
    }
}
