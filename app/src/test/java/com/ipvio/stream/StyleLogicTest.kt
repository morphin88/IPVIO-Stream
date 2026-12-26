package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-212a: style model (issue #300). */
class StyleLogicTest {
    @Test fun missingOrUnknownStoredValue_fallsBackToIpvio() {
        assertEquals(StyleLogic.IPVIO, StyleLogic.sanitize(StyleLogic.IPVIO))
        assertEquals(StyleLogic.IPVIO, StyleLogic.sanitize(-1))
        assertEquals(StyleLogic.IPVIO, StyleLogic.sanitize(StyleLogic.STYLES.size))
        assertEquals(StyleLogic.IPVIO, StyleLogic.sanitize(Int.MAX_VALUE))
        assertEquals(StyleLogic.IPVIO, StyleLogic.of(99).id)
    }

    @Test fun styleIds_matchTheirPositionSoStoredNumbersKeepTheirMeaning() {
        StyleLogic.STYLES.forEachIndexed { i, s -> assertEquals(i, s.id) }
        // the first three keep their numbers, the others are appended
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6), StyleLogic.STYLES.map { it.id })
        assertEquals(1, StyleLogic.MINIMAL)
        assertEquals(2, StyleLogic.MODERN_DARK)
        assertEquals(6, StyleLogic.WEAK)
    }

    @Test fun ipvio_onADefaultNewInstall_changesNothing() {
        assertTrue(StyleLogic.changes(StyleLogic.Values(), StyleLogic.IPVIO).isEmpty())
        assertTrue(StyleLogic.matches(StyleLogic.Values(), StyleLogic.IPVIO))
    }

    @Test fun ipvio_holdsTheAppDefaults() {
        val v = StyleLogic.of(StyleLogic.IPVIO).values
        assertEquals(LookDefaultsLogic.NEW_DEFAULT_BG, v.bg)
        assertEquals(StyleLogic.MENU_LEFT, v.menuPos)
        assertFalse(v.menuLabels)
        assertFalse(v.homeClassic)
        assertEquals(9, v.heroSec)
        assertTrue(v.trailerHome)
        assertEquals(0, v.cardArt)
        assertEquals(0, v.previewStyle)
        val s = StyleLogic.of(StyleLogic.IPVIO)
        assertFalse(s.neutralTiles)
    }

    @Test fun minimal_isGraphiteClassicHomeStaticBannerWithoutTrailer() {
        val s = StyleLogic.of(StyleLogic.MINIMAL)
        assertEquals(StyleLogic.BG_GRAPHITE, s.values.bg)
        assertTrue(s.values.homeClassic)
        assertEquals(0, s.values.heroSec)
        assertFalse(s.values.trailerHome)
        assertEquals(StyleLogic.MENU_LEFT, s.values.menuPos)
        assertFalse(s.values.menuLabels)
        assertTrue(s.neutralTiles)
    }

    @Test fun modernDark_isOledBlackMenuOnTopStillImagesWidePreview() {
        val s = StyleLogic.of(StyleLogic.MODERN_DARK)
        assertEquals(StyleLogic.BG_OLED_BLACK, s.values.bg)
        assertEquals(StyleLogic.MENU_TOP, s.values.menuPos)
        assertFalse(s.values.homeClassic)
        assertEquals(1, s.values.cardArt)
        assertEquals(1, s.values.previewStyle)
        assertTrue(s.neutralTiles)
    }

    @Test fun backgroundIndices_pointToTheNamedPresets() {
        // Look.BGS: 2 "OLED black", 3 "Graphite", 4 "Deep blue"
        assertEquals(2, StyleLogic.BG_OLED_BLACK)
        assertEquals(3, StyleLogic.BG_GRAPHITE)
        assertEquals(4, StyleLogic.BG_DEEP_BLUE)
    }

    @Test fun everyStyle_matchesItsOwnValues() {
        StyleLogic.STYLES.forEach { assertTrue(StyleLogic.matches(it.values, it.id)) }
    }

    @Test fun changes_listOnlyTheDifferingSettingsInDisplayOrder() {
        val current = StyleLogic.Values()
        assertEquals(
            listOf(StyleLogic.Setting.BACKGROUND, StyleLogic.Setting.HOME, StyleLogic.Setting.BANNER, StyleLogic.Setting.TRAILER),
            StyleLogic.changes(current, StyleLogic.MINIMAL)
        )
        assertEquals(
            listOf(StyleLogic.Setting.BACKGROUND, StyleLogic.Setting.MENU_POSITION, StyleLogic.Setting.CARD_PICTURE, StyleLogic.Setting.PREVIEW),
            StyleLogic.changes(current, StyleLogic.MODERN_DARK)
        )
    }

    @Test fun handTunedSettings_showUpWhenGoingBackToIpvio() {
        // menu on the right, labels on, classic home: picking IPVIO resets them and says so
        val current = StyleLogic.Values(bg = 0, menuPos = 1, menuLabels = true, homeClassic = true)
        assertEquals(
            listOf(StyleLogic.Setting.BACKGROUND, StyleLogic.Setting.MENU_POSITION, StyleLogic.Setting.MENU_LABELS, StyleLogic.Setting.HOME),
            StyleLogic.changes(current, StyleLogic.IPVIO)
        )
    }

    @Test fun deviceWideSettings_areFlagged() {
        val wide = StyleLogic.Setting.values().filter { it.deviceWide }.toSet()
        assertEquals(
            setOf(StyleLogic.Setting.HOME, StyleLogic.Setting.BANNER, StyleLogic.Setting.TRAILER, StyleLogic.Setting.CARD_PICTURE, StyleLogic.Setting.PREVIEW, StyleLogic.Setting.CARD_SIZE),
            wide
        )
        assertTrue(StyleLogic.touchesOtherProfiles(StyleLogic.Values(), StyleLogic.MINIMAL))
        assertFalse(StyleLogic.touchesOtherProfiles(StyleLogic.Values(), StyleLogic.IPVIO))
        // only the background differs: stays within the profile
        assertFalse(StyleLogic.touchesOtherProfiles(StyleLogic.Values(bg = 0), StyleLogic.IPVIO))
    }

    @Test fun noSettingIsAboutTheColourTheme() {
        // the accent is never part of a style (decision D3)
        assertFalse(StyleLogic.Setting.values().any { it.name.contains("ACCENT") || it.name.contains("COLOR") || it.name.contains("COLOUR") })
    }

    @Test fun designReset_includesTheStyleKey() {
        assertTrue(StyleLogic.KEY in SettingsResetLogic.appSettingsKeys(SettingsResetLogic.DESIGN))
    }

    @Test fun everyStyleLooksDifferentFromEveryOther() {
        // shape, density, header, menu, home screen or background: at least two of them differ
        for (a in StyleLogic.STYLES) for (b in StyleLogic.STYLES.filter { it.id > a.id }) {
            val differ = listOf(
                a.shape != b.shape, a.values.cardSize != b.values.cardSize, a.compactSearch != b.compactSearch,
                a.values.menuPos != b.values.menuPos || a.values.menuLabels != b.values.menuLabels,
                a.values.homeClassic != b.values.homeClassic, a.values.bg != b.values.bg
            ).count { it }
            assertTrue("styles ${a.id} and ${b.id}", differ >= 2)
        }
    }

    @Test fun ipvio_keepsTheCornersTheAppAlwaysHad() {
        assertEquals(StyleLogic.Shape(card = 6, key = 9, field = 12, capsule = 14, badge = 6), StyleLogic.of(StyleLogic.IPVIO).shape)
        assertFalse(StyleLogic.of(StyleLogic.IPVIO).flat)
        assertFalse(StyleLogic.of(StyleLogic.IPVIO).compactSearch)
    }

    @Test fun weakStyle_isFlatSquareAndCalm() {
        val s = StyleLogic.of(StyleLogic.WEAK)
        assertTrue(s.flat)
        assertEquals(StyleLogic.Shape(0, 0, 0, 0, 0), s.shape)
        assertFalse(s.values.trailerHome)
        assertEquals(0, s.values.heroSec)
        assertTrue(s.values.homeClassic)
    }

    @Test fun cardSizeDifference_isListedWhenApplyingAStyle() {
        assertEquals(listOf(StyleLogic.Setting.CARD_SIZE), StyleLogic.changes(StyleLogic.Values(cardSize = CardSizeLogic.SMALL), StyleLogic.IPVIO))
    }
}
