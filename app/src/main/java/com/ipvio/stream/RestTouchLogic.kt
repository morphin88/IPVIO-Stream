package com.ipvio.stream

/**
 * T-224l: the last decisions that differ on a phone or tablet (touch) from the TV: archive page, simple mode overlay, downloads,
 * update dialog, donation links, layout editors. Pure, no Android imports, so a JVM test covers them. On TV every function returns
 * today's behaviour.
 */
object RestTouchLogic {
    /** M22: a tap on an archive channel selects it (its shows appear); on TV the shown channel follows the focus. */
    fun archiveTapSelects(touch: Boolean): Boolean = touch

    /** M22: a long press on a show of the archive page shows its description (there is no focus on touch). */
    fun archiveHoldShowsInfo(touch: Boolean): Boolean = touch

    /** B2: the PIN overlay of simple mode takes the taps next to the pad, so they do not reach the tiles below. */
    fun boomerOverlayTakesTaps(touch: Boolean): Boolean = touch

    /** B3: the preview next to the simple mode appearance chips is hidden on touch (the chips get the whole width). */
    fun boomerPreviewShown(touch: Boolean): Boolean = !touch

    /** P14: the miniature next to the menu and Home layout editors is hidden on touch (the rows get the whole width). */
    fun layoutPreviewShown(touch: Boolean): Boolean = !touch

    /** B4: Back closes an opened series in Downloads first. On touch only (TV keeps today's Back). */
    fun downloadsBackClosesSeries(touch: Boolean, seriesOpen: Boolean): Boolean = touch && seriesOpen

    /** P9: the release notes of the update dialog scroll on touch, with the buttons fixed below. */
    fun updateNotesScroll(touch: Boolean): Boolean = touch

    /** P10: the hint "Up / Down scrolls" of the What's new dialog names keys; it is hidden on touch (a swipe scrolls). */
    fun whatsNewKeyHintShown(touch: Boolean): Boolean = !touch

    /** P15: height in dp of the diagnostics report box: 380 on TV (unchanged), 300 on touch so it fits a phone screen. */
    fun logBoxHeightDp(touch: Boolean): Int = if (touch) 300 else 380

    /**
     * P11 (D8): a tap on a donation link opens it in the browser, only on touch and only for an https link. The app opens the two
     * fixed links of `Donate` and nothing from a playlist, a backup or a phone request.
     */
    fun donateTapOpens(touch: Boolean, url: String): Boolean = touch && url.startsWith("https://")

    /** German key of the text next to the donation QR code: "scan with the phone camera" is useless on the phone itself. */
    fun donateQrKey(touch: Boolean): String =
        if (touch) "Tippe unten auf einen Link, um ihn im Browser zu öffnen. Der QR-Code ist der PayPal-Link und lässt sich mit einem anderen Gerät scannen."
        else "Dieser QR-Code ist der PayPal-Link für meine Spende. Mit der Handy-Kamera scannen, dann öffnet sich PayPal."

    /** German key of the hint of the Home layout editor (rows). With the "Up" / "Down" pills (touch) it names taps, not OK. */
    fun layoutHintKey(touch: Boolean, tvKey: String): String =
        if (touch) "Tippen: Reihe greifen oder ablegen. „Hoch“ und „Runter“ verschieben sie. Rechts wählt „Gezeigt“ oder „Versteckt“." else tvKey

    /** German key of the hint of the menu editor (entries). */
    fun menuHintKey(touch: Boolean, tvKey: String): String =
        if (touch) "Tippen: Eintrag greifen oder ablegen. „Hoch“ und „Runter“ verschieben ihn. Rechts wählt „Gezeigt“ oder „Versteckt“." else tvKey
}
