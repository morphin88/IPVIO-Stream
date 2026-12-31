package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-704 (#618, B-1114): public guides that fill gaps. */
class PublicGuideLogicTest {
    private val html = """<a href="epg_ripper_UK1.xml.gz">epg_ripper_UK1.xml.gz</a> <a href="epg_ripper_US2.xml.gz">x</a>
        <a href="epg_ripper_US_SPORTS1.xml.gz">x</a> <a href="epg_ripper_DE1.xml.gz">x</a> <a href="epg_ripper_DE1.txt">x</a>
        <a href="epg_ripper_ALL_SOURCES1.xml.gz">x</a>"""

    @Test fun countriesAndFilesFromTheListing() {
        val l = PublicGuideLogic.parseListing(html)
        assertEquals(listOf("DE", "UK", "US"), l.keys.toList())
        assertEquals(listOf(PublicGuideLogic.BASE + "epg_ripper_DE1.xml.gz", PublicGuideLogic.BASE + "epg_ripper_UK1.xml.gz"),
            PublicGuideLogic.urls(l, listOf("DE", "UK", "XX")))
        assertEquals("GB", PublicGuideLogic.iso("UK"))
    }

    @Test fun atMostThreeCountries() {
        assertEquals(listOf("DE"), PublicGuideLogic.toggle(emptyList(), "DE"))
        assertEquals(emptyList<String>(), PublicGuideLogic.toggle(listOf("DE"), "DE"))
        val three = listOf("DE", "UK", "US")
        assertEquals(three, PublicGuideLogic.toggle(three, "FR"))
    }

    @Test fun theProvidersAndOwnGuideAlwaysWin() {
        val have = mapOf("a" to listOf<Any>("show"), "other" to listOf<Any>("show"), "p" to listOf<Any>("show"))
        assertFalse(PublicGuideLogic.mayFill("a", have, emptyMap(), emptySet()))
        assertTrue(PublicGuideLogic.mayFill("b", have, emptyMap(), emptySet()))
        // the channel already has its programmes under a matched ID
        assertFalse(PublicGuideLogic.mayFill("b", have, mapOf("b" to "other"), emptySet()))
        assertTrue(PublicGuideLogic.mayFill("b", have, mapOf("b" to "none"), emptySet()))
        // a second public file may add to what the first one filled
        assertTrue(PublicGuideLogic.mayFill("p", have, emptyMap(), setOf("p")))
    }
}
