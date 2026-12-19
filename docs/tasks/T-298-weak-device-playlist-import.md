# T-298 – Weak devices: why a whole playlist does not load, and what to take over from VesperTV

**Status:** analysis and plan done (16 Dec 2026). Subtask T-299 (diagnostics) is done in code. T-300 to T-306 are plans that wait for the maintainer's approval (CLAUDE.md sections 5 and 6: IPTV core, storage, visible behaviour).
**Branch:** `claude/pensive-feynman-4k6z11` (from `claude/vesper-refactor` at `ebba2355`).
**Reference:** VesperTV (https://github.com/NoXqc/VesperTV, GPL-3.0-only), commit `f806589`, read only. Ported code carries a KDoc origin line.

## Goal

A large playlist (Xtream or M3U, hundreds of thousands of titles) loads completely on a weak device (1 GB RAM, app heap 192 to 256 MB, Fire OS 7 / Android 9 or a cheap Android TV box), without "too big", without the system ending the app, and in a time comparable to VesperTV.

## Question of the maintainer

VesperTV loads the whole playlist on a very weak device; IPVIO Stream does not. Why, and what should be taken over?

## What was compared

- IPVIO: `PlaylistStore.loadInner`, `download`, `downloadApi`, `buildStreamed`, `build`, `buildOnce`, `dbGuard`, `CatalogModeLogic.Window`, `XtreamApi.write`, `LazySeries`, `CatalogWriter`, `LoadLogic.budget`, the T-134 / T-135 measurements in `docs/tasks/WORK_STATE.md` (Fire TV Stick 4K, heap 384 MB).
- VesperTV: `lib/services/m3u_import.dart`, `xtream_bulk_list.dart`, `playlist_session.dart` (`_maxItemsPerCategory`, `_warmCategories`, `_downloadList`), `catalog_database.dart` (`beginBulkWrite`, `_insertMany`, `upsertVodCategory`), `playlist_manager.dart` (`_switchToXtream`), `device_memory_service.dart`.

No device was used for this analysis. The cause on the maintainer's weak device is **not measured**; the ranking below comes from the code and from the Fire TV Stick 4K numbers. T-299 adds the lines that confirm or refute it on the weak device.

## Findings (most important first)

### 1. Xtream: IPVIO reads every episode of every series at the first load; VesperTV never does (confirmed in code)

- IPVIO downloads an Xtream login through `get.php` first (`PlaylistStore.download`, about line 1436). The provider's `get.php` list holds **every episode** as its own entry. The maintainer's test list: 297,656 titles plus 1,428,867 episodes = 1,830,345 entries, 563 MB (T-134). About 78 % of the entries and most of the parse, insert and memory are episodes.
- The API path (`player_api.php`, `XtreamApi.write`) writes one placeholder per series; episodes come when a series is opened (`LazySeries`, since round 21). IPVIO uses it only when `get.php` failed once for that login (`xt_api_<key>`), when only chosen categories are loaded (T-109d), or as a fallback.
- VesperTV always reads an Xtream panel through its API, and even switches a `get.php` link to the panel's Xtream login before the list downloads (`PlaylistManager._switchToXtream`, "nothing would be lost" check). Episodes come per series (`get_series_info`) when opened.
- Effect on the Fire TV Stick 4K (T-135 measurement, `ad6a0ce`): parse 116 s and insert 45 s for 1.83 M entries. With about 0.3 M entries the same code needs roughly a sixth of that (estimate, **not measured**). On a weak device the episodes also fill the heap: the episode spill to storage (F22) and the window shrink (F21) exist because of them.

### 2. A memory stop repeats the whole parse up to three times (confirmed in code)

- `build` catches `ParseStop` / `OutOfMemoryError` and calls `buildOnce` again with `dbNow = true`; an `AllLangsFull` makes it parse a third time with the shown languages only. Each pass reads the whole list again (minutes on a weak device).
- `dbGuard` throws `ParseStop("Speicher")` when the window is at its floor (`MIN_PER_KIND_TIGHT`) and the heap is still above 75 %, although every title is already written to the database.
- VesperTV parses once on a background isolate. Only live channels stay in memory; movies and episodes go to the database (`M3uImport`, `onEntry: store.add`). There is nothing to shrink, so there is no memory stop and no second pass.

### 3. The app can be ended by the system while it loads, and then starts the same load again (confirmed in code; the kill itself is **unverified** on the maintainer's device)

- A load that was running when the process ended is resumed automatically up to `LoadLogic.MAX_AUTO` = 3 times (`Pending.autoResume`). On a device where the system ends the app for memory during the parse, each resume starts the whole download and parse again and ends the same way; the user sees a load that never finishes.
- Before T-299 the Diagnostics log did not show such an end at all: a low-memory kill leaves no line in the app's own log (same observation in VesperTV `DeviceMemoryService.lastExits`).

### 4. The in-memory window is sized by the heap, not by what the screens need (confirmed in code)

- A database-mode load keeps a window of titles in memory (`CatalogModeLogic.Window`): `budget * 5` when the list "fits" (T-272 `holdsAll`), the window share otherwise, the small start window (T-288) only above 60,000 movies and series of the **previous** load. A first load has no previous count, so it never gets the small window.
- VesperTV keeps only live channels plus group names and counts in memory (`_writeCatalog`), and at most 300 items per movie or series category (`_maxItemsPerCategory`); the rest is read from the database when a screen needs it.

### 5. A refresh rewrites the whole database even when nothing changed (confirmed in code)

- Every refresh downloads, parses and writes the whole database again (minutes on a weak device), also at the start (T-047 refresh after a delay).
- VesperTV keeps a signature per category (`upsertVodCategory(sig:)`, MD5 of the category's rows) and skips the write of an unchanged category; its M3U import keeps the old catalog when the import fails (`finishM3uImport` only after success; `keepAtLeast` refuses a cut list).

### 6. Smaller differences

- Multi-row INSERT (VesperTV `_insertMany`, up to 500 rows per statement): VesperTV's gain came from the sqflite plugin's per-statement channel cost; IPVIO already binds a compiled statement per row (`CatalogWriter`). Gain on Android **not measured** (review R-22). After finding 1 the insert has about a sixth of the rows, so the priority is low.
- Search indexes dropped during big writes (`beginBulkWrite`): IPVIO already builds its indexes after the insert ("Indexes 12.5 s" in T-134). Nothing to take over.
- Parse off the UI: IPVIO already parses on IO threads; the T-093 background priority applies to the silent refresh only. Nothing to take over.

## Subtasks

| ID | Subject | Approval | Expected effect | Depends on |
|---|---|---|---|---|
| T-299 | Diagnostics: device memory, last process ends, unfinished load, memory at a memory stop | not needed (diagnostics only, nothing stored) | shows on the weak device whether the system ends the app or the load stops for memory | none |
| T-300 | Xtream logins load through the API first (episodes when a series is opened) | **yes** (IPTV core, visible: the series list holds no episodes before opening; new value of `xt_api_<key>`) | about 78 % fewer entries for the test list; no episode spill; shorter refresh | T-299 numbers recommended |
| T-301 | One parse per load: no repeat after a memory stop | **yes** (IPTV core) | at most one pass; window falls back to live channels plus the user's titles instead of `ParseStop` | none |
| T-302 | Lean window on weak devices and at a first load | **yes** (visible: Home rows read from the database earlier) | heap during the load independent of the list size | T-301 |
| T-303 | Skip an unchanged refresh | **yes** (new stored value: list signature) | a refresh with the same list costs the download only | none |
| T-304 | Multi-row INSERT (review R-22) | **yes** (database write path) | **unknown**; measure the "database written" line first | T-300 |
| T-305 | Stop the automatic resume after a low-memory end | **yes** (behaviour of `Pending.autoResume`) | no endless reload loop; the next attempt starts in the lean mode | T-299, T-301 |
| T-306 | (Later, only if T-300 to T-303 are not enough) Xtream categories filled one by one in the background, VesperTV `_warmCategories` / `XtreamBulkList` | **yes** (architecture, ADR) | live channels usable in seconds; movie and series categories follow | T-300 |

Recommended order: T-299 (done) → maintainer measures on the weak device → T-300 → T-301 → T-305 → T-302 → T-303 → T-304. T-306 only after a new decision.

### T-299 – Diagnostics for weak devices (done in code)

- **Goal:** see in Settings > Diagnostics why a load did not finish on a weak device.
- **Files:** `ExitInfoLogic.kt` (new, pure Kotlin), `ExitInfo.kt` (new, Android side), `MainActivity.kt` (one call after `CrashLog.install`), `PlaylistStore.kt` (one line in each of the two memory-failure branches of `loadInner`), test `ExitInfoLogicTest.kt`.
- **What it writes:** once per process at the start, on a background thread: "Device memory: … RAM, … free, low-RAM device …, system low …, app heap …, playlist budget …"; on Android 11 and later up to three "Previous end: low memory, in front, 212 MB in use, 35 min ago" lines of the last 7 days (`ApplicationExitInfo`; Fire OS 7 = Android 9 has none); "Start: the last playlist load did not finish (attempt n of 3) …" when `Pending.interrupted`. When a load stops for memory (`ParseStop`, `OutOfMemoryError`) the memory line again.
- **Acceptance:** the lines appear as described; no other behaviour changes; nothing is stored.
- **Risks:** none for user data. `getHistoricalProcessExitReasons` and `getMemoryInfo` run inside `runCatching`.
- **Tests:** `ExitInfoLogicTest` 8/8 (kotlinc 2.0.21 + JUnit 4.13.2, not Gradle). `ExitInfo.kt` not compiled here (no Android SDK). Device steps: register B-307.

### T-300 – Xtream logins load through the API first (plan)

- **Goal:** an Xtream login (also a `get.php` link whose host answers `player_api.php`) loads movies, series placeholders and live channels from the API; episodes come with `LazySeries` when a series is opened.
- **Files:** `PlaylistStore.kt` (`download`: the API first unless this login is known to need `get.php`; `apiOrList` / `apiInstead` stay as the fallback), `XtreamPipeLogic.kt` (`eligible` for the first load too, without a stored list), a new `XtreamFirstLogic.kt` for the decision, its test.
- **Storage:** `xt_api_<key>` keeps its name. New: the value `false` written when the API was incomplete and `get.php` succeeded, so that login stays on `get.php`. A missing key means "API first". This is a new value of an existing key (approval).
- **Acceptance:** the test list (T-134) loads with about 300,000 entries instead of 1.83 M; series open with their episodes; "Newly added" series, Continue watching of an episode, downloads of an episode and the phone remote work as before; a provider whose API is incomplete still loads through `get.php`.
- **Risks:** providers that limit API requests (T-273 semaphore applies); features that read episodes from the list before a series is opened (to check: Search for episode titles, Sports Hub, catch-up of series entries); a stored list of a login that switches loses its episode lines (they come back from `LazySeries`).
- **Behaviour register:** every entry that names series episodes, `LazySeries`, Continue watching or downloads (list it in the implementation session).
- **Port:** the "nothing would be lost" check of VesperTV `PlaylistManager._switchToXtream` / `xtreamSwitchBlocker` (a link with extra filters in its query stays on `get.php`).

### T-301 – One parse per load (plan)

- **Goal:** a memory-tight load never starts the parse again.
- **Files:** `PlaylistStore.kt` (`build`, `buildOnce`, `dbGuard`), `CatalogModeLogic.kt` (`Window`: a "live only" floor), tests.
- **Change:** at the window floor `dbGuard` drops movies and series from the window (keeps live channels and the user's titles, as VesperTV keeps only live channels) and goes on instead of throwing `ParseStop`; on a low-RAM device (`Mem.tier == 0` or heap at most 256 MB) a database-mode load writes only the shown languages from the start, so `AllLangsFull` cannot repeat the parse. `ParseStop` stays only for a heap that is tight with live channels alone.
- **Acceptance:** Diagnostics shows at most one "list read and parsed" line per load; the T-134 list loads on an emulator with a 192 MB heap.
- **Risks:** a window without movies shows Home rows only from the database (T-287 path); a language change on a low-RAM device needs a new load (as before F10).

### T-302 – Lean window on weak devices and at a first load (plan)

- **Goal:** the heap used during and after a load does not grow with the list.
- **Change:** the small start window (T-288, `START_WINDOW_BUDGET`) for every list on a low-RAM device and for a first load whose size is unknown; VesperTV's cap of 300 items per category for anything a screen keeps in memory.
- **Risks:** visible: Movies and Series pages and Home rows read from the database earlier (T-287 to T-291 paths, already the default above 60,000 titles).

### T-303 – Skip an unchanged refresh (plan)

- **Goal:** a refresh that downloads the same list does not parse it and does not rewrite the database.
- **Change:** a signature of the downloaded text (CRC32 or MD5 over the bytes, computed while the file is written) stored next to the playlist; equal signature and same language choice = keep the database and the stored list. Port idea: VesperTV `_unchanged` / `_noteSig` per category (one signature per list is enough for IPVIO's whole-list load).
- **Storage:** one new value per playlist (approval). No existing key changes.
- **Risks:** a provider that changes only the order of entries gives a new signature (only a lost saving, not an error).

### T-304 – Multi-row INSERT (plan, measure first)

- As review R-22. Measure the "database written" and "insert" lines of `SpeedLog` after T-300 first; implement only if the insert is still a large share.

### T-305 – No endless reload loop after a low-memory end (plan)

- **Goal:** a load that ended because the system ended the app is not repeated the same way three times.
- **Change:** when the previous process ended for low memory (`ApplicationExitInfo`, Android 11 and later) or a resumed attempt is running (`Pending.attempts > 1`), the resumed load uses the lean mode of T-301 and T-302 at once and pauses other background work (TV guide, genre detection) until it finishes.
- **Risks:** behaviour of `Pending.autoResume` (approval).

### T-306 – Xtream categories in the background (later, decision needed)

- VesperTV loads category names first and fills movie and series categories with up to three workers (`_warmCategories`, `_categoryConcurrency` = `max_connections` clamped to 1..3), from one whole-list download indexed by byte range per category (`XtreamBulkList`: 445 categories in 5.3 s instead of 20 min one by one), with a per-category signature and a failure counter (`_maxCategoryFailures` = 2, list path off for 7 days after a failure). This changes how IPVIO loads, stores and shows a playlist: an ADR is needed. Not recommended before T-300 to T-303 are measured.

## Documentation

- T-299: CHANGELOG, `docs/BEHAVIOUR-REGISTER.md` B-307, `docs/TESTING.md` T134, `docs/tasks/WORK_STATE.md`.
- T-300 to T-306: each its own task file when approved; `docs/IPTV.md` and an ADR for T-300 (load path of Xtream logins) and T-306.

## Test results

- `ExitInfoLogicTest` 8/8 (kotlinc 2.0.21 and JUnit 4.13.2, run here; not Gradle).
- Not run: Gradle, Android Lint, device tests. CI runs the unit tests on push.

## Review of the device tests and measurements so far (16 Dec 2026)

What exists:

- Load time: T-134 / T-135 on a Fire TV Stick 4K (heap 384 MB): about 308 s from the download to the first titles for 1.83 M entries; the maintainer called that good enough (5 Dec 2026). **No load was measured on a weak device** (1 GB RAM, heap 256 MB or less). That is the device class of this task.
- Start and screens: gate G0 (U1 to U4, S1) and G1 were planned for T-284 to T-290 and **never measured**; T-287 went ahead without G0 by the maintainer's decision.
- Frames: the trace comparison of 16 Dec 2026 (`docs/quality/perf-trace-2026-12-16.md`): S2 main thread better, render thread worse; S4 and nav unchanged at 33 to 38 ms per `DrawFrame`; idle_live with 223 frames while idle. The builds compared and the scenario steps are not recorded; the traces have no frame timeline.
- Billboard stages T-292 to T-297: built, not measured per `bb_mask` bit.
- The automatic device test (T-110, `tools/device-test/t108-autotest.sh`) has its last recorded pass in `WORK_STATE.md` on 13945ae (4 Dec 2026), before the database-first start and the Xtream pipe.

Proposals, most useful first:

1. **Measure on the weak device itself** with T-299: add the playlist, then send the Diagnostics report (lines "Device memory", "Previous end", "Start: the last playlist load did not finish", "Database mode: …", "Speed S7", "load failed"). This decides between "the system ends the app" (finding 3) and "the load stops for memory" (finding 2) and sets the order of T-300 and T-301.
2. **A weak-device profile for the automatic test:** run `t108-autotest.sh` on an emulator with 1 GB RAM and a 192 MB heap (`hw.ramSize=1024` and `vm.heapSize=192` in the AVD's `config.ini`; exact keys to check with the emulator version) and Android 9, so every load change is checked on the weak class before a device test. Needs a script change (no workflow change).
3. **Record what is compared:** every trace and timing set gets the build head (commit), the build type (bench, fasttest), the device and the scenario steps next to the numbers. Without them the 16 Dec comparison cannot be repeated.
4. **Frame timeline in the traces:** add the `android.surfaceflinger.frametimeline` data source to the Perfetto config, so jank comes from the frame timeline instead of slice durations.
5. **Billboard per bit:** measure nav and S4 with `bb_mask` 0, 1, 2, 4, 8 and 15 on the same build (T-292 plan). That shows which stage moved work to the render thread (S2 `DrawFrame` 61 → 161) and whether the baked picture pays off.
6. **idle_live:** run the two Perfetto queries in `perf-trace-2026-12-16.md` on the existing traces; they decide between the live preview and an endless animation without a new build.
7. **G0 numbers:** five cold starts each, median, for U1 to U4 and S1 with the bench build, on the Fire TV Stick 4K **and** on the weak device. They are the baseline for T-300 to T-302.
