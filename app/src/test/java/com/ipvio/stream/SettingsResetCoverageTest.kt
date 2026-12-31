package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * S14-04: both reset buttons left settings as they were. These tests read the sources, so a new setting that no reset knows
 * fails here: reset it in `SettingsReset`, or list it below with the reason why it stays.
 */
class SettingsResetCoverageTest {
    private val dir = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream")
        .map(::File).first { it.isDirectory }
    private fun source(name: String) = File(dir, name).readText()
    private val reset = source("SettingsReset.kt")

    /** Keys read by the `init` of a settings object. */
    private fun storedKeys(file: String, obj: String): Set<String> {
        val init = source(file).substringAfter("object $obj {").substringAfter("fun init(c: Context) {").substringBefore("\n    }")
        return Regex("""p\.(?:get\w+|contains)\("(\w+)"""").findAll(init).map { it.groupValues[1] }.toSet()
    }

    private fun pageKeys(of: (Int) -> Set<String>) = SettingsResetLogic.ALL_PAGES.flatMap { of(it) }.toSet()

    @Test fun everyGeneralKey_isResetByAPageOrKeptForAReason() {
        val kept = setOf(
            "start_channel",                   // a chosen channel with its own remove button
            "colour_keys", "sport_live",       // no page with a reset button; "Reset all" clears the file
            "refresh_mode", "refresh_interval", "refresh_hour", "refresh_minute", "refresh_dow",   // the same (playlist page)
            "refresh_daily_v2", "last_refresh",   // marker and state, no settings
            "home_tiles"                       // HomeLayout.reset
        )
        val stored = storedKeys("General.kt", "General")
        assertTrue(stored.containsAll(listOf("auto_start", "watch_next", "lang", "fit_y")))
        assertEquals(emptySet<String>(), stored - pageKeys(SettingsResetLogic::generalKeys) - kept)
    }

    @Test fun everyAppSettingsKey_isResetByAPageOrKeptForAReason() {
        val kept = setOf(
            "search_hist",                     // user data
            "merge_seasons",                   // decides the series ids, also kept by "Reset all"
            "menu_ver", "look_ver", "look_custom_was",   // one-time markers
            "buf_clean",                       // counter of the automatic buffer
            "choose_content_set", "choose_content", "choose_only_download",   // playlist page; "Reset all" clears the file
            "tz_mode"                          // old setting without a switch
        )
        val stored = storedKeys("Store.kt", "AppSettings")
        assertTrue(stored.containsAll(listOf("seek_step", "sub_edge", "menu_order", "sys_kb")))
        assertEquals(emptySet<String>(), stored - pageKeys(SettingsResetLogic::appSettingsKeys) - kept)
    }

    /**
     * Settings stored outside the two files above: every setter a settings page calls, with the call in `SettingsReset` that
     * brings it back to the default.
     */
    private val handled = mapOf(
        "AppIcon.set" to "AppIcon.set(ctx, AppIconLogic.DEFAULT.id)",   // T-740
        "DevicePerf.set" to "DevicePerf.set(", "MobilePrefs.set" to "MobilePrefs.set(",
        "BrowsePrefs.set" to "BrowsePrefs.set(", "CatPrefs.set" to "CatPrefs.set(", "SidebarPrefs.set" to "SidebarPrefs.set(",
        "DualPrefs.set" to "DualPrefs.set(", "DeadLinks.setHide" to "DeadLinks.setHide(",
        "DeadLinks.setRetry" to "DeadLinks.setRetry(",
        "PlaybackPrefs.setQuality" to "PlaybackPrefs.setQuality(", "PlaybackPrefs.setFallback" to "PlaybackPrefs.setFallback(",
        "PlaybackPrefs.setProbe" to "PlaybackPrefs.setProbe(", "PlaybackPrefs.setTunneling" to "PlaybackPrefs.setTunneling(",
        "PlaybackPrefs.setRetryLevel" to "PlaybackPrefs.setRetryLevel(", "PlaybackPrefs.setLiveFallback" to "PlaybackPrefs.setLiveFallback(",
        "PlaybackPrefs.setSoundMode" to "PlaybackPrefs.setSoundMode(", "PlaybackPrefs.setFpsAlways" to "PlaybackPrefs.setFpsAlways(",
        "PlaybackPrefs.setHomePreview" to "PlaybackPrefs.setHomePreview(",
        "PlaybackPrefs.setKeepFrame" to "PlaybackPrefs.setKeepFrame(",
        "PlaybackPrefs.setReadAhead" to "PlaybackPrefs.setReadAhead(",   // T-719
        "LiveSettings.setTimeshift" to "LiveSettings.setTimeshift(", "LiveSettings.setBufferMb" to "LiveSettings.setBufferMb(",
        "LiveSettings.setRewindMin" to "LiveSettings.setRewindMin(", "LiveSettings.setBufferDir" to "LiveSettings.setBufferDir(",
        "LiveSettings.setRecDir" to "LiveSettings.setRecDir(", "LiveSettings.setRecPad" to "LiveSettings.setRecPad(",
        "LiveSettings.setUpIsNext" to "LiveSettings.setUpIsNext(", "LiveSettings.setGenres" to "LiveSettings.setGenres(",
        "LiveSettings.setGuidePreview" to "LiveSettings.setGuidePreview(",
        "LiveSettings.setCardColors" to "LiveSettings.setCardColors(",
        "EventNames.setOn" to "EventNames.setOn(", "EventNames.setZone" to "EventNames.setZone(",   // T-700
        "WatchList.setHours" to "WatchList.setHours(", "WatchList.setInDesc" to "WatchList.setInDesc(",   // T-701
        "EpgShift.setOn" to "EpgShift.setOn(",   // T-702
        "ChannelLogos.setMode" to "ChannelLogos.setMode(",   // T-703
        "ChannelData.setOn" to "ChannelData.setOn(",   // T-712
        "PlaybackPrefs.setPipHome" to "PlaybackPrefs.setPipHome(",   // T-706
        "WebDav.setAuto" to "WebDav.setAuto(",   // T-710
        "Reminders.setLead" to "Reminders.setLead(", "DriveSync.setAutoRecordings" to "DriveSync.setAutoRecordings(",
        "Xmltv.setOwnFirst" to "Xmltv.setOwnFirst(", "Xmltv.setPreferGuideLogos" to "Xmltv.setPreferGuideLogos(",
        "AudioLevel.setMode" to "AudioLevel.reset(", "AudioLevel.setCustom" to "AudioLevel.reset(",
        "SportHubPrefs.setJump" to "SportHubPrefs.setJump(", "SportHubPrefs.setHideResults" to "SportHubPrefs.setHideResults(",
        "SportHubPrefs.setShowField" to "SportHubPrefs.setShowField(",   // T-713
        "SportHubPrefs.setStart" to "SportHubPrefs.resetLayout(", "SportHubPrefs.showTab" to "SportHubPrefs.resetLayout(",
        "SportAlerts.setEnabled" to "SportAlerts.resetSettings(", "SportAlerts.setRemindersOn" to "SportAlerts.resetSettings(",
        "DiscoverStore.setFlag" to "DiscoverStore.resetSettings(",
        "DownloadStore.setWifiOnly" to "DownloadStore.setWifiOnly(", "DownloadStore.setAutoDeleteDays" to "DownloadStore.setAutoDeleteDays(",
        "AppUpdate.setAuto" to "AppUpdate.setAuto(",
        "LangFilter.setAndApply" to "LangFilter.setAndApply(",
        "HomeLayout.set" to "HomeLayout.reset(", "HomeLayout.setShown" to "HomeLayout.reset("
    )

    /** Setters that no reset touches. */
    private val kept = setOf(
        "SportLeagues.setSport",                                   // what the user follows, like favorites
        "SportAlerts.setTeamMute", "SportAlerts.setGameMute",      // chosen per team and game
        "Xmltv.setCustom", "AppUpdate.setUrl",                     // own addresses
        "ChannelLogos.setOwn",                                     // T-703: own logos, chosen per channel
        "AppDns.set",                                              // DNS server: kept by both resets (maintainer decision)
        "Parental.setHide", "Parental.setHomeHide", "Parental.setPin", "Parental.setPinFor", "PrivateCats.setParental",   // child protection
        "Profiles.setAsk",                                         // part of the profile setup
        "Profiles.setAskAdultPin",                                 // T-688: child protection, only with the main PIN
        "Profiles.setPicture",                                     // T-721: part of the profile, like its name
        "Incognito.set",                                           // T-720: never stored, ends with the app
        "Parental.setPinOnly",
        "Kids.setAge", "Kids.setUnrated", "Kids.setLiveIds",       // T-688: settings of the Kids profile
        "PlaylistRefresh.set", "PlaylistMode.set"                  // per playlist
    )

    @Test fun everySetterOfASettingsPage_isKnownToTheReset() {
        val pages = listOf(
            "SettingsHub.kt", "SettingsExtra.kt", "LiveSettingsUi.kt", "NetSettings.kt", "SportSettings.kt",
            "DiscoverSettingsPage.kt", "DownloadUi.kt", "StudioPages.kt"
        )
        // General and AppSettings are covered key by key above; these names are no settings
        val call = Regex("""\b([A-Z]\w*)\.(set(?:[A-Z]\w*)?|showTab)\(""")
        val used = pages.flatMap { p -> call.findAll(source(p)).map { it.groupValues[1] + "." + it.groupValues[2] }.toList() }
            .filterNot { it.startsWith("General.") || it.startsWith("AppSettings.") }.toSet()
        assertTrue(used.containsAll(listOf("DevicePerf.set", "Xmltv.setOwnFirst", "AudioLevel.setMode")))
        assertEquals("new setting: reset it in SettingsReset or list why it stays", emptySet<String>(), used - handled.keys - kept)
        for ((setter, resetCall) in handled) assertTrue("$setter: $resetCall is not in SettingsReset", resetCall in reset)
    }

    @Test fun noReset_touchesTheDnsServer() {
        assertTrue("AppDns." !in reset)
    }

    @Test fun resetAll_runsEveryPage_customizeHomeIncluded() {
        assertEquals(SettingsResetLogic.RESETTABLE.toList() + SettingsResetLogic.HOME, SettingsResetLogic.ALL_PAGES)
        assertTrue("for (p in SettingsResetLogic.ALL_PAGES) page(ctx, p)" in reset)
        assertTrue("HomeLayout.reset(ctx)" in reset)
    }
}
