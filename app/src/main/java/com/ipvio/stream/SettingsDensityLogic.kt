package com.ipvio.stream

/**
 * Measures of the settings pages (T-440, B-540). The sub pages are [DENSE], so that more settings are on one screen;
 * every other place that uses the same rows and buttons (studio, windows, setup) keeps [NORMAL]. Heights in dp, text in sp.
 * Touch targets still grow to the minimum (`touchHeight`), and no text goes below 15 sp (B-108).
 */
internal data class SettingsMetrics(
    val pageGap: Int,
    val togglePadV: Int,
    val selectPadV: Int,
    val rowTitle: Int,
    val rowMaxWidth: Int,
    val chipHeight: Int,
    val fieldHeight: Int,
    val fieldText: Int,
    val buttonPadV: Int,
    val buttonText: Int,
    val smallButtonHeight: Int,
    val smallButtonPadV: Int,
    val section: Int,
    val sectionTop: Int,
    val hintLine: Int,
    val hintMaxWidth: Int,
    val tabPadTop: Int,
    val tabPadBottom: Int,
    val tabText: Int,
    val panelPad: Int,
)

internal object SettingsDensityLogic {
    val NORMAL = SettingsMetrics(
        pageGap = 16, togglePadV = 12, selectPadV = 14, rowTitle = 18, rowMaxWidth = 760, chipHeight = 48,
        fieldHeight = 62, fieldText = 20, buttonPadV = 12, buttonText = 17, smallButtonHeight = 48, smallButtonPadV = 12,
        section = 26, sectionTop = 8, hintLine = 22, hintMaxWidth = 680, tabPadTop = 10, tabPadBottom = 13, tabText = 18, panelPad = 14,
    )
    val DENSE = SettingsMetrics(
        pageGap = 7, togglePadV = 6, selectPadV = 7, rowTitle = 16, rowMaxWidth = 900, chipHeight = 40,
        fieldHeight = 44, fieldText = 16, buttonPadV = 8, buttonText = 15, smallButtonHeight = 40, smallButtonPadV = 8,
        section = 19, sectionTop = 4, hintLine = 19, hintMaxWidth = 900, tabPadTop = 6, tabPadBottom = 9, tabText = 16, panelPad = 10,
    )

    fun metrics(dense: Boolean): SettingsMetrics = if (dense) DENSE else NORMAL

    /**
     * The overview shows one column per group, but it is laid out row by row, so that the tiles of a row are equally high
     * and their names start on one line. A shorter group leaves a gap (null).
     */
    fun tileRows(columns: List<List<Int>>): List<List<Int?>> {
        val rows = columns.maxOfOrNull { it.size } ?: 0
        return List(rows) { r -> columns.map { it.getOrNull(r) } }
    }
}
