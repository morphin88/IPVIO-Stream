# T-319 - Measurement fix (result files through logcat, key test stays on Home)

**Status:** done in code (17 Dec 2026), **not device tested**, the PowerShell script **not run**. Approved by the maintainer on 17 Dec 2026. Follows `docs/quality/fire-tv-t318-2026-12-16.md` ("Problems with the measurement itself", "Next steps") and `docs/tasks/T-318a-honest-measurement.md`. Test builds (debug and bench, `TestBuildLogic.allowed`) and the device script only; the app for users does not change.

## Goal
1. The bench build must give usable numbers on the Fire TV stick: the result files must reach the PC on every device (16 Dec: phase b "timed out" although the app was alive; `autotest-live.txt` and `autotest-progress.txt` read from `/sdcard/Android/data/<package>/files/` were empty).
2. The key test must stay on Home (16 Dec: the screenshot after the bench key test showed Settings).

## Files
- `AutoLogLogic.kt` (new): chunk format, escape, scrub, reassembly rule, and `KeyTestLogic` (extra names, name check, end line, tab rule). No Android imports.
- `AutoTest.kt`: `out()` also logs through `emitLogcat`; an empty `.done` message at phase start; `keyTestExtras(intent)`.
- `MainActivity.kt`: `AutoTest.keyTestExtras(intent)` in `onCreate` and `onNewIntent`; in the existing `homeSignal` effect one branch: already on Home and the test flag set -> focus to the content.
- `Nav.kt`: `AppNav.testHome` flag.
- `tools/device-test/weak1-autotest.ps1`: logcat fallback in `AppCat` (incremental reader, same reassembly rule), `files-ls.txt`, `GoHome`, `KeyTab`, screenshot per key test, summary lines and a check per key test.
- `AutoLogLogicTest.kt` (new, 19 tests). Register B-334, TESTING T161, CHANGELOG line.

## Decisions (with reasons)
1. **Message format** `AUTO1|<W|A>|<id>|<name>|<seq>/<total>|<payload>`; payload escaped to one line of plain ASCII (`\\`, `\n`, `\r`, `\t`, `\p` for `|`, `\uXXXX` otherwise). Reason: logcat splits at newlines, truncates near 4,000 bytes, and the Windows capture is read as text; ASCII only means no encoding problem. A chunk never ends inside an escape (6 characters for `\uXXXX`).
2. **Reassembly rule:** group = (name, id); complete when 1..total are all there; mode `W`: the group that completed last wins, mode `A`: all complete groups joined in completion order; incomplete groups are ignored (the older complete write stays). Reason: the live dump is replaced every 60 s, progress lines are appended, and a lost chunk must not destroy an earlier good result. The PowerShell side processes the capture incrementally (only new bytes, whole lines) with the same rule, so a long capture is not read again every 30 s.
3. **Empty `W` message for `autotest-<phase>.done` at phase start.** The app deletes the old `.done` file at the start; the logcat copy has no delete, so the empty message plays that role. Without it the second restart would see the first restart's PASS at once.
4. **Addresses:** `scrub` replaces every `scheme://...` text in the logcat copy by `<address>` (CLAUDE.md section 10: never the playlist address in a log). The files in the app folder are unchanged (as before). The log lines the script checks hold no addresses, so no check changes. The id is time in base 36 plus a counter, so ids do not repeat across app restarts.
5. **File path stays the first choice** (`adb exec-out cat`, then `run-as` for debug builds), logcat is the fallback; `LcNote` logs once per source "result files are read from: ..." and the summary repeats it. `files-ls.txt` (`adb shell ls -l` of the folder, output only) is saved once, after the first restart phase or at the first hang dump, whichever comes first.
6. **Intent extras, no new navigation:** `autotest_home` increments `AppNav.homeSignal` (the path used after the Home key); `AppNav.testHome` is a flag read once in the existing effect. That effect only moves focus when the screen changed; when the app is already on Home tab 0 nothing would put the focus on the content, so for the flag only, `ContentFocus.req.requestFocus()` is called (the request HomeScreen uses itself). The script sends it with `am start --activity-single-top`, so a running app gets `onNewIntent` and no second activity (the manifest has the default launch mode).
7. **Shown tab:** `autotest_tab=<test name>` makes the app write "KEYTEST-END <name> tab=<NavState.tab>" to logcat and Diagnostics. The script reads it with `logcat -d -s IPVIO-AUTO:I` (not from its own capture, which may lag). The name is checked (`[A-Za-z0-9_-]`, 24 characters, else `?`), because it comes from an intent. The summary marks "NOT ON HOME" for a tab other than 0 and adds a check per key test; an unknown tab (older APK) is noted but does not fail the run.
8. **Frames of the Home jumps:** the split uses `ParseFrames`, which skips frames flagged as window layout changes. The summary numbers of `gfxinfo` (count, percentiles, frames of 200 ms or more) cannot exclude single frames; with one jump before and one every 15 s that is at most 5 frames per key test, and the summary says so. The number of jumps is printed.
9. **Screenshot** `key-<name>.png` after each key test (same `screencap` and `pull` as the existing steps).

## Acceptance
- JVM: `AutoLogLogicTest` 19/19.
- Device (maintainer): on the stick `start-test.cmd -Bench -Run <run> -Restarts 3`: phase b ends PASS/FAIL (no TIMEOUT), `autotest-b-restart*.txt`, `progress.txt`, `autotest-live-last.txt` are filled, SUMMARY says where the files came from, every key test ends on Home with a Home screenshot.

## Risks
- The PowerShell script was **not run** (no PowerShell here). The reassembly, the incremental file reader and the `MatchEvaluator` are the parts most likely to need a fix; PowerShell 5.1 syntax only, no new modules.
- `NavState.tab` is the last tab drawn while not hidden. A detail page over Home keeps the old value; the screenshot is the second witness.
- Logcat volume: the live dump adds up to about 10 messages per minute while a phase runs; test builds only. A logcat buffer that rolls over before the script reads it loses chunks; the script's capture runs for the whole run, and incomplete writes are ignored.
- `adb logcat` capture lag: the script waits 3 s before the final read.
- Release build: `keyTestExtras` and `emitLogcat` are not reached (gate `TestBuildLogic`), the extras are ignored; one unused flag `AppNav.testHome` stays false.
- No change to .github/workflows, signing, version numbers, dependencies, stored keys, files or formats.

## Test results
- JVM (kotlinc 2.0.21 + JUnit 4.13.2, not Gradle): `AutoLogLogicTest` 19/19.
- Not run: Gradle, device, the PowerShell script (brace balance only checked by count).
