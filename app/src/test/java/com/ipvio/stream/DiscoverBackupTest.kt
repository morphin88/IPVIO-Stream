package com.ipvio.stream

import org.junit.Assert.*
import org.junit.Test
import java.io.File

/**
 * T-275h (decision D5): `ipvio_discover` travels with the file backup, the Wi-Fi transfer and the Google Drive backup.
 *
 * `Backup.NAMES` is private in an Android file (`Backup.kt` uses `Context`, `org.json`, `Base64`), so the list is read
 * from the source text here instead of being moved into a new logic file (the list is protected, CLAUDE.md section 5;
 * the smallest change is one entry). The rules that decide what travels and what is restored are in [SyncLogic].
 */
class DiscoverBackupTest {
    /** The list as it was before T-275h, in its order. A change here needs the maintainer (CLAUDE.md section 5). */
    private val before = listOf(
        "ipvio_general", "ipvio_settings", "ipvio_lib", "ipvio_quality", "ipvio_hist", "ipvio_watch",
        "ipvio_catfavs", "ipvio_variants", "ipvio_guide", "ipvio_browse", "ipvio_cat", "ipvio_lang",
        "ipvio_chlists", "ipvio_tracks", "ipvio_eprog",
        "ipvio_livetv", "ipvio_side", "ipvio_mobile", "ipvio_upd",
        "ipvio_sportfavs", "ipvio_sportalerts", "ipvio_sportleagues", "ipvio_sporthub", "ipvio_sportfix", "ipvio_hidecats",
        "ipvio_browselang", "ipvio_ignored", "ipvio_livequal",
        "ipvio_homelayout", "ipvio_boomerlayout", "ipvio_boomer",
        "ipvio_dual", "ipvio_live", "ipvio_newep", "ipvio_importedlists", "ipvio_resumelog",
        "ipvio_catorder", "ipvio_privatecats", "ipvio_vodcatfavs", "ipvio_sportset", "ipvio_playerbtns", "ipvio_epgmap"
    )

    private fun source(path: String): String {
        // Gradle runs unit tests in the module folder (app/); a run from the repository root is allowed too.
        val f = listOf(File("src/main/java/com/ipvio/stream/$path"), File("app/src/main/java/com/ipvio/stream/$path"))
            .firstOrNull { it.isFile } ?: error("source file not found: $path")
        return f.readText()
    }

    private fun backupNames(): List<String> {
        val src = source("Backup.kt")
        val start = src.indexOf("private val NAMES = listOf(")
        assertTrue("Backup.NAMES not found", start >= 0)
        val body = src.substring(start, src.indexOf("\n    )", start))
        return Regex("\"(ipvio_[a-z0-9_]+)\"").findAll(body).map { it.groupValues[1] }.toList()
    }

    @Test fun discoverIsInTheBackupList_once_afterTheOlderNames() {
        val names = backupNames()
        assertEquals(1, names.count { it == DiscoverPrefsLogic.FILE })
        assertEquals(DiscoverPrefsLogic.FILE, names[before.size])
    }

    @Test fun existingNamesUnchanged_sameOrder() {
        assertEquals(before, backupNames().take(before.size))
        // T-276h (decision D3): smart categories; T-532: own fallback channels; T-625: TV guide switches; T-688: live channels of the
        // Kids profile; T-701: reminder words; T-703: logos, appended at the end
        assertEquals(listOf(DiscoverPrefsLogic.FILE, SmartCatPrefsLogic.FILE, "ipvio_fallbacks", "ipvio_epg", "ipvio_kidslive", "ipvio_watchlist", "ipvio_logos"), backupNames().drop(before.size))
        assertEquals(backupNames().size, backupNames().toSet().size)
    }

    @Test fun noDeviceSecretOrCacheFileInTheList() {
        val names = backupNames()
        // API keys only travel encrypted; sync id, live sync state, Drive token, VPN and MDBList key stay on the device.
        for (n in listOf("ipvio_keys", "ipvio_sync", "ipvio_livesync", "ipvio_drive", "ipvio_vpn")) assertFalse(n, n in names)
        assertFalse(names.any { it.contains("pool") })
    }

    @Test fun discoverFileIsProfileScoped() {
        // Profiles.SCOPED holds the constant (T-275c): a profile delete clears ipvio_discover_p<ID>, and the backup
        // writes one file per profile with the same suffix (Profiles.scopedName).
        assertTrue(source("Profiles.kt").contains("DiscoverPrefsLogic.FILE"))
        assertEquals("ipvio_discover", DiscoverPrefsLogic.FILE)
    }

    @Test fun discoverTravelsAndIsRestoredWithSettings() {
        for (n in listOf("ipvio_discover", "ipvio_discover_p2", "ipvio_discover_p14")) {
            assertEquals("ipvio_discover", SyncLogic.baseName(n))
            assertTrue(n, SyncLogic.travels(n))
            assertEquals(SyncLogic.Category.SETTINGS, SyncLogic.categoryOf(n))
            assertTrue(SyncLogic.shouldRestore(n, setOf(SyncLogic.Category.SETTINGS)))
            // Restoring only favorites or only history leaves the Discover file as it is.
            assertFalse(SyncLogic.shouldRestore(n, setOf(SyncLogic.Category.FAVORITES, SyncLogic.Category.HISTORY)))
        }
    }

    @Test fun noDiscoverKeyIsDeviceOnly() {
        val keys = listOf(
            DiscoverPrefsLogic.K_ON, DiscoverPrefsLogic.K_MENU_OFF, DiscoverPrefsLogic.K_PICKER, DiscoverPrefsLogic.K_PERSONAL,
            DiscoverPrefsLogic.K_LEARN, DiscoverPrefsLogic.K_EXPLAIN, DiscoverPrefsLogic.K_AUTO_UPDATE,
            DiscoverPrefsLogic.K_USE_HISTORY, DiscoverPrefsLogic.K_LIKED, DiscoverPrefsLogic.K_DISLIKED,
            DiscoverPrefsLogic.K_MOODS, DiscoverPrefsLogic.K_HISTORY, DiscoverPrefsLogic.K_LAST
        )
        for (k in keys) assertFalse(k, SyncLogic.deviceOnlyKey("ipvio_discover_p3", k))
    }
}
