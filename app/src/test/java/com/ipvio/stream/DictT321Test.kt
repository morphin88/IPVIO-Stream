package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-321a: the rows of the Sports Hub Live tab, translated into every language (pattern of DictT247Test). */
class DictT321Test {
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private val columns get() = listOf(DictT321Nl, DictT321Ar, DictT321Pl, DictT321Zh, DictT321Pt, DictT321He, DictT321Uk)
    private val ph = Regex("""\{#?\d\}""")

    @Test fun everyMainRowHasAllNineLanguages() {
        rows(DictT321).forEach { r ->
            assertEquals("row: " + r[0], 9, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun everyColumnHasTheKeyAndOneTranslation() {
        val keys = rows(DictT321).map { it[0] }
        columns.forEach { block ->
            rows(block).forEach { r -> assertEquals("row: " + r[0], 2, r.size); assertTrue(r[1].isNotBlank()) }
            assertEquals(keys, rows(block).map { it[0] })
        }
    }

    @Test fun keysAreUnique() {
        val keys = rows(DictT321).map { it[0] }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test fun englishColumnHasNoGermanLetters() {
        rows(DictT321).forEach { r -> assertFalse("German letter in: " + r[1], Regex("[äöüßÄÖÜ„“]").containsMatchIn(r[1])) }
    }

    @Test fun placeholdersAreTheSameInEveryLanguage() {
        val all = rows(DictT321) + columns.flatMap { rows(it) }
        all.forEach { r ->
            val want = ph.findAll(r[0]).map { it.value }.toList()
            r.drop(1).forEach { t -> assertEquals("row: " + r[0] + " | " + t, want, ph.findAll(t).map { it.value }.toList()) }
        }
    }

    @Test fun lookupInEnglishDutchAndGerman() {
        I18nCore.load(DictT321)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT321Nl)
        val en = I18nCore.CODES.indexOf("en")
        val nl = I18nCore.CODES.indexOf("nl")
        assertEquals("Live games", I18nCore.translate("Live-Spiele", en))
        assertEquals("OK: zender starten", I18nCore.translate("OK: Sender starten", nl))
        assertEquals("Live-Spiele", I18nCore.translate("Live-Spiele", 0))
    }

    @Test fun scheduleHintsInEnglishAndDutch() {
        I18nCore.load(DictT321)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT321Nl)
        val en = I18nCore.CODES.indexOf("en")
        val nl = I18nCore.CODES.indexOf("nl")
        assertEquals("OK: Match Center", I18nCore.translate("OK: Match Center", en))
        assertEquals("Menu: Remind me", I18nCore.translate("Menü: Erinnern", en))
        assertEquals("Menu: Herinneren", I18nCore.translate("Menü: Erinnern", nl))
    }

    @Test fun nineteenRowsInEveryBlock() {
        assertEquals(19, rows(DictT321).size)
        columns.forEach { assertEquals(19, rows(it).size) }
    }

    @Test fun archiveHintPartsInEnglishAndDutch() {
        I18nCore.load(DictT321)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT321Nl)
        val en = I18nCore.CODES.indexOf("en")
        val nl = I18nCore.CODES.indexOf("nl")
        assertEquals("OK: play from the start", I18nCore.translate("OK: von Anfang abspielen", en))
        assertEquals("Only games on channels with an archive", I18nCore.translate("Nur Spiele auf Sendern mit Archiv", en))
        assertEquals("OK: vanaf het begin afspelen", I18nCore.translate("OK: von Anfang abspielen", nl))
        assertEquals("Alleen wedstrijden op zenders met archief", I18nCore.translate("Nur Spiele auf Sendern mit Archiv", nl))
    }

    @Test fun overviewTextsInEnglishAndDutch() {
        I18nCore.load(DictT321)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT321Nl)
        val en = I18nCore.CODES.indexOf("en")
        val nl = I18nCore.CODES.indexOf("nl")
        assertEquals("+{0} channels", I18nCore.translate("+{0} Sender", en))
        assertEquals("+{0} zenders", I18nCore.translate("+{0} Sender", nl))
        assertEquals("Watch in the archive", I18nCore.translate("Im Archiv ansehen", en))
        assertEquals("Bekijk in het archief", I18nCore.translate("Im Archiv ansehen", nl))
    }

    @Test fun teamSearchHintInEnglishAndDutch() {
        I18nCore.load(DictT321)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT321Nl)
        val en = I18nCore.CODES.indexOf("en")
        val nl = I18nCore.CODES.indexOf("nl")
        assertEquals("Search team … (phone keyboard works)", I18nCore.translate("Team suchen … (Handy-Tastatur funktioniert)", en))
        assertEquals("Team zoeken … (telefoontoetsenbord werkt)", I18nCore.translate("Team suchen … (Handy-Tastatur funktioniert)", nl))
    }

    @Test fun favoritesTextsInEnglishAndDutch() {
        I18nCore.load(DictT321)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT321Nl)
        val en = I18nCore.CODES.indexOf("en")
        val nl = I18nCore.CODES.indexOf("nl")
        assertEquals("{0} of {1}", I18nCore.translate("{0} von {1}", en))
        assertEquals("Right: more", I18nCore.translate("Rechts: mehr", en))
        assertEquals("{0} van {1}", I18nCore.translate("{0} von {1}", nl))
        assertEquals("Rechts: meer", I18nCore.translate("Rechts: mehr", nl))
    }

    @Test fun quickSettingsDescriptionsInEnglishAndDutch() {
        I18nCore.load(DictT321)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT321Nl)
        val en = I18nCore.CODES.indexOf("en")
        val nl = I18nCore.CODES.indexOf("nl")
        assertEquals("Alert later, in step with the stream", I18nCore.translate("Hinweis später, passend zum Stream", en))
        assertEquals("Position on screen", I18nCore.translate("Position auf dem Bildschirm", en))
        assertEquals("Tab on opening", I18nCore.translate("Bereich beim Öffnen", en))
        assertEquals("Tabblad bij openen", I18nCore.translate("Bereich beim Öffnen", nl))
    }

    @Test fun teamCenterTextsInEnglishAndDutch() {
        I18nCore.load(DictT321)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT321Nl)
        val en = I18nCore.CODES.indexOf("en")
        val nl = I18nCore.CODES.indexOf("nl")
        assertEquals("Record", I18nCore.translate("Bilanz", en))
        assertEquals("Last 5 games", I18nCore.translate("Letzte 5 Spiele", en))
        assertEquals("newest on the right", I18nCore.translate("neuestes rechts", en))
        assertEquals("Latest results", I18nCore.translate("Neueste Ergebnisse", en))
        assertEquals("Laatste uitslagen", I18nCore.translate("Neueste Ergebnisse", nl))
    }
}
