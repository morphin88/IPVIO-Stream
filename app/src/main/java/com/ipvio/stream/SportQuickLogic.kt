package com.ipvio.stream

/**
 * T-262h: the rows of the Sports Hub quick settings panel. Pure, no Android imports, covered by JVM tests.
 * The panel reuses the existing settings; only the switch "reminders on" is new (key `remindersOn` of the alert file, default on).
 */
object SportQuickLogic {
    enum class Row { ALERTS, DELAY, REMINDER, OVERLAY, HIDE_RESULTS, START_TAB, ALL_SETTINGS }

    /** Order of the rows on screen (as in the approved draft); the first one gets the focus. */
    val ROWS: List<Row> = listOf(Row.ALERTS, Row.DELAY, Row.REMINDER, Row.OVERLAY, Row.HIDE_RESULTS, Row.START_TAB, Row.ALL_SETTINGS)

    /** Stored value of `remindersOn`: a missing value (old installs) means on. */
    fun remindersOn(stored: Boolean?): Boolean = stored ?: true

    /** Score overlay row: option 0 = off, options 1..4 = the four corners (0..3 in [SportAlerts.miniPos]). */
    fun overlayIndex(on: Boolean, pos: Int): Int = if (on) pos.coerceIn(0, 3) + 1 else 0

    /** The choice of an option: (on, corner). Corner is null when it is switched off (the stored corner stays). */
    fun overlayPick(index: Int): Pair<Boolean, Int?> = if (index <= 0) false to null else true to (index - 1).coerceIn(0, 3)

    /** T-321h: title of a row (German key, translated by the caller). */
    fun title(row: Row): String = when (row) {
        Row.ALERTS -> "Hinweise bei Spielen deiner Teams"
        Row.DELAY -> "Verzögerung"
        Row.REMINDER -> "Erinnerung für markierte Spiele"
        Row.OVERLAY -> "Score-Overlay"
        Row.HIDE_RESULTS -> "Ergebnisse verbergen"
        Row.START_TAB -> "Startbereich"
        Row.ALL_SETTINGS -> "Alle Sports-Hub-Einstellungen"
    }

    /** T-321h: description line under the title (German key, translated by the caller); the link row has none. */
    fun description(row: Row): String? = when (row) {
        Row.ALERTS -> "Hinweise bei Anstoß und Toren"
        Row.DELAY -> "Hinweis später, passend zum Stream"
        Row.REMINDER -> "Hinweis kurz vor dem Anstoß, auch wenn die Hinweise für deine Teams aus sind"
        Row.OVERLAY -> "Position auf dem Bildschirm"
        Row.HIDE_RESULTS -> "Zeigt – : – statt der Ergebnisse beendeter Spiele"
        Row.START_TAB -> "Bereich beim Öffnen"
        Row.ALL_SETTINGS -> null
    }
}
