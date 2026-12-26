package com.ipvio.stream

/**
 * T-212a (issue #300, plan `docs/design/issue-300-themes-plan.md`): selectable styles.
 *
 * A style is a named bundle of settings that already exist (background, menu position and text, home screen mode, banner,
 * trailer on the home screen, card picture, preview on highlight, card size) plus treatments that only the style carries
 * (T-430: corner shape, header search as icon, flat without motion, quick tile tone). Nothing of a treatment is stored.
 * The colour theme (accent) is never part of a style: it stays the user's own choice.
 *
 * Stored as `look_style` (Int) in `ipvio_settings` (per profile). A missing or unknown value means [IPVIO], today's look,
 * so updated installs need no migration. Pure Kotlin without Android imports, so a JVM test can cover it.
 */
object StyleLogic {
    /** Preference key in `ipvio_settings`. */
    const val KEY = "look_style"

    /** Style ids = stored values. Append new styles at the end only, so stored numbers keep their meaning. */
    const val IPVIO = 0
    const val MINIMAL = 1
    const val MODERN_DARK = 2
    const val CINEMA = 3
    const val COMPACT = 4
    const val SOFT = 5
    const val WEAK = 6

    /** Same values as `SidebarPrefs.LEFT` / `SidebarPrefs.TOP` (stored as `pos` in `ipvio_side`). */
    const val MENU_LEFT = 0
    const val MENU_TOP = 2

    /** Indices into `Look.BGS` (stored as `look_bg`): "Deep blue" (default of new installs), "Graphite", "OLED black". */
    const val BG_DEEP_BLUE = LookDefaultsLogic.NEW_DEFAULT_BG
    const val BG_GRAPHITE = 3
    const val BG_OLED_BLACK = 2
    /** T-430: Backgrounds "Vampire" (purple grey), "Ice box" (slate blue) and "Embers" (warm brown). */
    const val BG_PURPLE = 5
    const val BG_SLATE = 6
    const val BG_EMBERS = 9

    /**
     * The settings a style writes. Defaults are the app's defaults (`General.init`, `SidebarPrefs.init`) with the
     * background of a new install.
     */
    data class Values(
        /** `look_bg` (`ipvio_settings`, per profile). */
        val bg: Int = BG_DEEP_BLUE,
        /** `pos` (`ipvio_side`, per profile). */
        val menuPos: Int = MENU_LEFT,
        /** `labels` (`ipvio_side`, per profile): menu "Always with text". */
        val menuLabels: Boolean = false,
        /** `home_classic` (`ipvio_general`, device-wide): false = "Big preview", true = "Classic". */
        val homeClassic: Boolean = false,
        /** `hero_sec` (`ipvio_general`, device-wide): "Banner changes" every n seconds, 0 = never. */
        val heroSec: Int = 9,
        /** `trailer_home` (`ipvio_general`, device-wide): "Trailer on the home screen". */
        val trailerHome: Boolean = true,
        /** `card_art` (`ipvio_general`, device-wide): 0 = Cover, 1 = Still image. */
        val cardArt: Int = 0,
        /** `preview_style` (`ipvio_general`, device-wide): 0 = Info on the poster, 1 = Wide scene image. */
        val previewStyle: Int = 0,
        /** `card_size` (`ipvio_general`, device-wide): the density of the rows and grids. */
        val cardSize: Int = CardSizeLogic.DEFAULT
    )

    /** One setting a style can change; [deviceWide] settings apply to all profiles (stored in `ipvio_general`). */
    enum class Setting(val deviceWide: Boolean) {
        BACKGROUND(false), MENU_POSITION(false), MENU_LABELS(false),
        HOME(true), BANNER(true), TRAILER(true), CARD_PICTURE(true), PREVIEW(true), CARD_SIZE(true)
    }

    /** Corner radii in dp: posters and cards, keys and rows, input fields and menu entries, windows, badges. */
    data class Shape(val card: Int, val key: Int, val field: Int, val capsule: Int, val badge: Int)

    /** The corners of the app as it always was ([IPVIO]). */
    val SHAPE_DEFAULT = Shape(card = 6, key = 9, field = 12, capsule = 14, badge = 6)

    /**
     * A style: the [values] it writes and its treatments. [neutralTiles] draws the home quick tiles in the theme's surface
     * instead of their own hues, [shape] rounds cards and buttons, [compactSearch] shows the header search as a magnifier only,
     * [flat] draws no key edge or shadow and no motion (the style for weak devices).
     */
    class Style(
        val id: Int, val values: Values, val neutralTiles: Boolean, val shape: Shape = SHAPE_DEFAULT,
        val compactSearch: Boolean = false, val flat: Boolean = false
    )

    val STYLES: List<Style> = listOf(
        Style(IPVIO, Values(), neutralTiles = false),
        Style(
            MINIMAL, Values(bg = BG_GRAPHITE, homeClassic = true, heroSec = 0, trailerHome = false), neutralTiles = true,
            shape = Shape(card = 2, key = 3, field = 4, capsule = 6, badge = 2), compactSearch = true
        ),
        Style(
            MODERN_DARK, Values(bg = BG_OLED_BLACK, menuPos = MENU_TOP, cardArt = 1, previewStyle = 1), neutralTiles = true,
            shape = Shape(card = 12, key = 14, field = 14, capsule = 18, badge = 8)
        ),
        Style(
            CINEMA, Values(bg = BG_EMBERS, heroSec = 15, cardArt = 1, previewStyle = 1, cardSize = CardSizeLogic.LARGE), neutralTiles = true,
            shape = Shape(card = 4, key = 24, field = 24, capsule = 16, badge = 4), compactSearch = true
        ),
        Style(
            COMPACT, Values(bg = BG_SLATE, menuPos = MENU_TOP, homeClassic = true, heroSec = 6, trailerHome = false, cardSize = CardSizeLogic.SMALL),
            neutralTiles = false, shape = Shape(card = 3, key = 5, field = 6, capsule = 8, badge = 3), compactSearch = true
        ),
        Style(
            SOFT, Values(bg = BG_PURPLE, menuLabels = true), neutralTiles = false,
            shape = Shape(card = 18, key = 24, field = 22, capsule = 24, badge = 10)
        ),
        Style(
            WEAK, Values(bg = BG_OLED_BLACK, homeClassic = true, heroSec = 0, trailerHome = false, cardSize = CardSizeLogic.LARGE),
            neutralTiles = true, shape = Shape(card = 0, key = 0, field = 0, capsule = 0, badge = 0), flat = true
        )
    )

    /** Stored value -> style id; missing, negative or unknown values fall back to [IPVIO]. */
    fun sanitize(stored: Int): Int = if (stored in STYLES.indices) stored else IPVIO

    fun of(id: Int): Style = STYLES[sanitize(id)]

    /** The settings that change when [style] is applied to [current], in display order. Empty = nothing changes. */
    fun changes(current: Values, style: Int): List<Setting> {
        val t = of(style).values
        return buildList {
            if (current.bg != t.bg) add(Setting.BACKGROUND)
            if (current.menuPos != t.menuPos) add(Setting.MENU_POSITION)
            if (current.menuLabels != t.menuLabels) add(Setting.MENU_LABELS)
            if (current.homeClassic != t.homeClassic) add(Setting.HOME)
            if (current.heroSec != t.heroSec) add(Setting.BANNER)
            if (current.trailerHome != t.trailerHome) add(Setting.TRAILER)
            if (current.cardArt != t.cardArt) add(Setting.CARD_PICTURE)
            if (current.previewStyle != t.previewStyle) add(Setting.PREVIEW)
            if (current.cardSize != t.cardSize) add(Setting.CARD_SIZE)
        }
    }

    /** True when [current] holds exactly the settings of [style]. */
    fun matches(current: Values, style: Int): Boolean = changes(current, style).isEmpty()

    /** True when applying [style] to [current] would also change settings of the other profiles. */
    fun touchesOtherProfiles(current: Values, style: Int): Boolean = changes(current, style).any { it.deviceWide }
}
