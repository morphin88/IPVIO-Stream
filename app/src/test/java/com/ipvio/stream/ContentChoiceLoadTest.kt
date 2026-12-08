package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.StringReader

/** T-109c: scan of the categories, the choice (languages and dropped categories) and the parser leaving categories out. */
class ContentChoiceLoadTest {

    private val list = """
#EXTM3U
#EXTINF:-1 group-title="DE | NEWS",Tagesschau
http://h/live/u/p/1.ts
#EXTINF:-1 group-title="DE | NEWS",ZDF
http://h/live/u/p/2.ts
#EXTINF:-1 group-title="US | MOVIES",Heat
http://h/movie/u/p/3.mp4
#EXTINF:-1 group-title="TR | DIZI",Dizi Bir
http://h/series/u/p/4.mp4
#EXTINF:-1 group-title="24/7 KIDS",Kanal Eins
http://h/live/u/p/5.ts
#EXTINF:-1 group-title="24/7 MUSIC",Kanal Zwei
http://h/live/u/p/6.ts
""".trimIndent()

    private fun scan() = M3uParser.scanCategories(StringReader(list))

    @Test fun scanCountsEntriesPerCategoryAsTheParserNamesThem() {
        val c = scan().associateBy { it.name }
        assertEquals(setOf("DE | NEWS", "US | MOVIES", "TR | DIZI", "24/7 KIDS", "24/7 MUSIC"), c.keys)
        assertEquals(2, c.getValue("DE | NEWS").count)
        assertEquals(Kind.LIVE, c.getValue("DE | NEWS").kind)
        assertEquals(Kind.MOVIE, c.getValue("US | MOVIES").kind)
        assertEquals(Kind.SERIES, c.getValue("TR | DIZI").kind)
        assertEquals("de", c.getValue("DE | NEWS").lang)
        assertEquals(LangTagLogic.UNKNOWN, c.getValue("24/7 KIDS").lang)
    }

    @Test fun languageRowsLargestFirstAndUnknownLast() {
        val rows = ContentChoiceLogic.languageRows(scan())
        assertEquals(LangTagLogic.UNKNOWN, rows.last().code)
        assertEquals("de", rows.first().code)
    }

    @Test fun preselectIsAppLanguageAndEnglishOrEverything() {
        val cats = scan()
        assertEquals(setOf("de", "en"), ContentChoiceLogic.preselectLanguages(cats, "de"))
        // app language not in the list, English is: only English
        assertEquals(setOf("en"), ContentChoiceLogic.preselectLanguages(cats, "fr"))
        // neither the app language nor English in the list: nothing may disappear, so every language starts selected
        assertEquals(setOf("de", "tr"), ContentChoiceLogic.preselectLanguages(cats.filter { it.lang != "en" }, "fr"))
        val noMatch = cats.filter { it.lang == "tr" }
        assertEquals(setOf("tr"), ContentChoiceLogic.preselectLanguages(noMatch, "fr"))
    }

    @Test fun excludedAreOtherLanguagesAndDroppedButNeverUnknownByLanguage() {
        val cats = scan()
        val ex = ContentChoiceLogic.excludedFor(cats, setOf("de"), setOf("24/7 MUSIC"))
        assertEquals(setOf("US | MOVIES", "TR | DIZI", "24/7 MUSIC"), ex)
        assertEquals(2 to 3, ContentChoiceLogic.keptSummary(cats, ex))
    }

    @Test fun choiceIdChangesWithTheChoice() {
        assertNotEquals(ContentChoiceLogic.choiceId(setOf("a")), ContentChoiceLogic.choiceId(setOf("a", "b")))
        assertEquals(ContentChoiceLogic.choiceId(setOf("b", "a")), ContentChoiceLogic.choiceId(setOf("a", "b")))
    }

    @Test fun visibleNamesFilterByKindAndSearch() {
        val cats = scan()
        assertEquals(listOf("24/7 KIDS", "24/7 MUSIC"), ContentChoiceLogic.visibleNames(cats, Kind.LIVE, "24/7"))
        assertEquals(listOf("US | MOVIES"), ContentChoiceLogic.visibleNames(cats, Kind.MOVIE, ""))
    }

    @Test fun categoryCutRoundTrip() {
        assertNull(CategoryCut.register(emptySet()))
        val code = CategoryCut.register(setOf("A", "B"))!!
        assertTrue(LangTagLogic.isPseudo(code))
        assertEquals(setOf("A", "B"), CategoryCut.of(setOf("de", code))?.names)
        assertNull(CategoryCut.of(setOf("de", LangTagLogic.NO_VOD)))
        assertNull(CategoryCut.of(emptySet()))
    }

    @Test fun parserLeavesTheChosenCategoriesOut() {
        val code = CategoryCut.register(setOf("US | MOVIES", "24/7 MUSIC"))!!
        val items = M3uParser.parseLines(list.lineSequence(), setOf(code)).items
        val groups = items.map { it.group }.toSet()
        assertFalse("US | MOVIES" in groups)
        assertFalse("24/7 MUSIC" in groups)
        assertTrue("DE | NEWS" in groups && "24/7 KIDS" in groups && "TR | DIZI" in groups)
    }

    @Test fun parserWithoutChoiceReadsEverything() {
        val items = M3uParser.parseLines(list.lineSequence(), emptySet()).items
        assertEquals(setOf("DE | NEWS", "US | MOVIES", "TR | DIZI", "24/7 KIDS", "24/7 MUSIC"), items.map { it.group }.toSet())
    }

    @Test fun windowOffersNothingOfLeftOutCategories() {
        val code = CategoryCut.register(setOf("DE | NEWS"))!!
        val all = M3uParser.parseLines(list.lineSequence(), emptySet()).items
        val w = CatalogModeLogic.Window(10_000_000L, emptySet(), setOf(code))
        all.forEach { w.offer(it) }
        assertEquals(all.count { it.group != "DE | NEWS" }, w.total.sum())
    }

    private fun keys() = scan().associate { it.name to ContentChoiceLogic.searchKey(it.name) }

    @Test fun searchFindsSpecialCharactersAndPrefixes() {
        val cats = scan()
        assertEquals(listOf("24/7 KIDS", "24/7 MUSIC"), ContentChoiceLogic.visible(cats, keys(), null, "24/7"))
        assertEquals(listOf("DE | NEWS"), ContentChoiceLogic.visible(cats, keys(), null, "de |"))
        assertEquals(listOf("DE | NEWS", "US | MOVIES", "TR | DIZI"), ContentChoiceLogic.visible(cats, keys(), null, "|"))
        assertEquals(cats.map { it.name }, ContentChoiceLogic.visible(cats, keys(), null, "  "))
        assertEquals(emptyList<String>(), ContentChoiceLogic.visible(cats, keys(), Kind.SERIES, "news"))
    }

    @Test fun languageTileKeepsOrDropsAllItsCategories() {
        val cats = scan()
        var ex = ContentChoiceLogic.excludedFor(cats, setOf("de"), emptySet())
        assertTrue(ContentChoiceLogic.languageKept(cats, ex, "de"))
        assertFalse(ContentChoiceLogic.languageKept(cats, ex, "tr"))
        ex = ContentChoiceLogic.toggleLanguage(cats, ex, "tr")
        assertTrue(ContentChoiceLogic.languageKept(cats, ex, "tr"))
        ex = ContentChoiceLogic.toggleLanguage(cats, ex, "de")
        assertFalse(ContentChoiceLogic.languageKept(cats, ex, "de"))
        assertTrue("DE | NEWS" in ex)
    }

    @Test fun selectAllAndNoneActOnTheShownNamesOnly() {
        val shown = listOf("24/7 KIDS", "24/7 MUSIC")
        val none = ContentChoiceLogic.setKept(setOf("TR | DIZI"), shown, keep = false)
        assertEquals(setOf("TR | DIZI", "24/7 KIDS", "24/7 MUSIC"), none)
        assertEquals(setOf("TR | DIZI"), ContentChoiceLogic.setKept(none, shown, keep = true))
    }

    @Test fun newCategoriesAreThoseNotSeenBefore() {
        val cats = scan()
        assertEquals(emptyList<String>(), ContentChoiceLogic.newCategories(cats, emptySet()).map { it.name })
        val known = cats.map { it.name }.toSet() - "24/7 MUSIC"
        assertEquals(listOf("24/7 MUSIC"), ContentChoiceLogic.newCategories(cats, known).map { it.name })
    }

    @Test fun scriptLanguagesAreThoseOfTheScriptDetection() {
        val s = LangTagLogic.scriptLanguages()
        assertTrue("ar" in s && "ru" in s && "el" in s)
        assertFalse("de" in s)
    }

    @Test fun cutSetMatchesSpellingFromTheProviderList() {
        // the names come from the provider's category list, the list has its own spelling (case, spaces, quotes)
        val cut = CutSet(setOf("DE | Kids", "Best \"Of\""))
        assertTrue("DE | Kids" in cut)
        assertTrue("de | kids " in cut)
        assertTrue("Best 'Of'" in cut)
        assertFalse("DE | News" in cut)
        assertFalse("DE | News" in cut)   // asked twice in a row: the remembered answer is the same
    }

    @Test fun parserLeavesOutACategoryEvenWhenTheSpellingDiffers() {
        val code = CategoryCut.register(setOf("us | movies"))!!
        val groups = M3uParser.parseLines(list.lineSequence(), setOf(code)).items.map { it.group }.toSet()
        assertFalse("US | MOVIES" in groups)
        assertTrue("DE | NEWS" in groups)
    }
}
