# Features

Feature register for version 1.7 (`versionName` in `app/build.gradle.kts`). The version reference was updated on 2026-12-30; task references were last updated on 2026-11-30 (T-091). The rows themselves were last checked against the code on 2026-11-23, so treat their notes as unverified for 1.5.x.

This file is the contract for what the app must keep doing. A feature is removed or hidden only after a decision by the maintainer, and the pull request must say so (see CLAUDE.md, section 6).

## How to read this table

- **Code anchor:** the main file or object that implements the feature. Line numbers are left out on purpose, because they go stale. Paths are relative to `app/src/main/java/com/ipvio/stream/`.
- **Code present:** checked that the anchor file exists and was read in this review. It does not mean the feature works.
- **Device tested:** `yes` only if the maintainer confirmed it on a device. `no` means the release notes say "not device tested yet". `unknown` means nobody has recorded a test. Nothing marked `no` or `unknown` is confirmed to work.
- Items marked **unverified** were not read in detail in this review.

## Playback and sources

| Feature | Code anchor | Code present | Device tested | Notes |
|---|---|---|---|---|
| Xtream Codes playlists | `XtreamApi.kt`, `XtreamLogic.kt` | yes | unknown | Falls back to `player_api.php` when `get.php` fails |
| Xtream backup servers with failover | `HostFailover.kt` | yes | no | T-009. See `docs/tasks/T-009-xtream-backup-servers.md` |
| Live TV fallback: own channels, switch on hang or failed start | `LiveFallbackLogic.kt`, `LiveFallbacks.kt`, `PlayerScreen.kt` | yes | no | T-532. Only with "Live TV: other quality on stutter". See `docs/tasks/T-532-live-tv-fallback-channels.md` |
| M3U playlists (URL and file) | `Models.kt`, `CatchupLogic.kt` | yes | unknown | |
| Stalker/Ministra portals | `StalkerApi.kt`, `StalkerLogic.kt`, `StalkerMore.kt`, `StalkerFind.kt` | yes | unknown | Series load on open. Only page 1 of each category loads at start; the detail page and search look for other titles on the portal by name (T-356). Search also looks up "the" + text, shows the look-up next to the hit count and goes on by itself when the request budget ran out (T-363). Search uses the portal's own search in every category, 4 at a time, with progress "Portal n/total"; portals that ignore it fall back to the name look-up (T-365) |
| Several playlists at once (multi view, "All playlists") | `MultiLogic.kt`, `AreaSource.kt`, `SectionPlaylistUi.kt`, `MultiView.kt`, `Header.kt`, `LiveTab.kt` | yes | no | Per section (T-051): Live TV, Movies and Series each pick any number of playlists, "All playlists" on top; ticking a playlist that is not loaded loads it next to the main list. Start page and search still use the shown set. The earlier "All playlists" entry depended on two or more shown playlists, see Known issues |
| Playlist edit window and per-playlist refresh plan | `PlaylistStore.kt`, `PlaylistRefresh.kt`, `PlaylistRefreshLogic.kt` | yes | no | 1.4.8 |
| Download location (internal storage or SD card / USB stick), moving the downloads | `DownloadStore.kt` (`baseDirs`, `moveTo`), `DownloadMoveLogic.kt`, `DownloadUi.kt` | yes | no | T-084. Local storage only, no cloud upload |
| Change the main server of a playlist; edit all playlists on the phone | `PlaylistStore.kt` (`replaceAddress`), `PlaylistEditDialog.kt`, `PhoneEdit.kt`, `PhoneImport.kt` | yes | no | T-082. The new address is checked before the old one is replaced; settings move with it. Phone page is English only |
| Sublist filter | `SublistStore.kt`, `SublistLogic.kt` | yes | unknown | Settings page "Sublists" removed in T-035. Saved filters stay on the device |
| Live TV and TV guide (XMLTV) | `Epg.kt`, `EpgFull.kt` | yes | unknown | |
| Own TV guide: fallback, guide logos, manual channel choice (T-153) | `EpgOverrideLogic.kt`, `EpgPicker.kt`, `Epg.kt` | yes | unknown | |
| Catch-up | `Catchup.kt`, `CatchupLogic.kt` | yes | unknown | Works only if the provider supplies it |
| Live rewind with buffer | `LiveTimeshift.kt`, `LiveTap.kt`, `TapLogic.kt` | yes | unknown | T-527: limited by buffer size or by a rewind time of up to 4 hours. Optionally on a USB stick or SD card. Not device tested |
| Recording | `Recorder.kt` | yes | unknown | |
| Second stream (picture-in-picture or split) | `DualView.kt` | yes | unknown | |
| Lazy series loading | `LazySeries.kt` | yes | unknown | |
| Live quality bundles | `LiveBundle.kt` | yes | unknown | |
| Technical stream info on the detail page | `MediaProbe.kt`, `MediaProbeLogic.kt` | yes | no | T-033. See `docs/tasks/T-033-media-probe.md` |
| Trailer playback | `TrailerPreview.kt`, `TrailerView.kt`, `TrailerViewLogic.kt`, `TrailerLogic.kt` | yes | yes | T-032, T-401 |
| Player | `PlayerScreen.kt` | yes | unknown | Protected area (CLAUDE.md, section 5) |

## Browsing, favorites and organisation

| Feature | Code anchor | Code present | Device tested | Notes |
|---|---|---|---|---|
| Trailer behind the detail page header (Prime Video style) and on the home screen | `TrailerPreview.kt`, `TrailerLogic.kt` | yes | yes | WebView under the Compose view with a hole in the backgrounds (`TrailerHole`); see CHANGELOG |
| Discover picks on the Android TV home screen (preview channel "Recommended for you") | `PreviewRow.kt`, `PreviewRowLogic.kt` | yes | no | Off by default; needs Discover and a TMDB key; API 26 and up with a TV provider |
| "Continue watching" on the Android TV home screen (Watch Next) | `WatchNext.kt`, `WatchNextLogic.kt` | yes | no | Off by default; API 26 and up with a TV provider |
| Home screen | `HomeScreen.kt`, `HomeParts.kt` | yes | unknown | Reported as lost after updates, see Known issues |
| Favorites for channels, movies and series | `Store.kt` (`Library`), `CatFavs.kt` | yes | unknown | |
| Manual order of favorites | `FavOrderLogic.kt`, `FavReorder.kt` | yes | no | T-014 and T-018 |
| Hide categories, ignore groups, language filter | `HiddenCats.kt`, `IgnoredGroups.kt`, `LangFilter.kt` | yes | unknown | |
| Private categories | `PrivateLogic.kt`, `PrivateCats.kt` | yes | no | T-028 |
| Genres and categories settings (tabs) | `SettingsHub.kt`, `CategoriesScreen.kt` | yes | no | 1.4.8 |
| Search and voice search | `SearchScreen.kt`, `SearchLogic.kt`, `VoiceSearch.kt` | yes | unknown | |
| Recently added | `RecentSortLogic.kt` | yes | unknown | |
| Profiles (max. 5) | `Profiles.kt` | yes | unknown | |
| Kids profile: kids titles up to an age, picked channels, leaving needs the main PIN | `Kids.kt`, `KidsLogic.kt`, `KidsScreen.kt`, `KidsSettings.kt` | yes (`KidsLogicTest`) | no | T-688, B-1090 to B-1096. Needs a TMDB key |
| "Always ask for the PIN at start" (off by default) | `Profiles.kt`, `KidsLogic.kt` | yes (`KidsLogicTest`) | no | T-688, B-1095 |
| Parental control | `Parental.kt`, `ParentalLogic.kt` | yes | unknown | 4-digit PIN, SHA-256 with salt, lock after 5 failed attempts for 60 s |
| Simple mode (simplified interface) | `Boomer.kt`, `BoomerExit.kt`, `BoomerSettings.kt`, `BoomerLogic.kt` | yes | unknown | |
| Styles: IPVIO, Minimal, Modern dark, Cinema, Compact, Soft, Weak device (background, menu, start page and cards in one step; colour theme stays) | `StyleLogic.kt`, `SettingsHub.kt` (`DesignPage`), `Store.kt` (`AppSettings.applyStyle`) | yes | no | T-212, issue #300; `docs/DESIGN.md` 2.6 |
| Demo mode ("Continue without playlist") | `DemoMode.kt` | yes | no | Memory only, nothing saved |
| Live quality bundles, reminders, screen-edge calibration | `Live.kt`, `FitCalibration.kt` | yes | unknown | |

## Smart categories

Plan: `docs/tasks/T-276-smart-categories-PLAN.md`. Storage: [ADR 0012](adr/0012-smart-category-storage.md).

| Feature | Code anchor | Code present | Device tested | Notes |
|---|---|---|---|---|
| 53 collections on Home, Movies, Series and in "Categories" | `CollectionRules.kt`, `SmartCatTitles.kt`, `HomeScreen.kt` | yes (`CollectionRulesTest`, `SmartCatLogicTest`) | no | T-276d, B-452. Off by default |
| Loading of the TMDB lists with consent, pause and continue | `SmartCatFetch.kt`, `SmartCatStore.kt` | yes (`SmartCatFetchLogicTest`, `SmartCatDbLogicTest`) | no | T-276c, B-451 |
| Anime hub: menu entry, switch All / Movies / Series, own categories | `AnimeHubLogic.kt`, `SmartCatTitles.kt` (`anime`), `HomeScreen.kt`, `Sidebar.kt` | yes (`AnimeHubLogicTest`) | no | T-276f, B-453. Off by default, asks again before it loads the anime lists |
| Marks by hand on the title page; smart categories in the backup | `SmartCatMarks.kt`, `SyncLogic.kt`, `Backup.kt` | yes (`SmartCatMarksTest`) | no | T-276h, B-631. The consent never travels |
| Hub titles hidden from Movies, Series, search and Home | `HubHide.kt`, `HomeScreen.kt`, `SearchScreen.kt`, `BrowseScreen.kt`, `HomeDb.kt` | partly (`HubHideSettingsTest`) | no | T-276i, B-632. Off by default |
| Kids hub: menu entry, age setting, only rated titles | `KidsHubLogic.kt`, `SmartCatFetch.kt` (ages), `SmartCatTitles.kt` (`buildKids`), `SmartCatSettingsBlock.kt` | yes (`KidsHubLogicTest`) | no | T-276g, B-634. Off by default, own consent. Not a lock. Live TMDB not checked |
| Settings tab "Smart categories" | `SmartCatSettingsBlock.kt`, `SmartCatTexts.kt`, `DictT276.kt` | yes (`SmartCatTextsTest`) | no | 16 languages, not reviewed by native speakers |

## Discover

Branch `claude/t-275-discover` (T-275a to T-275h), not in `dev` yet. Plan: `docs/tasks/T-275-ipvio-discover-PLAN.md` on `claude/upbeat-darwin-bldxit`. Storage: [ADR 0011](adr/0011-discover-storage.md).

| Feature | Code anchor | Code present | Device tested | Notes |
|---|---|---|---|---|
| Menu entry "Discover" (shown, dimmed with "Off", or hidden) | `DiscoverMenuLogic.kt`, `MenuLogic.kt` (area 13, in front of Settings), `Sidebar.kt` | yes (`DiscoverMenuLogicTest`) | no | T-275e, B-364. Existing users with a working TMDB key see it after the update (D3 reading, to be confirmed) |
| Discover screen: no-key and off states, picker "Mood" / "Time" / "Type", up to five suggestions with "Like", "Dislike" (own row), "Play", "More info", "Trailer", "My list", "Next" | `DiscoverScreen.kt`, `DiscoverScreenLogic.kt`, `DiscoverLogic.kt` | yes (`DiscoverScreenLogicTest`, `DiscoverLogicTest`) | no | T-275f, B-360. Only titles of the shown playlist with TMDB metadata; low coverage is shown as a note. "Start genre detection" from that note is not built |
| Candidate pool (cache per playlist, at most 12,000 titles) | `DiscoverPool.kt`, `DiscoverPoolLogic.kt` | yes (`DiscoverPoolLogicTest`) | no | T-275c. Build time and heap on a Fire TV not measured |
| Settings > Discover (eight switches, "Reset recommendation profile", "Clear recommendation history") | `DiscoverSettingsPage.kt`, `DiscoverSettingsLogic.kt`, `DiscoverStore.kt`, `DiscoverPrefsLogic.kt` | yes (`DiscoverSettingsLogicTest`, `DiscoverPrefsLogicTest`) | no | T-275d, B-363. "Update automatically" is stored but not wired yet |
| First-run intro and setup step for new users ("Turn on Discover", "Customize", "Skip for now") | `DiscoverIntro.kt`, `DiscoverIntroLogic.kt`, `MainActivity.kt` | yes (`DiscoverIntroLogicTest`) | no | T-275g, B-361. "Skip for now" = off, "Customize" = on; "new user" = fresh install (confirmed 17 Dec 2026) |
| Discover settings and profile in the backup, Wi-Fi transfer and Google Drive backup | `Backup.kt` (`NAMES`: `ipvio_discover`), `SyncLogic.kt` | yes (`DiscoverBackupTest`) | no | T-275h, B-362, decision D5. Restored with "Settings, profiles and hidden items"; the pool cache is not backed up; not part of the live sync |
| Texts in 15 languages | `DictT275.kt` | yes | no | Not reviewed by native speakers |

## Sports

| Feature | Code anchor | Code present | Device tested | Notes |
|---|---|---|---|---|
| Sports hub (ESPN, leagues, tables) | `SportHub.kt`, `SportToday.kt`, `SportSchedule.kt`, `SportMine.kt`, `SportChannels.kt`, `SportLeague.kt`, `SportUi.kt` | yes | no | Competitions added in 1.4.8 are off by default and their ESPN addresses are not verified |
| Sports alerts | `SportAlerts.kt`, `SportWatch.kt` | yes | no | 1.4.8 |
| Sports Hub settings | `SportSettings.kt`, `SportHubPrefs.kt` | yes | no | 1.4.8 |

## Network, privacy and connections

| Feature | Code anchor | Code present | Device tested | Notes |
|---|---|---|---|---|
| Own DNS server (plain and DNS over HTTPS, system fallback) | `AppDns.kt`, `DnsLogic.kt` | yes | no | T-049f |
| VPN with WireGuard (import a `.conf`, encrypted storage) | `AppVpn.kt`, `VpnLogic.kt`, `VpnSettings.kt` | yes | no | T-049e; connect at app start T-735 (off by default); warning when the tunnel ends or the server is silent T-736; kill switch for this app's traffic T-737 (off by default, `NetGate.kt`) |
| Certificate consent for plain HTTP (TLS fallback) | `TlsFallback.kt`, `TlsFallbackLogic.kt` | yes | no | Open security item: silent HTTPS-to-HTTP downgrade, see `docs/SECURITY.md` |
| Phone import, transfer, crash report | `PhoneImport.kt` | yes | unknown | Ports 8765-8775. Plain HTTP on the local network |
| Phone remote and phone search | `RemoteHub.kt`, `RemoteLogic.kt`, `RemoteUi.kt`, `RemoteMore.kt`, `RemoteNav.kt`, `RemoteBrowse.kt`, `RemoteKeyLogic.kt` | yes | unknown | Routes `/r` and `/b/CODE` are protected (CLAUDE.md, section 5). T-160: tabs Remote, Search, Setup; T-382: now playing card, tracks, quick start bar, touchpad (B-635); D-pad and keys (`key`); browsing with posters (`browse`, `info`); colour key labels (`ckeys`). `/b/CODE` is not in the code (T-037, T-160) |
| Color keys (press and hold) | `ColourKeyLogic.kt`, `RemoteNav.kt`, `MainActivity.kt` (`dispatchKeyEvent`), `General.kt` (`colour_keys`) | yes (`ColourKeyLogicTest`) | unknown | T-160c, B-153 |
| List import (Letterboxd, MAL, Trakt) | `ListImport.kt`, `ListImportUi.kt`, `ListImportApply.kt` | yes | unknown | |
| Trakt sync | `ListImportApply.kt`, `HomeScreen.kt`, `SettingsHub.kt` | yes | no | T-030 and T-031. **Unverified** how far the sync goes |
| TMDB / OMDb metadata | `Meta.kt`, `Config.kt` | yes | unknown | Only with the user's own keys. IMDb values come through OMDb |
| MDBList ratings on the detail screen | `MdbListApi.kt`, `MdbListLogic.kt`, `DetailScreen.kt`, `SettingsHub.kt` | yes | no | T-211 phase A (B-206, B-207). Only with the user's own MDBList key (Settings > API keys), stored encrypted in its own file, not in backups or the phone page. Shows Metacritic, Letterboxd, Trakt (and Roger Ebert, MyAnimeList when returned); never IMDb or Rotten Tomatoes, which come from OMDb. Cached per title for 7 days, failures for 1 hour. Rating field names of the API **unverified** |
| MDBList lists as categories in Movies and Series | `MdbListLists.kt`, `MdbListListsLogic.kt`, `ListImportApply.kt` (`ImportedLists`), `SettingsHub.kt` | yes | no | T-211 phase B (B-208). Up to 10 public lists by address or ID, only with the MDBList key; titles matched by title and year like the list import; refreshed once a day. List addresses device-wide and not backed up; matched title IDs in `ipvio_importedlists` (backed up) |

## Backup, sync and updates

| Feature | Code anchor | Code present | Device tested | Notes |
|---|---|---|---|---|
| Backup and restore (`ipvio_backup.json`) | `Backup.kt` | yes | unknown | Backup JSON keys are protected (CLAUDE.md, section 5). Since T-275h also `ipvio_discover` (Discover, B-362) |
| Backup with playlists encrypted by a password | `BackupPasswordLogic.kt`, `BackupPasswordUi.kt` | yes | no | T-668, B-995 |
| Google Drive backup and sync | `DriveSync.kt` (329 lines), `DriveLogic.kt`, `DriveUi.kt` | yes | no | Back in the code since 1.4.2 according to CLAUDE.md. Scope `drive.file`. See [GOOGLE_DRIVE.md](GOOGLE_DRIVE.md) |
| Updates via GitHub Releases | `AppUpdate.kt`, `Updater.kt`, `UpdateCard.kt`, `UpdateVerify.kt` | yes | unknown | Verified by Android signature. No hash check |
| Update card on first start (no longer shown since T-140; code kept, not mounted) | `UpdateCard.kt`, `UpdateCardLogic.kt` | no | unknown | T-014, T-025, T-140 |

## Languages

| Feature | Code anchor | Code present | Device tested | Notes |
|---|---|---|---|---|
| UI languages | `I18nCore.kt`, `Dict*.kt` | yes | unknown | 16 codes: de, en, tr, bs, hr, sr, es, fr, it, nl, ar, pl, zh, pt, he, uk. Arabic with right-to-left layout (T-029) |

## Removed or not in the repository

| Feature | Status | Notes |
|---|---|---|
| Licence system | not in the repository | Removed on purpose when the project became open source |
| IMDb dataset import | removed | Only clean-up of old files remains |
| Sublists page in Settings | removed (T-035) | Saved sublist definitions stay on the device |

## Known issues (open, from the review of 2026-11-23)

- **"All playlists" can disappear.** The entry depends on several playlists being shown together. The list of shown playlists is stored as hashes of the playlist addresses (`PlaylistStore.kt`, `key()`). The cause is not confirmed. Needs a device check.
- **Home screen lost after updates** was reported by the maintainer. No cause found yet.
- **Google Drive status conflicts with older notes.** This file said "removed in 1.2" until now. CLAUDE.md says Drive is back since 1.4.2. The code confirms `DriveSync.kt`. Its device status is unknown.

## Planned

- No new features until the known issues above are resolved and checked on a device.
