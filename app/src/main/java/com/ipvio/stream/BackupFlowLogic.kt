package com.ipvio.stream

/**
 * T-376: rules of the backup and restore flow (Settings > Backup and the first start), without Android imports so JVM
 * tests can cover them. Texts are German source texts (translation keys, see DictT376).
 */
object BackupFlowLogic {
    /** Subtitle of the Backup tile in the Settings overview. */
    const val TILE_SUB = "Google Drive, Handy, Datei"

    /** The three ways of the Backup page (T-376b), in tab order. */
    enum class Way { DRIVE, PHONE, FILE }

    const val TAB_DRIVE = "Google Drive"
    const val TAB_PHONE = "Handy (WLAN)"
    const val TAB_FILE = "Datei"

    /** The tabs of the Backup page. Google Drive is always there (T-493); without a Google client it explains why. */
    val WAYS = listOf(Way.DRIVE, Way.PHONE, Way.FILE)

    /** Tab labels (German keys) of [WAYS]. */
    val TAB_NAMES = WAYS.map { when (it) { Way.DRIVE -> TAB_DRIVE; Way.PHONE -> TAB_PHONE; Way.FILE -> TAB_FILE } }

    /** The way that is selected (or has the cursor) first: one that works in this build. */
    fun firstWay(ways: List<Way>, driveAvailable: Boolean): Int = ways.indexOfFirst { it != Way.DRIVE || driveAvailable }.coerceAtLeast(0)

    const val DRIVE_NOT_SET_UP = "Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen „Handy (WLAN)“ oder „Datei“."
    const val DRIVE_NOT_SET_UP_NO_FILE = "Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen die Übertragung per WLAN."

    /** The calm note on the Drive way of a build without a Google client. */
    fun driveMissingText(fileOffered: Boolean): String = if (fileOffered) DRIVE_NOT_SET_UP else DRIVE_NOT_SET_UP_NO_FILE

    const val DRIVE_WITH_PLAYLISTS = "Playlists und Zugangsdaten: enthalten (verschlüsselt)."
    const val DRIVE_WITHOUT_PLAYLISTS = "Playlists und Zugangsdaten: nicht enthalten. Mit einem Sync-Passwort werden sie verschlüsselt mitgesichert."

    /** One line on the Drive tab: what "Back up now" puts into the backup. */
    fun driveStatusLine(hasValidPassword: Boolean): String = if (hasValidPassword) DRIVE_WITH_PLAYLISTS else DRIVE_WITHOUT_PLAYLISTS

    /** What "Back up now" does: upload with playlists at once, or ask once for the password (decision Q3 a). */
    enum class BackupNow { WITH_PLAYLISTS, ASK }

    fun backupNow(passwordInFieldValid: Boolean): BackupNow = if (passwordInFieldValid) BackupNow.WITH_PLAYLISTS else BackupNow.ASK

    /** Does the restore card of a Drive backup show its own password field (F4)? */
    fun restoreNeedsPassword(hasSecure: Boolean, knownPasswordValid: Boolean, wrongOnce: Boolean): Boolean =
        hasSecure && (!knownPasswordValid || wrongOnce)

    /** The password a restore uses: the saved one while it works, otherwise what was typed in the card. */
    fun restorePassword(known: String, entered: String, wrongOnce: Boolean): String =
        if (SyncLogic.validPassphrase(known) && !wrongOnce) known else entered

    /** Playlists can be restored when the backup has none that are encrypted, or the password is long enough. */
    fun restoreCanProceed(hasSecure: Boolean, playlistsChosen: Boolean, password: String): Boolean =
        !(playlistsChosen && hasSecure && !SyncLogic.validPassphrase(password))

    // ---- T-376c: restore chooser of the first start (Add playlist screen) ----

    /** Fire TV has no document UI, so "From a file on this device" is hidden there (decision Q4). */
    fun fileOptionShown(fireTv: Boolean): Boolean = !fireTv

    /** The restore ways of the first start, in button order: Drive (always, T-493), Wi-Fi (always), file (not on Fire TV). */
    fun firstStartWays(fireTv: Boolean): List<Way> = buildList {
        add(Way.DRIVE)
        add(Way.PHONE)
        if (fileOptionShown(fireTv)) add(Way.FILE)
    }

    const val WAY_DRIVE = "Von Google Drive"
    const val WAY_PHONE = "Vom Handy oder Computer (WLAN)"
    const val WAY_FILE = "Aus einer Datei auf diesem Gerät"
    const val RESTORE_TITLE = "Woher kommt die Sicherung?"
    const val PHONE_STEPS = "Auf dem alten Gerät: Einstellungen > Sicherung > Handy (WLAN) > Sicherung herunterladen. Öffne danach diese Adresse und lade die Datei hoch."
    const val NO_PICKER = "Dieses Gerät hat keine Dateiauswahl. Nutze Google Drive oder die Übertragung per WLAN."
    const val DRIVE_SIGN_IN = "Melde dich mit Google an, um die Sicherungen in deinem Google Drive zu sehen."
    const val DRIVE_NONE = "Keine Sicherung in Google Drive gefunden."
    const val DRIVE_SEARCHING = "Sicherungen werden gesucht …"

    /** Label (German key) of a restore way on the first start. */
    fun wayLabel(w: Way): String = when (w) { Way.DRIVE -> WAY_DRIVE; Way.PHONE -> WAY_PHONE; Way.FILE -> WAY_FILE }

    /** Address of the restore page on the receiver of the Add playlist screen (route `/restore`, unchanged). */
    fun restoreUrl(address: String): String = address.trimEnd('/') + "/restore"

    // ---- T-376d: result of a restore (F9) ----

    /** Extra on the restart intent (`next`). Holds one of the NOTE_* codes, never a display text. Nothing is stored. */
    const val EXTRA_NOTE = "restore_note"
    const val NOTE_RESTORED = "restored"
    const val NOTE_UNDONE = "undone"

    const val NOTE_RESTORED_TEXT = "Sicherung wiederhergestellt."
    const val NOTE_RESTORED_NO_PLAYLIST_TEXT = "Sicherung wiederhergestellt. Füge deine Playlist hinzu, um deine Favoriten zu sehen."
    const val NOTE_UNDONE_TEXT = "Wiederherstellung rückgängig gemacht."
    const val NO_PLAYLISTS_LINE = "Diese Sicherung enthält keine Playlists. Füge deine Playlist nach dem Neustart wieder hinzu. Favoriten, Verlauf und Einstellungen bleiben erhalten."

    /** Note (German key) shown once after the restart, or null for an unknown code. */
    fun restartNote(code: String?, hasPlaylistAfterRestore: Boolean): String? = when (code) {
        NOTE_RESTORED -> if (hasPlaylistAfterRestore) NOTE_RESTORED_TEXT else NOTE_RESTORED_NO_PLAYLIST_TEXT
        NOTE_UNDONE -> NOTE_UNDONE_TEXT
        else -> null
    }

    /** Line on the restore card for a backup without playlists, or null when the backup has playlists. */
    fun noPlaylistsLine(hasSecure: Boolean, hasPlainPlaylists: Boolean): String? =
        if (hasSecure || hasPlainPlaylists) null else NO_PLAYLISTS_LINE
}
