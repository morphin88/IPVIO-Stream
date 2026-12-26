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
        val r = EpgMatchLogic.match(listOf(ch("a", "DAZN 1 (DE)", lang = "de"), ch("b", "DAZN 1 (DE)"), ch("c", "DAZN 1")), guide)
        assertEquals("dazn1.de", r.byItem["a"])
        // T-378: the name's own tag "(DE)" names the country (before T-378: no program)
        assertEquals("dazn1.de", r.byItem["b"])
        // no tag and no language: still no program rather than a wrong one
        assertNull(r.byItem["c"])
    }

    // ---- T-378: loose forms, country of the tag, choice among several guide channels

    @Test fun looseNameReadsUnusualTagsAndTechnicalWords() {
        for (n in listOf("DE • DAZN 1 \u1D34\u1D30", "DE \u27BE DAZN 1", "DE DAZN 1 HD", "DAZN 1 DE", "DAZN 1 HD DE", "DE: DAZN 1 HD (BACKUP)",
            "DE: DAZN 1 50FPS", "DE: DAZN 1 HEVC", "DAZN 01"))
            assertEquals(n, "dazn1", EpgMatchLogic.looseName(n))
        assertEquals("sport1plus", EpgMatchLogic.looseName("DE: SPORT1+ HD"))
        assertEquals("eurosport1", EpgMatchLogic.looseName("Eurosport 1 Deutschland"))
        // a bare tag counts only in upper case; codes at the end stay with ends = 0 (display names of the guide)
        assertEquals("dekampioenen", EpgMatchLogic.looseName("De Kampioenen"))
        assertEquals("skysportsusa", EpgMatchLogic.looseName("Sky Sports USA", ends = 0))
        // language words stay when asked: "Real Madrid TV English" is not "Real Madrid TV"
        assertEquals("realmadridtvenglish", EpgMatchLogic.looseName("Real Madrid TV English", words = true))
        assertEquals("realmadridtv", EpgMatchLogic.looseName("Real Madrid TV English"))
        // the strict form folds modifier letters too ("⁵⁰ᶠᵖˢ" = "50fps")
        assertEquals("skysport2", EpgMatchLogic.normName("DE: SKY SPORT 2 HD \u2075\u2070\u1DA0\u1D56\u02E2"))
    }

    @Test fun looseIdDropsQualityEndingsAndLeadingZeros() {
        assertEquals("skysport1", EpgMatchLogic.looseId("SkySport1HD.de"))
        assertEquals("skysport1", EpgMatchLogic.looseId("sky.sport.01.de@HD"))
        assertEquals("skysport1", EpgMatchLogic.looseId("SKY SPORT 1 HD.de"))
        assertEquals("sport1plus", EpgMatchLogic.looseId("Sport1Plus.de"))
        // a short ID keeps its letters
        assertEquals("hd", EpgMatchLogic.looseId("HD.de"))
    }

    @Test fun providerNamesFindTheirGuideChannel() {
        val guide = mapOf(
            "dazn1.de" to listOf("DAZN 1"), "dazn1.es" to listOf("DAZN 1"), "dazn1.uk" to listOf("DAZN 1"),
            "skysport1.de" to listOf("Sky Sport 1"), "sport1plus.de" to listOf("Sport1+"), "skysporttopevent.de" to listOf("Sky Sport Top Event")
        )
        val r = EpgMatchLogic.match(
            listOf(
                ch("1", "DE • DAZN 1 \u1D34\u1D30", lang = "de"), ch("2", "DE DAZN 1 HD", lang = "de"), ch("3", "DAZN 1 DE", lang = "de"),
                ch("4", "DE: SKY SPORT 01 HD", lang = "de"), ch("5", "DE: DAZN 1 50FPS", lang = "de"), ch("6", "DE • Sky Sport Top Event", lang = "de"),
                ch("7", "DE: SPORT1+ HD", lang = "de"), ch("8", "ES: DAZN 1 HD", lang = "es"), ch("9", "UK: DAZN 1", lang = "en")
            ),
            guide
        )
        for (id in listOf("1", "2", "3", "5")) assertEquals(id, "dazn1.de", r.byItem[id])
        assertEquals("skysport1.de", r.byItem["4"])
        assertEquals("skysporttopevent.de", r.byItem["6"])
        assertEquals("sport1plus.de", r.byItem["7"])
        assertEquals("dazn1.es", r.byItem["8"])
        assertEquals("dazn1.uk", r.byItem["9"])
        // found only by the loose form: weak, a later guide file may replace them
        assertTrue("1" in r.weak && "4" in r.weak)
        assertTrue("8" !in r.weak)
    }

    @Test fun tvgIdsWithQualityOrNamesFindTheGuideChannel() {
        val guide = mapOf("SkySport1.de" to listOf("Sky Sport 1"), "SkySport1.uk" to listOf("Sky Sport 1"))
        val r = EpgMatchLogic.match(
            listOf(ch("1", "DE: SKY SPORT 1", "SkySport1HD.de", "de"), ch("2", "DE: SKY SPORT 1", "Sky Sport 1 HD", "de"), ch("3", "x", "skysport1.de@HD", "de")),
            guide
        )
        assertEquals("skysport1.de", r.redirect["skysport1hd.de"])
        assertEquals("skysport1.de", r.redirect["sky sport 1 hd"])
        assertEquals("skysport1.de", r.redirect["skysport1.de@hd"])
    }

    @Test fun theTagCountryWinsOverTheLanguage() {
        val guide = mapOf(
            "skysportsf1.uk" to listOf("Sky Sports F1"), "skysportsf1.ie" to listOf("Sky Sports F1"),
            "espn.us" to listOf("ESPN"), "espn.au" to listOf("ESPN")
        )
        val r = EpgMatchLogic.match(listOf(ch("a", "UK| SKY SPORTS F1 \u1D34\u1D30", lang = "en"), ch("b", "US: ESPN HD", lang = "en"), ch("c", "ESPN", lang = "en")), guide)
        assertEquals("skysportsf1.uk", r.byItem["a"])
        assertEquals("espn.us", r.byItem["b"])
        // English without a country: no main country among .us and .au, so no program
        assertNull(r.byItem["c"])
    }

    @Test fun theOwnCountryWinsOverANeighbour() {
        val guide = mapOf("servustv.at" to listOf("ServusTV"), "servustvdeutschland.de" to listOf("ServusTV Deutschland"), "skysportaustria1.at" to listOf("Sky Sport Austria 1"))
        val r = EpgMatchLogic.match(listOf(ch("a", "DE: SERVUS TV HD", lang = "de"), ch("b", "AT: SERVUS TV", lang = "de"), ch("c", "DE: Sky Sport Austria 1 HD", lang = "de")), guide)
        assertEquals("servustvdeutschland.de", r.byItem["a"])
        assertEquals("servustv.at", r.byItem["b"])
        // no German one: the Austrian channel is taken as before
        assertEquals("skysportaustria1.at", r.byItem["c"])
        // DE and AT with the same name: Germany for a German channel
        val r2 = EpgMatchLogic.match(listOf(ch("d", "Sky Sport 1", lang = "de")), mapOf("skysport1.de" to listOf("Sky Sport 1"), "skysport1.at" to listOf("Sky Sport 1")))
        assertEquals("skysport1.de", r2.byItem["d"])
    }

    @Test fun variantsOfOneGuideChannelAreNotAmbiguous() {
        val r = EpgMatchLogic.match(listOf(ch("a", "DAZN 1", lang = "de")), mapOf("dazn1.de@HD" to listOf("DAZN 1"), "dazn1.de@SD" to listOf("DAZN 1")))
        assertEquals("dazn1.de@hd", r.byItem["a"])
    }

    @Test fun aForeignGuideChannelIsNotTakenForATaggedChannel() {
        val guide = mapOf("skysports.kr" to listOf("skySports"), "euronewsgerman.fr" to listOf("Euronews German"))
        val r = EpgMatchLogic.match(
            listOf(ch("a", "UK: SKY SPORTS", lang = "en"), ch("b", "Sky Sports", lang = "en"), ch("c", "Euronews German", lang = "de"), ch("d", "DE: Euronews German", lang = "de")),
            guide
        )
        assertNull(r.byItem["a"])
        // without a country tag a single guide channel is taken as before T-378
        assertEquals("skysports.kr", r.byItem["b"])
        // international channels carry the broadcaster's country
        assertEquals("euronewsgerman.fr", r.byItem["c"])
        assertEquals("euronewsgerman.fr", r.byItem["d"])
        assertTrue(EpgMatchLogic.conflicts("kr", "en"))
        assertTrue(!EpgMatchLogic.conflicts("at", "de") && !EpgMatchLogic.conflicts("ch", "fr") && !EpgMatchLogic.conflicts("uk", null))
    }

    @Test fun languageWordsTellVersionsApart() {
        val guide = mapOf("realmadridtv.es" to listOf("Real Madrid TV"), "realmadridtvenglish.es" to listOf("Real Madrid TV English"),
            "beinsports1.qa" to listOf("beIN Sports 1"), "beinsports1turk.tr" to listOf("beIN Sports 1 Turk"))
        val r = EpgMatchLogic.match(
            listOf(ch("a", "ES • Real Madrid TV English", lang = "es"), ch("b", "ES • Real Madrid TV", lang = "es"), ch("c", "TR: BEIN SPORTS 1 HD", lang = "tr")),
            guide
        )
        assertEquals("realmadridtvenglish.es", r.byItem["a"])
        assertEquals("realmadridtv.es", r.byItem["b"])
        // the strict hit is of another country: the Turkish channel the loose form finds wins
        assertEquals("beinsports1turk.tr", r.byItem["c"])
    }

    @Test fun theGuideIdItselfBreaksATieInOneCountry() {
        val guide = mapOf("tlc.us" to listOf("TLC"), "tlcbalkan.us" to listOf("TLC Balkan", "TLC"), "tlc.uk" to listOf("TLC"))
        val r = EpgMatchLogic.match(listOf(ch("a", "US • TLC \u1D34\u1D30", lang = "en")), guide)
        assertEquals("tlc.us", r.byItem["a"])
    }

    @Test fun thePlaylistsMainLanguageHelpsChannelsWithoutOne() {
        val guide = mapOf("skysport1.de" to listOf("Sky Sport 1"), "skysport1.nz" to listOf("Sky Sport 1"))
        val german = (1..12).map { ch("g$it", "Kanal $it", lang = "de") }
        val r = EpgMatchLogic.match(german + ch("x", "Sky Sport 1", lang = "?"), guide)
        assertEquals("skysport1.de", r.byItem["x"])
        assertTrue("x" in r.weak)
        assertEquals("de", EpgMatchLogic.mainLanguage(german))
        // too few channels with a language, or no clear main language: none
        assertNull(EpgMatchLogic.mainLanguage(german.take(5)))
        assertNull(EpgMatchLogic.mainLanguage(german.take(6) + (1..6).map { ch("e$it", "E", lang = "en") }))
    }

    @Test fun aStrictMatchOfALaterFileReplacesALooseOne() {
        val red = HashMap<String, String>()
        val bi = HashMap<String, String>()
        val weak = HashSet<String>()
        EpgMatchLogic.merge(EpgMatchLogic.Result(mapOf("t1" to "a.de"), mapOf("c1" to "x.de", "c2" to "y.de"), setOf("c1", "t1")), red, bi, weak)
        assertEquals(setOf("c1", "t1"), weak)
        assertEquals(setOf("c2"), EpgMatchLogic.settled(red, bi, weak))
        // second file: strict for c1 replaces the loose one; weak for t1 keeps the first file's; c2 stays (strict)
        EpgMatchLogic.merge(EpgMatchLogic.Result(mapOf("t1" to "b.de"), mapOf("c1" to "z.de", "c2" to "w.de"), setOf("t1")), red, bi, weak)
        assertEquals("z.de", bi["c1"])
        assertEquals("y.de", bi["c2"])
        assertEquals("a.de", red["t1"])
        assertEquals(setOf("t1"), weak)
    }

    @Test fun countryHintReadsTagsAndTvgIds() {
        assertEquals("uk", EpgMatchLogic.countryHint("UK: Sky Sports", null))
        assertEquals("us", EpgMatchLogic.countryHint("US • ESPN", null))
        assertEquals("de", EpgMatchLogic.countryHint("DAZN 1 DE", null))
        assertEquals("de", EpgMatchLogic.countryHint("DAZN 1 (DE)", null))
        assertEquals("at", EpgMatchLogic.countryHint("x", "ServusTV.at"))
        assertNull(EpgMatchLogic.countryHint("Sky Sport 1", null))
        // a language code is no country ("EN: …"), and a lower case word is no tag
        assertNull(EpgMatchLogic.countryHint("EN: Sky Sports", null))
        assertNull(EpgMatchLogic.countryHint("De Kampioenen", null))
        // "uk" is the language Ukrainian, ".uk" the United Kingdom
        assertTrue(EpgMatchLogic.countryFits("ua", "uk"))
        assertTrue(!EpgMatchLogic.countryFits("uk", "uk"))
        assertTrue(EpgMatchLogic.countryFits("uk", "en"))
    }

    @Test fun missingSportsChannelsAreListedForDiagnostics() {
        assertTrue(EpgMatchLogic.missingNotes(listOf("DAZN 1"), emptyList()).isEmpty())
        val all = listOf("DE: DAZN 1 HD", "DE: DAZN 1 FHD", "DE: Sky Sport 1", "DE: Sport1")
        val lines = EpgMatchLogic.missingNotes(all, listOf("DE: DAZN 1 HD", "DE: DAZN 1 FHD"))
        // quality variants of one channel count once
        assertEquals(listOf("Guide: 1 of 3 sports channels have no program (Sports Hub)", "Guide, no program: DE: DAZN 1 HD"), lines)
        // many names: lines within the log's 160 characters, at most 4 lines of names, the rest counted
        val many = (1..200).map { "Sport Channel Number $it" }
        val notes = EpgMatchLogic.missingNotes(many, many)
        assertEquals(5, notes.size)
        assertTrue(notes.all { it.length <= 160 })
        assertTrue(notes.last().endsWith("more"))
        val shown = notes.drop(1).sumOf { it.removePrefix("Guide, no program: ").split(" · ").count { n -> n.startsWith("Sport") } }
        assertTrue(notes.last().endsWith("+${200 - shown} more"))
    }
}

