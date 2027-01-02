# T-079: Windows desktop player (plan, not started)

Status: **step 1 done in code (29 Nov 2026), approved by the maintainer: libVLC engine, Windows credential store.** Step 2 compiles and its tests pass in CI (29 Nov 2026), not run on Windows yet. Step 3 compiles and its tests pass in CI (not run on Windows). Step 5 built in CI (29 Nov 2026): series, saved logins, Windows package with bundled libVLC. Nothing of the desktop app has been run on Windows by the maintainer yet.

## Goal

A Windows app (installer, no separate player to install) that plays IPTV playlists with the same Bulgarian subtitle search as the Android app. Sources: M3U, Xtream and **Stalker portals**.

## Requirements from the maintainer

- Stalker portals must work.
- No external player: the user installs one app. (The player engine may be bundled inside the installer; the user never sees or starts it.)

## What exists today (read from the code, 29 Nov 2026)

- 173 of 325 files in `com.ipvio.stream` have no `android*`, `androidx*`, `coil` or `libarchive` imports. Examples: `BgSubLogic.kt`, `StalkerLogic.kt`, `XtreamLogic.kt`, `HlsLogic.kt`, `ProviderLogic.kt`. **Unverified:** which of them compile on a plain JVM, because they may use other files of the package that do import Android.
- `StalkerApi.kt` (555 lines): imports `android.content.Context`, OkHttp, `org.json`, coroutines. The Android part is `Context`; `org.json` needs a JVM artifact on desktop.
- `XtreamApi.kt` (320 lines): imports `android.util.JsonReader` / `JsonToken` (replace with a JVM JSON reader).
- `SubSearch.kt` and `SubArchive.kt` use Android-dependent code (libarchive for RAR/7z, app storage). ZIP reading is pure (`BgSubLogic.zipSubtitles`).

## Proposed design

1. **New Gradle module `desktop`** (Kotlin/JVM + Compose Multiplatform Desktop). The Android module is not changed. Shared logic is compiled into `desktop` from a fixed list of source files (`srcDir` + include list), so no file is moved and nothing in the Android app changes. Files that need Android get a small desktop twin in `desktop/src`.
2. **Player engine:** libVLC through the `vlcj` library, with the libVLC runtime bundled in the installer (no VLC install by the user). Reason: IPTV needs MPEG-TS and HLS, which the JavaFX media player does not play reliably (**unverified claim, to confirm in the prototype**). Option B: libmpv (needs a JNI binding). Option C: JavaCV/FFmpeg (large, no ready video widget). *Decision needed:* libVLC (recommended) or another engine.
3. **Stalker:** use `StalkerLogic` and `StalkerApi` as they are; replace only `Context` with a small interface (portal data cache folder). Stalker form on the Add screen: portal, MAC, optional serial and device IDs, same fields as the phone page.
4. **Subtitles:** `BgSubLogic` plus a desktop `SubSearch` that calls the same two sites (subsunacs.net, subs.sab.bz). ZIP only in the first version; RAR/7z later (libarchive is Android only).
5. **UI (first version):** playlist list, add playlist (M3U URL/file, Xtream, Stalker), channel list with search, player window with audio and subtitle track menus, EPG line if the shared EPG logic compiles.
6. **Storage:** `%APPDATA%\IPVIO Stream Desktop\`. Own files, no sharing with the Android app. Logins are not stored in plain text (Windows credential store or an encrypted file; **decision needed**).
7. **CI:** new workflow `windows.yml` on `windows-latest`: unit tests of shared logic, `packageMsi` / `packageExe`, artifact upload. A tagged build publishes the installer to the fork release. Needs approval (section 6).

## Prototype steps (smallest slices)

1. Module compiles with the shared pure files; JUnit tests of `BgSubLogic` and `StalkerLogic` run on JVM in CI.
2. M3U playlist opens and one channel plays in an embedded video panel.
3. Stalker login and one channel plays (portal data from the maintainer's own login).
4. Bulgarian subtitle search for a movie, attached to the playing stream.
5. Installer built by CI.

## Risks

- libVLC bundle makes the installer large (size not measured).
- Stalker portals that bind the MAC to one device: playing on PC and TV with the same MAC at the same time may be refused by the provider.
- Subtitle attach on desktop depends on the engine (libVLC takes an external subtitle file; behaviour **unverified**).
- No Windows machine and no Gradle in the assistant's environment: only CI builds and the maintainer's tests show if it works. Nothing is reported as tested before that.

## Acceptance criteria

- Installer from CI installs on Windows 10/11 without any other software.
- A Stalker channel, an Xtream channel and an M3U channel play.
- A Bulgarian subtitle for a test movie is found and shown.
- Android build and its tests are unchanged and green.

## Documentation needed

`docs/ARCHITECTURE.md` (new module), `docs/TESTING.md`, `CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` (desktop entries, marked not device tested), release notes when released.

## Test results

- Step 1, local (Kotlin compiler 2.0.21 + JUnit, no Gradle): the 16 shared files compile on a plain JVM; 41 tests (`BgSubLogicTest`, `HlsLogicTest`, `StalkerModelLogicTest`, `XtreamLogicTest`, `PlaylistLogicTest`, `M3uGroupLogicTest`) passed.
- Step 1, Gradle build of `desktop/` and workflow `desktop.yml`: **not run yet** (no Maven access in the assistant's environment). CI shows it.

## Step 2 notes

- `desktop/src/main/kotlin/com/ipvio/desktop/`: `Main.kt` (Compose window: M3U address or file, Live/Movies filter, search, channel list, video area), `PlaylistSource.kt` (loads and parses with the shared `M3uParser`), `VlcPlayer.kt` (vlcj with `EmbeddedMediaPlayerComponent`; `VlcLocator` looks for `libvlc.dll` in `IPVIO_VLC_DIR`, a `vlc` folder next to the app, or falls back to an installed VLC).
- CI (`desktop.yml`): `compileKotlin` and `test` green, including 4 new tests (`PlaylistSourceTest`). The window itself and playback are **not tested** (no Windows machine here).
- Series are not listed yet. The video area is a Swing component, so controls cannot be drawn over it.
- libVLC is not bundled yet: until step 5 the app needs a portable VLC folder or an installed VLC.

- `desktop/` is a standalone Gradle build (own `settings.gradle.kts`), run with `./gradlew -p desktop test`. It is not in the root settings, so the Android build is unchanged.
- Shared files are copied by name from `app/src/main/java` (list in `desktop/build.gradle.kts`); nothing is moved.
- Still Android-bound and needing a desktop twin: `StalkerApi.kt` (Context), `XtreamApi.kt` (android JsonReader), `Net.kt` (needs the app's DNS and failover classes), `SubSearch.kt`, `SubArchive.kt`.
- The workflow runs only when `desktop/**` changes; a change of a shared Android file alone does not start it (use "Run workflow").

## Same look as the TV app (stages U1 to U4)

Goal: the Windows app looks like IPVIO Stream on the TV. Method: compile the TV app's own Compose files in the desktop build instead of redrawing them; replace only what needs Android with small desktop stand-ins.

### U1 notes (12/2026) - base layer compiles
- Measured: 127 Compose files; 30 use only `androidx.compose`. Their name closure pulls in ~36 more files, 28 of which need Android (`Store.kt`, `Meta.kt`, `General.kt`, `PlaylistStore.kt`, `Epg.kt`, ...). So the "30 files compile as they are" estimate was too low: the settings and library layer (`General`, `Store`, `Meta`) has to come first (U2).
- Compiling in CI (`desktop.yml`, `compileKotlin`) shows the real list. The first probe (18 files) had ~330 errors from about 30 missing symbols (settings `General`, `LocalContext`, `Store`/`Meta`/`Classifier`, `R.drawable`, `Keys` native key events, `Dict*` and `ThemeMath`).
- Now shared from the Android sources (list `sharedUi` in `desktop/build.gradle.kts`): `Look`, `DesignK`, `PlayerTheme`, `FocusCompat`, `FilterIcons`, `PlayerIcons`, `AppIcons`, `Nav`, `Dropdown`, `Ui`, `Lang`, `I18nCore`, `ThemeMath` and every `Dict*.kt` (all translations, plain Kotlin).
- Desktop stand-ins (`UiStubs.kt`, `android/os/SystemClock.kt`): `DevicePerf` (no reduced visuals), `General` (only `lang`, `fontFamily()`), `BgWork.guard`, `Diag.note`, `SidebarPrefs.labels`. They are removed one by one when the real files are ported.
- Side finding: the shared `StalkerApi.kt` of v1.5.3 needs `BgWork` and `Diag`; the desktop build was red after the v1.5.4 merge until these stand-ins were added.
- Not yet shared (need a desktop twin): `Components`, `Header`, `Sidebar` (use `General`, `Store`, `Meta`, `LocalContext`), `Brand` (`R.drawable`), `Keys` (native KeyEvent), `MetaBadge` (`Classifier`), `Visuals` (`HeroButton` from `HomeParts`).
- Result: CI `desktop.yml` green (unit tests and Windows package). Nothing is drawn with the TV look yet: the files only compile. Not device tested.

### U2 notes (12/2026) - settings, library and the main frame compile
- Now shared from the Android sources as well: `General` (settings), `Store` (library, favourites, classifier), `Meta`, `MetaBadge`, `Components`, `Header`, `Sidebar`, `Brand`, `Visuals`, `Keys`, `PlayerLogic` and about 25 small logic files (`Config`, `Calm`, `PrivateCats`, `Parental`, `LangFilter`, `MenuLogic`, ...). They compile unchanged in the desktop build.
- Android shims (package names as in Android, folder `desktop/src/main/kotlin/android/...`): `Context` (app folders under `%APPDATA%\IPVIO Stream Desktop`), `SharedPreferences` (one `.properties` file per settings file, typed values, written at once), `Intent`, `BroadcastReceiver`, `Handler`/`Looper` (Swing thread), `SystemClock`, `DateFormat`, `Toast` (silent). Compose side: `LocalContext`, `painterResource(Int)`, `Font(Int)` and `R` (fonts and brand picture are copied from `app/src/main/res` by the build).
- Stand-ins in `UiStubs.kt` and `DesktopStubs.kt` for TV-only singletons: `DevicePerf`, `BgWork`, `Diag`, `Profiles` (one profile), `Reminders`, `NewEpisodes`, `AppUpdate`, `RemoteHub`/`RemoteUi`, `DeadLinks`, `Updater`, `BuildConfig` (no API keys), `SubSearch`, `Mem`, `Boomer`, `DownloadStore`, `PlaybackPrefs`, `LazySeries`, `ViewLive`, `SectionPlaylistPill`, `ArtImage` (empty box until Coil is approved), `HeroButton` (plain text).
- `PlaylistStore` is still the small desktop stub, not the TV app's store (`PlaylistStore.kt`): wiring it comes with the Home and Live TV screens (U3).
- Not done: system fonts (`DeviceFontFamilyName` falls back to bundled Inter), key long-press (always false), images (needs Coil: new dependency, approval needed).
- Result: CI `desktop.yml` green (compile, unit tests, Windows package). Nothing of it is shown in the window yet. Not device tested; the shims have no unit tests yet.

### U3 notes (12/2026) - the window uses the TV app's look
- `desktop/.../TvShell.kt`: the TV app's own `Sidebar`, `HeaderBar`, `SectionHeader`, `PosterCard` and `LiveCard` (compiled from the Android sources) fed with the list the desktop app loaded. Home = one row each for Live TV, Movies, Series (40 cards per row); Live TV, Movies, Series = grids (600 cards at most). Scale rule as on the TV: design width 1658 px = window width.
- `Main.kt` now has four screens: add a playlist (M3U / Stalker / saved, as before), browse (TV look), player (back button, subtitle toggle, status above the video) and episodes of a series. The round profile button in the header opens the add-playlist page; the search pill opens a search box.
- Menu: only Home, Live TV, Movies, Series and Settings are shown (menu changes are not saved). Settings shows a note only.
- Pictures: posters and logos are empty boxes (Coil for the desktop is a new dependency and needs approval). Cards show title, colour and badges.
- New tests: `PrefsShimTest` (types, restart, remove/clear, wrong type). Version of the Windows package 0.2.0 (pre-release `desktop-v0.2.0`, the 0.1.0 release stays as it was).
- Not tested on Windows: keyboard and mouse use of the TV components (they were written for a TV remote; focus colours follow keyboard focus), window sizes, the bell/clock/"View" buttons (View opens the TV app's card-size menu), the phone-search item at the bottom of the sidebar (does nothing useful here).

### U4 notes (12/2026) - pictures and the big home picture
- New dependency (approved by the maintainer with "start step 4", which was announced as beginning with Coil): `io.coil-kt.coil3:coil-compose` and `coil-network-okhttp`, version 3.3.0 (desktop only; the Android app is unchanged). **Unverified:** that 3.3.0 is the best version for Kotlin 2.2.10 / Compose 1.9.3; it resolves and compiles in CI. Newer 3.x versions exist.
- `desktop/.../coil/compose/AsyncImage.kt`: a wrapper named like the TV app's Coil 2 call (`coil.compose.AsyncImage`) that calls Coil 3 (`coil3.compose`), so the TV files stay unchanged.
- Shared from the Android sources: `DemoMode` (the real `ArtImage` now), `Billboard`, `BillboardLogic`, `HomeParts` (quick tiles, card rows, hero button and meta line), `FavReorder`, `FocusCenterLogic`.
- Home (`TvShell.kt`): `BillboardBackdrop` and `BillboardInfo` of the TV app as big picture (six titles of the list, changing every 9 s; stable shuffle, the TV app's ranking is not ported), "Watch now" / "More info" buttons, quick tiles Live TV / Movies / Series, rows with the TV app's `CardRow`.
- The picture and the description of a title come from TMDB (as on the TV). Without a key the picture area stays dark. The add-playlist page has a field "TMDB key" (stored by the TV app's `Config` in the settings file `ipvio_keys` under `%APPDATA%\IPVIO Stream Desktop\prefs`, not protected like the logins).
- Stand-ins for what needs Android: `Epg` (no programme data), `LiveStills`, `LivePreview`, `TrailerPreview` (no muted live preview or trailer behind the picture), `TrailerHole`, `SmoothSpec` (plain scrolling), `LocalView`.
- "More info" plays the title for now (no detail page yet). Favorites and "My list" tiles are not shown.
- Result: CI green (compile, tests, package). Package 0.3.0 (pre-release `desktop-v0.3.0`). Not tested on Windows: how Coil loads pictures from providers (certificate/redirect handling differs from the TV app's own client), memory use with many pictures.

## U5 – fixes from first use of 0.3.0 (0.4.1)
- Search: the header pill is now a real text field (before, a separate bar opened above and was easy to miss).
- Playing: the player page opens first and a play error is shown there (before, a failed start showed nothing).
- Settings: a desktop settings page (open last list at start, Bulgarian subtitles, saved playlists, TMDB key). The TV app's own settings screen is Android-bound and not ported. Stored in `ipvio_desktop`.
- Start: with "Open the last list at start" on (default) the app opens straight into the TV-look home.
- Series: an M3U list has no series entries in this app's reading of the list; series appear for Stalker portals. Not changed. **Not tested on Windows.**
- 0.4.2: Live TV, Movies and Series show the provider's groups first (country/category), then only the chosen group; the search box still searches everything. Groups are the names the provider gives (e.g. "ENGLISH USA"); a real country split is not done. Not tested on Windows.
- 0.4.3: subsbg.com added as the first Bulgarian subtitle source on the desktop (catalog JSON + direct SRT). The Android app does not search it yet (adding it there changes behaviour for TV users and needs approval and a device test). Not tested on Windows.
- 0.4.4: with a saved list the app opens at once on the normal screen and the list loads in the background (a failed load returns to the add-playlist page with the reason); portal progress texts shown in English. Not tested on Windows.
- 0.4.5: the chosen group and area survive playing something (back returns to the same group, "← All groups" to the list of groups); "View: List / Tiles" for groups and entries (saved in `ipvio_desktop`); libVLC state/errors shown on the player page (movies that did not start: the cause is now visible, not yet fixed). Scroll position is not kept. Not tested on Windows.
- 0.4.6: playing failed with "The video surface component must be displayable" (libVLC was started before the player page had shown the video panel). The app now waits for the panel and retries up to 3 times. Not tested on Windows.
- 0.5.0 (ideas from the free player at iptvbox-player.com, own code): "Continue watching" and "Favorites" rows on Home, star toggle (list view and player), "★ Favorites" group, previous/next channel in the player, playback buffer setting (300/1000/3000/8000 ms) in Settings, country prefixes like "RS|" hidden in live channel names. Not tested on Windows.
- 0.5.1: TMDB key has a "Save key" button and is read again at start (before it was empty after a restart); player has a real full screen (window full screen, the bar hides and shows when the mouse touches the top edge). Not tested on Windows.
- 0.5.2: player controls row (click the picture to show or hide it): seek back/forward with a chosen step (5/10/30/60/300 s), pause, Audio / Subtitles / Video track lists (beside the picture, because a popup would hide behind the video surface), full screen and picture in picture (small always-on-top window, bottom right). Not tested on Windows. Not done yet: programme guide (EPG), several channels at once, pause/rewind of live TV.
- 0.5.3: steadier stream and sound on a weak line: buffer profiles 500/2000/5000/10000 ms (default 2000, was 1000), libVLC options (reconnect, no clock-jitter correction, hardware decoding), automatic reconnect with a doubled buffer (2 tries), a check 1.8 s after the start that unmutes and picks an audio track when none is chosen, volume -/+/mute and a Refresh button. The cause of the sound dropping out is not confirmed; these are the usual fixes. Not tested on Windows.
- 0.5.4: when something cannot be opened from the list screen (for example a Stalker movie where the portal gives no address) the reason is shown at the bottom for 20 s and written to `%APPDATA%\IPVIO Stream Desktop\last-error.txt`. Before, nothing was shown on that screen. The reason for the movies not opening is not known yet: it needs that message. Not tested on Windows.
- 0.6.0: Live TV is a split view like the example player: group arrows and group list, numbered channel list, a programme panel and the preview video with its bar (pause, stop, volume, mute, refresh, favourite, full screen). A channel opens in the preview, not on a new page. The programme panel still says "no guide data": the shared programme code reads Xtream/XMLTV only, not Stalker; that is the next step. Not tested on Windows.
- 0.6.1: the loaded list is kept on disk (`%APPDATA%\IPVIO Stream Desktop\cache`, protected with the Windows account like the saved logins, one file per saved list). At start and with "Open" the list comes from that copy (no network); it is fetched again only for a new/different address or with "Reload" in Settings. Removing a saved list removes its copy. Episodes of series are not part of the copy (they load when a series is opened). Not tested on Windows.
- 0.6.2: movies that did not start ("The portal gave no play address", answer `cmd: "?token=…"`): a portal answer that is only a query string is now added to the title's own address (`StalkerLink.address`, additive; error answers and addresses that already have a query are unchanged). Test added to `StalkerLinkTest`. The Android app shares this code, so it gets the same fix. Not tested on Windows or against the real portal.
- 0.6.3: portal streams are played with the same browser identity (User-Agent) the portal login uses, since portals often refuse other players; a VLC error now also shows the address shape (host, token and login hidden) to find the cause. Not tested on Windows.
- 0.6.4: Bulgarian subtitles found but not visible: the file is written with a UTF-8 mark and VLC is told to read subtitles as UTF-8, the added track is selected explicitly, the status shows the number of subtitle lines, and "Sub −0.5 s / +0.5 s" buttons shift the timing. Cause not confirmed (could also be timing of a different release). Not tested on Windows.
- 0.6.5: subtitle source menu in the player bar: "Source: Auto / SubsBG / Subsunacs / Sab.bz" (remembered, searches again at once) and "Find subtitles" to repeat the search. Not tested on Windows.
- 0.7.0: programme guide in the Live TV split view for portal channels: "NOW" show with progress and the next shows, from the portal (`get_short_epg`, new `StalkerApi.shortEpg` + `StalkerLogic.channelId/epgEntries`, additive; tests in `StalkerEpgTest`). Whether a portal answers this call is unverified; M3U/Xtream lists show no guide yet. Not tested on Windows or on a real portal.
- 0.7.1: "Edit" button next to each saved playlist (opens the add page filled in; loading it replaces the old address and its kept copy). When VLC refuses an address, the app asks the server itself once and shows its answer (status, redirect, type, start of the error text; host, token and login hidden) to find why a series episode from a portal does not play (play address built from file id + token, type=series). Cause not yet known. Not tested on Windows.
- 0.7.2: a portal stream refused with HTTP 456 (Thieves Highway, play.php address): every retry and "Refresh" now asks the portal for a NEW play address instead of replaying the same one (portal addresses may be single-use). On a refusal the app also asks the server twice with fresh addresses, once plainly and once with the portal login headers (Cookie, X-User-Agent, Referer), and shows both answers, to tell a one-use address from a missing header. Cause not confirmed. Not tested on Windows.
- 0.7.3: the refusal report follows up to 4 redirects and shows each step (status, redirect target shape, other host or not, type, start of an error text). Reason: a movie from another portal answered HTTP 302 to a /movie/<user>/<pass>/… path and VLC still refused. Not tested on Windows.
- 0.8.0: player controls rebuilt after the TV app player: under the picture a seek bar (click or drag) with elapsed / remaining time, round buttons (previous channel, −N s, play/pause, +N s, next channel), "CC" (subtitles menu: tracks, search online by source Auto/SubsBG/Subsunacs/Sab.bz, load from file, timing) and a settings button (audio track, video track, skip step, sound, refresh), "Playing/Paused" and "Ends at". In the Live TV view the bar got Audio and Subtitles (switch to the next track) and "Sub file…". The controls sit under the picture, not over it: the video surface of libVLC hides anything drawn above it. Not tested on Windows.
- 0.8.1: the Live TV split view uses the same control bar as the full player (seek bar showing LIVE, round buttons, CC and settings). The subtitles / options menus open in place of the Programme panel (the video surface hides anything over it). Previous/next channel buttons are off there for now. Not tested on Windows.
- 0.9.0: in-app updates. Settings has an "Updates" box: installed version, "Check for updates" (asks the GitHub releases of this fork, tags desktop-v*), "Update to X and restart" (downloads IPVIO-Stream-Desktop.msi from the release folder of this repository only, checks the installer header and size, closes the app, runs the installer and starts the app again) and a switch "Check for updates at start" (on by default; only shows a notice, installs nothing). The version number now comes from one place (`appVersion` in `desktop/build.gradle.kts`, shown in the app). The portable ZIP also updates through the installer. Tests: `DesktopUpdateLogicTest`. Not tested on Windows; the real install step is untested.
- 0.9.1: Stalker login sends metrics and hashes like current firmware (portal.wisp.cat answered "Old firmware, missing metrics or hash"; with them it returned 2061 channels in a browser test). Not tested on Windows.
- 0.9.2: closing the window no longer hangs (player is freed on its own thread, forced exit after 2 s); the live status line wraps so the refusal reason is readable. Not tested on Windows.
- 0.9.3: follows the TV app of upstream 1.6 (shared Stalker logic); the sync workflow now publishes the Windows app after every upstream release (next patch version). Not tested on Windows.
- 0.9.4: full screen now works without Java's exclusive mode (a frameless window over the whole screen, set through Windows calls; falls back to the old way elsewhere); list errors (for example an ended Stalker subscription) are shown in English. Not tested on Windows.
- 0.9.5: the Bulgarian subtitle file is read by the app and its lines are shown under the picture in step with the film (libVLC showed nothing for a film whose file was fine: 1314 lines, UTF-8, first line at 00:27). The subtitle menu has a switch for it; the file is still attached as a libVLC track. Not tested on Windows.
- 0.9.6: the subtitle search now reports itself: a line under the player ("Subtitles: searching…", "found, <site> (N lines)", or "not found" with the count per site: SubsBG, SubsUnacs, SabBz, or "search at start is off"), the same text at the top of the subtitle menu. Not tested on Windows.
- 0.9.7: the arrow keys move the highlight through cards, rows, lists and buttons (Compose Desktop moves the focus only with Tab); Enter opens the highlighted one; a green ring shows the highlighted element in the lists the desktop app draws itself (the TV cards keep their own highlight). The first arrow key starts at the first element. Not tested on Windows. The Live TV programme panel shows day tabs (today, yesterday, further back as far as the provider has data), a "Live" button, and starts a show from the provider archive when chosen (Xtream: get_simple_data_table with has_archive, server time zone from server_info; portal lists show the short guide only). Not tested on Windows.
- 0.9.8: the window takes the focus at start so the arrow keys reach the lists without a click; when a direction has no neighbour the arrow steps along the order of the elements. Not tested on Windows.
- 0.9.9: the in-app update waits for the installer to finish before the app starts again (it used to start the old version at once), starts the installed copy, and writes %TEMP%\ipvio-update.log. Not tested on Windows.
- 0.9.10: round arrow buttons at both ends of the Home rows scroll the row with the mouse. Not tested on Windows.
- 0.9.11: portal lists ask for every genre that has no channel in the "all channels" answer (adult genres were missing). Not tested on a portal.
- 0.9.12: Live TV, Movies and Series open with a numbered list of groups (country / category); the search box filters the groups, and after a group is opened it searches the titles inside that group. Live TV shows the channel list, programme and picture only inside a group ("All groups" returns). Not tested on Windows.
- 0.9.13: scroll arrows on the Home rows are drawn as white round buttons with a centred chevron; the group list, channel list and title lists have a wide scroll bar that can be dragged. Not tested on Windows.
- 0.9.14: volume buttons (− / +), the level and a mute button on the main control bar of the player. Not tested on Windows.
- 0.9.15: an "AUD" button on the control bar opens the list of audio tracks of the stream; the audio and subtitle lists refresh every 2 seconds while open (live streams report tracks late); subtitles get an "Off" entry and a note when the stream has no subtitle track of its own; a Bulgarian audio track or Bulgarian subtitle track that the stream carries is chosen automatically. Not tested on Windows.
- 0.9.16: a right click on the picture opens a player menu (pause, stop, full screen, screenshot into Pictures\IPVIO Stream, audio / video / subtitle tracks, subtitle search and delay, speed, back to the list). Not tested on Windows.
- 0.9.17: the right-click menu has Tools → "Subtitles downloader…": language (Bulgarian), a search text filled with the title, and the list of matches from SubsUnacs and Sab.bz to pick by hand; the chosen file is shown under the picture. Not tested on Windows.
- 0.9.18: the Add playlist page has an Xtream tab (server, user name, password; loads the M3U list of the server: live channels and movies, no series yet) and a "Name of the list" field for M3U, Xtream and portal lists. Not tested on a real Xtream server.
- 0.9.19: an entry whose address is only a template word (for example "http://HOST/", provider placeholders such as "NO EVENT") says so instead of showing a VLC error. Not tested on Windows.
- 0.9.20: the options menu (gear) has "Hardware decoding" and "Clock" switches for streams that repeat one picture; each restarts the stream with the new setting. Not tested on a stream that freezes.
