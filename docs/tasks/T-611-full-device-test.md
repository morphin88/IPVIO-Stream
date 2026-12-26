# T-611 – Device test of the audit build on a Fire TV stick, one script

## Goal
The maintainer starts one PowerShell file, answers its questions at the start and leaves. It tests the audit build next
to the installed app and opens one report. (Changed by the maintainer: one file instead of a zip; `main` is the installed
app, so there is no `main` build and no upgrade test.)

## Changes
- `tools/device-test/full-device-test.ps1` (Windows PowerShell 5.1): fetches adb, Python, ffmpeg, the test tool (this
  repository, pinned to a commit) and the two test APKs of the audit branch's CI run.
- `tools/device-test/full/`: `full_test.py` (runner), `safeset.py` (set A, allow list, speed), `test_safeset.py`,
  `scenarios.py` (set B), `report.py`, `README.md`.
- `tools/device-test/tv_e2e.py`: works on Windows, reconnects, time limits, navigation by the remote's keys, own playlist.
- `docs/testing/mock/`: live channels without ffmpeg at run time, `--media`, `--make-media`, more faults.
- No app code changed.

## Night run (added 24 December 2026)
`-Night` adds part c (`tools/device-test/full/soak.py`): after set A and speed, the test app is used with the
maintainer's playlist until `-Hours` (default 6) are over. No test provider, no videos, set B left out (maintainer's
choice). The same change fixes the path to the downloaded GitHub CLI.
Run here: `test_soak.py` and `test_safeset.py` (12 tests, passed; simulated TV), `py_compile`. Not run: anything on a real
device, and no PowerShell check of this change (no PowerShell in the session).

## Speed test (added 24 December 2026)
`-Speed` adds part s (`tools/device-test/full/speed.py`). Not run on a real device.

## Hard rules for the installed app `com.ipvio.stream`
Enforced in `safeset.py` (`Guard` refuses every other adb command; OK only through `Walk.ok_*`): start, force-stop, keys,
reading the screen, screenshots, dumpsys, logcat. No install, uninstall, clear, run-as, forms, taps, long press, and no OK
on an element whose label (in any app language) says it changes something. Unrecognised page: Back.
OK on a card is also refused where it could start or resume a movie (a "Continue watching" row, "Watch now" or a running
trailer on the screen), on a PIN page, and on number keys. If something plays although a movie page was expected, the walk
leaves it at once. An APK that does not carry the ID of the test app is not installed.
Traces that stay: last channel, channels in the history, two letters in the search history.

## Acceptance criteria
1. Everything the maintainer must answer comes near the start.
2. The hard rules above hold.
3. Settings and volume are put back, also after an error; the test app's data are cleared when it got a real playlist.

## Risks
The walk reads labels and positions. It was built against the code and a simulated TV, not against a real screen: on the
first run steps can be `N/A` or `FAIL` because of the test itself. The list of words that block OK can miss a button whose
label does not say that it changes something.

## Test results
Run here: `test_safeset.py` (9 tests, passed; simulated TV), a dry run of `full_test.py` set A with a simulated TV,
`py_compile`, PowerShell 7 parse of the script.

Not run: the script on Windows PowerShell 5.1, its downloads, `gh` sign-in, ffmpeg video making on Windows, any part of
set A on a real app or emulator, most scenarios of set B.

## Earlier result from the stick (previous version of the tool)
On the Fire TV stick (AFTKM, Android 11; report on branch `audit/devicetest-speed-2026-12-24`): the speed phase with three
rounds per bench build and the short test of the audit bench build (4 of 4 passed).

| Measure (median) | main | audit | Reading |
|---|---|---|---|
| Cold start (ms) | 1094 | 1331 | +22 %; all 9 starts of each build lie apart, so not noise |
| Janky frames (%) | 23.3 | 26.3 | the rounds overlap: no clear difference |
| 90th percentile frame time (ms) | 20 | 21 | same |
| Memory after scrolling (MB) | 160 | 166 | the rounds overlap: no clear difference |

`main` to audit also contains everything on `dev` since 1.5.8, so the cold start difference cannot be put down to the
audit before `dev` itself is measured.

Scenarios and upgrade test were **not** run on the stick.

## Crash seen on `main` (fixed after it)
`main` (1.5.8) crashed once on the emulator: `IllegalStateException: Reading a state that was created after the snapshot
was taken` at `Xmltv.getLogoVersion` (`Epg.kt`), read from `HomeScreen.kt`. `dev` and the audit branch have the fix
(T-361: `MainActivity.onCreate` creates the guide object before the first composition).

## Status
Script ready; first run on the stick open.
