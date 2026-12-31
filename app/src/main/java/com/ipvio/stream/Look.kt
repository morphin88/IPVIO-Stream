package com.ipvio.stream

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/** A color theme: name, surface (under white text) and highlight (on a dark ground). */
class AccentPreset(val name: String, val fill: Int, val highlight: Int)

/** Colors of a design (ground, surfaces, color 1, color 2, text on color 1). */
class LookPalette(val bg: Color, val surf: Color, val surf2: Color, val fill: Color, val high: Color, val onFill: Color)

/** Background theme: name, ground, surface, surface 2. */
class BgPreset(val name: String, val bg: Int, val surf: Int, val surf2: Int)

/**
 * Central design state. The colors in Ui.kt (Bg, Surf, Accent1 …) read from here,
 * so when switching the whole app changes immediately without any screen having to be adjusted.
 */
object Look {
    /** Default design: light green #4ADE80 (highlight #86EFAC) on navy #0B0F19. */
    const val BRAND_GREEN = 0x4ADE80
    const val BRAND_GREEN_HI = 0x86EFAC
    const val BRAND_NAVY = 0x0B0F19
    /** Default: IPVIO green on navy (round 13e: the design colors were removed again). */
    const val DEFAULT_ACCENT = 0
    /**
     * T-126 (DESIGN.md 2.1): default background of a NEW install is "Tiefblau" (#070B14), index 4 in [BGS].
     * Whoever already has a stored choice keeps it; see [LookDefaultsLogic].
     */
    const val DEFAULT_BG = LookDefaultsLogic.NEW_DEFAULT_BG
    /** Background index before T-126 ("IPVIO Navy"): used when an old install has no stored value. */
    const val LEGACY_BG = LookDefaultsLogic.LEGACY_BG

    val ACCENTS = listOf(
        AccentPreset("IPVIO", BRAND_GREEN, BRAND_GREEN_HI),
        AccentPreset("Violett & Türkis", 0x7C5CFF, 0x00D4C8),
        AccentPreset("Ozean", 0x2F6FE0, 0x5CD6FF),
        AccentPreset("Smaragd", 0x0A7F58, 0x4ADE80),
        AccentPreset("Sonnenuntergang", 0xD93F46, 0xFFB454),
        AccentPreset("Rosé", 0xC72F8F, 0xFF9ED2),
        AccentPreset("Gold", 0x9A6414, 0xFFD166),
        AccentPreset("Orange", 0xC2410C, 0xFFA64D),
        AccentPreset("Eisblau", 0x0E7490, 0x67E8F9),
        AccentPreset("Limette", 0x4D7C0F, 0xBEF264),
        AccentPreset("Purpur", 0x7E22CE, 0xE879F9),
        // T-215: lighter than before (#475569 / #E2E8F0): colour 1 reaches 3:1 on every background (text on it turns dark),
        // colour 2 is no longer almost white, so it is not mistaken for the white focus. Same position, so stored choices stay.
        AccentPreset("Schiefer", 0x7C8BA1, 0xB8C2D0)
    )
    /** Color swatches for the custom color (2 rows of 10). */
    val SWATCHES = listOf(
        0xE53935, 0xF4511E, 0xFB8C00, 0xFFB300, 0xFDD835, 0x9CCC65, 0x4ADE80, 0x00C98D, 0x00BFA5, 0x26C6DA,
        0x29B6F6, 0x3D7BFF, 0x5C6BFF, 0x8E5CFF, 0xB44CF0, 0xE040C0, 0xFF4F8B, 0xFF6F61, 0xCFD8DC, 0x78909C
    )
    /** Index after the presets = custom color (freely chosen, see [custom]). */
    val CUSTOM get() = ACCENTS.size

    val BGS = listOf(
        BgPreset("IPVIO Navy", BRAND_NAVY, 0x151B2A, 0x1F2739),
        BgPreset("Mitternacht", 0x07080C, 0x12141C, 0x1B1E2A),
        BgPreset("OLED-Schwarz", 0x000000, 0x0B0C10, 0x15171E),
        BgPreset("Graphit", 0x121316, 0x1C1E24, 0x272A32),
        BgPreset("Tiefblau", 0x070B14, 0x101828, 0x1A2540),
        // New (1.2): backgrounds of the ready-made designs. Only appended at the end so saved numbers stay the same.
        BgPreset("Vampir", 0x282A36, 0x343746, 0x44475A),
        BgPreset("Eisfach", 0x2E3440, 0x3B4252, 0x4C566A),
        BgPreset("Tiefsee", 0x06161F, 0x0D2530, 0x143546),
        BgPreset("Waldboden", 0x0C1510, 0x16241B, 0x203428),
        BgPreset("Glut", 0x1A110C, 0x2A1B13, 0x3A2619),
        // T-497: backgrounds of the complete designs, appended so saved numbers stay the same.
        BgPreset("Bordeaux", 0x1C080F, 0x2D0F19, 0x431826),
        BgPreset("Aubergine", 0x150A26, 0x23123D, 0x341C58),
        BgPreset("Königsblau", 0x07123F, 0x0E1D5E, 0x172C80),
        BgPreset("Moos", 0x1A211C, 0x273029, 0x333E36),
        BgPreset("Stahl", 0x1B1F25, 0x272C34, 0x353B45),
        // T-714: backgrounds of the further colour designs, appended.
        BgPreset("Polarnacht", 0x0A1228, 0x121D3D, 0x1C2A54),
        BgPreset("Pflaume", 0x1D0F1E, 0x2D1930, 0x3E2443),
        BgPreset("Espresso", 0x1B1411, 0x2A201A, 0x3A2D25),
        BgPreset("Petrol", 0x04211F, 0x0A302D, 0x12423E)
    )

    /**
     * A ready-made design: name, color theme (index into [ACCENTS]) and background (index into [BGS]). With [full] (T-497) it
     * also sets style, font, text size and focus; without it only the two colours, as before.
     */
    class ReadyDesign(val name: String, val accent: Int, val bg: Int, val full: ReadyDesignLogic.Full? = null)

    private fun full(name: String, accent: Int, style: Int, values: StyleLogic.Values, font: Int, textScale: Int, focus: Int, line: String) =
        ReadyDesign(name, accent, values.bg, ReadyDesignLogic.Full(style, values, font, textScale, focus, line))

    val DESIGNS = listOf(
        ReadyDesign("Nachteule", 0, 0),
        ReadyDesign("Vampir", 10, 5),
        ReadyDesign("Eisbär", 8, 6),
        ReadyDesign("Tiefsee", 2, 7),
        ReadyDesign("Waldschrat", 3, 8),
        ReadyDesign("Mitternachtssnack", 6, 2),
        ReadyDesign("Sonnenbrand", 4, 9),
        // T-497: complete looks
        full(
            "Klartext", 8, StyleLogic.MINIMAL,
            ReadyDesignLogic.base(StyleLogic.MINIMAL, 2).copy(cardSize = CardSizeLogic.LARGE),
            ReadyDesignLogic.INTER, ReadyDesignLogic.TEXT_LARGE, FocusLogic.WHITE,
            "Für schlechte Augen: große Schrift, starker Kontrast auf Schwarz, große Karten, nichts bewegt sich von selbst."
        ),
        full(
            "Neonnacht", 10, StyleLogic.MODERN_DARK,
            ReadyDesignLogic.base(StyleLogic.MODERN_DARK, 2), ReadyDesignLogic.OUTFIT, ReadyDesignLogic.TEXT_NORMAL, FocusLogic.ACCENT,
            "Pink und Violett auf Schwarz, Menü oben, Szenenbilder, Cursor in Farbe."
        ),
        full(
            "Samtsaal", 6, StyleLogic.CINEMA,
            ReadyDesignLogic.base(StyleLogic.CINEMA, 10), ReadyDesignLogic.SERIF, ReadyDesignLogic.TEXT_NORMAL, FocusLogic.OUTLINE,
            "Weinrot und Gold wie im alten Kinosaal: Serifenschrift, große Szenenbilder, Cursor als Rahmen."
        ),
        full(
            "Flutlicht", 7, StyleLogic.IPVIO,
            ReadyDesignLogic.base(StyleLogic.IPVIO, 12).copy(cardArt = 1), ReadyDesignLogic.CONDENSED, ReadyDesignLogic.TEXT_LARGE, FocusLogic.WHITE,
            "Orange auf kräftigem Blau, schmale große Schrift, Szenenbilder."
        ),
        full(
            "Terminal", 3, StyleLogic.MINIMAL,
            ReadyDesignLogic.base(StyleLogic.MINIMAL, 2).copy(menuPos = StyleLogic.MENU_TOP, cardSize = CardSizeLogic.SMALL),
            ReadyDesignLogic.MONO, ReadyDesignLogic.TEXT_SMALL, FocusLogic.OUTLINE,
            "Grün auf Schwarz wie am alten Rechner: feste Zeichenbreite, eckig, Menü oben, kleine Karten."
        ),
        full(
            "Salbei", 9, StyleLogic.MINIMAL,
            ReadyDesignLogic.base(StyleLogic.MINIMAL, 13), ReadyDesignLogic.LIGHT, ReadyDesignLogic.TEXT_NORMAL, FocusLogic.ACCENT,
            "Leise Farben: Moosgrün und Graugrün, dünne Schrift, ruhige Startseite ohne Trailer."
        ),
        full(
            "Bonbon", 5, StyleLogic.SOFT,
            ReadyDesignLogic.base(StyleLogic.SOFT, 11).copy(cardSize = CardSizeLogic.LARGE), ReadyDesignLogic.OUTFIT,
            ReadyDesignLogic.TEXT_NORMAL, FocusLogic.WHITE,
            "Pink auf Violett, alles rund, große Karten, Menü mit Text."
        ),
        full(
            "Cockpit", 2, StyleLogic.COMPACT,
            ReadyDesignLogic.base(StyleLogic.COMPACT, 14), ReadyDesignLogic.INTER, ReadyDesignLogic.TEXT_SMALL, FocusLogic.ACCENT,
            "Viel auf einmal in Stahlgrau und Blau: kleine Schrift und Karten, Menü oben, klassische Startseite."
        ),
        // T-714: colours only, 15 of them with the seven above
        ReadyDesign("Polarlicht", 1, 15),
        ReadyDesign("Kirschblüte", 5, 16),
        ReadyDesign("Lagerfeuer", 7, 1),
        ReadyDesign("Limonade", 9, 2),
        ReadyDesign("Nebel", 11, 3),
        ReadyDesign("Espresso", 6, 17),
        ReadyDesign("Weinkeller", 4, 10),
        ReadyDesign("Lagune", 8, 18)
    )

    /** Default: 85 % (index 1) – shows more content, elements stay easy to read. */
    const val DEFAULT_SCALE = 1

    val MOTION = listOf("Aus", "Dezent", "Normal")
    val SCALES = listOf("Automatisch", "85 %", "100 %", "115 %", "130 %")

    var accentIdx by mutableIntStateOf(DEFAULT_ACCENT)
    /** Custom color 1 (surfaces, buttons, bars). */
    var custom by mutableIntStateOf(BRAND_GREEN)
    /** Custom color 2 (highlight, text and frame on the background); -1 = automatic from color 1. */
    var custom2 by mutableIntStateOf(-1)
    var bgIdx by mutableIntStateOf(DEFAULT_BG)
    /** Animation level chosen in Settings > "Design and color" (0 off, 1 subtle, 2 normal); stored as `look_motion`. */
    var motionChoice by mutableIntStateOf(2)
    /** Focus look ([FocusLogic]), stored as `look_focus`; missing = White. */
    var focusStyle by mutableIntStateOf(FocusLogic.WHITE)
    /** T-070: the level in use: "Off" while "Device performance" is "Weak device", otherwise the choice. */
    val motion: Int get() = if (DevicePerf.reduceVisuals || style.flat) 0 else motionChoice
    var uiScale by mutableIntStateOf(DEFAULT_SCALE)
    /** T-212: chosen style (`look_style`, see [StyleLogic]); [StyleLogic.IPVIO] = today's look. */
    var styleIdx by mutableIntStateOf(StyleLogic.IPVIO)
    /** The active style with its treatments (quick tile tone, kicker bar). */
    val style: StyleLogic.Style get() = StyleLogic.of(styleIdx)

    private fun bgRgb(): Int = BGS[bgIdx.coerceIn(0, BGS.lastIndex)].bg

    /** Color 1: preset or exactly the chosen custom color (the text on it adapts, see onAccent). */
    fun fillRgb(): Int = if (accentIdx in ACCENTS.indices) ACCENTS[accentIdx].fill else custom

    /** Color 2 automatic: derived from color 1 so that it is well readable on the background. */
    fun autoHighRgb(): Int {
        val cust = custom
        val bg = bgRgb()
        // S14-10: asked for by many elements at every drawing; the contrast loops run once per pair of colours
        return autoHigh.get((cust.toLong() shl 32) or bg.toLong()) { ThemeMath.accentFromRgb(cust, bg).second }
    }
    private val autoHigh = LastValueLogic<Long, Int>()

    /** Color 2: preset, the chosen custom color 2 or automatic. */
    fun highRgb(): Int = when {
        accentIdx in ACCENTS.indices -> ACCENTS[accentIdx].highlight
        custom2 >= 0 -> custom2
        else -> autoHighRgb()
    }

    /** Opaque colour of an 0xRRGGBB value. */
    fun color(rgb: Int) = Color(0xFF000000.toInt() or rgb)
    private fun c(rgb: Int) = color(rgb)

    /** T-388: colours of a highlighted choice in the studio. The whole app is drawn with them, nothing is stored; null = the stored design. */
    var trial by mutableStateOf<LookPalette?>(null)

    val bg: Color get() = trial?.bg ?: c(BGS[bgIdx.coerceIn(0, BGS.lastIndex)].bg)
    val surf: Color get() = trial?.surf ?: c(BGS[bgIdx.coerceIn(0, BGS.lastIndex)].surf)
    val surf2: Color get() = trial?.surf2 ?: c(BGS[bgIdx.coerceIn(0, BGS.lastIndex)].surf2)
    val accent1: Color get() = trial?.fill ?: c(ThemeMath.visibleFillRgb(fillRgb(), bgRgb()))
    val accent2: Color get() = trial?.high ?: c(highRgb())
    /** T-215: accent marks on the page (icons, lines, stripes, selected borders): colour 1, or colour 2 where colour 1 is too dark. */
    val accentMark: Color get() = trial?.let { c(ThemeMath.markRgb(rgb(it.fill), rgb(it.high), rgb(it.bg))) } ?: c(ThemeMath.markRgb(fillRgb(), highRgb(), bgRgb()))
    /** Text on color-1 surfaces (white or navy, whichever is readable). */
    val onAccent: Color get() = trial?.onFill ?: c(ThemeMath.onAccent(ThemeMath.visibleFillRgb(fillRgb(), bgRgb())))
    private fun rgb(col: Color): Int = col.toArgb() and 0xFFFFFF

    /** Colors of a design (even one only chosen tentatively) – for the preview in the settings, changes nothing in the app. */
    fun palette(accent: Int = accentIdx, cust: Int = custom, cust2: Int = custom2, bgI: Int = bgIdx): LookPalette {
        val b = BGS[bgI.coerceIn(0, BGS.lastIndex)]
        val fill = ThemeMath.visibleFillRgb(if (accent in ACCENTS.indices) ACCENTS[accent].fill else cust, b.bg)
        val high = when {
            accent in ACCENTS.indices -> ACCENTS[accent].highlight
            cust2 >= 0 -> cust2
            else -> ThemeMath.accentFromRgb(cust, b.bg).second
        }
        return LookPalette(c(b.bg), c(b.surf), c(b.surf2), c(fill), c(high), c(ThemeMath.onAccent(fill)))
    }

    fun reset() { accentIdx = DEFAULT_ACCENT; custom = BRAND_GREEN; custom2 = -1; bgIdx = DEFAULT_BG; motionChoice = 2; uiScale = DEFAULT_SCALE; styleIdx = StyleLogic.IPVIO; focusStyle = FocusLogic.WHITE }
}

/** Focus enlargement, depending on the chosen animation level. */
fun focusScale(target: Float): Float = if (BbSwitch.off(BillboardPerfLogic.NO_CARD_ZOOM)) 1f else ThemeMath.focusScale(target, Look.motion)
