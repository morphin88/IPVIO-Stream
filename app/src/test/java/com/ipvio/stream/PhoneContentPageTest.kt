package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneContentPageTest {

    private val t: (String, String) -> String = { _, en -> en }

    @Test
    fun jsonStringEscapesWhatCouldBreakTheScript() {
        assertEquals("\"a\\\"b\\\\c\"", PhoneContentPage.jsonString("a\"b\\c"))
        val s = PhoneContentPage.jsonString("</script><b>&")
        assertFalse(s.contains("<"))
        assertFalse(s.contains(">"))
        assertFalse(s.contains("&"))
        assertEquals("\"\\u2028\"", PhoneContentPage.jsonString("\u2028"))
    }

    @Test
    fun dataJsonCarriesNamesCountsLanguagesAndKeep() {
        val j = PhoneContentPage.dataJson(listOf("DE | Kinder", "FR"), listOf(10, -1), listOf("de", LangTagLogic.UNKNOWN), setOf(1, 0))
        assertEquals("{\"n\":[\"DE | Kinder\",\"FR\"],\"c\":[10,0],\"l\":[\"DE\",\"\"],\"k\":[0,1]}", j)
    }

    @Test
    fun pageHoldsTheDataTheCodeAndOneDoneButton() {
        val p = PhoneContentPage.page("en", t, "1234", listOf("A", "B"), listOf(1, 2), listOf("de", "en"), setOf(0))
        assertTrue(p.contains("\"n\":[\"A\",\"B\"]"))
        assertTrue(p.contains("CODE=\"1234\""))
        assertEquals(1, Regex("id=\"done\"").findAll(p).count())
        assertFalse(p.contains("__DATA__"))
        assertFalse(p.contains("__TEXTS__"))
        assertFalse(p.contains("__CODE__"))
    }

    @Test
    fun hostileNameCannotCloseTheScript() {
        val p = PhoneContentPage.page("en", t, "1234", listOf("</script><img src=x onerror=alert(1)>"), listOf(1), listOf("de"), emptySet())
        assertFalse(p.contains("<img"))
        assertEquals(1, Regex("</script>").findAll(p).count())
    }

    @Test
    fun codePageAsksForTheCode() {
        val p = PhoneContentPage.codePage("en", t)
        assertTrue(p.contains("action=\"/choose\""))
        assertTrue(p.contains("name=\"code\""))
    }
}
