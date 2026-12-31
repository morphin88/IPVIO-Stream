package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-703 (#619, B-1113): matching of channel logos. */
class LogoLogicTest {
    private val index = LogoLogic.Index(listOf(
        LogoLogic.Entry("DasErste.de", "de", "https://x/erste.png", listOf("Das Erste", "ARD")),
        LogoLogic.Entry("Sport1.de", "de", "https://x/s1de.png", listOf("Sport1")),
        LogoLogic.Entry("Sport1.nl", "nl", "https://x/s1nl.png", listOf("Sport1")),
        LogoLogic.Entry("BBCOne.uk", "gb", "https://x/bbc.png", listOf("BBC One")),
        LogoLogic.Entry("CanalPlus.fr", "fr", "https://x/canal.png", listOf("Canal+"))
    ))

    @Test fun guideIdFirst() {
        assertEquals("https://x/erste.png", index.find("daserste.de", "whatever"))
        assertEquals("https://x/bbc.png", index.find("BBCOne.uk@SD", "x"))
    }

    @Test fun cleanedNameAndCountry() {
        assertEquals("https://x/erste.png", index.find(null, "DE: Das Erste FHD"))
        assertEquals("https://x/s1de.png", index.find(null, "DE | Sport1 HD"))
        assertEquals("https://x/s1nl.png", index.find(null, "[NL] Sport1"))
        assertEquals("https://x/bbc.png", index.find("", "UK: BBC One (backup)"))
        assertEquals("https://x/canal.png", index.find(null, "FR - Canal+ 4K"))
    }

    @Test fun noLogoIsBetterThanAWrongOne() {
        assertNull(index.find(null, "Sport1"))
        assertNull(index.find(null, "US: BBC One"))
        assertNull(index.find(null, "Das Zweite"))
        assertNull(index.find("unknown.de", "HD"))
    }

    @Test fun choosesAPictureTheAppCanDraw() {
        fun l(url: String, inUse: Boolean, width: Int, format: String = "PNG") = LogoLogic.Logo(url, inUse, format, width)
        val best = LogoLogic.choose(listOf(
            l("https://a.svg", true, 500, "SVG"), l("https://old.png", false, 500), l("https://big.png", true, 4000),
            l("https://fit.png", true, 512), l("ftp://no", true, 500)
        ))
        assertEquals("https://fit.png", best?.url)
        assertNull(LogoLogic.choose(listOf(l("https://a.svg", true, 1, "SVG"))))
    }

    @Test fun whichLogoShows() {
        val known = { "known" }
        assertEquals("own", LogoLogic.pick(LogoLogic.ALL, "own", "list", known))
        assertEquals("list", LogoLogic.pick(LogoLogic.OFF, null, "list", known))
        assertNull(LogoLogic.pick(LogoLogic.OFF, null, null, known))
        assertEquals("list", LogoLogic.pick(LogoLogic.MISSING, null, "list", known))
        assertEquals("known", LogoLogic.pick(LogoLogic.MISSING, null, "", known))
        assertEquals("known", LogoLogic.pick(LogoLogic.ALL, null, "list", known))
        assertEquals("list", LogoLogic.pick(LogoLogic.ALL, null, "list") { null })
    }

    @Test fun storedForms() {
        val e = LogoLogic.Entry("a.de", "de", "https://x/a.png", listOf("A", "B"))
        assertEquals(LogoLogic.encodeIndex(e), LogoLogic.encodeIndex(LogoLogic.decodeIndex(LogoLogic.encodeIndex(e))!!))
        val own = mapOf("id1" to "https://x/own.png")
        assertEquals(own, LogoLogic.decodeOwn(LogoLogic.encodeOwn(own) + "\nbad\tfile:///x\nalso bad"))
    }
}
