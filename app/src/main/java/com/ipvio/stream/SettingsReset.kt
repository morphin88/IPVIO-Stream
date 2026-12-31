package com.ipvio.stream

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/**
 * Resets settings to their defaults, either for one settings tab or for all of them.
 * Only preferences are reset. Playlists, favorites, history, saved positions, API keys, sign-ins (Drive, VPN), the parental PIN,
 * private categories, the DNS server, the custom XMLTV and update addresses and the reminder lists stay as they are.
 * Which keys belong to which tab is defined in [SettingsResetLogic].
 */
object SettingsReset {
    private const val DEFAULT_REMINDER_LEAD_MIN = 5

    /** S14-04: steps after every reset. Settings rows that keep their value in `remember` read it again when it changes. */
    var count by mutableIntStateOf(0)
        private set

    /** Resets only the settings of one tab (tab ids: see [SettingsResetLogic]). Other tabs are not touched. */
    fun page(ctx: Context, page: Int) {
        if (!SettingsResetLogic.hasReset(page)) return
        AppSettings.resetKeys(ctx, SettingsResetLogic.appSettingsKeys(page))
        General.resetKeys(ctx, SettingsResetLogic.generalKeys(page))
        // Settings of this tab that live in their own stores
        when (page) {
            // S14-05: without its key the background falls back to the one of old installs; "Reset" means the default one
            SettingsResetLogic.DESIGN -> {
                AppSettings.setLook(ctx, Look.accentIdx, Look.custom, Look.DEFAULT_BG, Look.motionChoice, Look.uiScale, Look.custom2)
                AppIcon.set(ctx, AppIconLogic.DEFAULT.id)   // T-740
            }
            SettingsResetLogic.GENERAL -> {
                DevicePerf.set(ctx, DevicePerfLogic.AUTO)
                resetPhoneOrientation(ctx)
                PreviewRow.publish(ctx)   // the recommendations row of the TV home screen follows its switch at once
            }
            SettingsResetLogic.AUDIO -> AudioLevel.reset(ctx)
            SettingsResetLogic.VIEW -> {
                BrowsePrefs.set(ctx, true)
                CatPrefs.set(ctx, true)
            }
            SettingsResetLogic.MENU -> SidebarPrefs.set(ctx, SidebarPrefs.LEFT, false)
            SettingsResetLogic.HOME -> HomeLayout.reset(ctx)
            SettingsResetLogic.PLAYER -> {
                DualPrefs.init(ctx)
                DualPrefs.set(ctx, split = 0, size = 1, corner = 0)
                PlaybackPrefs.init(ctx)
                PlaybackPrefs.setQuality(ctx, QualityLogic.AUTO)
                PlaybackPrefs.setFallback(ctx, true)
                PlaybackPrefs.setProbe(ctx, true)
                PlaybackPrefs.setTunneling(ctx, false)
                PlaybackPrefs.setKeepFrame(ctx, true)   // T-676
                PlaybackPrefs.setReadAhead(ctx, false)   // T-719
                PlaybackPrefs.setPipHome(ctx, false)   // T-706
                // T-222: playback tuning back to the defaults (the old behaviour)
                PlaybackPrefs.setRetryLevel(ctx, PlaybackTuningLogic.NORMAL)
                PlaybackPrefs.setLiveFallback(ctx, false)
                PlaybackPrefs.setSoundMode(ctx, SoundModeLogic.AUTO)   // T-379c
                PlaybackPrefs.setFpsAlways(ctx, false)   // T-379f
                PlaybackPrefs.setHomePreview(ctx, PlaybackPrefs.homePreviewDefault(ctx)) // T-307g: off on a weak device
                DeadLinks.setHide(ctx, false)
                DeadLinks.setRetry(ctx, false)   // T-684
            }
            SettingsResetLogic.GENRES -> {
                IgnoredGroups.init(ctx)
                IgnoredGroups.clear(ctx)
                // Everything on again (maintainer, 23 Nov 2026): the categories hidden in the categories view and every
                // content language too. Before, only the ignored groups were cleared, so hidden categories and switched-off
                // languages stayed off and the reset looked like it did nothing. Private categories stay private.
                HiddenCats.showAll(ctx)
                SmartCatSettings.reset(ctx)   // T-276d: off again, the loaded lists stay
                SmartCatFetch.restart(ctx)
                LangFilter.init(ctx)
                if (LangFilter.hidden.isNotEmpty()) LangFilter.setAndApply(ctx, emptySet())
            }
            SettingsResetLogic.LIVE -> {
                LiveSettings.init(ctx)
                LiveSettings.setTimeshift(ctx, false)
                LiveSettings.setBufferMb(ctx, 512)
                LiveSettings.setRewindMin(ctx, 0)
                LiveSettings.setBufferDir(ctx, 0)
                LiveSettings.setRecDir(ctx, 0)
                LiveSettings.setRecPad(ctx, 3)
                LiveSettings.setUpIsNext(ctx, false)
                LiveSettings.setGenres(ctx, true)
                LiveSettings.setGuidePreview(ctx, false)
                LiveSettings.setCardColors(ctx, false)
                EventNames.setOn(ctx, false)
                EventNames.setZone(ctx, 0)
                ChannelLogos.setMode(ctx, LogoLogic.OFF)
                ChannelData.setOn(ctx, false)   // T-712: stays on while the parental PIN protects it
                Reminders.setLead(ctx, DEFAULT_REMINDER_LEAD_MIN)
                WatchList.setHours(ctx, WatchListLogic.DEFAULT_HOURS)
                WatchList.setInDesc(ctx, false)
                PlayerButtonPrefs.reset(ctx)
                DriveSync.setAutoRecordings(ctx, false)
                WebDav.setAuto(ctx, false)   // T-710: the folder and login stay
                resetGuideSwitches(ctx)
            }
        }
        count++
    }

    /**
     * Resets every setting. Runs the reset of each tab first, then the settings of the pages without a button of their own,
     * then clears what is left in the two settings files (for example the playlist refresh plan). The parental PIN and the
     * search history are kept.
     */
    fun all(ctx: Context) {
        for (p in SettingsResetLogic.ALL_PAGES) page(ctx, p)
        resetOtherPages(ctx)
        AppSettings.resetAll(ctx)
        General.resetAll(ctx)
        count++
    }

    /** S14-04: settings of pages without a reset button. Followed sports and leagues, teams, mutes and reminders stay. */
    private fun resetOtherPages(ctx: Context) {
        SportHubPrefs.resetLayout(ctx)   // T-404: order, parts and size of the Sports Hub
        SportHubPrefs.setJump(ctx, true)
        SportHubPrefs.setHideResults(ctx, false)
        SportHubPrefs.setShowField(ctx, true)
        SportAlerts.resetSettings(ctx)
        DiscoverStore.resetSettings(ctx)
        // Only when changed: both setters also wake the download engine. The storage location is not touched (it moves files).
        if (DownloadStore.wifiOnly(ctx)) DownloadStore.setWifiOnly(ctx, false)
        if (DownloadStore.autoDeleteDays(ctx) != 0) DownloadStore.setAutoDeleteDays(ctx, 0)
        AppUpdate.setAuto(ctx, true)
        CatPrefs.setTitleSort(ctx, CatSortLogic.NOT_SET)
        CatPrefs.clearOwnSorts(ctx)   // T-637: the own sort of single categories
        Boomer.reset(ctx)   // look and areas of the simple mode; the chosen channels and titles stay
    }

    /** The two switches of Live TV for an own TV guide. The guide is read again only when its order changes, as by the switch. */
    private fun resetGuideSwitches(ctx: Context) {
        Xmltv.loadSettings(ctx)
        if (!EpgShift.on) EpgShift.setOn(ctx, true)
        if (PublicGuides.countries.isNotEmpty()) {
            PublicGuides.clear(ctx)
            Xmltv.start(ctx, PlaylistStore.epgUrls, PlaylistStore.channels, force = true)
        }
        if (Xmltv.preferGuideLogos) Xmltv.setPreferGuideLogos(ctx, false)
        if (Xmltv.ownFirst) {
            Xmltv.setOwnFirst(ctx, false)
            Xmltv.start(ctx, PlaylistStore.epgUrls, PlaylistStore.channels, force = true)
        }
    }

    /** Phones and tablets: back to the default (landscape). Does nothing on TV devices. */
    private fun resetPhoneOrientation(ctx: Context) {
        val activity = generateSequence<Context>(ctx) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>().firstOrNull() ?: return
        if (MobilePrefs.isMobile(activity)) MobilePrefs.set(activity, true)
    }
}
