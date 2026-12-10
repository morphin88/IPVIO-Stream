# Testing

Source: refactoring audit of 2026-11-11, section 7, the T-002 note and [quality/baseline-2026-11-11.md](quality/baseline-2026-11-11.md). Unit tests are in `app/src/test/java/com/ipvio/stream/`.

## Commands

Run in Android Studio, terminal in the project folder (Windows):

| Command | Purpose |
|---|---|
| `gradlew.bat testDebugUnitTest` | all unit tests |
| `gradlew.bat lintDebug` | Android Lint; report `app/build/reports/lint-results-debug.html` |

CI: `build.yml` runs unit tests and a debug build on push to `main` and `dev` and on pull requests. `release.yml` runs the tests again before it publishes a release from `main`. `pr-checks.yml` warns when app code changes without test changes (CLAUDE.md section 17). Status of the runs: PENDING (check the Actions tab on GitHub; the audit expected it to be red since 1.1 because of the `PhoneImportTest` expectation, which T-001 fixed, and the `org.json` stub, which T-001b fixed).

## Test list

Status on branch `dev`, 15 Nov 2026. "Open" means not built yet. The checks marked automatic run in CI.

Automatic checks:

| # | Check | Status |
|---|---|---|
| T1 | All unit tests pass (`testDebugUnitTest`). 358 `@Test` in 46 files | exists; runs in `build.yml` and `release.yml` |
| T2 | Lint without new errors against a baseline (2026-11-11: 9 errors, 203 warnings) | lint report runs in `release.yml`, not blocking; baseline file open |
| T3 | Signed release build and signature check (`apksigner verify`) | in `release.yml` |
| T4 | `versionName` gives the release tag; an existing tag stops the release | tag check in place; check that `versionCode` increases: open |
| T5 | Dictionary consistency (`DictConsistencyTest`) | exists; extend when languages are added (pt-BR and zh are in open PRs) |
| T6 | Snapshot of SharedPreferences store names and keys against a committed list (protects user data, CLAUDE.md section 5) | open |
| T7 | Every store name written by a `prefs()` helper is listed in `Backup.NAMES` (ADR 0003) | open |
| T8 | Playlist parsers for M3U, Xtream and Stalker, including cut-off downloads | partly (`ProviderLogicTest`, `StalkerLinkTest`); cut-off case open |
| T9 | Phone remote: 4-digit access code and failed-attempt counter | partly (`RemoteLogicTest`); counter test open |
| T10 | Backup JSON round trip (export, then import) | open |
| T11 | Favorite order, playlist mode switch and settings reset logic | exists (`FavOrderLogicTest`, `AddFlowLogicTest`, `SettingsResetLogicTest`) |
| T12 | Same-name series split (year, country, placeholders in different categories), parse report (T-067) | exists (`SeriesSplitTest`) |
| T13 | Guide matching by normalized tvg-id and channel name (T-067) | exists (`EpgMatchLogicTest`) |
| T14 | Partial `get.php` movie/series categories, playlist switch memory rule (T-067, T-068) | exists (`LoadLogicTest`, `SwitchLogicTest`) |
| T15 | Screen caches found again by list identity, id lookup in one pass, start delays, home screen kept under a page, movie source index equal to the full pass, fade-in and scroll times, automatic buffer stepping down (T-069) | exists (`ScreenCacheLogicTest`, `StartupLogicTest`, `HomeKeepLogicTest`, `MovieSourcesLogicTest`, `MotionTimingTest`, `BufferRelaxTest`) |
| T17 | Texts added after 1.5.2 are translated in all 13 other languages, no row repeats the English text (1.5.3) | exists (`DictRel153Test`); the check script for new German texts without a row is described in `docs/tasks/T-090-trakt-sign-in-robustness.md` |
| T18 | Stored TV guide (file format, damaged file, memory stop, when to download), live recovery timing and server-end counter, background wait limit, screen fade start (T-093) | exists (`EpgCacheLogicTest`, `LiveRecoverLogicTest`, `BgWorkLogicTest`, `MotionTimingTest`; `Media3ContractTest` checks the behind-live-window code) |
| T29 | T-108d live channels of the playlist database: EPG addresses and catch-up details through `meta` (order kept, several rows, separators), live range in `meta`, live query (rowid range only when the live rows are close, numbers cast, SQLite 3.9.2), memory check against the low-end profile (256 MB heap), stored live channels give the same list, first difference, Diagnostics line | exists (`CatalogLiveLogicTest`) |
| T32 | T-108e rest: database-mode screens: stable key sort of the Browse pass equals `sortedBy`/`sortedByDescending`, language filter on database numbers, database-mode reasons and pass rule, detail sources from database rows equal `Sources.withLanguages` on generated lists, list import in parts equals the whole-list match | exists (`CatalogScreensLogicTest`) |
| T31 | T-108f/g database mode: mode choice (budget, switch, test build), in-memory window (live, user references, newest per kind, parse order, the newest row equals the whole list's, dated and undated lists), free-storage estimate, start rules of the update path, clean-up only when switched on and verified | exists (`CatalogModeLogicTest`) |
| T33 | T-108 (F10/E19/E20/E16): every language in the database: for every language choice the database serves, the titles of the shown languages equal a real parse (placeholder and episode lists); choice rule, crossing sets, window from rows equals window from items; Home steps on complete title groups equal the whole list (Top lists, trending), genres rule, title-key lookup equals `LibMatch.Index`, Trakt plan with a matcher equals the plan on the list; hidden languages left out of the Browse selection, card counts per category equal the old category lists | exists (`CatalogAllLangsTest`, `HomeDbLogicTest`, `BrowseDbLogicTest`) |
| T34 | T-108 review fixes F44–F56: a reduced list is always replaced after a reload, the language question in the database mode, the direct database path for a playlist that stays too big, "not enough free storage" instead of "too big", the guide restart after a stopped guide load, the whole window after a quarter read, Browse reopening the database, one preview card per TMDB title across pages, the early mode marker (F45), the read test waiting for the load (F57); F56: the one-scan typo pass gives the hits of the search index in every script | exists (`CatalogReviewFixesTest`, `SearchKeysLogicTest`) |
| T35 | T-108 (F58) parser speed: the season/episode match equals the old pattern on fixed and random names, the video file check equals the old loop, the cross-language record ignores only repeated pairs | exists (`ParseSpeedLogicTest`) |
| T36 | T-135 parser without per-entry regular expressions: every hand-written form (season and episode, language code, start and end tag, quality words) equals its regular expression on fixed, random and token-built texts and answers UNSURE only outside ASCII; the parser's episode match, quality, `detectTagged`, the category scan and the search key equal the old code | exists (`ParseFastLogicTest`) |
| T37 | T-135 load profile (test builds): frame counts (self, app line, total once per sample), Diagnostics lines within 160 characters, differences of the process counters with unknown values | exists (`LoadProfileLogicTest`) |
| T30 | T-108e Browse from the playlist database: the selection from database numbers (`dup`, one card per title across languages, sorts "Newly added", "A–Z", "Z–A", "Playlist") equals the old path (`firstPerKey`, `LangMergeLogic.merge`, Browse sorts) for a whole kind and every category on generated lists; list without dates; ties in Z–A; covering id query with cast numbers; pages to read ahead and to drop; old-path reasons; language numbers; Diagnostics lines | exists (`BrowseDbLogicTest`) |
| T38 | T-140 size class: touch device below 600 dp smallest width is a phone, from 600 dp a tablet, never a TV class change by width alone; touch minimum 48 dp only on tablet and phone | exists (`SizeClassLogicTest`) |
| T39 | T-140 Add Playlist steps on TV: an interrupted entry opens the manual step; Back in the manual step returns to step 1, in step 1 it cancels only with an existing playlist; tablet and phone keep the old rule | exists (`AddPlaylistStepLogicTest`) |
| T28 | T-108c packed search keys: the same movie and series hits as `SearchIndex.find` (arrays and memory-mapped, typo pass, non-Latin titles), stale or damaged key files not used, memory per title. Measurement arrays against memory-mapped with `IPVIO_MEASURE=1` | exists (`SearchKeysLogicTest`, `SearchKeysMeasureTest`) |
| T27 | T-108c read API of the playlist database: stored row gives the same `Item` and `Item.mk`, damaged rows skipped, episodes back into `EpisodeTable`, keyset page statements (index choice, numbers cast because Android binds text, no `OFFSET`), position maths of dense keys, page window, id lookups in request order, language versions, counts from meta, Diagnostics line | exists (`CatalogReadLogicTest`, extended `CatalogLogicTest`) |
| T26 | T-108b playlist database: SQL limited to SQLite 3.9.2, item id index not unique, merge key equals `Item.mk`, address prefixes and their cap, episode blocks round trip (titles, qualities, sources, languages), counts in meta, free-storage rule | exists (`CatalogLogicTest`) |
| T25 | T-108b timing lines: text of the "Speed" lines in Settings > Diagnostics (numbers only, fits the log) | exists (`SpeedLogicTest`) |
| T24 | T-108a measurement: generated playlist, memory model of Android 7 and 8+, packed search keys. The large measurement (100,000 and 500,000 titles) runs only with `IPVIO_MEASURE=1`; the database part runs with `.claude/scripts/t108a-db-measure.py` on the written list (T-108a) | exists (`PlaylistMeasureTest`, 5 small tests always run) |
| T23 | Live still pictures: file name, black pictures dropped, oldest deleted above the limit, size (T-105) | exists (`LiveStillLogicTest`) |
| T22 | Home preview: title sizes, description lines, rows with and without the preview, live row, show progress, live preview limits, classic home rules and their translations (T-103, T-104, T-106) | exists (`BillboardLogicTest`, `DictT106Test`) |
| T21 | Sports Hub matching: folded team names, core names, other names, one team at the same start time; all sports shows collected, ended ones dropped, display capped (T-101) | exists (`SportMatchLogicTest`, `SportSlotsTest`) |
| T20 | One version per title across languages, versions index, switch to the grid only for "Weak device" by hand, reload status progress and "Done" (T-097, T-099, T-100) | exists (`LangMergeLogicTest`, `DevicePerfLogicTest`, `ReloadStatusLogicTest`) |
| T19 | Calm moment after the last key, longest waits, genre detection batch size and pause on weak devices, version step every 96 titles, fixed order of the start jobs (T-096) | exists (`CalmLogicTest`, `StartupLogicTest`) |
| T24 | No new hard-coded colours or corner radii per file against a committed baseline (`.claude/scripts/ui-check.sh`, `docs/DESIGN.md` section 6, T-112) | exists as a script, run by hand and by the `/ui-system` skill; not in CI (CI change needs approval) |
| T16 | What "Device performance" switches, card image sizes, translations of its texts (T-070) | exists (`DevicePerfLogicTest`, `DictT070Test`) |
| T40 | MDBList ratings (T-211 phase A): request and URL building, key cleaning, HTTP outcomes, parser, OMDb overlap filter, line text, cache file format and expiry (7 days, 1 hour after a failure) | exists (`MdbListLogicTest`); 25/25 run with kotlinc 2.0.21, not yet with Gradle |
| T41 | MDBList lists (T-211 phase B): list address parser, info and items URLs (cursor encoding), list name, items to rows (movies and shows, year), paging cursor and end, matching against a playlist in list order, stored references, add limits, category title, daily refresh rule | exists (`MdbListListsLogicTest`); 14/14 run with kotlinc 2.0.21 (with a scratch `Item` stub), not yet with Gradle |
| T42 | Selectable styles (T-212a, issue #300): missing or unknown `look_style` falls back to IPVIO, values per style, change list in display order, device-wide flags, accent never part of a style, style key in the Design reset | exists (`StyleLogicTest`); 13/13 run with kotlinc 2.0.21, not yet with Gradle |
| T43 | Style tab texts (T-212b): every new text in all 16 languages, same placeholders, English column without German letters, keys equal to the texts in `SettingsHub` | exists (`DictT212Test`); 7/7 run with kotlinc 2.0.21, not yet with Gradle |
| T44 | Accent marks (T-215): mark colour rule (colour 1 from 3:1, else the brighter one), every preset on every background at least 3:1, IPVIO green unchanged, new "Slate" values | exists (`AccentMarkTest` 7/7 run with kotlinc 2.0.21; the preset loop in `CoreLogicTest` needs `Look`, runs in CI) |
| T45 | Series options row (T-216): no row without a choice, row with any dropdown choice | exists (`DetailOptionsLogicTest`); 3/3 run with kotlinc 2.0.21, not yet with Gradle |
| T46 | Header room for the genre card (T-217): reserved width, gap between buttons and card for several header paddings, never negative | exists (`HeaderRoomLogicTest`); 3/3 run with kotlinc 2.0.21, not yet with Gradle |
| T47 | API keys from the phone remote (T-219): stored keys kept unless sent, blank and unknown fields ignored, code prefilled on the keys page, Setup row on the remote page | exists (`PhoneImportTest`, CI only; `RemoteLogicTest` 20/20 run with kotlinc 2.0.21) |
| T48 | Banner reading shade (T-220): darkest at the left, never darker to the right, gone before the right edge, covers the text zone | exists (`BillboardLogicTest`); 21/21 run with kotlinc 2.0.21, not yet with Gradle |

Manual checks on a device or Fire TV, for each release:

| # | Check | Status |
|---|---|---|
| M1 | Playback of HLS, DASH and provider streams | per release |
| M2 | Software audio on headphones and Bluetooth | per release |
| M3 | Phone import and phone search over Wi-Fi | per release |
| M4 | Remote focus and navigation | per release |
| M5 | Update over the previous release: same signature, data kept | per release |
| M6 | Playlist mode switch, favorite order, demo mode, settings reset (open in `docs/tasks/WORK_STATE.md`) | open |

Not planned now: instrumented tests on an emulator in CI.

## Known state

- The audit counted 231 `@Test` functions in 31 test files.
- `PhoneImportTest`: 10 of 10 passed in the maintainer's run on 2026-11-11 (T-001 done).
- `Round25Test.parsesTraktJsonTolerantly` (`Round25Test.kt:70`) was red (expected `[Heat, Lost]`, was `[]`) because `org.json` is only a stub in local unit tests. T-001b added `testImplementation("org.json:json:20250517")` (commit `75e1892`). After that the maintainer reported a successful test run on 2026-11-11.
  - `org.json:json` is used for unit tests only; it is not part of the APK. Its "JSON License" is not OSI-approved (see [SECURITY.md](SECURITY.md), item 14).
- Exact Gradle totals ("X tests completed, Y failed") after T-001b: PENDING.
- Lint: 9 errors, 203 warnings, 10 hints (baseline 2026-11-11). Details in the baseline file.

## Tests that cannot run as plain JVM tests

`PlayerLogic.kt` imports Media3. Therefore `PlayerLogicTest`, `PlayerBufferTest` and `CoreLogicTest` depend on Media3 classes. The audit could not run them outside Gradle. Detaching `PlayerLogic` from Media3 is a prerequisite for splitting `PlayerScreen.kt` (P5). All other `*Logic.kt` files have no Android imports.

## Automatic device test (T-110, test build)

`tools/device-test/t108-autotest.sh` runs the T-108 device sequence on an emulator or device with one command (add a large playlist,
guide, favorite from the database, reload, cancelled reload, restart) and writes `autotest-report-<date>.txt`. Address in
`~/.ipvio-autotest-url`. Unattended: `tools/device-test/t108-watch.sh` tests every new commit and pushes the reports to the branch `device-reports`. Details: `docs/tasks/T-110-device-autotest.md`. Checks: `AutoTestLogic.kt` (`AutoTestLogicTest`).

## Only meaningful on a device

Unit tests cannot cover these. Each needs a test step for the maintainer after a change:

| Area | Why | Source |
|---|---|---|
| Phone import, transfer and phone search over real Wi-Fi | HTTP server on the TV, access code, QR code. The emulator test used `adb forward` and a PC browser (T-002) | `PhoneImport.kt`, `RemoteHub.kt` |
| Software audio (headphones, Bluetooth) | FFmpeg decoder is loaded by reflection; Media3 1.11.1 with decoder 1.9.0+1 is untested | `SoftAudio.kt:24`, `app/build.gradle.kts:96-102` |
| R8 release build (T-024) | earlier R8 builds did not start; start, software audio and scrolling need a device | [ADR 0005](adr/0005-r8-whole-app.md), `docs/tasks/T-024-r8-whole-app.md` |
| Playback of HLS, DASH and provider streams | needs real providers | `PlayerScreen.kt` |
| Stream check on the detail page (T-033) | real providers, one-connection accounts, MKV/MP4 with index at the end | `MediaProbe.kt`, `docs/tasks/T-033-media-probe.md` |
| Live rewind, recording, second stream, multi view | player and storage behaviour | `LiveTimeshift.kt`, `Recorder.kt`, `DualView.kt`, `MultiView.kt` |
| Remote-control focus and navigation | TV focus handling | `Nav.kt` |
| Alarms and reminders after reboot | `BootReceiver`, `ReminderReceiver` | `AndroidManifest.xml:39-71` |
| App update install | signature check and installer | `AppUpdate.kt` |
| Devices without Android Keystore | plaintext fallback in `Secrets` | `Secrets.kt:14-15` |
| TLS fallback with real providers | hostname mismatch case | `TlsFallback.kt:47-65` |
| Low-memory devices (1 GB) | memory use, `largeHeap` | `Mem.kt` |

## Rules

- Never report a test as passed unless it was run (CLAUDE.md section 3).
- Test names and some test classes are still German or named `Round17Test` to `Round25Test`; renaming is planned in P4.
