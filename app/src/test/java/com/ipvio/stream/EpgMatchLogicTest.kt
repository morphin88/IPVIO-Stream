package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-067: guide channels for playlist channels with a missing or slightly different tvg-id. */
class EpgMatchLogicTest {
    private fun ch(id: String, name: String, tvg: String? = null, lang: String? = null) = EpgMatchLogic.Channel(id, name, tvg, lang)

    @Test fun namesCompareWithoutTagsAndQuality() {
        assertEquals(EpgMatchLogic.normName("Das Erste"), EpgMatchLogic.normName("DE: Das Erste HD"))
        assertEquals(EpgMatchLogic.normName("ZDF"), EpgMatchLogic.normName("|DE| ZDF FHD"))
        assertEquals("prosieben", EpgMatchLogic.normName("ProSieben"))
        // a time-shift channel is another channel
        assertTrue(EpgMatchLogic.normName("RTL +1") != EpgMatchLogic.normName("RTL"))
        // "RTL - Television" keeps its name (RTL is no language)
        assertEquals("rtltelevision", EpgMatchLogic.normName("RTL - Television"))
    }

    @Test fun idsCompareWithoutCountryAndVariant() {
        assertEquals("daserste", EpgMatchLogic.normId("DasErste.de"))
        assertEquals("daserste", EpgMatchLogic.normId("daserste.de@HD"))
        assertEquals("de", EpgMatchLogic.idCountry("ard.de@SD"))
        assertNull(EpgMatchLogic.idCountry("ard"))
    }

    @Test fun matchesBySimilarIdThenByName() {
        val guide = mapOf("daserste.de@HD" to listOf("Das Erste"), "zdf.de" to listOf("ZDF"), "rtl.de" to listOf("RTL"))
        val r = EpgMatchLogic.match(
            listOf(
                ch("1", "DE: Das Erste HD", "DasErste.de"),   // similar ID
                ch("2", "ZDF FHD"),                            // no ID: by name
                ch("3", "RTL", "rtl.de"),                      // exact: untouched
                ch("4", "Unknown channel")
            ),
            guide
        )
        assertEquals("daserste.de@hd", r.redirect["daserste.de"])
        assertEquals("zdf.de", r.byItem["2"])
        assertNull(r.redirect["rtl.de"])
        assertNull(r.byItem["4"])
    }

    @Test fun ambiguousNameNeedsAFittingCountry() {
        val guide = mapOf("skysport1.de" to listOf("Sky Sport 1"), "skysport1.uk" to listOf("Sky Sport 1"))
        val r = EpgMatchLogic.match(listOf(ch("a", "DE: Sky Sport 1", lang = "de"), ch("b", "Sky Sport 1", lang = "?")), guide)
        assertEquals("skysport1.de", r.byItem["a"])
        // no language: no program rather than a wrong one
        assertNull(r.byItem["b"])
    }

    @Test fun alreadyMatchedChannelsAreLeftAlone() {
        val r = EpgMatchLogic.match(listOf(ch("2", "ZDF")), mapOf("zdf.de" to listOf("ZDF")), done = setOf("2"))
        assertTrue(r.byItem.isEmpty())
    }

    /** T-315 (PR #376): exact and near-ID matches build no display-name index. */
    @Test fun matchingIdsDoesNotReadGuideDisplayNames() {
        val unusedNames = object : AbstractList<String>() {
            override val size: Int get() = error("ID matches need no display names")
            override fun get(index: Int): String = error("ID matches need no display names")
        }
        val result = EpgMatchLogic.match(
            listOf(ch("exact", "Exact", "EXACT.uk"), ch("variant", "Variant", "variant.uk")),
            mapOf("exact.uk" to unusedNames, "Variant.uk@HD" to unusedNames)
        )
        assertEquals(mapOf("variant.uk" to "variant.uk@hd"), result.redirect)
        assertTrue(result.byItem.isEmpty())
    }

    // ---- T-237: decorated channel names reach the key of the plain guide name

    @Test fun superscriptQualityLettersAreFolded() {
        val plain = EpgMatchLogic.normName("DAZN 1")
        assertEquals("dazn1", plain)
        assertEquals(plain, EpgMatchLogic.normName("DAZN 1 \u1D34\u1D30"))
        assertEquals(EpgMatchLogic.normName("Sky Sport 1"), EpgMatchLogic.normName("Sky Sport 1 \u1D41\u1D34\u1D30"))
        assertEquals(EpgMatchLogic.normName("Eurosport 1"), EpgMatchLogic.normName("Eurosport 1 \u2074\u1D37"))
        assertEquals("dazn1", EpgMatchLogic.normName("\uFF24\uFF21\uFF3A\uFF2E 1"))
    }

    @Test fun trailingCountryTagIsDropped() {
        val plain = EpgMatchLogic.normName("DAZN 1")
        for (n in listOf("DAZN 1 (DE)", "DAZN 1 [DE]", "DAZN 1 | DE", "DAZN 1|DE", "DAZN 1 - DE", "DAZN 1 HD (DE)", "DAZN 1 (DE) HD", "DAZN 1 \u1D34\u1D30 (DE)"))
            assertEquals(n, plain, EpgMatchLogic.normName(n))
    }

    @Test fun leadingAndTrailingTagsTogether() {
        assertEquals("dazn1", EpgMatchLogic.normName("\u26BD DE: DAZN 1"))
        assertEquals("dazn1", EpgMatchLogic.normName("\u26BD DE: DAZN 1 (DE)"))
        assertEquals("dazn1", EpgMatchLogic.normName("|DE| DAZN 1 \u1D34\u1D30"))
    }

    @Test fun otherTailsKeepTheirName() {
        assertEquals("daznextra", EpgMatchLogic.normName("DAZN | Extra"))
        assertEquals("sport1", EpgMatchLogic.normName("Sport (1)"))
        assertTrue(EpgMatchLogic.normName("Eurosport 2") != EpgMatchLogic.normName("Eurosport"))
        // English words stay in the name after a dash
        assertEquals("studioit", EpgMatchLogic.normName("Studio - IT"))
        // nothing left of the name: kept as it is
        assertEquals("de", EpgMatchLogic.normName("(DE)"))
        // symbols such as the trademark sign stay out of the key, like before
        assertEquals("disney", EpgMatchLogic.normName("Disney\u2122"))
    }

    @Test fun decoratedNameFindsGuideChannel() {
        val guide = mapOf("dazn1.de" to listOf("DAZN 1"), "skysportbundesliga1.de" to listOf("Sky Sport Bundesliga 1"))
        val r = EpgMatchLogic.match(
            listOf(ch("1", "DAZN 1 \u1D34\u1D30"), ch("2", "DAZN 1 (DE)"), ch("3", "DAZN 1 | DE"), ch("4", "\u26BD DE: DAZN 1"),
                ch("5", "DE: Sky Sport Bundesliga 1 \u1D41\u1D34\u1D30 (DE)")),
            guide
        )
        for (id in listOf("1", "2", "3", "4")) assertEquals(id, "dazn1.de", r.byItem[id])
        assertEquals("skysportbundesliga1.de", r.byItem["5"])
    }

    @Test fun decoratedNameWithTwoCountriesNeedsALanguage() {
        val guide = mapOf("dazn1.de" to listOf("DAZN 1"), "dazn1.es" to listOf("DAZN 1"))
        val r = EpgMatchLogic.match(listOf(ch("a", "DAZN 1 (DE)", lang = "de"), ch("b", "DAZN 1 (DE)")), guide)
        assertEquals("dazn1.de", r.byItem["a"])
        assertNull(r.byItem["b"])
    }
}
