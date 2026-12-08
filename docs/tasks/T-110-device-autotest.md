# T-110 – Automatic device test of T-108 (test build)

Status: **implemented, not device tested** (2026-12-03). Branch `feature/T-108-playlist-database` (maintainer order: no new
branch for this, part of the T-108 test work). Depends on T-108.

## Goal

The maintainer ran the T-108 device tests by hand: clear data, add the 562 MB playlist, wait, wait for the guide, reload, copy
the Diagnostics page, repeat per test APK. Maintainer decision 2026-12-03 ("one command on the PC"): one script on the PC runs
the whole sequence on the emulator and writes one report file.

## Design

- `tools/device-test/t108-autotest.sh` (PC, bash: Linux, macOS, Git Bash): downloads the test APK of a CI run (GitHub CLI) or
  takes an APK file, installs it, clears its data, copies the playlist address from `~/.ipvio-autotest-url` into the app's
  private folder (`run-as`, debuggable test build only), starts phase 1, restarts the app, starts phase 2, collects the report
  `autotest-report-<date>.txt`.
- `AutoTest.kt` (app, `BuildConfig.DEBUG` only, started by `MainActivity` with the extra `autotest`): phase 1 adds the playlist
  (`PlaylistStore.load(save = true)`, as the add screen), waits for the TV guide, adds an old movie from the database to the
  favorites, reads an old series' episodes, reloads (`PlaylistStore.load(save = false)`, as the Home screen's reload), checks the
  guide, starts a second reload and cancels it while reading, checks list and guide. Phase 2 after the restart: no new download,
  favorite kept and in memory, guide there.
- `AutoTestLogic.kt` (pure, `AutoTestLogicTest`): the checks on the Diagnostics lines and the report text.

Covers the device steps of B-057, B-059, B-061 (favorite part), B-062 and the guide part of B-031. Not covered (still by hand):
screens and focus, playback, search on screen, language change, phone remote, Trakt, release build speed.

## Unattended loop (2026-12-03 evening)

The first loop ran as a local Claude session (model Haiku) that ran, analysed and fixed; it stopped itself after round 1
("waiting for the maintainer") and nothing happened for hours. Maintainer's plan: the PC only tests, the cloud session fixes,
without any action by the maintainer. New split, coordinated only through GitHub:

- **PC:** `tools/device-test/t108-watch.sh` (plain bash, no AI): every 5 min it fetches `feature/T-108-playlist-database`;
  for a new commit that changes `app/`, `tools/` or the Gradle files it fast-forwards the local branch (never discards local
  changes: it reports SKIPPED instead), builds the debug APK, runs `t108-autotest.sh` and pushes the report to the branch
  `device-reports` (`reports/<date>-<sha>.txt`, newest as `latest.txt`), through a separate worktree `../IPVIO-Stream-reports`.
  Documentation-only commits are not tested.
- **Cloud session:** wakes itself up about every 30 minutes, reads `device-reports`, fixes, pushes to the feature branch.

## Security

- Release build: `maybeStart` returns at once (`BuildConfig.DEBUG`).
- The address is never on a command line or in a log: the script pipes the file into `run-as … cat > files/autotest.url`; the
  app reads and deletes it before loading. Only the debuggable test app's own `run-as` can write there.
- Another app can start the test build's `MainActivity` with the extra; without the address file phase 1 only writes a failed
  check, phase 2 only reads state. The test build is not given to users.
- The report holds the Diagnostics lines (numbers and the provider's host name, as the Diagnostics page), never the address.

## Acceptance criteria

1. One command produces one report with a PASS/FAIL line per check and the Diagnostics log of each phase.
2. Release build unchanged.
3. JVM test `AutoTestLogicTest` green (it uses the real log lines of the runs of 2026-12-03: run 817 fails, a good reload passes).

## Test results

- `AutoTestLogicTest` 5 tests green locally (Kotlin 2.0.21, JVM). Script: `bash -n` only.
- Android files (`AutoTest.kt`, `MainActivity.kt`, `Epg.kt`): compiled in CI only.
- **Not run on a device yet** until the loop of 2026-12-03 (see below). Device runs of that loop, all on the emulator `emulator-5554`, test APK = local debug build (`app-debug.apk`, package `com.ipvio.stream.test`):
  - Round 1, run 1: the install failed (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`, the test app on the emulator had another signature). **Script fix:** on exactly this error the script uninstalls the test app once and installs again (the test data is cleared anyway).
  - Round 1, run 2: phase 1 FAIL "address file — files/autotest.url missing". The address file never reached the device: `adb exec-in … cat >` returned exit code 0 and wrote nothing on this emulator. **Script fix:** the file goes through a pipe into `adb shell`, and the script compares the byte count on the device with the local file (only the number is printed, never the content) and stops before any test when they differ.
  - Round 1, run 3 (after the fixes): phase 1 ran until the 5400 s limit without any log line and without a `done` file; phase 2 FAIL (list shown 0 titles after 300 s, no favorite state, guide 0 channels). Logcat shows no crash in that time window. **Open:** the cause of the silent phase 1 is **unverified**.
  - Separate app crash at 13:14:53 in an earlier run: `IllegalStateException: Reading a state that was created after the snapshot was taken or in a snapshot that has not yet been applied` in `PlaylistStore.getActive` (called from `PlaylistStore.savedUrl` and `MainActivity.AppContent`). **Open**, not fixed in this loop: app code, playlist storage (not a script issue).
- Loop stopped after round 1 (two script repairs, one app crash found, phase 1 cause open). Waiting for the maintainer.

## Risks

- `run-as` and `adb exec-in` behave differently on some devices (Android 7.1 emulator expected to work: test APK is debuggable).
- The test keeps the emulator busy for 20–30 minutes; a key press does not stop it.
