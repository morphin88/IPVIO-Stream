# Architecture

arc42 overview for version 1.5.8 (versionCode 24). Counts, versions, libraries, storage and Android components were checked on 24 Dec 2026 (T-609) against the audit integration branch. Other facts come from the refactoring audit of 2026-11-11 (commit `b65e838`, tag `V1.3`) and are not re-checked unless marked. Unknowns are marked **TODO**. See [DIAGRAMS.md](DIAGRAMS.md) for the C4 diagrams.

All Kotlin files are in `app/src/main/java/com/ipvio/stream/`, so file names below carry no path.

## 1. Introduction and goals

- IPVIO Stream is a free, open-source IPTV player (GPL-3.0) for Android TV, Google TV and Fire TV.
- It plays content from the user's own playlist providers (Xtream, Stalker/Ministra, M3U). It does not supply content.
- TODO: quality goals in priority order (not stated in the audit).

## 2. Constraints

| Constraint | Value | Source |
|---|---|---|
| Gradle wrapper | 9.9.4 | `gradle/wrapper/gradle-wrapper.properties:5` |
| Android Gradle Plugin / Kotlin Compose plugin | 9.4.1 / 2.5.0 | `gradle/libs.versions.toml:3-8` |
| compileSdk / targetSdk / minSdk | 37.1 / 37 / 24 | `app/build.gradle.kts:30-38` |
| Java source/target | 11 | `app/build.gradle.kts:100-101` |
| Gradle daemon toolchain | 25 | `gradle/gradle-daemon-jvm.properties` |
| CI Java version | 21 | `.github/workflows/build.yml:22` |
| Modules | one (`:app`) | `settings.gradle.kts:26` |
| Debug build | own application ID suffix `.test`, installable next to the release app | `app/build.gradle.kts:65` |

## 3. Context and scope

External actors and systems (details in [DIAGRAMS.md](DIAGRAMS.md)):

- **User**: controls the app with the TV remote; uses a phone browser for playlist import, transfer and search.
- **TV device**: Android TV, Google TV or Fire TV; runs the app.
- **Playlist providers**: Xtream, Stalker/Ministra portals, M3U URLs or files. Provided by the user.
- **TMDB and OMDb**: metadata, only with the user's own API keys.
- **TheSportsDB** and **CFL feeds**: additional competitions of the sports hub, off by default (T-647).
- **ESPN**: data for the sports hub.
- **GitHub Releases**: source of app updates.
- **List import sources**: Letterboxd, MAL, Trakt (`ListImport.kt`).
- **Google Drive**: optional backup and device sync with the user's own account, scope `drive.file` (`DriveSync.kt`, `LiveSync.kt`; see [GOOGLE_DRIVE.md](GOOGLE_DRIVE.md)).

TODO: EPG (XMLTV) source: whether it always comes from the playlist provider is not verified.

## 4. Solution strategy

- Single-module Kotlin app, UI in Jetpack Compose (`ui` and `foundation` only, **no material3**; own `Text` in `Lang.kt`).
- Playback with Media3 ExoPlayer (HLS, DASH); the FFmpeg audio decoder is loaded by reflection (`Class.forName`, `SoftAudio.kt:34`).
- State lives in global singletons (`object`) with Compose `mutableStateOf`. No dependency injection, no ViewModel.
- Settings and user data in SharedPreferences and files ([ADR 0003](adr/0003-shared-prefs-no-database.md)). SQLite is used for playlist titles (`CatalogDb.kt`, next point) and for the smart category cache (`SmartCatStore.kt`).
- Playlist titles: every playlist keeps its titles in one SQLite database per playlist (`pl_<key>.db`, framework `SQLiteOpenHelper`, the "database mode", the default since T-272, [ADR 0008](adr/0008-playlist-database-default.md)); memory holds a window (live channels, the user's titles and the newest titles; a list that fits the memory budget and has at most 60,000 movies and series keeps every title there, a larger list only the newest 3,000 movies and 2,000 series, `CatalogModeLogic.START_WINDOW_BUDGET`, T-288) and the screens that need the whole list read the database. The stored window (`pl_<key>.bin`) is the fast start and the database opens at the start to be checked. A playlist that was in the memory mode builds its database once in the background from the stored whole list (`pl_<key>.m3u.gz`), no old file is removed. A playlist whose database cannot be written stays on the memory path; `CatalogSwitch.EVERY_PLAYLIST` is the rollback switch. See [ADR 0007](adr/0007-playlist-titles-in-sqlite.md) and `docs/tasks/T-108-playlist-database.md`.
- Home snapshot (T-285c): a small file per playlist and profile (`pl_<key>.home`, `pl_<key>_p<id>.home`, the stored-list format of `PlaylistCacheIO`) holds the entries the home page showed last time. It is read before the stored list at a cold start, so the home page shows its rows before the whole list is read; the whole list replaces it. It is a cache: not backed up, deleted with the playlist, rewritten when the home rows change.
- Trending list (T-285e): `trending_v1.txt` (one file for all profiles: a header line with the time it was fetched, then one normalised title per line) holds TMDB's trending titles of the week. It is read at launch next to the cover index, used for at most 7 days, and fetched again in the background (for the next start) when older than 6 hours. It is a cache: not backed up.
- UI text: the German string is the translation key. See [ADR 0002](adr/0002-german-text-as-i18n-key.md).
- R8 runs over the whole app in the release build; the app's own code is kept unchanged (not device tested yet). See [ADR 0005](adr/0005-r8-whole-app.md).

## 5. Building block view

Technology stack (audit section 3):

| Area | Current state | Source |
|---|---|---|
| Navigation | no navigation library; `tab` state in `MainActivity` (`remember`) plus focus objects | `MainActivity.kt:596`, `Nav.kt:16-88` |
| Dependency injection | none; 678 top-level `object` declarations in 559 files, logic objects included (count 24 Dec 2026) (e.g. `PlaylistStore`, `AppSettings`, `Config`, `Profiles`) | `PlaylistStore.kt:60`, `Store.kt:40` |
| State | global Compose states in singletons (26 lines with `mutableStateOf` each in `Store.kt` and `PlaylistStore.kt`) | count 24 Dec 2026 |
| ViewModel | none | count 24 Dec 2026 |
| Player | Media3 ExoPlayer, HLS, DASH, UI, inspector 1.11.1 | `app/build.gradle.kts:119-127` |
| Network | OkHttp 4.12.0, shared client `Net.base` | `Net.kt:11` |
| Images | Coil 2.7.0, memory share depends on RAM class | `DevicePerf.kt:53`, `Mem.kt:40` |
| Background work | WorkManager 2.10.0: playlist refresh, playlist expiry, Google Drive backup and recording upload | `Updater.kt`, `PlaylistExpiry.kt`, `DriveAutoBackup.kt`, `DriveRecUpload.kt` |
| Storage | SharedPreferences, files, SQLite (playlist titles, smart category cache) | ADR 0003, 0007, 0012 |
| JSON | `org.json`, used in 38 files | count 24 Dec 2026 |
| Package layout | flat: 865 files, 135,470 lines in `com.ipvio.stream` (main source), 401 of them `*Logic.kt`; 569 test files | count 24 Dec 2026 |

Android components declared in `AndroidManifest.xml:54-90`: `MainActivity`, `RestartActivity` (process `:restart`), `FileProvider`, `ReminderReceiver`, `VodDownloadService` (type dataSync), `RecordService` (type dataSync), `BootReceiver` (exported).

Application class `IpvioApp` (T-737): its only work is to install the gate of the VPN kill switch (`NetGate`) before anything can send a request, also in processes started by WorkManager, an alarm or a boot receiver.

Logical building blocks, derived from the audit's feature table. The package is flat, so these are groupings, not packages:

| Block | Main files |
|---|---|
| UI | `MainActivity.kt`, `HomeScreen.kt`, `HomeParts.kt`, `DetailScreen.kt`, `SettingsHub.kt`, `LiveTab.kt`, `Boomer.kt`, `Nav.kt` |
| Player | `PlayerScreen.kt` (with `PlayerScreenTypes.kt`, `PlayerViewSetup.kt`, `PlayerOverlays.kt`, `PlayerStream.kt`, `PlayerSettingsPanels.kt`, T-222 phase 3), `PlayerLogic.kt`, `PlayerGuide.kt`, `LiveTimeshift.kt`, `LiveCopy.kt` + `LiveCopyLogic.kt` (queued copy of the live channel, T-267), `TsSpliceExtractor.kt` + `TsSpliceLogic.kt` (continuous live TS sample times, T-268), `Recorder.kt`, `DualView.kt`, `MultiView.kt`, `SoftAudio.kt` |
| Playlist sources | `XtreamApi.kt`, `StalkerApi.kt`, `PlaylistStore.kt`, `Models.kt` (M3U), `MultiLogic.kt`, `LazySeries.kt`, `Catchup.kt` |
| TV guide and metadata | `Epg.kt`, `Meta.kt`, `Config.kt` |
| Sports hub | `SportHub.kt`, `SportLeague.kt`, `SportAlerts.kt` |
| Phone server | `PhoneImport.kt`, `RemoteHub.kt`, `RemoteLogic.kt`, `RemoteUi.kt` |
| Local data | `Store.kt`, `Profiles.kt`, `Backup.kt`, `Secrets.kt`, `Parental.kt`, `ParentalLogic.kt` |
| Discover (T-275) | `DiscoverScreen.kt` (screen, `DiscoverGate`, `DiscoverSession`), `DiscoverIntro.kt`, `DiscoverSettingsPage.kt`, `DiscoverStore.kt`, `DiscoverPool.kt`; pure logic with JVM tests: `DiscoverLogic.kt` (engine), `DiscoverPrefsLogic.kt`, `DiscoverPoolLogic.kt`, `DiscoverScreenLogic.kt`, `DiscoverMenuLogic.kt`, `DiscoverSettingsLogic.kt`, `DiscoverIntroLogic.kt`; texts in `DictT275.kt` |
| Network and security | `Net.kt`, `TlsFallback.kt`, `NetGate.kt`, `GatedDataSource.kt` (VPN kill switch, T-737: every new network path must pass it, see `docs/SECURITY.md`) |
| Updates | `AppUpdate.kt`, `Round17Logic.kt` (contains `UpdateLogic`), `Updater.kt` |
| Languages | `Lang.kt`, `I18nCore.kt` (16 languages), dictionaries `Dict*` |

TODO: call directions between blocks are not verified. The audit gives no call graph.

Libraries (all declared with versions in `app/build.gradle.kts`; the version catalog holds only two plugins):

| Library | Use | Note |
|---|---|---|
| compose-bom 2026.12.00, `ui`, `foundation` | everywhere | |
| activity-compose 1.13.0 | imported in 27 files | |
| media3-exoplayer 1.11.1 | player | |
| media3-exoplayer-hls, -dash | no imports; found by Media3 at runtime | do not remove (`app/build.gradle.kts:120-122`) |
| media3-ui | `PlayerScreen.kt`, `PlayerViewSetup.kt`, `DualView.kt`, `FrameRateProbe.kt` | |
| media3-inspector 1.11.1 | `MediaProbe.kt` | |
| WireGuard tunnel 1.0.20260102 | `AppVpn.kt` | |
| Jellyfin media3-ffmpeg-decoder 1.9.0+1 | loaded by reflection | version gap to Media3 1.11.1, not tested on a device |
| okhttp 4.12.0 | imported in 27 files | |
| coil-compose 2.7.0 | imported in 24 files | |
| xz 1.13 (`org.tukaani:xz`) | `EpgStreamLogic.kt`, `Epg.kt` | unpacks `.xz` TV guides (T-678) |
| work-runtime-ktx 2.10.0 | see "Background work" above | |
| junit 4.13.2 | tests | |
| androidx.core (FileProvider), lifecycle | transitive, no own declaration | `AppUpdate.kt:10`, `PlayerScreen.kt:79-80` |

Not checked: library freshness and known vulnerabilities (OSV-Scanner has not been run).

## 6. Runtime view

**App start** (checked against the code, T-047, T-069, T-093):

1. `MainActivity.onCreate` reads the settings, then starts two helper threads: the stored playlist is read ahead (`PlaylistStore.preread`) and the dictionary of the UI language is parsed (`Lang.prewarm`).
2. The first composition (`AppContent`) loads the stored playlist (`PlaylistStore.load(..., startup = true)`, takes the read-ahead result) and, at the same time, the stored TMDB metadata index (`MetaRepo.loadIndex`, T-093). The home screen takes the index over as soon as it is in memory (`MetaRepo.indexReady`).
3. The stored TV guide is read from the cache folder about 1.5 s after the list is shown (`Xmltv.start`, `EpgCacheLogic`, T-093). The guide file is downloaded again only when the stored copy is older than 12 h (or after an hour when it is incomplete, T-566), the guide addresses or the channels changed, or the user reloads by hand.
4. A due playlist refresh starts 4 s after the list is shown and runs at background priority (`BgWork.io`). The genre detection, the search index and the movie source index wait until that load has finished (at most 2 minutes, `BgWorkLogic`), so they run once on the new list.
5. The genre detection (`Classifier` in `Store.kt`, only with a TMDB key) works on titles that are new or still without a country, one step per title: the search (`MetaRepo.basic`) and the country details (`MetaRepo.fillCountry`) together (T-233). A title whose search finds no match is stored as "not found". An unchanged list sends no search. Stored data does not expire (T-511): after the new titles, one details request is sent for each of the oldest entries that are older than 30 days ("not found": 90 days, searched again), at most a twentieth of the list in 24 hours; titles that left the list and were not fetched for 180 days leave the index (files kept). Each pass writes its counts to Settings > Diagnostics and to the log (tag `IPVIO-META`). A name with Arabic letters that finds nothing is searched again in the shorter forms of `MatchLogic.retries` (B-799).

**Playlist change and the root screen** (T-263): `AppContent` does not read `PlaylistStore.channels` or `PlaylistStore.loading` while composing. Background jobs that follow the list run in `LaunchedOnList` (a snapshot flow over `PlaylistStore.channels`, cancelled and restarted on a new list); screens that take the list as a parameter (player, detail, person, browse, Boomer) get it from `WithChannels`, which reads it in its own scope; the screen-awake flag is read in `PlaylistKeepAwake`. `RootListLogic.kt` holds `IdentityMemo` (the live channels, computed once per list object). The list is still read where it is shown (`HomeScreen`).

**Live TV group index** (T-264): `GroupIndexLogic.kt` (no Android imports) holds `GroupIndex` (channels per provider group in the category order, the count of a group is the size of its list, source-filtered group maps kept for the last three source selections), `IdentityKey` (a `remember` key that compares by object identity, because `Item` is a data class and a list key is compared by content) and `LiveCatLayoutLogic` (the rows of the Live TV category column). `HomeScreen.buildHome` takes the live channels and their groups from `LiveHomeCache` (last list and category order, emptied with `HomeCache`), so a rebuild for genre progress, trending or the adult filter does not group the live channels again and `keepLiveLists` finds identical objects. `LiveTab` keeps the group index of the home data in `LiveListCache.groups`, asks it for the source filter, and builds the category column once per change of its inputs (`remember(IdentityKey(groups), ...)`). Counts need no separate cache: they are list sizes. Hidden categories only leave the column; the channels of a hidden category stay in "All channels" (unchanged).

**Discover** (T-275, checked against the code on `claude/t-275-discover`, 17 Dec 2026; not device tested):

1. Nothing runs at app start. The menu entry (area 13) asks `DiscoverMenuLogic.entry` with the effective main switch (`DiscoverPrefsLogic.effectiveOn`: stored `on`, else on when a TMDB key works, decision D3 reading still to be confirmed) and `menuOff`.
2. Opening the area: no key = "No TMDB key"; off = "Discover is off"; no stored choice = the intro (`DiscoverIntroLogic.showIntro`). Only the ready state calls `DiscoverPool.get` on `BgWork.io`.
3. Pool: in the database mode read from the cache file when its stamp is valid, else from the playlist database in steps of 400 (`Catalog.byMks`) with the shown-list filters and the TMDB slim index (`MetaRepo`), one per TMDB title, at most 12,000, then written to `files/discover/pool_<playlist key>.tsv`; in the memory mode one walk over `PlaylistStore.channels`, no file. Main switch off cancels the build and drops the pool (`DiscoverPool.off`).
4. Picker (mood, time, type) → `DiscoverLogic` filters, scores against the profile in `ipvio_discover` (likes, "not interested", moods, history when allowed), keeps variety and returns up to five playlist items; at most 30 TMDB detail requests per request for the top-up (`MetaRepo.extended`). "More like this" uses `CreditsRepo` and the existing playlist matching. Play goes through the existing `start` of `MainActivity`.
5. Reactions are written to `ipvio_discover` only when learning is allowed (`DiscoverPrefsLogic.mayLearn`). Leaving the area clears `DiscoverSession` and frees the pool in memory (`DiscoverPool.release`).

TODO: playback start, playlist refresh by the user, phone import.

## 7. Deployment view

- Distribution: APK in GitHub Releases. In-app update checks GitHub Releases once a day (`AppUpdate.kt:28-34, 138`). Signing: see [RELEASE.md](RELEASE.md).
- CI: `build.yml` runs unit tests and a debug build on push to `dev` and on pull requests; the bench build only on manual runs. `release.yml` runs on push to `main`: tests, lint report (not blocking yet), signed release APK, then the GitHub release `v<versionName>` with `IPVIO-Stream.apk` and `update.json`. `pr-checks.yml` warns when app code changes without test changes. `issue-helper.yml` answers new issues with Claude, read only (T-487). `build.yml` and `release.yml` pin commit SHAs.
- Branches and release rules: [CLAUDE.md](../CLAUDE.md) section 16 and [ADR 0006](adr/0006-branch-model-and-release-pipeline.md).
- Network ports: the phone server uses ports 8765-8775 (`PhoneImport.kt:343`).

## 8. Cross-cutting concepts

- **Security configuration**: `allowBackup=false`, `usesCleartextTraffic=true`, `largeHeap=true`, no `networkSecurityConfig` (`AndroidManifest.xml:48-50`). Details: [SECURITY.md](SECURITY.md).
- **Memory**: the Coil image memory share depends on the RAM class (`Mem.kt:40`); the manifest sets `largeHeap`. TODO: other memory handling is not verified.
- **Background work** (T-093): long jobs the viewer does not wait for (TV guide, archive list, genre detection, search and movie source index, silent refresh at start) run on `BgWork.io`, the IO threads at a lower thread priority (nice 5) while such a job runs. The long-lived background scopes (guide, archive, genre detection, downloads, Trakt, Stalker, list filter) carry `BgWork.guard`: an error that escapes a job is written to Settings > Diagnostics instead of ending the app.
- **Profiles**: up to 5; profile files use the suffix `_p<ID>`, profile 0 keeps the original names (`Profiles.kt:49, 107`, CLAUDE.md section 5).
- **Discover data** (ADR 0011): settings and recommendation profile in `ipvio_discover` per profile (in `Profiles.SCOPED` and, since T-275h, in `Backup.NAMES`); candidate pool as a cache file `files/discover/pool_<playlist key>.tsv`, not backed up. No database, no new dependency.
- **Smart category data** (ADR 0012, T-276b, loaded by `SmartCatFetch` only with the user's consent, matched with the playlist by `SmartCatTitles`): cache `files/smartcat.db` (rebuilt on a schema change, not backed up); settings and marks in `ipvio_smartcat` per profile (in `Profiles.SCOPED`, not in the backup until T-276h).
- **Lint**: `UnsafeOptInUsageError` is disabled globally (`app/build.gradle.kts:109`).

## 9. Architecture decisions

- [ADR 0001](adr/0001-no-r8-for-now.md): R8 off (superseded by ADR 0005).
- [ADR 0006](adr/0006-branch-model-and-release-pipeline.md): branches `main` and `dev`, release pipeline, test rule.
- [ADR 0002](adr/0002-german-text-as-i18n-key.md): German text is the translation key.
- [ADR 0003](adr/0003-shared-prefs-no-database.md): SharedPreferences and files, no database (superseded for playlist titles by ADR 0007).
- [ADR 0005](adr/0005-r8-whole-app.md): R8 over the whole app, own code kept (0004 exists only on the old branch `perf/T-007`).
- [ADR 0007](adr/0007-playlist-titles-in-sqlite.md): playlist titles in an on-device SQLite database (supersedes ADR 0003 for playlist titles only).
- [ADR 0011](adr/0011-discover-storage.md): Discover settings and profile in SharedPreferences per profile, candidate pool as a cache file; `ipvio_discover` is in the backup.
- [ADR 0012](adr/0012-smart-category-storage.md): TMDB lists and age ratings of the smart categories in the cache `smartcat.db`, choices of the user in `ipvio_smartcat` per profile.

## 10. Quality requirements

TODO: not stated in the audit. Current test and lint state: [TESTING.md](TESTING.md), [quality/baseline-2026-11-11.md](quality/baseline-2026-11-11.md).

## 11. Risks and technical debt

See [TECH-DEBT.md](TECH-DEBT.md) and [SECURITY.md](SECURITY.md).

## 12. Glossary

TODO.

## Proposed target structure (not implemented)

The audit (section 9) proposes package groups, no Gradle modules, no Hilt, no Room: `ui/`, `domain/` (logic without Android), `data/`, `core/`, `remote/`, `i18n/`. Moving manifest-referenced classes (`BootReceiver`, `ReminderReceiver`, others) can break set alarms; they stay in the root package or the manifest is changed with them. This needs an approved plan before any move (CLAUDE.md section 6).
