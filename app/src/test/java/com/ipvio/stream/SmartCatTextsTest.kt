package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-276d: names and settings texts of the smart categories. */
class SmartCatTextsTest {
    private val rows = DictT276.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val ph = Regex("""\{#?\d\}""")

    @Test
    fun everyCollectionHasOneNameInTheOrderOfTheRules() {
        val listed = SmartCatTexts.GROUPS.flatMap { it.second }
        assertEquals(CollectionRules.GENERAL.map { it.key }, listed.map { it.first })
        assertEquals(listed.size, listed.map { it.second }.toSet().size)
    }

    @Test
    fun everyAnimeCategoryHasOneName() {
        assertEquals(CollectionRules.ANIME.map { it.key }, SmartCatTexts.ANIME.map { it.first })
        assertEquals(SmartCatTexts.ANIME.size, SmartCatTexts.ANIME.map { it.second }.toSet().size)
        for ((key, name) in SmartCatTexts.ANIME) assertEquals(name, SmartCatTexts.name(key))
    }

    /** The categories page puts genres and collections into one map: an equal name would hide the genre. */
    @Test
    fun noNameEqualsAGenre() {
        val genres = setOf("Anime", "Animation", "Sonstige", "Action", "Abenteuer", "Komödie", "Krimi", "Dokumentation", "Drama", "Familie", "Fantasy",
            "Historie", "Horror", "Musik", "Mystery", "Romantik", "Sci-Fi", "Thriller", "Krieg", "Western", "Kinder", "Nachrichten", "Reality", "Soap", "Talk")
        assertTrue(SmartCatTexts.GROUPS.flatMap { it.second }.none { it.second in genres })
    }

    @Test
    fun everyRowHasAllLanguagesAndPlaceholders() {
        assertEquals(rows.size, rows.map { it[0] }.toSet().size)
        for (r in rows) {
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
            val want = ph.findAll(r[0]).map { it.value }.toSet()
            for (c in r) assertEquals("placeholders: $c", want, ph.findAll(c).map { it.value }.toSet())
        }
    }

    @Test
    fun everyTextIsTranslated() {
        I18nCore.load(DictT276)
        val same = setOf("LGBTQ+", "Zombies", "Film noir", "Musicals", "Seinen", "Isekai", "Mecha")   // the same word in English
        for (t in SmartCatTexts.all() - SmartCatTexts.REUSED - same) assertTrue(t, I18nCore.translate(t, 1) != t)
        assertEquals("Loading lists … 3 of 80", I18nCore.translate(SmartCatTexts.loading(3, 80), 1))
        assertEquals("80 listeden 3 tanesi yüklendi.", I18nCore.translate(SmartCatTexts.loaded(3, 80), 2))
        assertTrue("at most 2450 requests" in I18nCore.translate(SmartCatTexts.askText(2450), 1))
    }
}
