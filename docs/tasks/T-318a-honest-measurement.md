# T-318a - Honest measurement (bench build, script for non-debuggable builds, frame split, start timing line)

**Status:** done in code (16 Dec 2026), **not device tested**. Chain 3 row 1; plan: `docs/tasks/T-318-fast-smooth-start.md` (section T-318a) and `docs/tasks/CHAIN-fast-start.md`. The maintainer approved the build type and its CI step (CLAUDE.md section 6).

## Goal
Every start and frame number so far came from the debuggable test build (no R8, never precompiled). The new `bench` build is optimized like the release, so later rows can be measured on something close to the app for users. The device script learns to read it, and it splits frame time into main thread, render thread and GPU.

## Files
- `app/build.gradle.kts`: build type `bench` (`initWith(release)`, `.test` ID suffix, debug signing, `matchingFallbacks`, R8 on) as the removed `fasttest`. Release untouched.
- `.github/workflows/build.yml`: one step `assembleBench` and an upload `ipvio-stream-bench` (same pinned upload action). Nothing else.
- `TestBuildLogic.kt` (new): `allowed(debug, buildType)`, `debuggable`, and `StartTimingLogic.line`. `BillboardPerfLogic.allowed` delegates to it.
- `AutoTest.kt`: starts in debug and bench builds; result, live and progress files go to `getExternalFilesDir` (debug also keeps `files/`).
- `LoadProfile.kt`: `on` uses the shared rule (the dead `fasttest` name is gone).
- `MainActivity.kt`: one Diagnostics line per process, taken at the first draw (`Start: onCreate N ms, first frame N ms after process start`).
- `tools/device-test/weak1-autotest.ps1`: `-Bench`, `-Run <id>`, compile step, frame split, frames over 200 ms, thread CPU at 5/15/30 s, more lines in `SUMMARY.txt`.
- `TestBuildLogicTest.kt` (new, 6 tests).

## Decisions (with reasons)
1. **Other `BuildConfig.DEBUG` uses stay debug-only** (`CatalogDb.write` / `forced`, the main-thread database throw in `Catalog.kt`, `MediaProbe` logs). Reason: the bench build must measure the app for users; the test-only database write path and the throwing guard would change what is measured. Only the three test hooks (automatic test, load profile, billboard mask) accept bench.
2. **Playlist address: no address transfer for bench.** `-Bench` requires `-StartOnly` (the script stops otherwise). Reason: the address holds login data (CLAUDE.md section 10); pushing it to shared storage even briefly adds risk and the app would need a read-and-delete path. The playlist is added once with the debug APK.
3. **Result files on shared storage** (`/sdcard/Android/data/<pkg>/files/`, read with `adb shell cat`) in debug and bench; debug also keeps writing `files/` so the old script path and `t108` scripts keep working; the script reads the shared folder first and falls back to `run-as`. Reason: `run-as` works only for debuggable apps.
4. **Lost playlist (CI debug key differs between runs).** No keystore is added to the repository. The script sets a flag when the install had to uninstall the test app, and stops in `-StartOnly` with the steps to take. The debug and the bench APK of the same CI run share one key, so the working order is: add the playlist with the debug APK of run N (`weak1-autotest.cmd -Run N`), then `-StartOnly -Bench -Run N`. For a later run the playlist must be added again. At the end of a bench run the script warns when the log has no `stored list ... read in` or `Speed U1` line.
5. **Compile step:** one start before it (reported as "not compiled"), then `cmd package compile -m speed-profile -f <pkg>`, then the normal restarts. Reason: an installed app is usually compiled after the first idle maintenance; both states matter.
6. **Frame split from `framestats`** (main thread = HandleInputStart to SyncQueued, render thread = SyncStart to SwapBuffers, GPU = SwapBuffers to GpuCompleted, empty before Android 8; frames flagged "layout changed" skipped). The table holds only 120 frames, so the script reads it every 8 s during a key burst and counts each frame once. Frames of 200 ms or more come from the histogram of the whole measuring time.
7. **Dictionary prewarm time** is already in the existing `Start: stored list ... parsed in the background` line (`Lang.prewarmMs`); no new line, the script copies it.
8. **First frame = first `onDraw` of the window**, not the end of the frame on the screen; `am start -W` (TotalTime) stays as the second number. Process start from `Process.getStartUptimeMillis()` (API 24, equals minSdk).

## Acceptance
- CI builds `assembleBench` and uploads `ipvio-stream-bench`.
- JVM: `TestBuildLogicTest` 6/6, `BillboardPerfLogicTest` 7/7.
- Device (maintainer): `SUMMARY.txt` with cold start (not compiled and compiled), the frame split, frames of 200 ms or more, `threads-*.txt`. Baseline = the CI run of this row.

## Risks
- CI time: one more assemble. Release build and signing unchanged.
- The PowerShell script was **not run** (no PowerShell or device here); the first run may need small fixes (PowerShell 5.1 syntax, no new modules).
- Bench on a stick that holds the debug app of an older run: install fails over the other key and the test app is uninstalled (playlist gone) - handled by decision 4.
- Storage: none. No key, file name or format changed. New files only in the test builds (shared app folder).

## Test results
- JVM (kotlinc 2.0.21 + JUnit 4.13.2, not Gradle): `TestBuildLogicTest` 6/6, `BillboardPerfLogicTest` 7/7.
- behaviour-check 958 markers, 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline.
- Not run: Gradle, device, the PowerShell script.
- CI: `build.yml` run 49888224342 on commit `253060f`: unit tests, debug build and `assembleBench` green; artifacts `ipvio-stream-debug` and `ipvio-stream-bench` uploaded. (The first commit message carries a mistyped session trailer; not rewritten, no force push.)
