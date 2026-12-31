package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * T-607 (S21-07): every settings file the app names is either in the backup or on the list here, with the reason why not.
 * A new file fails this test until someone decides.
 */
class SettingsFilesBackupTest {
    /** Stays on this device on purpose: caches, state, sign-ins and settings of this hardware or network. */
    private val device = mapOf(
        "ipvio_crash" to "crash reports of this device",
        "ipvio_dead" to "links that failed on this device, learned again",
        "ipvio_drive" to "Google account of this device",
        "ipvio_sync" to "sync identity of this device",
        "ipvio_livesync" to "bookkeeping of the live sync",
        "ipvio_livesync_ext" to "bookkeeping of the further live sync areas (T-690)",
        "ipvio_trakt" to "Trakt sign-in of this device",
        "ipvio_keys" to "API keys: only sealed with a passphrase, see Backup.exportSync",
        "ipvio_mdblist" to "MDBList key, deliberately not carried (see MdbListApi)",
        "ipvio_profiles" to "carried: Profiles.META, added by Backup.fileNames",
        "ipvio_watchnext" to "what was put on the TV home screen",
        "ipvio_previewrow" to "what was put on the TV home screen",
        "ipvio_whatsnew" to "which notes were seen",
        "ipvio_tls" to "certificates accepted on this device",
        "ipvio_vpn" to "VPN of this device",
        "ipvio_dns" to "DNS of this network",
        "ipvio_webdav" to "network folder of this home with an encrypted password, only for this device (T-710)",
        "ipvio_jellyfin" to "sign-in at the own Jellyfin server, token encrypted, only for this device (T-709)",
        "ipvio_plannedrec" to "planned recordings with encrypted stream addresses, only for this device (T-707)",
        "ipvio_tour" to "what the clean-up changed on this device, only to undo it (T-705)",
    )

    /** Not carried today although a viewer sets something there: open, the backup keys are the maintainer's decision. */
    private val open = mapOf(
        "ipvio_audio" to "sound levelling of a profile",
        "ipvio_playback" to "playback options",
        "ipvio_plmode" to "content mode per playlist",
        "ipvio_plrefresh" to "refresh plan per playlist",
        "ipvio_section" to "playlist choice per section",
        "ipvio_subs" to "subtitle search settings",
        "ipvio_vod" to "download settings",
        "ipvio_reminders" to "reminders for shows",
    )

    /** Text that looks like a file name and is something else. */
    private val notFiles = setOf("ipvio_expiry", "ipvio_recommended", "ipvio_remind_ch", "ipvio_ser", "ipvio_sync_", "ipvio_live_", "ipvio_filter")

    @Test fun everySettingsFileIsBackedUpOrLeftOutWithAReason() {
        @Suppress("UNCHECKED_CAST")
        val carried = (Backup.javaClass.getDeclaredField("NAMES").apply { isAccessible = true }.get(Backup) as List<String>).toSet()
        val dir = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream").map(::File).firstOrNull { it.isDirectory }
            ?: error("sources not found")
        val literal = Regex("\"(ipvio_[a-z_]+)\"")
        val named = dir.listFiles().orEmpty().filter { it.extension == "kt" }
            .flatMap { f -> literal.findAll(f.readText()).map { it.groupValues[1] }.toList() }.toSet() - notFiles
        assertEquals("settings files without a decision", emptySet<String>(), named - carried - device.keys - open.keys)
        assertEquals("listed here and no longer in the app", emptySet<String>(), (device.keys + open.keys) - named)
        assertEquals("listed here and in the backup", emptySet<String>(), carried intersect (device.keys + open.keys))
    }
}
