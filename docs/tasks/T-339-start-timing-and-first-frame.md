# T-339 Start time: measurement first (bench build), plan for larger steps

- **Status:** measurement code and one small default change in code, **not built, not device tested**. Parallel tasks: T-337 (Sports Hub), T-338 (Home snapshot). Their files are not changed.
- **Dependencies:** T-318a (bench build, `StartTimingLogic`), T-318f (late init), T-285 (start order). Register B-386, B-387; TESTING T205, T206 (B-384, B-385, T203, T204 left for the other sessions).

## Problem (maintainer, Fire TV stick AFTKM, Android 11, **debug** CI APK, 3 runs)
Cold start to first picture 6.5 s, large picture 8.9 s, Home rows 9.6 s, full list (61,632 titles) 12.2 to 12.7 s. Playlist: 1,758 categories, 40 languages, about 56,600 live channels. The debug APK is debuggable, not R8-optimized and without the baseline profile, so all absolute numbers are **not valid for users** until measured with `bench`.

## Analysis (read in the code at `4d18ecd`, nothing repeated from T-047, T-069, T-093, T-302, T-307f, T-313, T-318)
- **No `Application` class, no `androidx.startup` initializer, one `FileProvider`** in the manifest (`AndroidManifest.xml`). Nothing runs before `MainActivity.onCreate` except the system and class loading.
- **Settings files are already opened in parallel**: `Profiles.prewarm` (T-069) opens 29 SharedPreferences files at the start of `onCreate`, so the per-object `init` calls (`General`, `Boomer`, `HomeLayout`, `SidebarPrefs`, `Config`, `Recorder.attach`, `TlsFallback`, `AppDns`, `Profiles`) are small reads from files that are already loading. I found no object among them with disk, network or heavy parse work on the main thread. Their sum is **unmeasured**.
- **Background threads already exist** for: stored list read (`list-preread`), TMDB index (`meta-index`, lower priority, waits on weak devices), `Trending.loadStored`, `Lang.prewarm`, `Updater.apply` (start queue), `ExitInfo.noteOnce`, `BbSwitch.fromProperty` (test only).
- **The main thread waits once on purpose**: `PlaylistStore.savedUrl(this)` (T-285a) calls `ensure()`, which holds `initLock` while the `list-preread` thread runs `ensureOnce` (`cleanupStale`, `IdAlias.load`, `Secrets.decrypt` of the list (Android keystore), `initHealth`, `syncFailover`, maybe `persist`). The main thread blocks until it ends. **This is the most likely single wait before `setContent`, and it is unmeasured.** The new step `PlaylistStore.savedUrl (wait)` measures it.
- **The first composition** runs a `remember` block with eleven inits in `AppContent` (`AppSettings`, `WatchStore`, `History`, `Library`, `QualityStore`, `PrivateCats`, `PlaybackPrefs`, `PlayerSync`, `loadWishboxTexts`, `DeadLinks`, `ChannelLists`). T-318f left them there on purpose (the first frame reads them). Measured by `appcontent-inits-begin/-end`.
- **First screen waits** for: the playlist list (above), then Home rows from the snapshot (U1, `StartGate.homeShown`). After a start without snapshot Home shows the skeleton.

## Step 1: measurement (done in code)
| File | Change |
|---|---|
| `StartPerfLogic.kt` (new) | formatting: `since`, `line`, `slow`, `summary`, `median`. No Android imports. |
| `StartPerf.kt` (new) | test builds only (`TestBuildLogic.allowed`): `begin`, `step`, `event`, `created`, `watchGates` (low-priority thread polls `StartGate.listRead` and `homeShown` every 20 ms for 40 s, so `HomeScreen.kt` stays untouched). Logcat tag `StartPerf`. |
| `MainActivity.kt` | one `StartPerf.step(...)` after each init of `onCreate`; events at first composition, applied, first frame, `AppContent` inits. No other change. |
| `tools/device-test/t339-start-perf.ps1/.cmd` (new) | one run answers the three goals of the maintainer for each of three cold starts with the bench APK: (1) open time (`am start -W`, `StartPerf` lines), (2) use right after the start (arrow keys +2 s for 20 s, `gfxinfo` janky %, p90, p99, frames of 200 ms or more, Choreographer "Skipped" lines), (3) Sports Hub (`SportPerf` shown and all-leagues, opened +45 s). Sets `log.tag.StartPerf` and `log.tag.SportPerf` to D (Fire OS drops debug lines). `SUMMARY.txt` with one block per run and the medians. Does not install. Reuses the methods of `weak1-autotest.ps1` and `t322-sport-perf.ps1`. **PowerShell script not run** (no PowerShell, no device here). |
| `docs/quality/start-perf-howto.md` (new) | how to run it and read the lines. |
| tests | `StartPerfLogicTest` 7/7. |

## Step 2: safe fixes
| Candidate | Result |
|---|---|
| Start `list-preread` earlier (before the other inits) | **Rejected.** It needs `LangFilter.hidden`, set by `General.init` (`LangFilter.init`); the thread already starts right after `General.init` and `AppDns.init`, so the possible gain is two tiny calls. Starting it before would make the read-ahead mismatch (`hidden` differs) and be dropped, which costs more. |
| Move SharedPreferences inits off the main thread | **Rejected.** Files are already preloaded (T-069); the objects hold Compose state read by the first frame, which must be created on the main thread (T-285d). |
| `Coil.setImageLoader`, `DevicePerf.init`, `CrashLog.install` | **No change.** Builder only, no disk or network. |
| Anything in `PlaylistStore.ensureOnce` | **Not changed** (IPTV core, section 5). See plan item P1. |

**No start-time change was made.** The code shows no waste I can justify without a number; guessing would break the first-frame rules of T-285. This is the honest result of step 2; step 1 produces the numbers to decide.

## Step 3: plan for larger steps (not implemented, decisions for the maintainer)
| # | Idea | Expected gain (**not measured**) | Risk | Decide after |
|---|---|---|---|---|
| P1 | Split `PlaylistStore.ensureOnce`: fill `lists` / `active` first, release the waiting main thread, then run `cleanupStale`, `IdAlias.load`, `initHealth`, `syncFailover`, `persist` | Up to the keystore decrypt and file clean-up time of the wait step (unknown, maybe tens to hundreds of ms on a stick) | Medium: IPTV core, `inited` and `initLock` rules, readers in 20 files | `PlaylistStore.savedUrl (wait)` step |
| P2 | Theme window background / splash so the screen is not black for the first 1 to 2 s (`windowBackground` in the theme, `Theme.SplashScreen` would be a new dependency, needs approval) | No faster start; **perceived** start better | Visible effect on existing users; colour must match the app | Maintainer decision |
| P3 | Baseline profile changes (add start-up classes: `Dict*`, `I18nCore`, Compose first frame) | Largest effect on a debug-free build; unknown | Gradle and profile generation; cannot be built here | After the bench numbers show class loading and JIT as the cost |
| P4 | Start order of Home (first rows from the snapshot before the full composition of other tabs) | Unknown | Home is touched by T-338 | After T-338 merged |
| P5 | `AppContent` `remember` block: split inits not read by the first frame (`QualityStore`, `PrivateCats`, `ChannelLists`) to after the first frame | Small | Medium: each reader must be checked (see T-318f table) | `appcontent-inits` step |
| P6 | Dictionary class initialisation (`Dict*.kt`, `I18nCore`): lazy parse already (T-047 A5) | Unknown | Low | Class loading time in bench |

## Second item (maintainer request in chat, 18 Dec 2026): screen awake on for everyone
"Keep screen awake while browsing" (`General.keepAwakeBrowse`, stored key `keep_awake_browse` in `ipvio_general`, unchanged) was off by default; the TV then dropped into the screensaver and the user was thrown out of the app. Now:
- default in code `true`; `KeepAwakeDefaultLogic.resolve` raises an existing `false` to `true` once per settings file, marked by a **new** key `keep_awake_browse_on_v1` (no key renamed, no key removed). After that the choice of the user is kept.
- **Stored data:** a value changes for users who had switched it off on purpose (they get it on once). This was asked by the maintainer explicitly ("bei jedem"), recorded here as the approval for the one-time change (CLAUDE.md section 6). Backup: the marker lives in `ipvio_general`; a restored old backup without the marker is raised again once.
- Side effect: the TV never sleeps while the app is open (power use). The text in Settings stays correct.

## Acceptance
- Bench: `StartPerf` lines and `SUMMARY.txt` as in `docs/quality/start-perf-howto.md`; the app starts and behaves as before.
- Screen awake: B-387 steps.

## Risks
- Marks add a few `SystemClock` reads in test builds only; user build returns at once from `on`.
- `SideEffect` in `setContent` runs in every recomposition of that scope; `StartPerf.event` ends at once after the first call.
- Not compiled with Gradle; CI is the compile check.

## Test results
- JVM (kotlinc 2.0.21 + JUnit 4.13.2, not Gradle): `StartPerfLogicTest` 7/7, `KeepAwakeDefaultLogicTest` 5/5.
- Not run: Gradle, device, the PowerShell script.

## Decisions for the maintainer
1. Run `t339-start-perf.cmd` with the bench APK (3 cold starts) and send `SUMMARY.txt`.
2. After the numbers: which of P1 to P6 to approve (P2, P3 need approval before anything is built).
3. Confirm that switching the screen-awake setting on once for everyone, including users who turned it off, is wanted (done as requested).
