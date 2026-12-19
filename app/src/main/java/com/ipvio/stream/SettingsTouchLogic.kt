package com.ipvio.stream

/**
 * T-224j: decisions of the settings pages that differ on a phone or tablet (touch) from the TV. Pure, no Android imports, so a JVM
 * test covers them. On TV every function returns today's behaviour. Nothing here touches a stored value: a hidden setting keeps
 * whatever the user had saved, it is only not shown.
 */
object SettingsTouchLogic {
    /** P1: "Adjust screen" (edge calibration) is an overscan tool that works with the arrow keys only. A phone has no overscan. */
    fun showEdgeCalibration(touch: Boolean): Boolean = !touch

    /** P4: the title of a download row fills the free width on touch (`weight`), TV keeps its fixed 420 dp. */
    fun titleFillsRow(touch: Boolean): Boolean = touch

    /** P2: the phone-search card (QR, address, code) scrolls inside the screen on touch; on TV it is the fixed card. */
    fun cardScrolls(touch: Boolean): Boolean = touch

    /** P6: height of the Live view panel controls (chips, segments, "Done") in design dp; touch raises it with `touchHeight`. */
    const val LIVE_CONTROL_DP = 32

    /** P4: rows of long pills wrap onto the next line on touch; on TV they stay a single row. */
    fun wrapPillRows(touch: Boolean): Boolean = touch

    /**
     * P3: the hints that send the user to "hold OK" or the Menu key. On touch the same hint reads "touch and hold".
     * Returns the German key of the touch text for [key], or [key] itself on TV and for a hint without a touch twin.
     */
    fun hint(touch: Boolean, key: String): String = if (touch) TOUCH_HINTS[key] ?: key else key

    const val START_CHANNEL_TV = "Einen festen Startsender wählst du mit der Menütaste (oder OK halten) auf einem Sender: „Als Startsender festlegen“."
    const val START_CHANNEL_TOUCH = "Einen festen Startsender wählst du, indem du einen Sender lange berührst: „Als Startsender festlegen“."
    const val BUNDLE_TV = "Derselbe Sender in 8K, 4K, FHD, HD und SD erscheint als eine Zeile. OK startet die beste Qualität, die anderen wählst du im Menü des Senders (OK gedrückt halten)."
    const val BUNDLE_TOUCH = "Derselbe Sender in 8K, 4K, FHD, HD und SD erscheint als eine Zeile. Tippen startet die beste Qualität, die anderen wählst du im Menü des Senders (lange berühren)."
    const val GUIDE_FIX_TV = "Falsches oder fehlendes Programm? Auf dem Sender OK gedrückt halten > „TV-Guide wählen …“ und den passenden Sender aus dem TV-Guide auswählen, auch wenn der Name anders ist."
    const val GUIDE_FIX_TOUCH = "Falsches oder fehlendes Programm? Den Sender lange berühren > „TV-Guide wählen …“ und den passenden Sender aus dem TV-Guide auswählen, auch wenn der Name anders ist."
    const val FAVS_TV = "Sender als Favorit: auf dem Sender OK gedrückt halten > „Zu Favoriten“. Kategorie als Favorit: auf der Kategorie OK gedrückt halten."
    const val FAVS_TOUCH = "Sender als Favorit: den Sender lange berühren > „Zu Favoriten“. Kategorie als Favorit: die Kategorie lange berühren."
    const val LISTS_TV = "Anlegen: Live TV > „Neue Senderliste“ oder auf einem Sender OK gedrückt halten > „Neue Senderliste …“. " +
        "OK gedrückt halten auf einem Sender: Favorit, zu einer Liste hinzufügen oder entfernen, in der Liste nach oben/unten schieben. " +
        "OK gedrückt halten auf einer Liste: umbenennen oder löschen. Hat deine Fernbedienung eine Menü-Taste, geht es auch damit. " +
        "Im Player wechselst du mit Links zu deinen Listen; Umschalten bleibt in der Liste."
    const val LISTS_TOUCH = "Anlegen: Live TV > „Neue Senderliste“ oder einen Sender lange berühren > „Neue Senderliste …“. " +
        "Einen Sender lange berühren: Favorit, zu einer Liste hinzufügen oder entfernen, in der Liste nach oben/unten schieben. " +
        "Eine Liste lange berühren: umbenennen oder löschen."

    /** TV key (the text in the code) to touch key (the text of `DictT224j`). */
    val TOUCH_HINTS: Map<String, String> = mapOf(
        START_CHANNEL_TV to START_CHANNEL_TOUCH,
        BUNDLE_TV to BUNDLE_TOUCH,
        GUIDE_FIX_TV to GUIDE_FIX_TOUCH,
        FAVS_TV to FAVS_TOUCH,
        LISTS_TV to LISTS_TOUCH
    )
}
