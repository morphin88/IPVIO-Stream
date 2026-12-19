# T-318 – Fast, smooth start (plan)

**Status:** approved by the maintainer on 16 Dec 2026 ("Alles freigeben"), every subtask, including the visible slideshow
change, the `bench` build type and its CI step. Implemented row by row by the chain `docs/tasks/CHAIN-fast-start.md` (one
session per subtask). Rows e and f run without waiting for the T-318a numbers (decision in the chain file); g is a design
document only.
**Branch:** `claude/pensive-feynman-4k6z11`.
**Source:** `docs/tasks/HANDOFF-fast-start.md`. Measurements: `docs/quality/weak1-autotest-2026-12-16.md`,
`docs/quality/perf-trace-2026-12-16.md`.
**Related:** T-285 to T-290 (snapshot, small start window, database at the start), T-292 to T-297 (billboard GPU work),
T-302, T-307a–g, T-310, T-313 (weak devices).

## Goal (maintainer)

The app starts very fast and without stutter, also with a playlist of about 297,000 entries, on small devices (1 GB boxes,
Fire TV stick). It must work well on **weak devices** too, not only on the stick. A larger rework of the start logic is
allowed. CLAUDE.md applies in full: protected areas (section 5), user data, no new or upgraded dependency.

Allowed visible change (maintainer, 16 Dec 2026): the Home billboard and its slideshow may become simpler, also visibly
(fewer layers and animations, a static picture, fewer slides, a later start). Design tokens of `docs/DESIGN.md` stay.

## Measured baseline (copied from the reports, not re-measured)

| Device | Measure | Value |
|---|---|---|
| Fire TV stick (1,669 MB RAM, heap 402 MB, memory tier 1) | cold start to first frame (`am start -W`) | 6,677 ms |
| | app start to first titles (earlier run, TV off) | 26.8 s |
| | stored list read (295,830 items) | 9.5 s; afterwards the window was rewritten to 61,632 titles (next start not measured) |
| | arrow keys right after the start | 1,651 frames, 99.94 % janky, p50 57 ms, p95 85 ms |
| | arrow keys once loaded | 1,777 frames, 100 % janky, p50 61 ms, p95 73 ms |
| | idle on Home, 60 s | 1,840 frames (about 30 per second), `RenderThread` 26 % CPU |
| weak1 emulator (967 MB RAM, heap 603 MB) | Home rows (U1) after the bar fix | 23.0 s from process start |
| | whole list shown | 23 s (read 5.7 s) |
| | guide / category counts | stored copy read in 4.0 s / 5.5 s |

**All of these come from the test build** (`com.ipvio.stream.test`, build type `debug`). See cause A1: the numbers do not
describe the user's app. The slideshow bar fix (B-321, commit `24fa899`) is **not measured on the stick yet**.

## Analysis

### A. Before the first frame (cold start 6.7 s on the stick)

| # | What | Code | Assessment |
|---|---|---|---|
| A1 | **The measured build is debuggable.** The debug build has no R8, is never precompiled and runs the app and Compose in the interpreter/JIT with debug checks. `baseline-prof.txt` says so itself: "Only release builds use it; debug builds are never precompiled." The `fasttest` build (R8, not debuggable) was removed in T-257. | `app/build.gradle.kts` `buildTypes`; `app/src/main/baseline-prof.txt:4`; `AutoTest.maybeStart` gate `BuildConfig.DEBUG` (`AutoTest.kt:40`) | Very likely the largest single part of the 6.7 s and of the main-thread share of the 60 ms frames. **Unverified until measured** with a non-debuggable build. Without this, every later gain is measured in the wrong build. |
| A2 | Main-thread work in `onCreate` before `setContent`: about 25 init calls (`Profiles.init/prewarm` opens the start SharedPreferences files, `AppSettings`, `General`, `AppDns`, `Boomer`, `HomeLayout`, `Config`, `LiveSettings`, `Recorder.attach`, `MobilePrefs`, `CrashLog.install`, `DevicePerf.init`, Coil loader, `ScreenAwake`, `PlaylistStore.savedUrl`) | `MainActivity.kt:47-123` | Each is small (SharedPreferences XML parse). Sum **not measured**. |
| A3 | First composition: `AppContent` `remember { … }` runs 13 more inits on the main thread, among them `WatchStore` (JSON parse of the resume list), `History`, `Library`, `Reminders.init` + `Reminders.schedule` (AlarmManager calls), `LiveSync.start`, `loadWishboxTexts` | `MainActivity.kt:440-444` | Not needed for the first frame (except what Home reads). Moving them is possible but state objects must still be created on the main thread (crash note in `PlaylistStore.readHomeSnapshot`). Gain **not measured**. |
| A4 | Five threads start next to the first frame and compete for 4 slow cores and the garbage collector: `list-preread` (whole stored window: 61,632 or 295,830 items, allocation heavy), `meta-index` (TMDB index, one object per line), `lang-prewarm`, `updater-apply` (WorkManager database at once on non-weak devices), `ExitInfo` | `MainActivity.kt:63-108` | On the stick (not "weak") only the T-307f order rules for weak devices are off: everything runs at once. |
| A5 | Non-German UI: the first translated text waits on `I18nCore.ensure` (synchronized) until `lang-prewarm` has parsed the dictionary (about 2.8 MB of `Dict*.kt` source) | `I18nCore.kt:123-147`, `Lang.kt:123` | German UI: nothing to do. Other languages: on the critical path. `Lang.prewarmMs` exists but is not in the start report. |
| A6 | The first frame is already the full Home when the snapshot was read in time (Hero + rows + cards); `am start -W` waits for that frame | `HomeScreen.kt:371-376`, `PlaylistStore.kt:1118-1131` | A big first composition in an unprecompiled build. A cheaper first frame would lower the cold start number, but U1 is the honest user number; both are measured. |

### B. From the first frame to the finished Home

1. `list-preread` reads the list header, then the **home snapshot** (`pl_<key>.home`, at most 1,500 entries), then the stored
   window (`PlaylistStore.preread`, `PlaylistStore.kt:1118`). Home builds its rows from the snapshot
   (`HomeSnapshotLogic.use`, `HomeScreen.kt:372`) and waits for the cover index at most 300 ms (`INDEX_WAIT_MS`).
2. The start-up load (`MainActivity.kt:517-534`) runs `PlaylistStore.load(startup = true)` → `fromLocalRun`
   (`PlaylistStore.kt:2943`): database check ("Start: database checked in … ms", 22.8 s once on weak1), then the stored
   window from the preread → `rebuild` (`PlaylistStore.kt:2767`) → `setItems` replaces the snapshot. Home rebuilds all rows
   from the full window on `Dispatchers.Default` (`buildHome`, `HomeScreen.kt:403-405`); `WithChannels` filters the live
   channels once per list on the main thread (`MainActivity.kt:404-407`).
3. After that: database top lists (`HomeDb.lists`), category counts (`CatCounts`), guide (`Xmltv.start`, 6 s delay at the
   first list), catch-up (`Catchup.startAll`), home snapshot write (5 s later).

**Open:** why U1 was still 23 s on weak1 although the snapshot path exists. The `S7 home snapshot read` and `Start: database
checked` lines of that run were not sent. Candidates (**unverified**): the preread thread starved by A4 and the endless
redraw (fixed since), the snapshot not used (`use()` false: `heavy` load, language question, error), or rows computed
from the full list only. T-318a records these lines in `SUMMARY.txt`.

### C. Why a frame on Home takes about 60 ms

`gfxinfo` frame time is the whole frame (main thread + render thread + GPU wait). Split **not measured**. Candidates:

| # | Candidate | Code | Notes |
|---|---|---|---|
| C1 | Debuggable build (A1): composition, layout and draw recording on the main thread are several times slower | – | Affects the main-thread part only. |
| C2 | **Hero slideshow is not baked.** The baked picture of T-294 is used only for the focus billboard (`BillboardBackdrop`). The Hero at the top draws per frame: `background(Bg)`, the full-width `ArtImage`, then three full-size gradient layers (horizontal, vertical, **radial** with radius 2,200) and, during the 1,100 ms `Crossfade`, two pictures | `HomeScreen.kt:1469-1484` | Fill-rate cost on a weak GPU: about five layers over the top 60 % of the screen. Every frame redraws the whole window, so this cost is paid even when only a card moves. |
| C3 | Cards: gradient background + `ArtPlaceholder` stay drawn under the loaded poster; each card has its own layer (`focusZoom` `graphicsLayer {}`), a rounded clip and badges with scrim backgrounds | `Components.kt:190-260`, `FocusZoom.kt:40` | About 40 visible cards: two extra fills each. |
| C4 | Focus billboard switch: settle 300 ms, then a 600 ms fade of the baked picture; the baked bitmap is software (`allowHardware(false)`), so the render thread uploads a new 1280 x 720 texture at each switch | `BillboardBake.kt:91`, `HomeScreen.kt:960-985` | One slow frame per switch (upload), plus the fade frames. |
| C5 | Garbage collection while the window and the background jobs allocate (D) | – | Pauses fall on frames. |
| C6 | Card preview expand after 1.3 s rest (scene picture decode and expand animation) | `HomeParts.kt:752-770` | Only while resting on a card. |

The perf traces (S4, nav) showed `DrawFrame` 33–38 ms on the render thread already, so C2–C4 matter even in a release build.

### D. Work that competes with the screen right after the start

| Job | When | Code | Waits for calm? |
|---|---|---|---|
| Stored window read | at once | `MainActivity.kt:68-70` | no (it is the start) |
| TMDB cover index | at once (weak: after the list, ≤ 6 s); read again in `AppContent` | `MainActivity.kt:78-87`, `MainActivity.kt:483` | no |
| Updater, Drive backup timer, expiry (WorkManager setup) | at once (weak: +8 s) | `MainActivity.kt:105` | no |
| Movie source index / search index / genre detection | 2 s / 3 s / 8 s after the list | `StartupLogic.kt`, `MainActivity.kt:487-495`, `DevicePerfLogic.GENRE_DELAY_MS` | 2 s without keys, at most 60 s (`CalmLogic.START_QUIET_MS`, `START_WAIT_MAX_MS`); weak devices also wait for U1 (T-313) |
| Language versions, private categories, database migration and shrink | after the list | `PlaylistStore.kt:1246`, `3063` | weak devices wait for U1; strong devices not |
| Category counts, database top lists | after Home | `HomeScreen.kt:463-471` | no |
| TV guide (stored copy, 21 MB) | 6 s after the first list | `PlaylistStore.kt:2791` | no |
| Sports alerts, Trakt, update check, other playlists | 10 / 12 / 15 / 20 s | `MainActivity.kt:342`, `503-515`, `529-533` | yes (2 s) |
| **Daily playlist refresh** (default plan "daily", `General.kt:20`) | 4 s after the stored list, first start of the day | `PlaylistStore.kt:3219-3227` | **no**; runs at nice 5 (`BgWork.io`) |

The daily refresh is the heaviest item: on the stick download 100 s, parse 92 s (GC 87 s of 186 s wall), database write
about 146 s, while the viewer uses Home. T-303 skips an unchanged list only on the file path, not on the streamed Xtream path
the maintainer's list uses. Nice 5 does not stop the garbage collector and the memory traffic from slowing the frames.

### E. Endless redraws left after the bar fix

| # | Source | Code | Frames |
|---|---|---|---|
| E1 | Slideshow change every 9 s (`General.heroSec` default 9): 1,100 ms picture `Crossfade` + 500 ms text `Crossfade` | `HomeScreen.kt:1460-1462`, `1470`, `1488` | about 66 frames per change at 60 Hz, without end while Home is open |
| E2 | Slideshow bar: one step per second below tier 2; **smooth on every frame on tier 2** | `HomeScreen.kt:1526-1545`, `LoopAnimLogic.barStepped` | stick: about 9 per slide; tier 2: about 60 per second |
| E3 | Live preview and trailer on Home while the focus rests on a live channel or a title with a trailer | `LivePreview.kt`, `Billboard.kt:134-170` | 25–30 per second, only while focused (not at idle start focus) |
| E4 | Looping loading animations (spinner, skeleton, loading bars) while composed | `Ui.kt:461-495`, `HomeScreen.kt:1562` | smooth on strong devices; stepped on weak (T-310) |
| E5 | Header clock | `Header.kt:360-366` | 1 per minute (fine) |

Expected idle on the stick after the bar fix (estimate, **not measured**): about 3–8 frames per second from E1 + E2.

## Options compared

| Option | Gain | Risk | Data risk | Verdict |
|---|---|---|---|---|
| O1 Measure in a non-debuggable build (bench build type) + split of the frame time | makes every number honest | low (a build type, CI step) | none | **first** |
| O2 Calm Home: slideshow without endless animation | idle CPU for the start jobs, fewer frames | low; visible | none | early |
| O3 One start queue for every device (not only weak) | early frames, U1 | medium: features come later | none | after O2 |
| O4 Daily refresh only in a calm moment, parse pauses on keys | removes the worst minutes of the day | medium: list updates later | none (format unchanged) | with O3 |
| O5 Hero baked into one opaque picture, hardware bitmaps | GPU time per frame | medium: look of the gradients | none | after O1 shows the GPU share |
| O6 Cards: no fills under a loaded poster | GPU time per frame | low | none | with O5 |
| O7 Lighter first frame and main-thread start work | cold start number | medium (state on the main thread) | none | after O1 shows the share |
| O8 Database-first start: Home and screens from snapshot + database, window read after U1 in chunks | U1 and early frames on every device | **high** (IPTV core, section 5) | none planned, must be proven | only if O1–O7 miss the targets; own plan first |
| O9 Rewrite Home in another structure | unclear | very high | – | rejected (CLAUDE.md "refactor, do not rewrite") |

## Subtasks in order

Each subtask: own branch commit(s), JVM tests for new `*Logic.kt` rules, behaviour register entry, CHANGELOG line, a
measurement with the device script before it is called done. Device runs: Fire TV stick with
`tools\device-test\start-test.cmd` (TV on, screensaver off) and weak1 with
`tools\device-test\weak1-autotest.cmd -StartOnly -KeepAvdConfig` (or `weak1-quick.cmd` after a data reset). Each run 3
restarts (`-Restarts 3`); the median counts.

### T-318a – Honest measurement (needs approval: build type and CI step, CLAUDE.md section 6)

- **Change:** new build type `bench` in `app/build.gradle.kts` (`initWith(release)`, R8 as release, not debuggable, debug
  key, `applicationIdSuffix = ".test"` so it keeps the test app's stored playlist); `build.yml` builds and uploads it as
  `ipvio-stream-bench`. `AutoTest.maybeStart` and `LoadProfile.on` accept `bench` (same rule as
  `BillboardPerfLogic.allowed`). The device script: `-Bench` picks that artifact; `cmd package compile -m speed-profile -f`
  before the restarts (state of an installed app after the first idle maintenance), one extra start without it;
  `dumpsys gfxinfo <pkg> framestats` split into main thread, render thread and GPU per frame; count of frames over 200 ms;
  `top -H` thread CPU at 5, 15, 30 s; U1, `S7 home snapshot read`, `Start: database checked`, `Lang prewarm` lines copied
  from the app log into `SUMMARY.txt`. One new Diagnostics line "Start: onCreate N ms, first frame N ms after process start".
- **Data:** none. Same app ID as the test build: install over it keeps its data only if the signing key matches
  (**unverified** for CI debug keys; the script falls back to a reinstall plus `weak1-quick` add).
- **Risk:** CI time (one more assemble). Release build unchanged.
- **Test:** run both scripts on the old commit (`24fa899` + this subtask) = the baseline for every later step.
- **Done:** a `SUMMARY.txt` per device with the four target values in the bench build and the frame-time split.

### T-318b – Calm Home: slideshow without endless animation (visible; approval)

- Slideshow bar → plain dots on every device (no fill); `LoopAnimLogic.barStepped` / `barFill` become unused for the bar.
- Slide change: a cut (no `Crossfade`) on tier below 2; 300 ms on tier 2; the text changes with the picture (no own fade).
- Slideshow starts 20 s after U1 and stops after 2 minutes without a key (the current picture stays). Any key restarts the
  timer. "Seconds per slide" (`hero_sec`, 0 = off) keeps its meaning and its stored value.
- **Data:** none (no new key). **Register:** B-321 (bar text), new entry for the slideshow rules.
- **Test:** idle check of the script (60 s after the start settled, and 3 minutes later); visual check: dots, cut, stop.
- **Expected:** idle ≤ 20 frames per minute during the first 2 minutes, ≤ 2 per minute afterwards.

### T-318c – One start queue for every device (approval: features come later)

- The order rules of weak devices (T-307f, T-313) for every device, in one queue on `BgWork` priority: first frame → stored
  window → U1 → cover index use → guide → category counts and top lists → search and source index → genre detection,
  language versions → database migration/shrink → updater (WorkManager) → sports, Trakt, update check, other playlists.
  Each step waits for `Calm` (3 s without keys) and runs one at a time; the privacy rule for private categories stays (not
  delayed).
- **Data:** none. **Risk:** guide, search index and counts appear a few seconds later on strong devices; a stuck step must
  not block the rest (time limit per step).
- **Test:** script "early" key test; Diagnostics order of the start lines; B-031, B-033, B-294, B-317, B-324 steps.

### T-318d – Daily refresh in a calm moment (approval: the list updates later)

- The silent start refresh (`PlaylistStore.kt:3219`) waits for U1 + 60 s and 20 s without keys (at most 10 minutes, then it
  runs anyway); not while a film or channel plays (as the migration already does). Download, parse and database write
  pause while keys are pressed (check at the existing 2,000-entry guard). Reload by hand and adding stay at full speed.
- **Data:** none; file formats and keys unchanged; B-163 (failed refresh does not count) must hold.
- **Test:** a test-build intent extra that marks the refresh as due (autotest); key test during the refresh; Diagnostics
  shows when the refresh started and how long it paused.

### T-318e – Cheaper Home frame (visible; only if T-318a shows a large render-thread/GPU share)

- Hero: one opaque baked picture with its gradients (reuse `BillboardBake` / `BillboardBakeLogic`, small size on weak
  devices), no radial vignette, no `background(Bg)` under the opaque picture.
- Baked bitmaps copied to `Bitmap.Config.HARDWARE` on the bake thread (API 26+), so the render thread does not upload them.
- Cards: gradient and placeholder only until the poster has loaded.
- **Data:** none. **Register:** B-302 to B-304, B-316, new Hero entry. **Test:** key test p95, `bb_mask` comparison in the
  bench build, visual check of Hero, billboard, posters that load late.

### T-318f – Lighter first frame (only if T-318a shows onCreate + first composition above about 1 s on the stick)

- Inits not read by the first frame move after it (`Reminders.schedule`, `LiveSync.start`, wish-box texts, `DeadLinks`,
  `PlayerSync`, `AudioLevel`; state objects still created on the main thread, data read off it).
- **Data:** none (same keys, read later). **Risk:** a screen that reads a store before it is filled (check every caller).
- **Test:** cold start, B-287, B-289, B-293; reminders and live sync still work after a restart.

### T-318g – Database-first start (design only, if U1 still misses the target after b–f)

- Home, Live TV and Search from snapshot + playlist database (exists: T-285c, T-287, T-289, T-290); the in-memory window
  is read after U1 in chunks at background priority. Touches the IPTV core (protected, section 5): own plan with the
  maintainer before any code.

**Dependencies:** a before everything (baseline). b and c are independent; d needs c's queue. e and f need a's split.
g only after b–f are measured.

## Targets ("done" in numbers)

Measured in the `bench` build, profile compiled, median of 3 restarts, TV on, playlist of about 297,000 entries already
stored (start window as the app writes it):

| Measure | Fire TV stick | weak1 (1 GB) | Source |
|---|---|---|---|
| Cold start to first frame (`am start -W`) | ≤ 2.0 s | ≤ 3.0 s | script |
| Home rows shown (U1, from process start) | ≤ 3.0 s | ≤ 5.0 s | app log → `SUMMARY.txt` |
| Whole start window shown | ≤ 12 s | ≤ 20 s | app log |
| Frame time p95 while pressing arrow keys, "settled" | ≤ 33 ms | ≤ 50 ms | gfxinfo |
| Frame time p95, "early" (first 60 s) | ≤ 50 ms | ≤ 70 ms | gfxinfo |
| Frames over 200 ms in each key test | 0 | ≤ 2 | framestats |
| Idle frames on Home, 60 s, after 2 minutes without a key | ≤ 2 | ≤ 2 | script idle check |
| Idle frames on Home, 60 s, right after the start | ≤ 20 | ≤ 20 | script idle check |
| Frame time p95 during the daily refresh | ≤ 50 ms | ≤ 70 ms | T-318d test |

The weak1 frame numbers depend on the emulator's GPU on the PC; a real 1 GB box run is wanted before the task is called
done (device not available yet: **open**). If T-318a shows the release build already meets a target, that target stays as a
regression limit.

## Storage impact

No subtask renames or removes a SharedPreferences name or key, a stored file name or a backup JSON key, and no file format
changes. No new stored value is planned (the slideshow keeps `hero_sec`). If one becomes necessary it is a new key,
documented in the subtask. T-318g would read the existing database and snapshot only.

## Risks

- Visible changes on Home (b, e): look of the slideshow and the gradients; named in each subtask and the register.
- Later features at the start (c, d): guide, search index, counts and the daily list update come seconds or minutes later.
- `bench` build with the test app ID: signature match for an update in place is **unverified**.
- Debug-build numbers may turn out mostly fine in the bench build; then b–f are re-ranked by the split before any code.
- Database write on add (insert 93 s on the stick) is outside this task (handoff item 6).

## Documentation per subtask

`docs/BEHAVIOUR-REGISTER.md` (next free B-328), `docs/TESTING.md` (next free T155), `CHANGELOG.md`,
`docs/quality/` (one measurement file per run), `ARCHITECTURE.md` (runtime view of the start) if the start order changes
(c, d), `docs/tasks/WORK_STATE.md`.

## Test results

None yet (plan only). Checks for this change: `.claude/scripts/behaviour-check.sh` (no app code changed).
