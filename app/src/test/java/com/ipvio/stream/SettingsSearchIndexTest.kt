package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-477 (B-605 to B-607): the settings search finds what is on the screen, in every language of the app. */
class SettingsSearchIndexTest {
    init { Lang.registerDictionaries() }

    private val pages = CATS.map { SettingsSearchLogic.Source(it.title, it.sub) }
    private val settings = SETTING_HITS.map { SettingsSearchLogic.Source(it.label, it.words) }
    private val sources = pages + settings
    private val indexes by lazy { I18nCore.CODES.indices.map { SettingsSearchLogic.Index(sources, it, I18nCore::translate) } }
    private fun code(c: String) = I18nCore.CODES.indexOf(c)
    private fun names(c: String, query: String) = indexes[code(c)].find(query).map { sources[it].name }
    private fun shown(c: String, german: String) = I18nCore.translate(german, code(c))

    /** Word lists of product names and technical terms, the same in every language. */
    private val untranslated = setOf(
        "watch next android google tv", "fps framerate", "imdb rotten api", "drive cloud google sync", "import trakt letterboxd"
    )

    /** Every entry (or those of [which]) is found by [query] of its index, in every language. */
    private fun assertAllFound(query: (li: Int, s: SettingsSearchLogic.Source) -> String, which: List<SettingsSearchLogic.Source> = sources) {
        val missed = ArrayList<String>()
        for (li in I18nCore.CODES.indices) which.forEach { s ->
            val q = query(li, s)
            if (sources.indexOf(s) !in indexes[li].find(q)) missed.add(I18nCore.CODES[li] + ": " + s.name + " by \"" + q + "\"")
        }
        assertTrue(missed.joinToString("\n"), missed.isEmpty())
    }

    @Test fun englishUiFindsCardSize() {
        assertEquals("Kartengröße", names("en", "card size").first())
    }

    @Test fun everyEntryIsFoundByItsShownName() = assertAllFound({ li, s -> I18nCore.translate(s.name, li) })

    @Test fun germanAndEnglishNamesWorkInEveryLanguage() {
        assertAllFound({ _, s -> s.name })
        assertAllFound({ _, s -> I18nCore.translate(s.name, 1) })
    }

    @Test fun nameInCapitalsAndWordsInAnyOrder() {
        // capitals as the phone keyboard of the language writes them (Turkish İ, German SS)
        assertAllFound({ li, s -> I18nCore.translate(s.name, li).uppercase(java.util.Locale.forLanguageTag(I18nCore.CODES[li])) })
        assertAllFound({ li, s -> I18nCore.translate(s.name, li).split(' ').reversed().joinToString(" ") })
    }

    @Test fun everyWordListIsTranslated() {
        val missing = ArrayList<String>()
        for (h in settings) if (h.words.isNotEmpty() && h.words !in untranslated) {
            for (li in 1 until I18nCore.CODES.size) // "serie intro" reads the same in Dutch
                if (I18nCore.translate(h.words, li) == h.words && !(h.words == "serie intro" && I18nCore.CODES[li] == "nl")) missing.add(I18nCore.CODES[li] + ": " + h.words)
        }
        assertTrue(missing.joinToString("\n"), missing.isEmpty())
    }

    @Test fun everyEntryIsFoundByItsShownWords() = assertAllFound({ li, s -> I18nCore.translate(s.words, li) }, settings.filter { it.words.isNotEmpty() })

    @Test fun germanSearchFindsAtLeastWhatItFoundBefore() {
        // before T-477: the typed text as part of the German name or the German words, any case
        val typed = sources.flatMap { s -> listOf(s.name, s.words).flatMap { t -> (1..t.length).flatMap { n -> listOf(t.take(n), t.takeLast(n)) } } }
            .map { it.trim() }.filter { q -> q.any { it.isLetterOrDigit() } }.distinct()
        val de = indexes[0]
        val lost = typed.filter { q ->
            val before = sources.indices.filter { sources[it].name.contains(q, ignoreCase = true) || sources[it].words.contains(q, ignoreCase = true) }
            !de.find(q).containsAll(before)
        }
        assertTrue(lost.joinToString("\n"), lost.isEmpty())
    }

    @Test fun accentsUmlautsAndOtherScripts() {
        assertTrue("Kartengröße" in names("de", "kartengrosse"))
        assertTrue("Kartengröße" in names("de", "KARTENGROESSE"))
        assertTrue("Geräteleistung" in names("de", "gerate"))
        assertTrue("Kartengröße" in names("tr", "kart boyutu"))
        assertTrue("Kartengröße" in names("tr", "KART BOY"))
        assertTrue("Kartengröße" in names("fr", shown("fr", "Kartengröße").lowercase()))
        for (c in listOf("ar", "he", "uk", "zh", "sr")) assertTrue(c, "Kartengröße" in names(c, shown(c, "Kartengröße")))
        assertTrue("Kartengröße" in names("ar", "البطاقات".take(5)) || "Kartengröße" in names("ar", shown("ar", "Kartengröße").split(' ').last()))
    }

    @Test fun nameHitsComeBeforeWordHits() {
        val hits = names("en", "start")
        val firstByWords = hits.indexOfFirst { !shown("en", it).contains("start", true) && !it.contains("start", true) }
        val lastByName = hits.indexOfLast { shown("en", it).contains("start", true) }
        assertTrue("$hits", firstByWords < 0 || lastByName < firstByWords)
    }

    @Test fun otherLanguagesAreNotSearched() {
        // Turkish words find nothing while the app is in Dutch
        assertEquals(emptyList<String>(), names("nl", "kart boyutu"))
        assertEquals(emptyList<String>(), names("en", "xyzq"))
        assertEquals(emptyList<String>(), names("en", "  "))
    }
}
